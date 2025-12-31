package com.riskvaluation.interservice.tenant;

import org.springframework.http.HttpHeaders;

/**
 * Handles propagation of tenant context across service boundaries.
 * Ensures X-TENANT-ID header is included in inter-service requests.
 * 
 * Validates: Requirements 5.4
 */
public interface TenantContextPropagator {
    
    /**
     * Adds tenant context to HTTP headers.
     * 
     * @param headers the HTTP headers to modify
     * @param tenantId the tenant ID to propagate
     * @throws IllegalArgumentException if tenant ID is invalid
     */
    void propagateTenantContext(HttpHeaders headers, String tenantId);
    
    /**
     * Validates tenant ID format.
     * Tenant ID must be exactly 3 letters.
     * 
     * @param tenantId the tenant ID to validate
     * @return true if valid, false otherwise
     */
    boolean isValidTenantId(String tenantId);
    
    /**
     * Extracts tenant ID from HTTP headers.
     * 
     * @param headers the HTTP headers to extract from
     * @return the tenant ID or null if not present
     */
    String extractTenantId(HttpHeaders headers);
}
