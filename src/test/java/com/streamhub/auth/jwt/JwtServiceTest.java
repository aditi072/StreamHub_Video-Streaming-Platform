package com.streamhub.auth.jwt;

import com.streamhub.user.entity.User;
import com.streamhub.user.enums.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain unit test (no Spring, no database): checks JwtService on its own.
 */
class JwtServiceTest {

    private static final String SECRET = "test-only-secret-test-only-secret-1234";

    private User alice() {
        User user = new User();
        user.setId(1L);
        user.setEmail("alice@example.com");
        user.setRole(Role.USER);
        return user;
    }

    @Test
    void freshTokenIsValidAndCarriesTheEmail() {
        JwtService jwtService = new JwtService(SECRET, 60);
        String token = jwtService.generateToken(alice());

        assertTrue(jwtService.isTokenValid(token));
        assertEquals("alice@example.com", jwtService.extractEmail(token));
    }

    @Test
    void tamperedTokenIsInvalid() {
        JwtService jwtService = new JwtService(SECRET, 60);
        String token = jwtService.generateToken(alice());

        assertFalse(jwtService.isTokenValid(token + "x"));
    }

    @Test
    void tokenSignedWithAnotherSecretIsInvalid() {
        String token = new JwtService("some-other-secret-some-other-secret-99", 60).generateToken(alice());

        assertFalse(new JwtService(SECRET, 60).isTokenValid(token));
    }

    @Test
    void expiredTokenIsInvalid() {
        // expiration of -1 minute: the token is already expired when it is created
        JwtService jwtService = new JwtService(SECRET, -1);
        String token = jwtService.generateToken(alice());

        assertFalse(jwtService.isTokenValid(token));
    }

    @Test
    void garbageAndEmptyTokensAreInvalid() {
        JwtService jwtService = new JwtService(SECRET, 60);

        assertFalse(jwtService.isTokenValid("not-a-jwt"));
        assertFalse(jwtService.isTokenValid(""));
    }

    @Test
    void shortSecretIsRejectedAtStartup() {
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 60));
    }
}
