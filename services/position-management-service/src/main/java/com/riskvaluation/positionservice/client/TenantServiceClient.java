package com.riskvaluation.positionservice.client;

import com.riskvaluation.interservice.http.ServiceCommunicationException;
import com.riskvaluation.interservice.http.ServiceHttpClient;
import com.riskvaluation.positionservice.dto.TenantResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Client for communicating with the Tenant Management Service.
 * 
 * This client:
 * - Retrieves tenant information from the Tenant Service
 * - Validates tenant existence and status
 * - Handles inter-service communication errors
 * - Propagates tenant context in requests
 * 
 * Requirements Addressed:
 * - Requirement 5.1: Calls Tenant Service to validate tenants
 * - Requirement 5.2: Handles Tenant Service errors gracefully
 * - Requirement 5.3: Propagates tenant context in inter-service calls
 * - Requirement 5.4: Implements retry logic for failed calls
 * - Requirement 5.5: Validates tenant status before allowing operations
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantServiceClient implements ITenantServiceClient {

    private final ServiceHttpClient serviceHttpClient;

    @Value("${tenant-service.url:http://localhost:8081}")
    private String tenantServiceUrl;

    private static final String TENANT_SERVICE_NAME = "tenant-management-service";

    /**
     * Retrieve tenant information from the Tenant Service.
     * 
     * @param tenantId the tenant ID (3-letter code)
     * @return TenantResponse containing tenant information
     * @throws TenantServiceException if tenant not found or service call fails
     */
    public TenantResponse getTenant(String tenantId) {
        try {
            log.debug("Fetching tenant information for tenant: {}", tenantId);
            
            String endpoint = "/api/tenants/" + tenantId;
            TenantResponse response = serviceHttpClient.get(
                    TENANT_SERVICE_NAME,
                    endpoint,
                    tenantId,
                    TenantResponse.class
            );
            
            log.debug("Successfully retrieved tenant information for tenant: {}", tenantId);
            return response;
        } catch (ServiceCommunicationException e) {
            log.error("Failed to retrieve tenant information for tenant {}: {}", tenantId, e.getMessage());
            throw new TenantServiceException(
                    "Failed to retrieve tenant information: " + e.getMessage(),
                    e
            );
        }
    }

    /**
     * Validate that a tenant exists and is active.
     * 
     * @param tenantId the tenant ID (3-letter code)
     * @return true if tenant exists and is active
     * @throws TenantServiceException if tenant not found or service call fails
     */
    public boolean validateTenant(String tenantId) {
        try {
            log.debug("Validating tenant: {}", tenantId);
            
            TenantResponse tenant = getTenant(tenantId);
            
            if (!tenant.isActive()) {
                log.warn("Tenant {} is not active", tenantId);
                throw new TenantServiceException("Tenant is not active: " + tenantId);
            }
            
            log.debug("Tenant {} validation successful", tenantId);
            return true;
        } catch (TenantServiceException e) {
            log.error("Tenant validation failed for tenant {}: {}", tenantId, e.getMessage());
            throw e;
        }
    }

    /**
     * Exception for Tenant Service communication failures.
     */
    public static class TenantServiceException extends RuntimeException {
        public TenantServiceException(String message) {
            super(message);
        }

        public TenantServiceException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
