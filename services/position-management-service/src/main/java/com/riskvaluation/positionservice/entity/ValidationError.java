package com.riskvaluation.positionservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing a validation error encountered during position file processing.
 * Stores details about which rows and columns had validation issues.
 */
@Entity
@Table(
    name = "validation_error",
    indexes = {
        @Index(name = "idx_validation_error_position_id", columnList = "position_id"),
        @Index(name = "idx_validation_error_csv_file", columnList = "csv_file")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValidationError {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "validation_error_id")
    private UUID validationErrorId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "position_id", nullable = false)
    private PositionMetadata position;
    
    @Column(name = "csv_file")
    private String csvFile;
    
    @Column(name = "row_number")
    private Integer rowNumber;
    
    @Column(name = "column_name")
    private String columnName;
    
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
