package com.riskvaluation.positionservice.integration;

import com.riskvaluation.positionservice.client.ITenantServiceClient;
import com.riskvaluation.positionservice.exception.*;
import com.riskvaluation.positionservice.security.JwtTokenProvider;
import com.riskvaluation.positionservice.security.TenantContext;
import com.riskvaluation.positionservice.security.TenantContextValidator;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for error handling in Position Management Service.
 * 
 * Tests cover:
 * - Token validation error handling (Requirement 7.1)
 * - Authorization error handling (Requirement 7.2)
 * - Missing tenant context error handling (Requirement 7.3)
 * - Internal error handling (Requirement 7.4)
 * 
 * Requirements Addressed:
 * - Requirement 7.1: Token validation error handling - returns 401 Unauthorized
 * - Requirement 7.2: Authorization error handling - returns 403 Forbidden
 * - Requirement 7.3: Missing tenant context error handling - returns 400 Bad Request
 * - Requirement 7.4: Internal error handling - returns 500 Internal Server Error
 */
@Slf4j
@ExtendWith(MockitoExtension.class)
@DisplayName("Error Handling Integration Tests")
public class ErrorHandlingIntegrationTest {

    private GlobalExceptionHandler exceptionHandler;
    private WebRequest webRequest;
    private JwtTokenProvider jwtTokenProvider;
    private TenantContextValidator tenantContextValidator;

    @Mock
    private ITenantServiceClient tenantServiceClient;

    private static final String TENANT_ABC = "ABC";
    private static final String USER_ID = "user-123";
    private static final String USERNAME = "john.doe";

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        jwtTokenProvider = new JwtTokenProvider();
        tenantContextValidator = new TenantContextValidator(tenantServiceClient);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/positions/test");
        webRequest = new ServletWebRequest(request);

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

    // ==================== Requirement 7.1: Token Validation Error Handling ====================

    @Test
    @DisplayName("7.1 Token validation error - Should return 401 Unauthorized for invalid token")
    void testTokenValidationErrorInvalidToken() {
        // Arrange
        JwtException exception = new JwtException("Invalid token signature");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleJwtException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_TOKEN", response.getBody().getErrorCode());
        assertEquals(401, response.getBody().getStatus());
        assertTrue(response.getBody().getMessage().contains("signature"));
    }

    @Test
    @DisplayName("7.1 Token validation error - Should return 401 Unauthorized for expired token")
    void testTokenValidationErrorExpiredToken() {
        // Arrange
        JwtException exception = new JwtException("Token has expired");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleJwtException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_TOKEN", response.getBody().getErrorCode());
        assertEquals(401, response.getBody().getStatus());
        assertTrue(response.getBody().getMessage().contains("expired"));
    }

    @Test
    @DisplayName("7.1 Token validation error - Should return 401 Unauthorized for malformed token")
    void testTokenValidationErrorMalformedToken() {
        // Arrange
        JwtException exception = new JwtException("Token is malformed");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleJwtException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_TOKEN", response.getBody().getErrorCode());
        assertEquals(401, response.getBody().getStatus());
        assertTrue(response.getBody().getMessage().contains("malformed"));
    }

    @Test
    @DisplayName("7.1 Token validation error - Should return 401 Unauthorized for missing token")
    void testTokenValidationErrorMissingToken() {
        // Arrange
        AuthenticationException exception = new AuthenticationException("Missing authentication token") {};

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleAuthenticationException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("AUTHENTICATION_FAILED", response.getBody().getErrorCode());
        assertEquals(401, response.getBody().getStatus());
    }

    @Test
    @DisplayName("7.1 Token validation error - Should return 401 Unauthorized for bad credentials")
    void testTokenValidationErrorBadCredentials() {
        // Arrange
        BadCredentialsException exception = new BadCredentialsException("Invalid credentials");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleBadCredentialsException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_CREDENTIALS", response.getBody().getErrorCode());
        assertEquals(401, response.getBody().getStatus());
        assertEquals("Invalid authentication credentials", response.getBody().getMessage());
    }

    @Test
    @DisplayName("7.1 Token validation error - Should include error details in response")
    void testTokenValidationErrorIncludesDetails() {
        // Arrange
        JwtException exception = new JwtException("Invalid token signature");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleJwtException(exception, webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getRequestId());
        assertNotNull(response.getBody().getTimestamp());
        assertNotNull(response.getBody().getPath());
    }

