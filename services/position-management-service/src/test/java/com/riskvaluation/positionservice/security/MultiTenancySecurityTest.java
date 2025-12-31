package com.riskvaluation.positionservice.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test suite for JWT security and multi-tenancy features.
 * 
 * Tests JWT token generation, validation, and tenant context management.
 * Tenant IDs are 3-letter strings (e.g., "ABC", "XYZ").
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Multi-Tenancy and JWT Security Tests")
public class MultiTenancySecurityTest {

    private JwtTokenProvider jwtTokenProvider;
    private TenantContext tenantContext;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        tenantContext = new TenantContext();
        
        // Set JWT secret for testing
        try {
            java.lang.reflect.Field secretField = JwtTokenProvider.class.getDeclaredField("jwtSecret");
            secretField.setAccessible(true);
            secretField.set(jwtTokenProvider, "test-secret-key-that-is-long-enough-for-testing-purposes-256-bits");
            
            java.lang.reflect.Field expirationField = JwtTokenProvider.class.getDeclaredField("jwtExpirationMs");
            expirationField.setAccessible(true);
            expirationField.set(jwtTokenProvider, 86400000L);
        } catch (Exception e) {
            fail("Failed to set JWT configuration: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("JWT Token Generation - Should generate valid token with tenant ID")
    void testJwtTokenGeneration() {
        // Arrange
        String userId = "user-123";
        String username = "john.doe";
        String tenantId = "ABC";

        // Act
        String token = jwtTokenProvider.generateToken(userId, username, tenantId);

        // Assert
        assertNotNull(token);
        assertFalse(token.isEmpty());
        assertTrue(token.contains("."));  // JWT has 3 parts separated by dots
    }

    @Test
    @DisplayName("JWT Token Validation - Should validate correct token")
    void testJwtTokenValidation() {
        // Arrange
        String userId = "user-123";
        String username = "john.doe";
        String tenantId = "ABC";
        String token = jwtTokenProvider.generateToken(userId, username, tenantId);

        // Act
        boolean isValid = jwtTokenProvider.validateToken(token);

        // Assert
        assertTrue(isValid);
    }

    @Test
    @DisplayName("JWT Token Validation - Should reject invalid token")
    void testJwtTokenValidationInvalid() {
        // Arrange
        String invalidToken = "invalid.token.here";

        // Act
        boolean isValid = jwtTokenProvider.validateToken(invalidToken);

        // Assert
        assertFalse(isValid);
    }

    @Test
    @DisplayName("JWT Token Extraction - Should extract user ID from token")
    void testExtractUserId() {
        // Arrange
        String userId = "user-123";
        String username = "john.doe";
        String tenantId = "ABC";
        String token = jwtTokenProvider.generateToken(userId, username, tenantId);

        // Act
        String extractedUserId = jwtTokenProvider.extractUserId(token);

        // Assert
        assertEquals(userId, extractedUserId);
    }

    @Test
    @DisplayName("JWT Token Extraction - Should extract username from token")
    void testExtractUsername() {
        // Arrange
        String userId = "user-123";
        String username = "john.doe";
        String tenantId = "ABC";
        String token = jwtTokenProvider.generateToken(userId, username, tenantId);

        // Act
        String extractedUsername = jwtTokenProvider.extractUsername(token);

        // Assert
        assertEquals(username, extractedUsername);
    }

    @Test
    @DisplayName("JWT Token Extraction - Should extract tenant ID from token")
    void testExtractTenantId() {
        // Arrange
        String userId = "user-123";
        String username = "john.doe";
        String tenantId = "ABC";
        String token = jwtTokenProvider.generateToken(userId, username, tenantId);

        // Act
        String extractedTenantId = jwtTokenProvider.extractTenantId(token);

        // Assert
        assertEquals(tenantId, extractedTenantId);
    }

    @Test
    @DisplayName("Tenant Context - Should set and retrieve tenant ID")
    void testTenantContextSetAndGet() {
        // Arrange
        String tenantId = "ABC";

        // Act
        tenantContext.setTenantId(tenantId);
        String retrievedTenantId = tenantContext.getTenantId();

        // Assert
        assertEquals(tenantId, retrievedTenantId);
    }

    @Test
    @DisplayName("Tenant Context - Should check if tenant context is set")
    void testTenantContextIsSet() {
        // Arrange
        String tenantId = "ABC";

        // Act & Assert
        assertFalse(tenantContext.isSet());
        
        tenantContext.setTenantId(tenantId);
        assertTrue(tenantContext.isSet());
    }

    @Test
    @DisplayName("Tenant Context - Should clear tenant context")
    void testTenantContextClear() {
        // Arrange
        String tenantId = "ABC";
        tenantContext.setTenantId(tenantId);

        // Act
        tenantContext.clear();

        // Assert
        assertFalse(tenantContext.isSet());
        assertNull(tenantContext.getTenantId());
    }

    @Test
    @DisplayName("Tenant Context - Should handle null tenant ID")
    void testTenantContextNullTenantId() {
        // Arrange
        String tenantId = "ABC";
        tenantContext.setTenantId(tenantId);

        // Act
        tenantContext.setTenantId(null);

        // Assert
        assertFalse(tenantContext.isSet());
        assertNull(tenantContext.getTenantId());
    }

    @Test
    @DisplayName("Multi-Tenancy - Different tenants should have different tokens")
    void testMultiTenancyDifferentTokens() {
        // Arrange
        String userId = "user-123";
        String username = "john.doe";
        String tenantId1 = "ABC";
        String tenantId2 = "XYZ";

        // Act
        String token1 = jwtTokenProvider.generateToken(userId, username, tenantId1);
        String token2 = jwtTokenProvider.generateToken(userId, username, tenantId2);

        // Assert
        assertNotEquals(token1, token2);
        assertEquals(tenantId1, jwtTokenProvider.extractTenantId(token1));
        assertEquals(tenantId2, jwtTokenProvider.extractTenantId(token2));
    }

    @Test
    @DisplayName("Multi-Tenancy - Tenant context isolation")
    void testTenantContextIsolation() {
        // Arrange
        String tenantId1 = "ABC";
        String tenantId2 = "XYZ";

        // Act
        tenantContext.setTenantId(tenantId1);
        String retrievedTenantId1 = tenantContext.getTenantId();
        
        tenantContext.setTenantId(tenantId2);
        String retrievedTenantId2 = tenantContext.getTenantId();

        // Assert
        assertEquals(tenantId1, retrievedTenantId1);
        assertEquals(tenantId2, retrievedTenantId2);
        assertNotEquals(retrievedTenantId1, retrievedTenantId2);
    }

    @Test
    @DisplayName("JWT Security - Token should contain all required claims")
    void testJwtTokenContainsAllClaims() {
        // Arrange
        String userId = "user-123";
        String username = "john.doe";
        String tenantId = "ABC";

        // Act
        String token = jwtTokenProvider.generateToken(userId, username, tenantId);
        String extractedUserId = jwtTokenProvider.extractUserId(token);
        String extractedUsername = jwtTokenProvider.extractUsername(token);
        String extractedTenantId = jwtTokenProvider.extractTenantId(token);

        // Assert
        assertEquals(userId, extractedUserId);
        assertEquals(username, extractedUsername);
        assertEquals(tenantId, extractedTenantId);
    }

    @Test
    @DisplayName("JWT Security - Different users should have different tokens")
    void testJwtTokenDifferentUsers() {
        // Arrange
        String tenantId = "ABC";

        // Act
        String token1 = jwtTokenProvider.generateToken("user-1", "john", tenantId);
        String token2 = jwtTokenProvider.generateToken("user-2", "jane", tenantId);

        // Assert
        assertNotEquals(token1, token2);
        assertEquals("user-1", jwtTokenProvider.extractUserId(token1));
        assertEquals("user-2", jwtTokenProvider.extractUserId(token2));
    }
}
