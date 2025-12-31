package com.riskvaluation.positionservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main Spring Boot application class for the Position Management Service.
 * 
 * This microservice is responsible for managing loan position files within the
 * Risk Valuation Platform. It handles the complete lifecycle of position files
 * including upload, validation, parsing, storage, retrieval, and deletion.
 */
@SpringBootApplication
@EnableScheduling
public class PositionManagementServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PositionManagementServiceApplication.class, args);
    }
}
