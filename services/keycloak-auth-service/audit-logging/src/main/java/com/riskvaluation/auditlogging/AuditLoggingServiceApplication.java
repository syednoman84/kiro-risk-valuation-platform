package com.riskvaluation.auditlogging;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot application class for the Audit Logging Service.
 * 
 * This service provides comprehensive audit trail functionality for the Risk Valuation Platform.
 * It tracks user access, role assignments, and sensitive operations for compliance and debugging.
 */
@SpringBootApplication
public class AuditLoggingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuditLoggingServiceApplication.class, args);
    }
}
