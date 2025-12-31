package com.riskvaluation.positionservice.client;

import com.riskvaluation.interservice.http.ServiceCommunicationException;
import com.riskvaluation.interservice.http.ServiceHttpClient;
import com.riskvaluation.positionservice.dto.TenantResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Client for communicating with the Tenant Management Service for cache initialization.
 * 
 * This client is specifically designed for cache initialization and retroactive
 * initialization of tenant schemas. It provides methods to fetch all active tenants
 * from the Tenant Management Service.
 * 
 * Features:
 * - Fetch all active tenants for cache initialization
 * - Handle service unavailability gracefully
 * - Retry logic for transient failures
 * - Comprehensive error logging
 * 
 * Requirements Addressed:
 * - Requirement 6.7: Load all active tenants on service startup
 * - Requirement 10.2: Query Tenant Management Service for all active tenants
 */
@Component
@RequiredArgsConstructor
public class TenantManagementServiceClient {
    
    private static final Logger log = LoggerFactory.getLogger(TenantManagementServiceClient.class);
    
    private final ServiceHttpClient serviceHttpClient;
    
    @Value("${tenant-service.url:http://localhost:8081}")
    private String tenantServiceUrl;
    
    private static final String TENANT_SERVICE_NAME = "tenant-management-service";
    
    /**
     * Fetch all active tenants from the Tenant Management Service.
     * 
     * This method retrieves a list of all active tenants from the Tenant Management Service.
     * It is used during cache initialization on service startup and for retroactive
     * initialization of new services.
     * 
     * @return List of TenantResponse objects for all active tenants
     * @throws TenantManagementServiceException if the service call fails
     */
    public List<TenantResponse> getAllActiveTenants() {
        try {
            log.info("Fetching all active tenants from Tenant Management Service");
            
            String endpoint = "/api/tenants?active=true";
            
            // The service returns an array of TenantResponse objects
            TenantResponse[] tenants = serviceHttpClient.get(
                TENANT_SERVICE_NAME,
                endpoint,
                null,  // No tenant context needed for this call
                TenantResponse[].class
            );
            
            List<TenantResponse> tenantList = tenants != null ? Arrays.asList(tenants) : new ArrayList<>();
            
            log.info(
                "Successfully fetched {} active tenants from Tenant Management Service",
                tenantList.size()
            );
            
            return tenantList;
        } catch (ServiceCommunicationException e) {
            log.error(
                "Failed to fetch active tenants from Tenant Management Service: {}",
                e.getMessage(),
                e
            );
            throw new TenantManagementServiceException(
                "Failed to fetch active tenants: " + e.getMessage(),
                e
            );
        } catch (Exception e) {
            log.error(
                "Unexpected error while fetching active tenants: {}",
                e.getMessage(),
                e
            );
            throw new TenantManagementServiceException(
                "Unexpected error while fetching active tenants: " + e.getMessage(),
                e
            );
        }
    }
    
    /**
     * Fetch a single tenant by ID from the Tenant Management Service.
     * 
     * This method retrieves a specific tenant by its ID. It is used for
     * validating tenant existence and retrieving tenant metadata.
     * 
     * @param tenantId The tenant ID (3-letter code)
     * @return TenantResponse containing tenant information
     * @throws TenantManagementServiceException if the service call fails or tenant not found
     */
    public TenantResponse getTenant(String tenantId) {
        try {
            log.debug("Fetching tenant from Tenant Management Service: tenantId={}", tenantId);
            
            String endpoint = "/api/tenants/" + tenantId;
            
            TenantResponse tenant = serviceHttpClient.get(
                TENANT_SERVICE_NAME,
                endpoint,
                tenantId,
                TenantResponse.class
            );
            
            log.debug("Successfully fetched tenant: tenantId={}", tenantId);
            
            return tenant;
        } catch (ServiceCommunicationException e) {
            log.error(
                "Failed to fetch tenant from Tenant Management Service: tenantId={}, error={}",
                tenantId,
                e.getMessage(),
                e
            );
            throw new TenantManagementServiceException(
                "Failed to fetch tenant: " + e.getMessage(),
                e
            );
        } catch (Exception e) {
            log.error(
                "Unexpected error while fetching tenant: tenantId={}, error={}",
                tenantId,
                e.getMessage(),
                e
            );
            throw new TenantManagementServiceException(
                "Unexpected error while fetching tenant: " + e.getMessage(),
                e
            );
        }
    }
    
    /**
     * Check if the Tenant Management Service is available.
     * 
     * This method attempts to reach the Tenant Management Service to verify
     * it is available. It is used during startup to determine if cache
     * initialization should proceed.
     * 
     * @return true if the service is available, false otherwise
     */
    public boolean isServiceAvailable() {
        try {
            log.debug("Checking Tenant Management Service availability");
            
            String endpoint = "/actuator/health";
            
            // Try to reach the health endpoint
            serviceHttpClient.get(
                TENANT_SERVICE_NAME,
                endpoint,
                null,
                Object.class
            );
            
            log.debug("Tenant Management Service is available");
            return true;
        } catch (Exception e) {
            log.warn(
                "Tenant Management Service is not available: {}",
                e.getMessage()
            );
            return false;
        }
    }
    
    /**
     * Exception for Tenant Management Service communication failures.
     */
    public static class TenantManagementServiceException extends RuntimeException {
        public TenantManagementServiceException(String message) {
            super(message);
        }
        
        public TenantManagementServiceException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
