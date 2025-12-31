package com.riskvaluation.positionservice.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;

/**
 * Logging configuration for the Position Management Service.
 * 
 * Configures logging levels, patterns, and output destinations.
 * Supports both console and file logging with rotation policies.
 */
@Configuration
public class LoggingConfiguration {

    /**
     * Provides a bean for logging system configuration.
     * This allows programmatic control of logging levels if needed.
     */
    @Bean
    public LoggingSystem loggingSystem() {
        return LoggingSystem.get(Thread.currentThread().getContextClassLoader());
    }
}
