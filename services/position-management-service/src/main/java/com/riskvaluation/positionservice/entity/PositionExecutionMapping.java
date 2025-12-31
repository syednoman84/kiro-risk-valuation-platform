package com.riskvaluation.positionservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing the mapping between a position file and a model execution.
 * Tracks which position files are currently being used in model executions.
 */
@Entity
@Table(name = "position_execution_mapping")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PositionExecutionMapping {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "mapping_id")
    private UUID mappingId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "position_id", nullable = false)
    private PositionMetadata position;
    
    @Column(name = "execution_id", nullable = false)
    private UUID executionId;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
