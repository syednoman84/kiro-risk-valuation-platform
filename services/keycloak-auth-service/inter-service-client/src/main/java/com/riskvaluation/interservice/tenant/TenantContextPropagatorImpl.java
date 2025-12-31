package com.riskvaluation.interservice.tenant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

/**
 * Implementation of TenantContextPropagator.
 * Manages X-TENANT-ID header propagation across service calls.
 * 
 * Validates: Requirements 5.4
 */
@Component
public class TenantContextPropagatorImpl implements TenantContextPropagator {
    
    private static final Logger logger = LoggerFactory.getLogger(TenantContextPropagatorImpl.class);
    private static final String TENANT_HEADER = "X-TENANT-ID";
    private static final String TENANT_ID_PATTERN = "^[A-Z]{3}$";
    
    @Override
    public void propagateTenantContext(HttpHeaders headers, String tenantId) {
        if (!isValidTenantId(tenantId)) {
            logger.warn("Invalid tenant ID format: {}", tenantId);
            throw new IllegalArgumentException("Tenant ID must be exactly 3 uppercase letters");
        }
        
        headers.set(TENANT_HEADER, tenantId);
        logger.debug("Propagated tenant context: {}", tenantId);
    }
    
    @Override
    public boolean isValidTenantId(String tenantId) {
        if (tenantId == null || tenantId.isEmpty()) {
            return false;
        }
        return tenantId.matches(TENANT_ID_PATTERN);
    }
    
    @Override
    public String extractTenantId(HttpHeaders headers) {
        String tenantId = headers.getFirst(TENANT_HEADER);
        if (tenantId != null && isValidTenantId(tenantId)) {
            return tenantId;
        }
        return null;
    }
}
