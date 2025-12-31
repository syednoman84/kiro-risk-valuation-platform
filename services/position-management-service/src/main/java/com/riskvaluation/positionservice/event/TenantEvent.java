package com.riskvaluation.positionservice.event;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Base class for all tenant events consumed from Kafka.
 * Events are immutable records of tenant lifecycle operations.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "eventType"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = TenantCreatedEvent.class, name = "TENANT_CREATED"),
        @JsonSubTypes.Type(value = TenantUpdatedEvent.class, name = "TENANT_UPDATED"),
        @JsonSubTypes.Type(value = TenantDeletedEvent.class, name = "TENANT_DELETED"),
        @JsonSubTypes.Type(value = TenantActivatedEvent.class, name = "TENANT_ACTIVATED"),
        @JsonSubTypes.Type(value = TenantDeactivatedEvent.class, name = "TENANT_DEACTIVATED")
})
public abstract class TenantEvent {

    /**
     * Unique event ID (UUID)
     */
    private String eventId;

    /**
     * Event type (e.g., TENANT_CREATED)
     */
    private String eventType;

    /**
     * Tenant ID this event relates to
     */
    private String tenantId;

    /**
     * Event timestamp
     */
    private LocalDateTime timestamp;

    /**
     * Source service that published the event
     */
    private String source;

    /**
     * Event schema version for compatibility
     */
    private int version;

    /**
     * Sequence number per tenant for ordering
     */
    private long sequenceNumber;

    /**
     * User ID who triggered the event
     */
    private String userId;

    /**
     * Username who triggered the event
     */
    private String username;

    /**
     * Event-specific data as JSON
     */
    private Map<String, Object> payload;

    /**
     * Create a new event with default values
     */
    protected TenantEvent(String eventType, String tenantId, String userId, String username) {
        this.eventId = java.util.UUID.randomUUID().toString();
        this.eventType = eventType;
        this.tenantId = tenantId;
        this.timestamp = LocalDateTime.now();
        this.source = "position-management-service";
        this.version = 1;
        this.userId = userId;
        this.username = username;
        this.payload = new java.util.HashMap<>();
    }
}
