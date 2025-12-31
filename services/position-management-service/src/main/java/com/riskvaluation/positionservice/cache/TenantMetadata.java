package com.riskvaluation.positionservice.cache;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Tenant metadata stored in the cache.
 * 
 * This class represents the tenant information that is cached in memory
 * for fast lookups without requiring calls to the Tenant Management Service.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TenantMetadata {
    
    /**
     * Unique tenant identifier (3-letter code).
     */
    private String tenantId;
    
    /**
     * Human-readable name of the tenant.
     */
    private String tenantName;
    
    /**
     * PostgreSQL schema name for this tenant.
     */
    private String schemaName;
    
    /**
     * Whether the tenant is currently active.
     */
    private boolean isActive;
    
    /**
     * Timestamp when the tenant was created.
     */
    private LocalDateTime createdAt;
    
    /**
     * Timestamp when the tenant was last updated.
     */
    private LocalDateTime updatedAt;
    
    /**
     * Timestamp when this cache entry was created.
     * Used for TTL calculation.
     */
    private LocalDateTime cachedAt;
}
