package com.riskvaluation.positionservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing a dead letter queue entry.
 * Stores events that failed processing after all retries for manual investigation and retry.
 */
@Entity
@Table(
    name = "dead_letter_queue",
    schema = "public",
    indexes = {
        @Index(name = "idx_dead_letter_queue_event_id", columnList = "event_id"),
        @Index(name = "idx_dead_letter_queue_tenant_id", columnList = "tenant_id"),
        @Index(name = "idx_dead_letter_queue_created_at", columnList = "created_at"),
        @Index(name = "idx_dead_letter_queue_event_type", columnList = "event_type")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeadLetterQueue {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;
    
    @Column(name = "event_id", nullable = false)
    private String eventId;
    
    @Column(name = "tenant_id", nullable = false)
    private String tenantId;
    
    @Column(name = "event_type", nullable = false)
    private String eventType;
    
    @Column(name = "event_payload", nullable = false, columnDefinition = "TEXT")
    private String eventPayload;
    
    @Column(name = "error_message", nullable = false, columnDefinition = "TEXT")
    private String errorMessage;
    
    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "retried_at")
    private LocalDateTime retriedAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (retryCount == null) {
            retryCount = 0;
        }
    }
}
