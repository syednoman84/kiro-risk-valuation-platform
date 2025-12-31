package com.riskvaluation.positionservice.cache;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory cache for tenant metadata.
 * 
 * This component maintains a thread-safe cache of tenant metadata to enable
 * fast lookups without requiring calls to the Tenant Management Service.
 * 
 * Features:
 * - Thread-safe operations using ConcurrentHashMap
 * - TTL (Time-To-Live) support for cache entries
 * - Automatic expiration of stale entries
 * - Cache invalidation support
 * 
 * The cache is populated when TenantCreatedEvent is processed and updated
 * when TenantUpdatedEvent is processed. Entries are removed when
 * TenantDeletedEvent is processed.
 */
@Component
@RequiredArgsConstructor
public class TenantCache {
    
    private static final Logger log = LoggerFactory.getLogger(TenantCache.class);
    
    private final ConcurrentHashMap<String, TenantMetadata> cache = new ConcurrentHashMap<>();
    
    @Value("${tenant-cache.ttl-minutes:60}")
    private long ttlMinutes;
    
    /**
     * Get tenant metadata from cache.
     * 
     * This method retrieves tenant metadata from the cache and checks if the
     * entry has expired based on the configured TTL. If expired, the entry
     * is removed and an empty Optional is returned.
     * 
     * @param tenantId The tenant ID to look up
     * @return Optional containing the tenant metadata if found and not expired
     */
    public Optional<TenantMetadata> get(String tenantId) {
        TenantMetadata metadata = cache.get(tenantId);
        
        if (metadata == null) {
            log.debug("Tenant not found in cache: tenantId={}", tenantId);
            return Optional.empty();
        }
        
        // Check if entry has expired
        if (isExpired(metadata)) {
            log.debug("Cache entry expired, removing: tenantId={}", tenantId);
            cache.remove(tenantId);
            return Optional.empty();
        }
        
        log.debug("Retrieved tenant from cache: tenantId={}", tenantId);
        return Optional.of(metadata);
    }
    
    /**
     * Put tenant metadata into cache.
     * 
     * This method stores tenant metadata in the cache with the current timestamp
     * for TTL calculation. If an entry already exists for this tenant, it is
     * replaced.
     * 
     * @param tenant The tenant metadata to cache
     */
    public void put(TenantMetadata tenant) {
        if (tenant == null || tenant.getTenantId() == null) {
            log.warn("Cannot cache null tenant or tenant with null ID");
            return;
        }
        
        // Set the cached timestamp for TTL calculation
        tenant.setCachedAt(LocalDateTime.now());
        
        cache.put(tenant.getTenantId(), tenant);
        
        log.debug(
            "Cached tenant metadata: tenantId={}, tenantName={}",
            tenant.getTenantId(),
            tenant.getTenantName()
        );
    }
    
    /**
     * Remove tenant metadata from cache.
     * 
     * This method removes a tenant entry from the cache. This is typically
     * called when a TenantDeletedEvent is processed.
     * 
     * @param tenantId The tenant ID to remove
     */
    public void remove(String tenantId) {
        if (cache.remove(tenantId) != null) {
            log.debug("Removed tenant from cache: tenantId={}", tenantId);
        } else {
            log.debug("Tenant not found in cache for removal: tenantId={}", tenantId);
        }
    }
    
    /**
     * Get all cached tenants.
     * 
     * This method returns a collection of all tenant metadata currently in the cache.
     * Expired entries are not automatically removed by this method; they are only
     * removed when accessed via the get() method.
     * 
     * @return Collection of all cached tenant metadata
     */
    public Collection<TenantMetadata> getAll() {
        log.debug("Retrieving all cached tenants, count={}", cache.size());
        return cache.values();
    }
    
    /**
     * Invalidate the entire cache.
     * 
     * This method clears all entries from the cache. This is useful when
     * the cache needs to be refreshed or when the service is shutting down.
     */
    public void invalidate() {
        int size = cache.size();
        cache.clear();
        log.info("Cache invalidated, cleared {} entries", size);
    }
    
    /**
     * Check if a cache entry has expired based on TTL.
     * 
     * This method calculates the time elapsed since the entry was cached
     * and compares it to the configured TTL. If the elapsed time exceeds
     * the TTL, the entry is considered expired.
     * 
     * @param metadata The tenant metadata to check
     * @return true if the entry has expired, false otherwise
     */
    private boolean isExpired(TenantMetadata metadata) {
        if (metadata.getCachedAt() == null) {
            return false;
        }
        
        long minutesElapsed = ChronoUnit.MINUTES.between(metadata.getCachedAt(), LocalDateTime.now());
        return minutesElapsed >= ttlMinutes;
    }
    
    /**
     * Get the current size of the cache.
     * 
     * This method returns the number of entries currently in the cache.
     * This is useful for monitoring and debugging.
     * 
     * @return The number of entries in the cache
     */
    public int size() {
        return cache.size();
    }
}