    // ==================== Requirement 7.2: Authorization Error Handling ====================

    @Test
    @DisplayName("7.2 Authorization error - Should return 403 Forbidden for insufficient permissions")
    void testAuthorizationErrorInsufficientPermissions() {
        // Arrange
        AccessDeniedException exception = new AccessDeniedException("Access denied");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleAccessDeniedException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INSUFFICIENT_PERMISSIONS", response.getBody().getErrorCode());
        assertEquals(403, response.getBody().getStatus());
        assertTrue(response.getBody().getMessage().contains("permission"));
    }

    @Test
    @DisplayName("7.2 Authorization error - Should return 403 Forbidden for tenant mismatch")
    void testAuthorizationErrorTenantMismatch() {
        // Arrange
        TenantContextException exception = new TenantContextException("TENANT_MISMATCH", "Tenant ID mismatch");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleTenantContextException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("TENANT_MISMATCH", response.getBody().getErrorCode());
        assertEquals(403, response.getBody().getStatus());
    }

    @Test
    @DisplayName("7.2 Authorization error - Should include error details in response")
    void testAuthorizationErrorIncludesDetails() {
        // Arrange
        AccessDeniedException exception = new AccessDeniedException("Access denied");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleAccessDeniedException(exception, webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getRequestId());
        assertNotNull(response.getBody().getTimestamp());
        assertNotNull(response.getBody().getPath());
    }

    // ==================== Requirement 7.3: Missing Tenant Context Error Handling ====================

    @Test
    @DisplayName("7.3 Missing tenant context - Should return 400 Bad Request for missing X-TENANT-ID header")
    void testMissingTenantContextHeader() {
        // Arrange
        TenantContextException exception = new TenantContextException("MISSING_TENANT_CONTEXT", "X-TENANT-ID header is required");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleTenantContextException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("MISSING_TENANT_CONTEXT", response.getBody().getErrorCode());
        assertEquals(400, response.getBody().getStatus());
    }

    @Test
    @DisplayName("7.3 Missing tenant context - Should return 400 Bad Request for invalid tenant ID format")
    void testMissingTenantContextInvalidFormat() {
        // Arrange
        TenantContextException exception = new TenantContextException("INVALID_FORMAT", "Tenant ID must be 3 letters");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleTenantContextException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_FORMAT", response.getBody().getErrorCode());
        assertEquals(400, response.getBody().getStatus());
    }

    @Test
    @DisplayName("7.3 Missing tenant context - Should return 400 Bad Request for empty tenant ID")
    void testMissingTenantContextEmpty() {
        // Arrange
        TenantContextException exception = new TenantContextException("INVALID_FORMAT", "Tenant ID cannot be empty");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleTenantContextException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_FORMAT", response.getBody().getErrorCode());
        assertEquals(400, response.getBody().getStatus());
    }

    @Test
    @DisplayName("7.3 Missing tenant context - Should include error details in response")
    void testMissingTenantContextIncludesDetails() {
        // Arrange
        TenantContextException exception = new TenantContextException("MISSING_TENANT_CONTEXT", "X-TENANT-ID header is required");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleTenantContextException(exception, webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getRequestId());
        assertNotNull(response.getBody().getTimestamp());
        assertNotNull(response.getBody().getPath());
    }

    // ==================== Requirement 7.4: Internal Error Handling ====================

    @Test
    @DisplayName("7.4 Internal error - Should return 500 Internal Server Error for generic exception")
    void testInternalErrorGenericException() {
        // Arrange
        Exception exception = new Exception("Unexpected error occurred");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGlobalException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INTERNAL_ERROR", response.getBody().getErrorCode());
        assertEquals(500, response.getBody().getStatus());
        assertTrue(response.getBody().getMessage().contains("unexpected error"));
    }

    @Test
    @DisplayName("7.4 Internal error - Should return 500 Internal Server Error for PositionServiceException")
    void testInternalErrorPositionServiceException() {
        // Arrange
        PositionServiceException exception = new PositionServiceException("INTERNAL_ERROR", "Database connection failed");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handlePositionServiceException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(500, response.getBody().getStatus());
    }

