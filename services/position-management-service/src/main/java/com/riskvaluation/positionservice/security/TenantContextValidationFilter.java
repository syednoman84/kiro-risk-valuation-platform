package com.riskvaluation.positionservice.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.riskvaluation.positionservice.exception.ErrorResponse;
import com.riskvaluation.positionservice.exception.TenantContextException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Filter for validating tenant context consistency.
 * 
 * This filter:
 * - Validates X-TENANT-ID header format (3 uppercase letters)
 * - Validates X-TENANT-ID matches tenant_id claim in OAuth2 token
 * - Rejects requests with mismatched or invalid tenant IDs
 * - Provides detailed error responses for validation failures
 * 
 * Requirements Addressed:
 * - Requirement 9.1: Validates X-TENANT-ID matches token claim
 * - Requirement 9.2: Rejects requests with mismatched tenant IDs
 * - Requirement 9.3: Validates tenant ID format (3 letters)
 * - Requirement 9.4: Rejects requests with missing tenant context
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantContextValidationFilter extends OncePerRequestFilter {

    private final TenantContextValidator tenantContextValidator;
    private final ObjectMapper objectMapper;

    private static final String X_TENANT_ID_HEADER = "X-TENANT-ID";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        String requestPath = request.getRequestURI();
        
        // Skip tenant context validation for public endpoints
        if (isPublicEndpoint(requestPath)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // Extract tenant ID from X-TENANT-ID header
            String headerTenantId = request.getHeader(X_TENANT_ID_HEADER);
            
            // Validate tenant context
            tenantContextValidator.validateTenantContext(headerTenantId);
            
            log.debug("Tenant context validation successful for request to {}", requestPath);
            
            filterChain.doFilter(request, response);
        } catch (TenantContextValidator.TenantContextValidationException e) {
            log.warn("Tenant context validation failed: {}", e.getMessage());
            handleValidationError(response, e);
        } catch (Exception e) {
            log.error("Unexpected error during tenant context validation: {}", e.getMessage(), e);
            handleUnexpectedError(response, e);
        }
    }

    /**
     * Handle tenant context validation errors.
     * 
     * @param response The HTTP response
     * @param ex The validation exception
     * @throws IOException If writing response fails
     */
    private void handleValidationError(HttpServletResponse response, 
            TenantContextValidator.TenantContextValidationException ex) throws IOException {
        
        // Determine HTTP status based on error code
        int status = determineStatusForTenantError(ex.getErrorCode());
        
        response.setStatus(status);
        response.setContentType("application/json");
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .timestamp(LocalDateTime.now())
                .requestId("req-" + UUID.randomUUID().toString().substring(0, 8))
                .status(status)
                .build();
        
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }

    /**
     * Handle unexpected errors during validation.
     * 
     * @param response The HTTP response
     * @param ex The exception
     * @throws IOException If writing response fails
     */
    private void handleUnexpectedError(HttpServletResponse response, Exception ex) throws IOException {
        response.setStatus(500);
        response.setContentType("application/json");
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .errorCode("INTERNAL_ERROR")
                .message("An error occurred while validating tenant context.")
                .timestamp(LocalDateTime.now())
                .requestId("req-" + UUID.randomUUID().toString().substring(0, 8))
                .status(500)
                .build();
        
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }

    /**
     * Determine HTTP status based on tenant context error code.
     * 
     * @param errorCode The error code
     * @return HTTP status code (400 for format/missing, 403 for mismatch)
     */
    private int determineStatusForTenantError(String errorCode) {
        if ("TENANT_MISMATCH".equals(errorCode)) {
            return 403;
        }
        return 400;
    }

    /**
     * Check if the request path is a public endpoint that doesn't require tenant context.
     * 
     * @param requestPath The request path
     * @return true if public endpoint, false otherwise
     */
    private boolean isPublicEndpoint(String requestPath) {
        return requestPath.startsWith("/api/health") ||
               requestPath.startsWith("/api/actuator") ||
               requestPath.equals("/health") ||
               requestPath.equals("/info") ||
               requestPath.startsWith("/swagger") ||
               requestPath.startsWith("/v3/api-docs");
    }
}
