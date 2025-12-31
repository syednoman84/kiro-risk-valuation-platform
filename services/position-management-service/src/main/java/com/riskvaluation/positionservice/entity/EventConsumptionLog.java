package com.riskvaluation.positionservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing an event consumption log entry.
 * Tracks all events consumed and processed by the event consumer for idempotency and audit purposes.
 */
@Entity
@Table(
    name = "event_consumption_log",
    schema = "public",
    indexes = {
        @Index(name = "idx_event_consumption_log_event_id", columnList = "event_id", unique = true),
        @Index(name = "idx_event_consumption_log_tenant_id", columnList = "tenant_id"),
        @Index(name = "idx_event_consumption_log_timestamp", columnList = "processed_at"),
        @Index(name = "idx_event_consumption_log_status", columnList = "status"),
        @Index(name = "idx_event_consumption_log_event_type", columnList = "event_type")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventConsumptionLog {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;
    
    @Column(name = "event_id", nullable = false, unique = true)
    private String eventId;
    
    @Column(name = "tenant_id", nullable = false)
    private String tenantId;
    
    @Column(name = "event_type", nullable = false)
    private String eventType;
    
    @Column(name = "processed_at", nullable = false)
    private LocalDateTime processedAt;
    
    @Column(name = "status", nullable = false)
    private String status;
    
    @Column(name = "details", columnDefinition = "TEXT")
    private String details;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (processedAt == null) {
            processedAt = LocalDateTime.now();
        }
    }
}
