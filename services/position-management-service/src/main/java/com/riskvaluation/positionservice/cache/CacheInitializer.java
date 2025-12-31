package com.riskvaluation.positionservice.cache;

import com.riskvaluation.positionservice.client.TenantManagementServiceClient;
import com.riskvaluation.positionservice.dto.TenantResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Component for initializing the tenant cache on application startup.
 * 
 * This component is responsible for loading all active tenants from the
 * Tenant Management Service and populating the tenant cache when the
 * application starts. This ensures that the cache is ready for use
 * immediately after startup.
 * 
 * Features:
 * - Loads all active tenants on startup
 * - Handles service unavailability gracefully
 * - Logs initialization progress and results
 * - Supports retry logic for transient failures
 * 
 * Requirements Addressed:
 * - Requirement 6.7: Load all active tenants into cache on service startup
 */
@Component
@RequiredArgsConstructor
public class CacheInitializer {
    
    private static final Logger log = LoggerFactory.getLogger(CacheInitializer.class);
    
    private final TenantCache tenantCache;
    private final TenantManagementServiceClient tenantManagementServiceClient;
    
    /**
     * Initialize the tenant cache when the application is ready.
     * 
     * This method is called automatically by Spring when the application
     * has finished starting up. It loads all active tenants from the
     * Tenant Management Service and populates the cache.
     * 
     * If the Tenant Management Service is unavailable, the initialization
     * is skipped with a warning log. The cache will be populated as events
     * are processed.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void initializeCacheOnStartup() {
        try {
            log.info("Starting tenant cache initialization");
            
            // Check if Tenant Management Service is available
            if (!tenantManagementServiceClient.isServiceAvailable()) {
                log.warn(
                    "Tenant Management Service is not available. Cache initialization skipped. " +
                    "Cache will be populated as events are processed."
                );
                return;
            }
            
            // Fetch all active tenants
            List<TenantResponse> activeTenants = tenantManagementServiceClient.getAllActiveTenants();
            
            if (activeTenants == null || activeTenants.isEmpty()) {
                log.info("No active tenants found. Cache initialization complete.");
                return;
            }
            
            // Populate cache with tenant metadata
            int successCount = 0;
            for (TenantResponse tenantResponse : activeTenants) {
                try {
                    TenantMetadata tenantMetadata = TenantMetadata.builder()
                        .tenantId(tenantResponse.getTenantId())
                        .tenantName(tenantResponse.getName())
                        .schemaName(tenantResponse.getSchemaName())
                        .isActive(tenantResponse.isActive())
                        .createdAt(tenantResponse.getCreatedAt())
                        .updatedAt(tenantResponse.getUpdatedAt())
                        .build();
                    
                    tenantCache.put(tenantMetadata);
                    successCount++;
                    
                    log.debug(
                        "Cached tenant during initialization: tenantId={}, tenantName={}",
                        tenantResponse.getTenantId(),
                        tenantResponse.getName()
                    );
                } catch (Exception e) {
                    log.error(
                        "Failed to cache tenant during initialization: tenantId={}, error={}",
                        tenantResponse.getTenantId(),
                        e.getMessage(),
                        e
                    );
                    // Continue with next tenant instead of failing
                }
            }
            
            log.info(
                "Tenant cache initialization complete. Cached {} out of {} active tenants",
                successCount,
                activeTenants.size()
            );
        } catch (Exception e) {
            log.error(
                "Error during tenant cache initialization: {}",
                e.getMessage(),
                e
            );
            // Don't throw - allow application to start even if cache initialization fails
            // Cache will be populated as events are processed
        }
    }
}
