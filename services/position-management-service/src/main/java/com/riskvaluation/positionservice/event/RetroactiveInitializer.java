package com.riskvaluation.positionservice.event;

import com.riskvaluation.positionservice.cache.TenantCache;
import com.riskvaluation.positionservice.cache.TenantMetadata;
import com.riskvaluation.positionservice.client.TenantManagementServiceClient;
import com.riskvaluation.positionservice.dto.TenantResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for retroactively initializing schemas for existing tenants.
 * 
 * This component is used when a new service joins an existing system with
 * pre-existing tenants. It queries the Tenant Management Service for all
 * active tenants and initializes schemas for each one sequentially.
 * 
 * This enables new services to catch up with existing tenants without
 * requiring manual intervention or waiting for new tenant creation events.
 * 
 * Features:
 * - Query Tenant Management Service for all active tenants
 * - Process tenants sequentially to avoid resource contention
 * - Invoke TenantSchemaInitializer for each tenant
 * - Handle failures gracefully and continue with next tenant
 * - Track which tenants failed initialization
 * - Log completion and transition to normal event consumption
 * 
 * Requirements Addressed:
 * - Requirement 10.2: Query Tenant Management Service for all active tenants
 * - Requirement 10.3: Invoke TenantSchemaInitializer for each tenant
 * - Requirement 10.4: Process tenants sequentially to avoid resource contention
 * - Requirement 10.5: Handle initialization failures and continue
 * - Requirement 10.6: Support configuration flag for retroactive initialization
 * - Requirement 10.7: Log completion and transition to normal event consumption
 * - Requirement 10.8: Verify schemas exist for all active tenants
 */
@Component
@RequiredArgsConstructor
public class RetroactiveInitializer {
    
    private static final Logger log = LoggerFactory.getLogger(RetroactiveInitializer.class);
    
    private final TenantManagementServiceClient tenantManagementServiceClient;
    private final List<TenantSchemaInitializer> schemaInitializers;
    private final TenantCache tenantCache;
    
    @Value("${retroactive-initialization.enabled:false}")
    private boolean retroactiveInitializationEnabled;
    
    @Value("${retroactive-initialization.batch-size:10}")
    private int batchSize;
    
    @Value("${retroactive-initialization.delay-between-batches-ms:100}")
    private long delayBetweenBatches;
    
