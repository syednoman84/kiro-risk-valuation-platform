package com.riskvaluation.tenantservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

/**
 * Service for listening to and handling events from consumer services.
 * Processes completion events from downstream services like Position Management Service.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventListener {

    /**
     * Handle tenant schema initialized event from consumer services
     */
    @KafkaListener(
            topics = "tenant.schema.initialized",
            groupId = "tenant-management-service"
    )
    public void onTenantSchemaInitialized(
            @Payload String message,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            Acknowledgment acknowledgment) {
        try {
            log.info("Received TenantSchemaInitialized event from topic={}", topic);
            log.debug("Event payload: {}", message);

            // Process the event (e.g., update tenant status, trigger next provisioning step)
            // This is a placeholder for future implementation

            // Acknowledge the message
            if (acknowledgment != null) {
                acknowledgment.acknowledge();
            }

            log.info("Successfully processed TenantSchemaInitialized event");
        } catch (Exception e) {
            log.error("Failed to process TenantSchemaInitialized event: {}", message, e);
        }
    }

    /**
     * Handle tenant provisioning completed event from consumer services
     */
    @KafkaListener(
            topics = "tenant.provisioning.completed",
            groupId = "tenant-management-service"
    )
    public void onTenantProvisioningCompleted(
            @Payload String message,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            Acknowledgment acknowledgment) {
        try {
            log.info("Received TenantProvisioningCompleted event from topic={}", topic);
            log.debug("Event payload: {}", message);

            // Process the event (e.g., mark tenant as fully provisioned)
            // This is a placeholder for future implementation

            // Acknowledge the message
            if (acknowledgment != null) {
                acknowledgment.acknowledge();
            }

            log.info("Successfully processed TenantProvisioningCompleted event");
        } catch (Exception e) {
            log.error("Failed to process TenantProvisioningCompleted event: {}", message, e);
        }
    }

    /**
     * Handle tenant provisioning failed event from consumer services
     */
    @KafkaListener(
            topics = "tenant.provisioning.failed",
            groupId = "tenant-management-service"
    )
    public void onTenantProvisioningFailed(
            @Payload String message,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            Acknowledgment acknowledgment) {
        try {
            log.warn("Received TenantProvisioningFailed event from topic={}", topic);
            log.debug("Event payload: {}", message);

            // Process the event (e.g., mark tenant as failed, trigger rollback)
            // This is a placeholder for future implementation

            // Acknowledge the message
            if (acknowledgment != null) {
                acknowledgment.acknowledge();
            }

            log.warn("Successfully processed TenantProvisioningFailed event");
        } catch (Exception e) {
            log.error("Failed to process TenantProvisioningFailed event: {}", message, e);
        }
    }
}
