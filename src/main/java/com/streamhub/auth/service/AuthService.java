package com.streamhub.auth.service;

import com.streamhub.auth.dto.AuthResponse;
import com.streamhub.auth.dto.LoginRequest;
import com.streamhub.auth.jwt.JwtService;
import com.streamhub.auth.dto.RegisterRequest;
import com.streamhub.user.dto.UserResponse;
import com.streamhub.user.entity.User;
import com.streamhub.user.enums.Role;
import com.streamhub.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public UserResponse register(RegisterRequest registerRequest) {
        String email =  registerRequest.getEmail();
        String password = registerRequest.getPassword();
        String username = registerRequest.getUsername();

        // Check if email already exists
        if(userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already exists");
        }

        // Check if username already exists
        if(userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
        }

        // Create User
        User user = new User();
        user.setUsername(registerRequest.getUsername());
        user.setEmail(email);

        // Assign default role
        user.setRole(Role.USER);

        // Encrypt password using Bcrypt
        user.setPassword(passwordEncoder.encode(password));

        // Save User in DB
        log.info("Processing registration for {}", user.getEmail());
        User savedUser = userRepository.save(user);

        // convert entity into response DTO
        return UserResponse.from(savedUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest loginRequest) {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword()));
        } catch (DisabledException ex) {
            // Right password, but an admin disabled the account
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account has been disabled");
        } catch (AuthenticationException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        log.info("Processing login for {}", loginRequest.getEmail());

        // 2. Credentials are correct: load our User entity and issue tokens for it.
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        return issueTokens(user);
    }

    /**
     * Swap a valid refresh token for a NEW access token + NEW refresh token (the old one is revoked).
     * @Transactional: consume() returns a lazily-loaded User that we read here, inside the same transaction.
     * noRollbackFor: keep the token revocations even when we answer 401/403 (see RefreshTokenService.consume).
     */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse refresh(String refreshToken) {
        User user = refreshTokenService.consume(refreshToken);

        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account has been disabled");
        }
        return issueTokens(user);
    }

    /** Logout = revoke the refresh token. The access token simply runs out within 15 minutes. */
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    private AuthResponse issueTokens(User user) {
        return AuthResponse.builder()
                .accessToken(jwtService.generateToken(user))
                .expiresInSeconds(jwtService.getExpirationSeconds())
                .refreshToken(refreshTokenService.issue(user))
                .refreshExpiresInSeconds(refreshTokenService.getExpirationSeconds())
                .build();
    }
}
