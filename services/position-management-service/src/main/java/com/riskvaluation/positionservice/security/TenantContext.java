package com.riskvaluation.positionservice.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Thread-local context for storing the current tenant ID.
 * 
 * Used to maintain tenant context throughout the request lifecycle.
 * Tenant ID is a 3-letter string (e.g., "ABC", "XYZ").
 */
@Slf4j
@Component
public class TenantContext implements TenantContextProvider {

    private static final ThreadLocal<String> tenantIdHolder = new ThreadLocal<>();

    /**
     * Set the current tenant ID.
     * 
     * @param tenantId The tenant ID (3-letter string)
     */
    public void setTenantId(String tenantId) {
        if (tenantId == null) {
            log.warn("Attempting to set null tenant ID");
            tenantIdHolder.remove();
        } else {
            tenantIdHolder.set(tenantId);
            log.debug("Tenant context set to: {}", tenantId);
        }
    }

    /**
     * Get the current tenant ID.
     * 
     * @return The tenant ID (3-letter string) or null if not set
     */
    public String getTenantId() {
        String tenantId = tenantIdHolder.get();
        if (tenantId == null) {
            log.warn("Tenant context is not set");
        }
        return tenantId;
    }

    /**
     * Check if tenant context is set.
     * 
     * @return true if tenant ID is set, false otherwise
     */
    public boolean isSet() {
        return tenantIdHolder.get() != null;
    }

    /**
     * Clear the tenant context.
     * 
     * Should be called at the end of request processing to prevent memory leaks.
     */
    @Override
    public void clearTenantId() {
        tenantIdHolder.remove();
        log.debug("Tenant context cleared");
    }

    /**
     * Clear the tenant context (legacy method name).
     * 
     * Should be called at the end of request processing to prevent memory leaks.
     */
    public void clear() {
        clearTenantId();
    }
}
