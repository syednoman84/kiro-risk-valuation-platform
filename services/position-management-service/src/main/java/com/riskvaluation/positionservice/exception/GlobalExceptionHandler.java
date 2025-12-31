package com.riskvaluation.positionservice.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Global exception handler for all REST endpoints.
 * Provides consistent error response format across the application.
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * Handle ValidationException - returns 400 Bad Request
     */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            ValidationException ex,
            WebRequest request) {
        
        log.warn("Validation error: {}", ex.getMessage());
        
        Map<String, Object> details = new HashMap<>();
        if (!ex.getValidationErrors().isEmpty()) {
            details.put("failedValidations", ex.getValidationErrors());
        }
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .details(details.isEmpty() ? null : details)
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.BAD_REQUEST.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handle PositionNotFoundException - returns 404 Not Found
     */
    @ExceptionHandler(PositionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePositionNotFoundException(
            PositionNotFoundException ex,
            WebRequest request) {
        
        log.warn("Position not found: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.NOT_FOUND.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.NOT_FOUND);
    }

    /**
     * Handle PositionInUseException - returns 409 Conflict
     */
    @ExceptionHandler(PositionInUseException.class)
    public ResponseEntity<ErrorResponse> handlePositionInUseException(
            PositionInUseException ex,
            WebRequest request) {
        
        log.warn("Position in use: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.CONFLICT.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.CONFLICT);
    }

    /**
     * Handle InvalidFileFormatException - returns 400 Bad Request
     */
    @ExceptionHandler(InvalidFileFormatException.class)
    public ResponseEntity<ErrorResponse> handleInvalidFileFormatException(
            InvalidFileFormatException ex,
            WebRequest request) {
        
        log.warn("Invalid file format: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.BAD_REQUEST.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handle ConcurrentModificationException - returns 409 Conflict
     */
    @ExceptionHandler(ConcurrentModificationException.class)
    public ResponseEntity<ErrorResponse> handleConcurrentModificationException(
            ConcurrentModificationException ex,
            WebRequest request) {
        
        log.warn("Concurrent modification: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.CONFLICT.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.CONFLICT);
    }

    /**
     * Handle TenantContextException - returns 400 Bad Request or 403 Forbidden
     */
    @ExceptionHandler(TenantContextException.class)
    public ResponseEntity<ErrorResponse> handleTenantContextException(
            TenantContextException ex,
            WebRequest request) {
        
        log.warn("Tenant context error: {}", ex.getMessage());
        
        // Determine HTTP status based on error code
        HttpStatus status = determineStatusForTenantError(ex.getErrorCode());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(status.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, status);
    }

    /**
     * Determine HTTP status based on tenant context error code.
     * 
     * @param errorCode The error code
     * @return HttpStatus (400 for format/missing, 403 for mismatch)
     */
    private HttpStatus determineStatusForTenantError(String errorCode) {
        if ("TENANT_MISMATCH".equals(errorCode)) {
            return HttpStatus.FORBIDDEN;
        }
        return HttpStatus.BAD_REQUEST;
    }

    /**
     * Handle PositionServiceException (base class) - returns 500 Internal Server Error
     */
    @ExceptionHandler(PositionServiceException.class)
    public ResponseEntity<ErrorResponse> handlePositionServiceException(
            PositionServiceException ex,
            WebRequest request) {
        
        log.error("Position service error: {}", ex.getMessage(), ex);
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Handle JwtException - returns 401 Unauthorized
     * Handles JWT token validation errors (invalid signature, malformed token, etc.)
     * Requirement 7.1: Token validation error handling
     */
    @ExceptionHandler(JwtException.class)
    public ResponseEntity<ErrorResponse> handleJwtException(
            JwtException ex,
            WebRequest request) {
        
        log.warn("JWT validation error: {}", ex.getMessage());
        
        String message = determineJwtErrorMessage(ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode("INVALID_TOKEN")
                .message(message)
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.UNAUTHORIZED.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.UNAUTHORIZED);
    }

    /**
     * Handle AuthenticationException - returns 401 Unauthorized
     * Handles general authentication failures (missing token, invalid credentials, etc.)
     * Requirement 7.1: Token validation error handling
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(
            AuthenticationException ex,
            WebRequest request) {
        
        log.warn("Authentication error: {}", ex.getMessage());
        
        String message = determineAuthenticationErrorMessage(ex);
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode("AUTHENTICATION_FAILED")
                .message(message)
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.UNAUTHORIZED.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.UNAUTHORIZED);
    }

    /**
     * Handle BadCredentialsException - returns 401 Unauthorized
     * Handles invalid credentials (wrong password, invalid token, etc.)
     * Requirement 7.1: Token validation error handling
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentialsException(
            BadCredentialsException ex,
            WebRequest request) {
        
        log.warn("Bad credentials: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode("INVALID_CREDENTIALS")
                .message("Invalid authentication credentials")
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.UNAUTHORIZED.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.UNAUTHORIZED);
    }

    /**
     * Handle AccessDeniedException - returns 403 Forbidden
     * Handles authorization failures (insufficient permissions, missing roles, etc.)
     * Requirement 7.2: Authorization error handling
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(
            AccessDeniedException ex,
            WebRequest request) {
        
        log.warn("Access denied: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode("INSUFFICIENT_PERMISSIONS")
                .message("You do not have permission to access this resource")
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.FORBIDDEN.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.FORBIDDEN);
    }

    /**
     * Handle IllegalArgumentException - returns 400 Bad Request
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException ex,
            WebRequest request) {
        
        log.warn("Invalid argument: {}", ex.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode("INVALID_INPUT")
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.BAD_REQUEST.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handle all other exceptions - returns 500 Internal Server Error
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGlobalException(
            Exception ex,
            WebRequest request) {
        
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode("INTERNAL_ERROR")
                .message("An unexpected error occurred. Please contact support if the problem persists.")
                .timestamp(LocalDateTime.now())
                .requestId(generateRequestId())
                .path(request.getDescription(false).replace("uri=", ""))
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .build();
        
        return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Generate a unique request ID for tracking purposes.
     */
    private String generateRequestId() {
        return "req-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Determine user-friendly error message for JWT exceptions.
     * Maps technical JWT errors to user-friendly messages.
     * 
     * @param jwtErrorMessage The original JWT error message
     * @return User-friendly error message
     */
    private String determineJwtErrorMessage(String jwtErrorMessage) {
        if (jwtErrorMessage == null) {
            return "Invalid or malformed token";
        }
        
        if (jwtErrorMessage.contains("expired")) {
            return "Token has expired. Please log in again.";
        }
        
        if (jwtErrorMessage.contains("signature")) {
            return "Invalid token signature. Token may have been tampered with.";
        }
        
        if (jwtErrorMessage.contains("malformed")) {
            return "Token is malformed or invalid.";
        }
        
        if (jwtErrorMessage.contains("claim")) {
            return "Token is missing required claims.";
        }
        
        return "Invalid or malformed token";
    }

    /**
     * Determine user-friendly error message for authentication exceptions.
     * Maps technical authentication errors to user-friendly messages.
     * 
     * @param ex The authentication exception
     * @return User-friendly error message
     */
    private String determineAuthenticationErrorMessage(AuthenticationException ex) {
        String message = ex.getMessage();
        
        if (message == null) {
            return "Authentication failed. Please provide valid credentials.";
        }
        
        if (message.contains("token") || message.contains("Token")) {
            return "Invalid or missing authentication token. Please log in again.";
        }
        
        if (message.contains("expired")) {
            return "Authentication token has expired. Please log in again.";
        }
        
        if (message.contains("invalid")) {
            return "Invalid authentication credentials.";
        }
        
        return "Authentication failed. Please provide valid credentials.";
    }
}
