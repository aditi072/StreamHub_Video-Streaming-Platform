package com.streamhub.auth.service;

import com.streamhub.auth.entity.RefreshToken;
import com.streamhub.auth.repository.RefreshTokenRepository;
import com.streamhub.user.entity.User;
import com.streamhub.user.event.UserDisabledEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Issues, checks and revokes refresh tokens.
*
 * Rotation: every time a refresh token is used, it is revoked and a new one is issued.
 * If an already-used token shows up again, someone copied it, so we revoke ALL of that user's tokens.
 */
@Slf4j
@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshExpirationDays;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               @Value("${streamhub.jwt.refresh-expiration-days:7}") long refreshExpirationDays) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpirationDays = refreshExpirationDays;
    }

    /** Creates a new refresh token for the user and returns the raw value. */
    @Transactional
    public String issue(User user) {
        byte[] bytes = new byte[32];                       // 256 random bits
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hash(rawToken));
        token.setExpiresAt(LocalDateTime.now().plusDays(refreshExpirationDays));
        refreshTokenRepository.save(token);

        return rawToken;
    }

    /**
     * Validates and consumes a refresh token (refresh tokens are single-use).
     *
     * - If the token is already revoked, it may indicate token reuse.
     *   Revoke all refresh tokens belonging to that user as a security measure.
     * - If the token is expired, reject it as invalid.
     * - If the token is valid, revoke it and return the associated user
     *   so the caller can generate new access and refresh tokens (token rotation).
     *
     * noRollbackFor is used so that revoking all tokens is committed to the database
     * even when an invalid-token exception is thrown.
     */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public User consume(String rawToken) {
        RefreshToken token = refreshTokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(RefreshTokenService::invalid);

        if (token.isRevoked()) {
            // Reuse of an old token: treat it as theft and log the user out everywhere.
            log.warn("Revoked refresh token reused for user id {}; revoking all their tokens", token.getUser().getId());
            refreshTokenRepository.revokeAllByUserId(token.getUser().getId());
            throw invalid();
        }
        if (token.isExpired()) {
            throw invalid();
        }

        token.setRevoked(true);
        return token.getUser();
    }

    /** Logout: revoke this one token. Unknown tokens are ignored, so logout never fails. */
    @Transactional
    public void revoke(String rawToken) {
        refreshTokenRepository.findByTokenHash(hash(rawToken)).ifPresent(token -> token.setRevoked(true));
    }

    /** Called automatically when the user module publishes UserDisabledEvent (an admin disabled someone). */
    @EventListener
    @Transactional
    public void onUserDisabled(UserDisabledEvent event) {
        int revoked = refreshTokenRepository.revokeAllByUserId(event.userId());
        log.info("User id {} was disabled; revoked {} refresh token(s)", event.userId(), revoked);
    }

    public long getExpirationSeconds() {
        return refreshExpirationDays * 24 * 60 * 60;
    }

    private static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);   // every JVM has it
        }
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
    }
}
