package com.riskvaluation.tenantservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity for tracking event sequence numbers per tenant.
 * Ensures events are ordered correctly for each tenant.
 */
@Entity
@Table(name = "event_sequence", schema = "public")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventSequence {

    @Id
    private String tenantId;

    @Column(nullable = false)
    private long nextSequenceNumber;

    @Column(nullable = false)
    private LocalDateTime lastUpdated;

    public EventSequence(String tenantId) {
        this.tenantId = tenantId;
        this.nextSequenceNumber = 1L;
        this.lastUpdated = LocalDateTime.now();
    }

    public long getAndIncrement() {
        long current = nextSequenceNumber;
        nextSequenceNumber++;
        lastUpdated = LocalDateTime.now();
        return current;
    }
}
