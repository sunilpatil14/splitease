package com.splitease.backend;

import com.splitease.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(
                "test_secret_key_that_is_at_least_32_bytes_long_1234",
                1000 * 60,        // 1 minute access token
                1000 * 60 * 60    // 1 hour refresh token
        );
    }

    @Test
    void generatesAccessTokenWithCorrectSubjectAndType() {
        String token = jwtService.generateAccessToken("user@example.com");

        assertEquals("user@example.com", jwtService.extractEmail(token));
        assertEquals("access", jwtService.extractTokenType(token));
        assertTrue(jwtService.isTokenValid(token, "user@example.com"));
    }

    @Test
    void generatesRefreshTokenWithCorrectType() {
        String token = jwtService.generateRefreshToken("user@example.com");

        assertEquals("refresh", jwtService.extractTokenType(token));
    }

    @Test
    void rejectsTokenForWrongUser() {
        String token = jwtService.generateAccessToken("user@example.com");

        assertFalse(jwtService.isTokenValid(token, "someone-else@example.com"));
    }

    @Test
    void rejectsGarbageToken() {
        assertFalse(jwtService.isTokenStructurallyValid("not.a.real.token"));
    }
}
