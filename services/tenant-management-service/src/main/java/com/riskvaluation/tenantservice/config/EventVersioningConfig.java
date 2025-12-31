package com.riskvaluation.tenantservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.riskvaluation.tenantservice.event.TenantEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for event versioning and compatibility.
 * Handles serialization/deserialization of events with version support.
 */
@Configuration
public class EventVersioningConfig {

    /**
     * Current event schema version
     */
    public static final int CURRENT_EVENT_VERSION = 1;

    /**
     * Minimum supported event version
     */
    public static final int MIN_SUPPORTED_VERSION = 1;

    /**
     * Maximum supported event version
     */
    public static final int MAX_SUPPORTED_VERSION = 1;

    /**
     * Configure ObjectMapper for event serialization/deserialization
     */
    @Bean
    public ObjectMapper eventObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();

        // Add custom module for event versioning
        SimpleModule module = new SimpleModule();
        mapper.registerModule(module);

        return mapper;
    }

    /**
     * Check if an event version is supported
     */
    public static boolean isSupportedVersion(int version) {
        return version >= MIN_SUPPORTED_VERSION && version <= MAX_SUPPORTED_VERSION;
    }

    /**
     * Get the current event schema version
     */
    public static int getCurrentVersion() {
        return CURRENT_EVENT_VERSION;
    }

    /**
     * Handle version migration for backward compatibility
     */
    public static TenantEvent migrateEventIfNeeded(TenantEvent event) {
        if (event.getVersion() < CURRENT_EVENT_VERSION) {
            // Apply migrations for older versions
            // This is a placeholder for future version migrations
            event.setVersion(CURRENT_EVENT_VERSION);
        }
        return event;
    }
}