    @Test
    @DisplayName("7.4 Internal error - Should return 500 Internal Server Error for NullPointerException")
    void testInternalErrorNullPointerException() {
        // Arrange
        NullPointerException exception = new NullPointerException("Null value encountered");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGlobalException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INTERNAL_ERROR", response.getBody().getErrorCode());
        assertEquals(500, response.getBody().getStatus());
    }

    @Test
    @DisplayName("7.4 Internal error - Should include error details in response")
    void testInternalErrorIncludesDetails() {
        // Arrange
        Exception exception = new Exception("Unexpected error occurred");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGlobalException(exception, webRequest);

        // Assert
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getRequestId());
        assertNotNull(response.getBody().getTimestamp());
        assertNotNull(response.getBody().getPath());
    }

    @Test
    @DisplayName("7.4 Internal error - Should provide user-friendly message for internal errors")
    void testInternalErrorUserFriendlyMessage() {
        // Arrange
        Exception exception = new Exception("Database connection timeout");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGlobalException(exception, webRequest);

        // Assert
        assertNotNull(response.getBody().getMessage());
        assertTrue(response.getBody().getMessage().contains("unexpected error"));
        assertTrue(response.getBody().getMessage().contains("support"));
    }

    // ==================== Cross-Cutting Error Handling Tests ====================

    @Test
    @DisplayName("Error response - Should always include request ID")
    void testErrorResponseAlwaysIncludesRequestId() {
        // Test with different exception types
        ResponseEntity<ErrorResponse> response1 = exceptionHandler.handleJwtException(
            new JwtException("Invalid token"), webRequest);
        ResponseEntity<ErrorResponse> response2 = exceptionHandler.handleAccessDeniedException(
            new AccessDeniedException("Access denied"), webRequest);
        ResponseEntity<ErrorResponse> response3 = exceptionHandler.handleTenantContextException(
            new TenantContextException("MISSING_TENANT_CONTEXT", "Missing"), webRequest);
        ResponseEntity<ErrorResponse> response4 = exceptionHandler.handleGlobalException(
            new Exception("Error"), webRequest);

        // Assert all have request IDs
        assertNotNull(response1.getBody().getRequestId());
        assertNotNull(response2.getBody().getRequestId());
        assertNotNull(response3.getBody().getRequestId());
        assertNotNull(response4.getBody().getRequestId());

        // Request IDs should be unique
        assertNotEquals(response1.getBody().getRequestId(), response2.getBody().getRequestId());
    }

    @Test
    @DisplayName("Error response - Should always include timestamp")
    void testErrorResponseAlwaysIncludesTimestamp() {
        // Test with different exception types
        ResponseEntity<ErrorResponse> response1 = exceptionHandler.handleJwtException(
            new JwtException("Invalid token"), webRequest);
        ResponseEntity<ErrorResponse> response2 = exceptionHandler.handleAccessDeniedException(
            new AccessDeniedException("Access denied"), webRequest);
        ResponseEntity<ErrorResponse> response3 = exceptionHandler.handleTenantContextException(
            new TenantContextException("MISSING_TENANT_CONTEXT", "Missing"), webRequest);
        ResponseEntity<ErrorResponse> response4 = exceptionHandler.handleGlobalException(
            new Exception("Error"), webRequest);

        // Assert all have timestamps
        assertNotNull(response1.getBody().getTimestamp());
        assertNotNull(response2.getBody().getTimestamp());
        assertNotNull(response3.getBody().getTimestamp());
        assertNotNull(response4.getBody().getTimestamp());
    }

    @Test
    @DisplayName("Error response - Should always include path")
    void testErrorResponseAlwaysIncludesPath() {
        // Test with different exception types
        ResponseEntity<ErrorResponse> response1 = exceptionHandler.handleJwtException(
            new JwtException("Invalid token"), webRequest);
        ResponseEntity<ErrorResponse> response2 = exceptionHandler.handleAccessDeniedException(
            new AccessDeniedException("Access denied"), webRequest);
        ResponseEntity<ErrorResponse> response3 = exceptionHandler.handleTenantContextException(
            new TenantContextException("MISSING_TENANT_CONTEXT", "Missing"), webRequest);
        ResponseEntity<ErrorResponse> response4 = exceptionHandler.handleGlobalException(
            new Exception("Error"), webRequest);

        // Assert all have paths
        assertNotNull(response1.getBody().getPath());
        assertNotNull(response2.getBody().getPath());
        assertNotNull(response3.getBody().getPath());
        assertNotNull(response4.getBody().getPath());
    }

    @Test
    @DisplayName("Error response - Should map correct HTTP status codes")
    void testErrorResponseStatusCodeMapping() {
        // 401 Unauthorized for token validation errors
        ResponseEntity<ErrorResponse> response401 = exceptionHandler.handleJwtException(
            new JwtException("Invalid token"), webRequest);
        assertEquals(401, response401.getBody().getStatus());
        assertEquals(HttpStatus.UNAUTHORIZED, response401.getStatusCode());

        // 403 Forbidden for authorization errors
        ResponseEntity<ErrorResponse> response403 = exceptionHandler.handleAccessDeniedException(
            new AccessDeniedException("Access denied"), webRequest);
        assertEquals(403, response403.getBody().getStatus());
        assertEquals(HttpStatus.FORBIDDEN, response403.getStatusCode());

        // 400 Bad Request for missing tenant context
        ResponseEntity<ErrorResponse> response400 = exceptionHandler.handleTenantContextException(
            new TenantContextException("MISSING_TENANT_CONTEXT", "Missing"), webRequest);
        assertEquals(400, response400.getBody().getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, response400.getStatusCode());

        // 500 Internal Server Error for internal errors
        ResponseEntity<ErrorResponse> response500 = exceptionHandler.handleGlobalException(
            new Exception("Error"), webRequest);
        assertEquals(500, response500.getBody().getStatus());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response500.getStatusCode());
    }

    @Test
    @DisplayName("Error response - Should include error code in all responses")
    void testErrorResponseIncludesErrorCode() {
        // Test with different exception types
        ResponseEntity<ErrorResponse> response1 = exceptionHandler.handleJwtException(
            new JwtException("Invalid token"), webRequest);
        ResponseEntity<ErrorResponse> response2 = exceptionHandler.handleAccessDeniedException(
            new AccessDeniedException("Access denied"), webRequest);
        ResponseEntity<ErrorResponse> response3 = exceptionHandler.handleTenantContextException(
            new TenantContextException("MISSING_TENANT_CONTEXT", "Missing"), webRequest);
        ResponseEntity<ErrorResponse> response4 = exceptionHandler.handleGlobalException(
            new Exception("Error"), webRequest);

        // Assert all have error codes
        assertNotNull(response1.getBody().getErrorCode());
        assertNotNull(response2.getBody().getErrorCode());
        assertNotNull(response3.getBody().getErrorCode());
        assertNotNull(response4.getBody().getErrorCode());

        // Error codes should be meaningful
        assertEquals("INVALID_TOKEN", response1.getBody().getErrorCode());
        assertEquals("INSUFFICIENT_PERMISSIONS", response2.getBody().getErrorCode());
        assertEquals("MISSING_TENANT_CONTEXT", response3.getBody().getErrorCode());
        assertEquals("INTERNAL_ERROR", response4.getBody().getErrorCode());
    }

    @Test
    @DisplayName("Error response - Should include message in all responses")
    void testErrorResponseIncludesMessage() {
        // Test with different exception types
        ResponseEntity<ErrorResponse> response1 = exceptionHandler.handleJwtException(
            new JwtException("Invalid token"), webRequest);
        ResponseEntity<ErrorResponse> response2 = exceptionHandler.handleAccessDeniedException(
            new AccessDeniedException("Access denied"), webRequest);
        ResponseEntity<ErrorResponse> response3 = exceptionHandler.handleTenantContextException(
            new TenantContextException("MISSING_TENANT_CONTEXT", "Missing"), webRequest);
        ResponseEntity<ErrorResponse> response4 = exceptionHandler.handleGlobalException(
            new Exception("Error"), webRequest);

        // Assert all have messages
        assertNotNull(response1.getBody().getMessage());
        assertNotNull(response2.getBody().getMessage());
        assertNotNull(response3.getBody().getMessage());
        assertNotNull(response4.getBody().getMessage());

        // Messages should not be empty
        assertFalse(response1.getBody().getMessage().isEmpty());
        assertFalse(response2.getBody().getMessage().isEmpty());
        assertFalse(response3.getBody().getMessage().isEmpty());
        assertFalse(response4.getBody().getMessage().isEmpty());
    }
}
