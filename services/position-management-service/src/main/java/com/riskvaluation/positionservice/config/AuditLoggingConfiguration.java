package com.riskvaluation.positionservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import lombok.Data;

/**
 * Audit logging configuration for the Position Management Service.
 * 
 * Configures audit trail settings including whether logging is enabled,
 * whether it should be async, and retention policies.
 */
@Configuration
@Data
public class AuditLoggingConfiguration {

    @Value("${audit.logging.enabled:true}")
    private boolean enabled;

    @Value("${audit.logging.async:true}")
    private boolean async;

    @Value("${audit.logging.retention-days:730}")
    private int retentionDays;

    /**
     * Gets the retention period in milliseconds.
     */
    public long getRetentionMillis() {
        return (long) retentionDays * 24 * 60 * 60 * 1000;
    }

    /**
     * Checks if audit logging is enabled.
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Checks if async logging is enabled.
     */
    public boolean isAsync() {
        return async;
    }
}
