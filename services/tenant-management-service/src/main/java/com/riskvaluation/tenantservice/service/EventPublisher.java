package com.riskvaluation.tenantservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.riskvaluation.tenantservice.event.TenantEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Service for publishing tenant events to Kafka.
 * Handles serialization, retry logic, and error handling.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final EventStore eventStore;
    private final ObjectMapper objectMapper;
    private final EventMetricsCollector metricsCollector;

    @Value("${app.kafka.topics.tenant-created}")
    private String tenantCreatedTopic;

    @Value("${app.kafka.topics.tenant-updated}")
    private String tenantUpdatedTopic;

    @Value("${app.kafka.topics.tenant-deleted}")
    private String tenantDeletedTopic;

    @Value("${app.kafka.topics.tenant-activated}")
    private String tenantActivatedTopic;

    @Value("${app.kafka.topics.tenant-deactivated}")
    private String tenantDeactivatedTopic;

    @Value("${app.kafka.topics.dlq}")
    private String dlqTopic;

    /**
     * Publish an event to the appropriate topic
     */
    public void publishEvent(TenantEvent event) {
        try {
            long startTime = System.currentTimeMillis();

            // Persist event to event store
            eventStore.persistEvent(event);

            // Determine topic based on event type
            String topic = getTopicForEventType(event.getEventType());

            // Serialize event to JSON
            String eventJson = objectMapper.writeValueAsString(event);

            // Send to Kafka with tenant ID as partition key
            kafkaTemplate.send(topic, event.getTenantId(), eventJson)
                    .whenComplete((result, ex) -> {
                        if (ex == null) {
                            long latency = System.currentTimeMillis() - startTime;
                            metricsCollector.recordEventPublished(event.getEventType(), latency);
                            log.info("Event published successfully: eventId={}, eventType={}, tenantId={}, topic={}, latency={}ms",
                                    event.getEventId(), event.getEventType(), event.getTenantId(), topic, latency);
                        } else {
                            handlePublishFailure(event, ex);
                        }
                    });

        } catch (Exception e) {
            log.error("Failed to publish event: eventId={}, eventType={}, tenantId={}",
                    event.getEventId(), event.getEventType(), event.getTenantId(), e);
            metricsCollector.recordEventFailure(event.getEventType(), e.getMessage());
            throw new RuntimeException("Failed to publish event", e);
        }
    }

    /**
     * Handle publishing failure
     */
    private void handlePublishFailure(TenantEvent event, Throwable ex) {
        log.error("Event publishing failed: eventId={}, eventType={}, tenantId={}",
                event.getEventId(), event.getEventType(), event.getTenantId(), ex);
        metricsCollector.recordEventFailure(event.getEventType(), ex.getMessage());

        // Send to dead letter queue
        sendToDeadLetterQueue(event, ex.getMessage());
    }

    /**
     * Send event to dead letter queue
     */
    private void sendToDeadLetterQueue(TenantEvent event, String reason) {
        try {
            String eventJson = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(dlqTopic, event.getTenantId(), eventJson);
            log.warn("Event sent to DLQ: eventId={}, eventType={}, reason={}",
                    event.getEventId(), event.getEventType(), reason);
        } catch (Exception e) {
            log.error("Failed to send event to DLQ: eventId={}", event.getEventId(), e);
        }
    }

    /**
     * Get topic name for event type
     */
    private String getTopicForEventType(String eventType) {
        return switch (eventType) {
            case "TENANT_CREATED" -> tenantCreatedTopic;
            case "TENANT_UPDATED" -> tenantUpdatedTopic;
            case "TENANT_DELETED" -> tenantDeletedTopic;
            case "TENANT_ACTIVATED" -> tenantActivatedTopic;
            case "TENANT_DEACTIVATED" -> tenantDeactivatedTopic;
            default -> throw new IllegalArgumentException("Unknown event type: " + eventType);
        };
    }
}
