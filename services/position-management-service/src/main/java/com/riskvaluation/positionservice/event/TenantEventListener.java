package com.riskvaluation.positionservice.event;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Kafka listener for consuming tenant events from the message broker.
 * 
 * This component listens to the tenant-events topic and routes events to the
 * TenantEventProcessor for processing. It handles deserialization errors gracefully
 * and logs all event consumption for debugging and auditing purposes.
 */
@Component
@RequiredArgsConstructor
public class TenantEventListener {
    
    private static final Logger log = LoggerFactory.getLogger(TenantEventListener.class);
    private final TenantEventProcessor tenantEventProcessor;
    
    /**
     * Listens to tenant events from Kafka and routes them to the processor.
     * 
     * This method is invoked by Spring Kafka whenever a message is received on any of the
     * tenant event topics. The @KafkaListener annotation configures the listener with:
     * - Topics: all tenant event topics (created, updated, deleted, activated, deactivated)
     * - Consumer group: position-service (configurable via properties)
     * - Error handling: Logs deserialization errors and continues processing
     * 
     * @param event The deserialized tenant event
     * @param acknowledgment Manual acknowledgment for reliable processing
     */
    @KafkaListener(
        topics = {
            "${kafka.topics.tenant-created:tenant.created}",
            "${kafka.topics.tenant-updated:tenant.updated}",
            "${kafka.topics.tenant-deleted:tenant.deleted}",
            "${kafka.topics.tenant-activated:tenant.activated}",
            "${kafka.topics.tenant-deactivated:tenant.deactivated}"
        },
        groupId = "${kafka.consumer-group:position-service}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onTenantEvent(
            @Payload TenantEvent event,
            Acknowledgment acknowledgment) {
        try {
            log.info(
                "Received tenant event: eventId={}, tenantId={}, eventType={}",
                event.getEventId(),
                event.getTenantId(),
                event.getEventType()
            );
            
            // Route event to processor for handling
            tenantEventProcessor.processEvent(event);
            
            log.info(
                "Successfully processed tenant event: eventId={}, tenantId={}, eventType={}",
                event.getEventId(),
                event.getTenantId(),
                event.getEventType()
            );
            
            // Acknowledge successful processing
            if (acknowledgment != null) {
                acknowledgment.acknowledge();
            }
        } catch (Exception e) {
            log.error(
                "Error processing tenant event: eventId={}, tenantId={}, error={}",
                event != null ? event.getEventId() : "unknown",
                event != null ? event.getTenantId() : "unknown",
                e.getMessage(),
                e
            );
            // Don't acknowledge - let Kafka retry
            throw new RuntimeException("Failed to process tenant event", e);
        }
    }
}
