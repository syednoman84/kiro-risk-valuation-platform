package com.riskvaluation.positionservice.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for GlobalExceptionHandler.
 * Tests error response format, HTTP status codes, and error codes.
 */
@DisplayName("GlobalExceptionHandler Tests")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;
    private WebRequest webRequest;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/positions/test");
        webRequest = new ServletWebRequest(request);
    }

    @Test
    @DisplayName("Should handle ValidationException with 400 status")
    void testHandleValidationException() {
        // Arrange
        String message = "Position file validation failed";
        ValidationException exception = new ValidationException(message);

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleValidationException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("VALIDATION_ERROR", response.getBody().getErrorCode());
        assertEquals(message, response.getBody().getMessage());
        assertEquals(400, response.getBody().getStatus());
        assertNotNull(response.getBody().getRequestId());
        assertNotNull(response.getBody().getTimestamp());
    }

    @Test
    @DisplayName("Should include validation error details in response")
    void testHandleValidationExceptionWithDetails() {
        // Arrange
        List<ValidationException.ValidationErrorDetail> errors = new ArrayList<>();
        errors.add(new ValidationException.ValidationErrorDetail(
            "MISSING_CSV_FILE",
            "loans.csv",
            "Required CSV file is missing from ZIP archive"
        ));
        errors.add(new ValidationException.ValidationErrorDetail(
            "MISSING_COLUMN",
            "loans.csv",
            "LOANID",
            "Required column LOANID is missing"
        ));

        ValidationException exception = new ValidationException("Validation failed", errors);

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleValidationException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody().getDetails());
        assertTrue(response.getBody().getDetails().containsKey("failedValidations"));
        assertEquals(2, ((List<?>) response.getBody().getDetails().get("failedValidations")).size());
    }

    @Test
    @DisplayName("Should handle PositionNotFoundException with 404 status")
    void testHandlePositionNotFoundException() {
        // Arrange
        UUID positionId = UUID.randomUUID();
        PositionNotFoundException exception = new PositionNotFoundException(positionId);

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handlePositionNotFoundException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("POSITION_NOT_FOUND", response.getBody().getErrorCode());
        assertEquals(404, response.getBody().getStatus());
        assertTrue(response.getBody().getMessage().contains(positionId.toString()));
    }

    @Test
    @DisplayName("Should handle PositionInUseException with 409 status")
    void testHandlePositionInUseException() {
        // Arrange
        UUID positionId = UUID.randomUUID();
        PositionInUseException exception = new PositionInUseException(positionId);

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handlePositionInUseException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("POSITION_IN_USE", response.getBody().getErrorCode());
        assertEquals(409, response.getBody().getStatus());
        assertTrue(response.getBody().getMessage().contains("model executions"));
    }

    @Test
    @DisplayName("Should handle InvalidFileFormatException with 400 status")
    void testHandleInvalidFileFormatException() {
        // Arrange
        String message = "File is not a ZIP archive";
        InvalidFileFormatException exception = new InvalidFileFormatException(message);

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleInvalidFileFormatException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_FILE_FORMAT", response.getBody().getErrorCode());
        assertEquals(message, response.getBody().getMessage());
        assertEquals(400, response.getBody().getStatus());
    }

    @Test
    @DisplayName("Should handle ConcurrentModificationException with 409 status")
    void testHandleConcurrentModificationException() {
        // Arrange
        UUID positionId = UUID.randomUUID();
        ConcurrentModificationException exception = new ConcurrentModificationException(positionId);

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleConcurrentModificationException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("CONCURRENT_MODIFICATION", response.getBody().getErrorCode());
        assertEquals(409, response.getBody().getStatus());
        assertTrue(response.getBody().getMessage().contains("being modified"));
    }

    @Test
    @DisplayName("Should handle IllegalArgumentException with 400 status")
    void testHandleIllegalArgumentException() {
        // Arrange
        String message = "Invalid argument provided";
        IllegalArgumentException exception = new IllegalArgumentException(message);

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleIllegalArgumentException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_INPUT", response.getBody().getErrorCode());
        assertEquals(message, response.getBody().getMessage());
        assertEquals(400, response.getBody().getStatus());
    }

    @Test
    @DisplayName("Should handle generic Exception with 500 status")
    void testHandleGlobalException() {
        // Arrange
        String message = "Unexpected error occurred";
        Exception exception = new Exception(message);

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
    @DisplayName("Should include request ID in all error responses")
    void testErrorResponseIncludesRequestId() {
        // Arrange
        PositionNotFoundException exception = new PositionNotFoundException("Test position");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handlePositionNotFoundException(exception, webRequest);

        // Assert
        assertNotNull(response.getBody().getRequestId());
        assertTrue(response.getBody().getRequestId().startsWith("req-"));
    }

    @Test
    @DisplayName("Should include timestamp in all error responses")
    void testErrorResponseIncludesTimestamp() {
        // Arrange
        InvalidFileFormatException exception = new InvalidFileFormatException("Invalid format");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleInvalidFileFormatException(exception, webRequest);

        // Assert
        assertNotNull(response.getBody().getTimestamp());
    }

    @Test
    @DisplayName("Should include path in error response")
    void testErrorResponseIncludesPath() {
        // Arrange
        PositionInUseException exception = new PositionInUseException("Position in use");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handlePositionInUseException(exception, webRequest);

        // Assert
        assertNotNull(response.getBody().getPath());
    }

    @Test
    @DisplayName("Should map correct HTTP status codes to error codes")
    void testErrorCodeToStatusCodeMapping() {
        // Test VALIDATION_ERROR -> 400
        ResponseEntity<ErrorResponse> validationResponse = 
            exceptionHandler.handleValidationException(new ValidationException("test"), webRequest);
        assertEquals(400, validationResponse.getBody().getStatus());

        // Test POSITION_NOT_FOUND -> 404
        ResponseEntity<ErrorResponse> notFoundResponse = 
            exceptionHandler.handlePositionNotFoundException(new PositionNotFoundException("test"), webRequest);
        assertEquals(404, notFoundResponse.getBody().getStatus());

        // Test POSITION_IN_USE -> 409
        ResponseEntity<ErrorResponse> inUseResponse = 
            exceptionHandler.handlePositionInUseException(new PositionInUseException("test"), webRequest);
        assertEquals(409, inUseResponse.getBody().getStatus());

        // Test INVALID_FILE_FORMAT -> 400
        ResponseEntity<ErrorResponse> invalidFormatResponse = 
            exceptionHandler.handleInvalidFileFormatException(new InvalidFileFormatException("test"), webRequest);
        assertEquals(400, invalidFormatResponse.getBody().getStatus());

        // Test CONCURRENT_MODIFICATION -> 409
        ResponseEntity<ErrorResponse> concurrentResponse = 
            exceptionHandler.handleConcurrentModificationException(new ConcurrentModificationException("test"), webRequest);
        assertEquals(409, concurrentResponse.getBody().getStatus());
    }

    @Test
    @DisplayName("Should handle JwtException with 401 status")
    void testHandleJwtException() {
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
    @DisplayName("Should handle expired JWT token")
    void testHandleExpiredJwtToken() {
        // Arrange
        JwtException exception = new JwtException("Token has expired");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleJwtException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("INVALID_TOKEN", response.getBody().getErrorCode());
        assertTrue(response.getBody().getMessage().contains("expired"));
    }

    @Test
    @DisplayName("Should handle malformed JWT token")
    void testHandleMalformedJwtToken() {
        // Arrange
        JwtException exception = new JwtException("Token is malformed");

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleJwtException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("INVALID_TOKEN", response.getBody().getErrorCode());
        assertTrue(response.getBody().getMessage().contains("malformed"));
    }

    @Test
    @DisplayName("Should handle AuthenticationException with 401 status")
    void testHandleAuthenticationException() {
        // Arrange
        AuthenticationException exception = new AuthenticationException("Invalid token") {};

        // Act
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleAuthenticationException(exception, webRequest);

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("AUTHENTICATION_FAILED", response.getBody().getErrorCode());
        assertEquals(401, response.getBody().getStatus());
    }

    @Test
    @DisplayName("Should handle BadCredentialsException with 401 status")
    void testHandleBadCredentialsException() {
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
    @DisplayName("Should handle AccessDeniedException with 403 status")
    void testHandleAccessDeniedException() {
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
    @DisplayName("Should handle TenantContextException with 400 status for invalid format")
    void testHandleTenantContextExceptionInvalidFormat() {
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
    @DisplayName("Should handle TenantContextException with 403 status for tenant mismatch")
    void testHandleTenantContextExceptionMismatch() {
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
    @DisplayName("Should handle TenantContextException with 400 status for missing tenant context")
    void testHandleTenantContextExceptionMissing() {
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
    @DisplayName("Should provide user-friendly error messages for authentication errors")
    void testUserFriendlyAuthenticationErrorMessages() {
        // Test expired token message
        AuthenticationException expiredException = new AuthenticationException("Token expired") {};
        ResponseEntity<ErrorResponse> expiredResponse = exceptionHandler.handleAuthenticationException(expiredException, webRequest);
        assertNotNull(expiredResponse.getBody().getMessage());
        assertEquals("AUTHENTICATION_FAILED", expiredResponse.getBody().getErrorCode());

        // Test invalid token message
        AuthenticationException invalidException = new AuthenticationException("Invalid token") {};
        ResponseEntity<ErrorResponse> invalidResponse = exceptionHandler.handleAuthenticationException(invalidException, webRequest);
        assertNotNull(invalidResponse.getBody().getMessage());
        assertEquals("AUTHENTICATION_FAILED", invalidResponse.getBody().getErrorCode());
    }
}
