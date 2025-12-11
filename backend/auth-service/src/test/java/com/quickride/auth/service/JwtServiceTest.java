package com.quickride.auth.service;

import com.quickride.auth.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private User testUser;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "jwtSecret", "mySecretKeyThatIsAtLeast256BitsLongForHS256Algorithm");
        ReflectionTestUtils.setField(jwtService, "jwtExpirationMs", 86400000L); // 24 hours

        testUser = User.builder()
                .id("user-123")
                .email("test@example.com")
                .role("RIDER")
                .build();
    }

    @Test
    void generateToken_ShouldCreateValidToken() {
        // When
        String token = jwtService.generateToken(testUser);

        // Then
        assertNotNull(token);
        assertTrue(token.length() > 0);
        
        // Verify token can be parsed
        Claims claims = jwtService.extractAllClaims(token);
        assertEquals("user-123", claims.getSubject());
        assertEquals("RIDER", claims.get("role"));
        assertEquals("test@example.com", claims.get("email"));
    }

    @Test
    void extractUserId_ShouldReturnCorrectUserId() {
        // Given
        String token = jwtService.generateToken(testUser);

        // When
        String userId = jwtService.extractUserId(token);

        // Then
        assertEquals("user-123", userId);
    }

    @Test
    void extractRole_ShouldReturnCorrectRole() {
        // Given
        String token = jwtService.generateToken(testUser);

        // When
        String role = jwtService.extractRole(token);

        // Then
        assertEquals("RIDER", role);
    }

    @Test
    void isTokenValid_WithValidToken_ShouldReturnTrue() {
        // Given
        String token = jwtService.generateToken(testUser);

        // When
        boolean isValid = jwtService.isTokenValid(token, testUser);

        // Then
        assertTrue(isValid);
    }

    @Test
    void isTokenValid_WithDifferentUser_ShouldReturnFalse() {
        // Given
        String token = jwtService.generateToken(testUser);
        User differentUser = User.builder()
                .id("different-user")
                .email("different@example.com")
                .role("DRIVER")
                .build();

        // When
        boolean isValid = jwtService.isTokenValid(token, differentUser);

        // Then
        assertFalse(isValid);
    }

    @Test
    void isTokenExpired_WithValidToken_ShouldReturnFalse() {
        // Given
        String token = jwtService.generateToken(testUser);

        // When
        boolean isExpired = jwtService.isTokenExpired(token);

        // Then
        assertFalse(isExpired);
    }

    @Test
    void extractAllClaims_WithExpiredToken_ShouldThrowException() {
        // Given - Create token with very short expiration
        ReflectionTestUtils.setField(jwtService, "jwtExpirationMs", 1L); // 1ms
        String token = jwtService.generateToken(testUser);
        
        // Wait for token to expire
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // When & Then
        assertThrows(ExpiredJwtException.class, () -> jwtService.extractAllClaims(token));
    }

    @Test
    void extractAllClaims_WithMalformedToken_ShouldThrowException() {
        // Given
        String malformedToken = "invalid.token.here";

        // When & Then
        assertThrows(MalformedJwtException.class, () -> jwtService.extractAllClaims(malformedToken));
    }

    @Test
    void generateRefreshToken_ShouldCreateValidToken() {
        // When
        String refreshToken = jwtService.generateRefreshToken(testUser);

        // Then
        assertNotNull(refreshToken);
        assertTrue(refreshToken.length() > 0);
        
        // Verify it's a valid JWT
        Claims claims = jwtService.extractAllClaims(refreshToken);
        assertEquals("user-123", claims.getSubject());
    }
}