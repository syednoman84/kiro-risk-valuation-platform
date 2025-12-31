package com.riskvaluation.tenantservice.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Type;

/**
 * Entity for persisting events to the database.
 * Provides audit trail and event replay capabilities.
 */
@Entity
@Table(name = "event_store", schema = "public", indexes = {
        @Index(name = "idx_tenant_id", columnList = "tenant_id"),
        @Index(name = "idx_event_type", columnList = "event_type"),
        @Index(name = "idx_timestamp", columnList = "timestamp"),
        @Index(name = "idx_tenant_sequence", columnList = "tenant_id, sequence_number")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PersistedEvent {

    @Id
    private String eventId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false)
    private String source;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false)
    private long sequenceNumber;

    @Column
    private String userId;

    @Column
    private String username;

    @Column(columnDefinition = "jsonb")
    @Type(value = com.riskvaluation.tenantservice.config.JsonbType.class)
    private String eventPayload;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