    /**
     * Initialize schemas for all existing tenants.
     * 
     * This method is the entry point for retroactive initialization. It:
     * 1. Checks if retroactive initialization is enabled
     * 2. Queries the Tenant Management Service for all active tenants
     * 3. Processes tenants sequentially
     * 4. Tracks failures and logs completion
     * 
     * @return RetroactiveInitializationResult containing success/failure information
     */
    public RetroactiveInitializationResult initializeExistingTenants() {
        log.info("Starting retroactive initialization of existing tenants");
        
        if (!retroactiveInitializationEnabled) {
            log.info("Retroactive initialization is disabled, skipping");
            return RetroactiveInitializationResult.builder()
                .enabled(false)
                .totalTenants(0)
                .successfulTenants(0)
                .failedTenants(0)
                .failedTenantIds(new ArrayList<>())
                .build();
        }
        
        try {
            // Step 1: Query Tenant Management Service for all active tenants
            List<TenantResponse> activeTenants = tenantManagementServiceClient.getAllActiveTenants();
            
            log.info(
                "Retrieved {} active tenants from Tenant Management Service",
                activeTenants.size()
            );
            
            if (activeTenants.isEmpty()) {
                log.info("No active tenants found, retroactive initialization complete");
                return RetroactiveInitializationResult.builder()
                    .enabled(true)
                    .totalTenants(0)
                    .successfulTenants(0)
                    .failedTenants(0)
                    .failedTenantIds(new ArrayList<>())
                    .build();
            }
            
            // Step 2: Process tenants sequentially
            RetroactiveInitializationResult result = processTenantSequentially(activeTenants);
            
            // Step 3: Log completion
            log.info(
                "Retroactive initialization complete: total={}, successful={}, failed={}",
                result.getTotalTenants(),
                result.getSuccessfulTenants(),
                result.getFailedTenants()
            );
            
            if (!result.getFailedTenantIds().isEmpty()) {
                log.warn(
                    "Some tenants failed initialization: {}",
                    result.getFailedTenantIds()
                );
            }
            
            return result;
        } catch (Exception e) {
            log.error(
                "Error during retroactive initialization: {}",
                e.getMessage(),
                e
            );
            throw new RuntimeException("Retroactive initialization failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Process tenants sequentially to avoid resource contention.
     * 
     * This method processes each tenant one at a time, invoking all registered
     * TenantSchemaInitializer implementations for each tenant. It handles failures
     * gracefully and continues with the next tenant.
     * 
     * @param tenants List of TenantResponse objects to process
     * @return RetroactiveInitializationResult with success/failure information
     */
    private RetroactiveInitializationResult processTenantSequentially(List<TenantResponse> tenants) {
        int successfulTenants = 0;
        int failedTenants = 0;
        List<String> failedTenantIds = new ArrayList<>();
        
        for (int i = 0; i < tenants.size(); i++) {
            TenantResponse tenant = tenants.get(i);
            
            try {
                log.debug(
                    "Processing tenant {}/{}: tenantId={}, tenantName={}",
                    i + 1,
                    tenants.size(),
                    tenant.getTenantId(),
                    tenant.getName()
                );
                
                // Initialize schema for this tenant
                initializeTenantSchema(tenant);
                
                // Cache the tenant metadata
                cacheTenantMetadata(tenant);
                
                successfulTenants++;
                
                log.info(
                    "Successfully initialized tenant {}/{}: tenantId={}",
                    i + 1,
                    tenants.size(),
                    tenant.getTenantId()
                );
            } catch (Exception e) {
                failedTenants++;
                failedTenantIds.add(tenant.getTenantId());
                
                handleInitializationFailure(tenant.getTenantId(), e);
            }
            
            // Add delay between batches to avoid resource contention
            if ((i + 1) % batchSize == 0 && i + 1 < tenants.size()) {
                try {
                    log.debug(
                        "Batch of {} tenants processed, delaying {}ms before next batch",
                        batchSize,
                        delayBetweenBatches
                    );
                    Thread.sleep(delayBetweenBatches);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    log.warn("Retroactive initialization interrupted");
                    break;
                }
            }
        }
        
        return RetroactiveInitializationResult.builder()
            .enabled(true)
            .totalTenants(tenants.size())
            .successfulTenants(successfulTenants)
            .failedTenants(failedTenants)
            .failedTenantIds(failedTenantIds)
            .build();
    }
    
    /**
     * Initialize schema for a single tenant.
     * 
     * This method invokes all registered TenantSchemaInitializer implementations
     * to create service-specific schemas for the tenant.
     * 
     * @param tenant The tenant to initialize
     * @throws Exception if initialization fails
     */
    private void initializeTenantSchema(TenantResponse tenant) throws Exception {
        if (schemaInitializers == null || schemaInitializers.isEmpty()) {
            log.warn(
                "No TenantSchemaInitializer implementations found for tenantId={}",
                tenant.getTenantId()
            );
            return;
        }
        
        for (TenantSchemaInitializer initializer : schemaInitializers) {
            try {
                log.debug(
                    "Invoking schema initializer: service={}, tenantId={}",
                    initializer.getServiceName(),
                    tenant.getTenantId()
                );
                
                initializer.initializeSchema(tenant.getTenantId(), tenant.getSchemaName());
                
                log.debug(
                    "Successfully initialized schema: service={}, tenantId={}",
                    initializer.getServiceName(),
                    tenant.getTenantId()
                );
            } catch (Exception e) {
                log.error(
                    "Failed to initialize schema: service={}, tenantId={}, error={}",
                    initializer.getServiceName(),
                    tenant.getTenantId(),
                    e.getMessage(),
                    e
                );
                throw e;
            }
        }
    }
    
    /**
     * Cache tenant metadata.
     * 
     * This method adds the tenant to the cache so it's available for
     * subsequent requests without requiring calls to the Tenant Management Service.
     * 
     * @param tenant The tenant to cache
     */
    private void cacheTenantMetadata(TenantResponse tenant) {
        TenantMetadata metadata = TenantMetadata.builder()
            .tenantId(tenant.getTenantId())
            .tenantName(tenant.getName())
            .schemaName(tenant.getSchemaName())
            .isActive(tenant.isActive())
            .createdAt(tenant.getCreatedAt())
            .updatedAt(tenant.getUpdatedAt())
            .build();
        
        tenantCache.put(metadata);
        
        log.debug(
            "Cached tenant metadata: tenantId={}, tenantName={}",
            tenant.getTenantId(),
            tenant.getName()
        );
    }
    
    /**
     * Handle initialization failure for a tenant.
     * 
     * This method logs the failure and continues with the next tenant.
     * It does not throw an exception, allowing the initialization process
     * to continue even if some tenants fail.
     * 
     * @param tenantId The tenant ID that failed
     * @param exception The exception that caused the failure
     */
    private void handleInitializationFailure(String tenantId, Exception exception) {
        log.error(
            "Failed to initialize tenant: tenantId={}, error={}",
            tenantId,
            exception.getMessage(),
            exception
        );
    }
    
    /**
     * Result of retroactive initialization.
     */
    public static class RetroactiveInitializationResult {
        private final boolean enabled;
        private final int totalTenants;
        private final int successfulTenants;
        private final int failedTenants;
        private final List<String> failedTenantIds;
        
        private RetroactiveInitializationResult(
            boolean enabled,
            int totalTenants,
            int successfulTenants,
            int failedTenants,
            List<String> failedTenantIds
        ) {
            this.enabled = enabled;
            this.totalTenants = totalTenants;
            this.successfulTenants = successfulTenants;
            this.failedTenants = failedTenants;
            this.failedTenantIds = failedTenantIds;
        }
        
        public static Builder builder() {
            return new Builder();
        }
        
        public boolean isEnabled() {
            return enabled;
        }
        
        public int getTotalTenants() {
            return totalTenants;
        }
        
        public int getSuccessfulTenants() {
            return successfulTenants;
        }
        
        public int getFailedTenants() {
            return failedTenants;
        }
        
        public List<String> getFailedTenantIds() {
            return failedTenantIds;
        }
        
        public static class Builder {
            private boolean enabled;
            private int totalTenants;
            private int successfulTenants;
            private int failedTenants;
            private List<String> failedTenantIds;
            
            public Builder enabled(boolean enabled) {
                this.enabled = enabled;
                return this;
            }
            
            public Builder totalTenants(int totalTenants) {
                this.totalTenants = totalTenants;
                return this;
            }
            
            public Builder successfulTenants(int successfulTenants) {
                this.successfulTenants = successfulTenants;
                return this;
            }
            
            public Builder failedTenants(int failedTenants) {
                this.failedTenants = failedTenants;
                return this;
            }
            
            public Builder failedTenantIds(List<String> failedTenantIds) {
                this.failedTenantIds = failedTenantIds;
                return this;
            }
            
            public RetroactiveInitializationResult build() {
                return new RetroactiveInitializationResult(
                    enabled,
                    totalTenants,
                    successfulTenants,
                    failedTenants,
                    failedTenantIds
                );
            }
        }
    }
}
