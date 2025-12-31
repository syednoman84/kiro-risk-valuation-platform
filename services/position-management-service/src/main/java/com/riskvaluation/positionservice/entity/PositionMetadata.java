package com.riskvaluation.positionservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Entity representing position file metadata.
 * Stores information about uploaded position files including validation status and upload progress.
 */
@Entity
@Table(
    name = "position_metadata",
    indexes = {
        @Index(name = "idx_position_id", columnList = "position_id"),
        @Index(name = "idx_upload_timestamp", columnList = "upload_timestamp"),
        @Index(name = "idx_upload_status", columnList = "upload_status"),
        @Index(name = "idx_name", columnList = "name")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PositionMetadata {
    
    @Id
    @Column(name = "position_id")
    private UUID positionId;
    
    @Column(name = "name", nullable = false)
    private String name;
    
    @Column(name = "upload_timestamp", nullable = false)
    private LocalDateTime uploadTimestamp;
    
    @Column(name = "file_size")
    private Long fileSize;
    
    @Column(name = "loan_count")
    private Integer loanCount;
    
    @Column(name = "used_in_execution")
    private Boolean usedInExecution;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "validation_status")
    private ValidationStatus validationStatus;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "upload_status")
    private UploadStatus uploadStatus;
    
    @Column(name = "upload_progress")
    private Integer uploadProgress;
    
    @Column(name = "position_date")
    private LocalDate positionDate;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @OneToMany(mappedBy = "position", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Loan> loans;
    
    @OneToMany(mappedBy = "position", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ValidationError> validationErrors;
    
    @OneToMany(mappedBy = "position", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PositionExecutionMapping> executionMappings;
    
    @OneToMany(mappedBy = "position", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PositionAuditLog> auditLogs;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
