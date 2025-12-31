package com.riskvaluation.positionservice.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Caching configuration for the Position Management Service.
 * 
 * Enables Spring's caching abstraction for improved performance on frequently accessed data.
 * Currently configured for metadata queries which are read-heavy operations.
 */
@Configuration
@EnableCaching
public class CachingConfiguration {
    
    // Cache configuration is handled via application properties
    // Caches can be configured per method using @Cacheable annotation
    
}
