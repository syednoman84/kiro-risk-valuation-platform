package com.riskvaluation.positionservice.security;

import com.riskvaluation.positionservice.client.ITenantServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Validator for tenant context consistency and format.
 * 
 * This validator:
 * - Validates X-TENANT-ID header format (3 uppercase letters)
 * - Validates X-TENANT-ID matches tenant_id claim in OAuth2 token
 * - Validates tenant exists and is active via Tenant Service
 * - Rejects requests with mismatched or invalid tenant IDs
 * - Provides detailed error messages for validation failures
 * 
 * Tenant ID Format: Exactly 3 uppercase letters (e.g., "ABC", "XYZ")
 * 
 * Requirements Addressed:
 * - Requirement 5.1: Calls Tenant Service to validate tenants
 * - Requirement 5.2: Handles Tenant Service errors gracefully
 * - Requirement 5.5: Validates tenant status before allowing operations
 * - Requirement 9.1: Validates X-TENANT-ID matches token claim
 * - Requirement 9.2: Rejects requests with mismatched tenant IDs
 * - Requirement 9.3: Validates tenant ID format (3 letters)
 * - Requirement 9.4: Rejects requests with missing tenant context
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantContextValidator {

    private final ITenantServiceClient tenantServiceClient;

    private static final String TENANT_ID_CLAIM = "tenant_id";
    private static final Pattern TENANT_ID_PATTERN = Pattern.compile("^[A-Z]{3}$");
    private static final int TENANT_ID_LENGTH = 3;

    /**
     * Validate tenant context consistency between header and token.
     * Also validates that the tenant exists and is active via Tenant Service.
     * 
     * @param headerTenantId The tenant ID from X-TENANT-ID header
     * @return true if valid, false otherwise
     * @throws TenantContextValidationException if validation fails
     */
    public void validateTenantContext(String headerTenantId) throws TenantContextValidationException {
        // Validate header tenant ID is present
        if (headerTenantId == null || headerTenantId.trim().isEmpty()) {
            log.warn("Missing tenant context in X-TENANT-ID header");
            throw new TenantContextValidationException(
                    "MISSING_TENANT_CONTEXT",
                    "Tenant context required. X-TENANT-ID header is missing."
            );
        }

        // Validate header tenant ID format
        if (!isValidTenantIdFormat(headerTenantId)) {
            log.warn("Invalid tenant ID format in header: {}. Expected 3-letter string.", headerTenantId);
            throw new TenantContextValidationException(
                    "INVALID_TENANT_ID_FORMAT",
                    "Invalid tenant ID format. Expected 3 uppercase letters (e.g., ABC)."
            );
        }

        // Extract tenant ID from token
        String tokenTenantId = extractTenantIdFromToken();
        
        if (tokenTenantId == null) {
            log.warn("Missing tenant context in OAuth2 token");
            throw new TenantContextValidationException(
                    "MISSING_TENANT_CONTEXT",
                    "Tenant context required. Token does not contain tenant_id claim."
            );
        }

        // Validate token tenant ID format
        if (!isValidTenantIdFormat(tokenTenantId)) {
            log.warn("Invalid tenant ID format in token: {}. Expected 3-letter string.", tokenTenantId);
            throw new TenantContextValidationException(
                    "INVALID_TENANT_ID_FORMAT",
                    "Invalid tenant ID format in token. Expected 3 uppercase letters (e.g., ABC)."
            );
        }

        // Validate header and token tenant IDs match
        if (!headerTenantId.equals(tokenTenantId)) {
            log.warn("Tenant ID mismatch - Header: {}, Token: {}", headerTenantId, tokenTenantId);
            throw new TenantContextValidationException(
                    "TENANT_MISMATCH",
                    "Tenant context mismatch. X-TENANT-ID header does not match token claim."
            );
        }

        // Validate tenant exists and is active via Tenant Service
        try {
            tenantServiceClient.validateTenant(headerTenantId);
            log.debug("Tenant context validation successful - Tenant: {}", headerTenantId);
        } catch (Exception e) {
            log.warn("Tenant validation failed for tenant {}: {}", headerTenantId, e.getMessage());
            throw new TenantContextValidationException(
                    "TENANT_VALIDATION_FAILED",
                    "Tenant validation failed: " + e.getMessage()
            );
        }
    }

    /**
     * Validate tenant ID format.
     * 
     * Tenant ID must be exactly 3 uppercase letters (e.g., "ABC", "XYZ").
     * 
     * @param tenantId The tenant ID to validate
     * @return true if valid, false otherwise
     */
    public boolean isValidTenantIdFormat(String tenantId) {
        if (tenantId == null || tenantId.length() != TENANT_ID_LENGTH) {
            return false;
        }
        return TENANT_ID_PATTERN.matcher(tenantId).matches();
    }

    /**
     * Extract tenant ID from OAuth2 token claims.
     * 
     * @return Tenant ID or null if not found
     */
    private String extractTenantIdFromToken() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            
            if (authentication instanceof JwtAuthenticationToken) {
                JwtAuthenticationToken jwtAuth = (JwtAuthenticationToken) authentication;
                Jwt jwt = jwtAuth.getToken();
                
                String tenantId = jwt.getClaimAsString(TENANT_ID_CLAIM);
                if (tenantId != null) {
                    log.debug("Extracted tenant ID from token: {}", tenantId);
                    return tenantId;
                }
            }
            
            log.debug("No tenant ID found in authentication token");
            return null;
        } catch (Exception e) {
            log.warn("Error extracting tenant ID from token: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Exception for tenant context validation failures.
     */
    public static class TenantContextValidationException extends RuntimeException {
        private final String errorCode;

        public TenantContextValidationException(String errorCode, String message) {
            super(message);
            this.errorCode = errorCode;
        }

        public String getErrorCode() {
            return errorCode;
        }
    }
}
