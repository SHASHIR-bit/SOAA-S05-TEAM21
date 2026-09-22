package com.klef.ms.sdp.security;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private static final String TEST_SECRET = "01234567890123456789012345678901234567890123456789012"; // 53 chars
    private static final long EXPIRATION_MS = 3600000; // 1 hour

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        jwtUtil.setSecret(TEST_SECRET);
        jwtUtil.setExpiration(EXPIRATION_MS);
    }

    private UserDetails createTestUser(String username, String role) {
        return User.withUsername(username)
                .password("password123")
                .authorities(new SimpleGrantedAuthority(role))
                .build();
    }

    @Test
    @DisplayName("generateToken should produce valid JWT and extractUsername should return subject")
    void testGenerateAndExtractUsername() {
        UserDetails user = createTestUser("test@example.com", "ROLE_Admin");

        String token = jwtUtil.generateToken(user);
        assertNotNull(token);

        String username = jwtUtil.extractUsername(token);
        assertEquals("test@example.com", username);
    }

    @Test
    @DisplayName("extractRole should return the correct role claim")
    void testExtractRole() {
        UserDetails user = createTestUser("student@example.com", "ROLE_Student");

        String token = jwtUtil.generateToken(user);
        String role = jwtUtil.extractRole(token);

        assertEquals("ROLE_Student", role);
    }

    @Test
    @DisplayName("extractExpiration should return a future date")
    void testExtractExpiration() {
        UserDetails user = createTestUser("admin@example.com", "ROLE_Admin");

        String token = jwtUtil.generateToken(user);
        Date expiration = jwtUtil.extractExpiration(token);

        assertNotNull(expiration);
        assertTrue(expiration.after(new Date()));
    }

    @Test
    @DisplayName("validateToken should return true for matching UserDetails and unexpired token")
    void testValidateTokenSuccess() {
        UserDetails user = createTestUser("user@example.com", "ROLE_Student");

        String token = jwtUtil.generateToken(user);
        boolean isValid = jwtUtil.validateToken(token, user);

        assertTrue(isValid);
        assertTrue(jwtUtil.validateToken(token));
    }

    @Test
    @DisplayName("validateToken should return false for mismatching UserDetails")
    void testValidateTokenUsernameMismatch() {
        UserDetails user1 = createTestUser("user1@example.com", "ROLE_Student");
        UserDetails user2 = createTestUser("user2@example.com", "ROLE_Student");

        String token = jwtUtil.generateToken(user1);
        boolean isValid = jwtUtil.validateToken(token, user2);

        assertFalse(isValid);
    }

    @Test
    @DisplayName("validateToken and isTokenExpired should handle expired tokens gracefully without crashing")
    void testExpiredTokenHandling() {
        // Configure jwtUtil with negative expiration to simulate an already-expired token
        jwtUtil.setExpiration(-1000);
        UserDetails user = createTestUser("expired@example.com", "ROLE_Student");

        String token = jwtUtil.generateToken(user);

        // Reset expiration for subsequent checks
        jwtUtil.setExpiration(EXPIRATION_MS);

        assertTrue(jwtUtil.isTokenExpired(token));
        assertFalse(jwtUtil.validateToken(token, user));
        assertFalse(jwtUtil.validateToken(token));
    }

    @Test
    @DisplayName("validateToken should return false for tampered token")
    void testTamperedToken() {
        UserDetails user = createTestUser("user@example.com", "ROLE_Admin");

        String token = jwtUtil.generateToken(user);
        String tamperedToken = token.substring(0, token.length() - 5) + "abcde";

        assertFalse(jwtUtil.validateToken(tamperedToken, user));
        assertFalse(jwtUtil.validateToken(tamperedToken));
    }

    @Test
    @DisplayName("validateToken should return false for malformed token string")
    void testMalformedToken() {
        UserDetails user = createTestUser("user@example.com", "ROLE_Admin");

        assertFalse(jwtUtil.validateToken("not-a-jwt-token", user));
        assertFalse(jwtUtil.validateToken("not-a-jwt-token"));
        assertFalse(jwtUtil.validateToken("", user));
        assertFalse(jwtUtil.validateToken(null, user));
    }

    @Test
    @DisplayName("generateToken should handle UserDetails with no authorities safely")
    void testGenerateTokenWithEmptyAuthorities() {
        UserDetails userWithoutRoles = new User("noroles@example.com", "password", Collections.emptyList());

        String token = jwtUtil.generateToken(userWithoutRoles);
        assertNotNull(token);

        String username = jwtUtil.extractUsername(token);
        assertEquals("noroles@example.com", username);
        assertEquals("", jwtUtil.extractRole(token));
    }

    @Test
    @DisplayName("generateToken with extra claims should include custom claims")
    void testGenerateTokenWithExtraClaims() {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", 123L);
        extraClaims.put("customFlag", true);

        String token = jwtUtil.generateToken(extraClaims, "custom@example.com");
        assertNotNull(token);

        Long userId = jwtUtil.extractClaim(token, claims -> claims.get("userId", Long.class));
        Boolean flag = jwtUtil.extractClaim(token, claims -> claims.get("customFlag", Boolean.class));

        assertEquals(123L, userId);
        assertEquals(true, flag);
    }
}
