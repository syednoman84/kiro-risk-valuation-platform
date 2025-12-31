package com.riskvaluation.positionservice.client;

import com.riskvaluation.positionservice.dto.TenantResponse;

/**
 * Interface for Tenant Service client operations.
 */
public interface ITenantServiceClient {
    
    /**
     * Retrieve tenant information from the Tenant Service.
     * 
     * @param tenantId the tenant ID (3-letter code)
     * @return TenantResponse containing tenant information
     * @throws TenantServiceClient.TenantServiceException if tenant not found or service call fails
     */
    TenantResponse getTenant(String tenantId);
    
    /**
     * Validate that a tenant exists and is active.
     * 
     * @param tenantId the tenant ID (3-letter code)
     * @return true if tenant exists and is active
     * @throws TenantServiceClient.TenantServiceException if tenant not found or service call fails
     */
    boolean validateTenant(String tenantId);
}
