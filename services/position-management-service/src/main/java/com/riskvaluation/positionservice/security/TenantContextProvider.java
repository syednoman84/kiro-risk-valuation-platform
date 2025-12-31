package com.riskvaluation.positionservice.security;

/**
 * Interface for managing tenant context throughout the request lifecycle.
 * 
 * Implementations should use thread-local storage to maintain tenant context
 * across different layers of the application.
 * 
 * Tenant ID is a 3-letter string (e.g., "ABC", "XYZ").
 */
public interface TenantContextProvider {

    /**
     * Set the current tenant ID.
     * 
     * @param tenantId The tenant ID (3-letter string)
     */
    void setTenantId(String tenantId);

    /**
     * Get the current tenant ID.
     * 
     * @return The tenant ID (3-letter string) or null if not set
     */
    String getTenantId();

    /**
     * Check if tenant context is set.
     * 
     * @return true if tenant ID is set, false otherwise
     */
    boolean isSet();

    /**
     * Clear the tenant context.
     * 
     * Should be called at the end of request processing to prevent memory leaks.
     */
    void clearTenantId();
}
