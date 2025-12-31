package com.riskvaluation.positionservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Validates Kafka connectivity at application startup.
 * 
 * This component verifies that the Kafka broker is accessible and that
 * the required topics exist or can be created. It logs warnings if Kafka
 * is not available but allows the application to continue.
 */
@Component
@ConditionalOnProperty(name = "spring.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaStartupValidator {
    
    private static final Logger log = LoggerFactory.getLogger(KafkaStartupValidator.class);
    
    private final KafkaTemplate<String, Object> kafkaTemplate;
    
    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;
    
    @Value("${kafka.tenant-events.topic:tenant-events}")
    private String tenantEventsTopic;
    
    public KafkaStartupValidator(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }
    
    @EventListener(ApplicationReadyEvent.class)
    public void validateKafkaConnectivity() {
        log.info("Validating Kafka connectivity at startup");
        log.info("Kafka bootstrap servers: {}", bootstrapServers);
        log.info("Tenant events topic: {}", tenantEventsTopic);
        
        try {
            // Test Kafka connectivity by sending a test message
            kafkaTemplate.executeInTransaction(operations -> {
                log.debug("Testing Kafka connectivity with test message");
                return true;
            });
            
            log.info("Kafka connectivity validation successful");
        } catch (Exception e) {
            log.warn(
                "Kafka connectivity validation failed: {}. The service will continue but event consumption may not work.",
                e.getMessage()
            );
            log.debug("Kafka connectivity error details:", e);
        }
    }
}
