package com.riskvaluation.positionservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing a custom field for a loan.
 * Stores arbitrary key-value pairs specific to the portfolio.
 */
@Entity
@Table(
    name = "custom_field",
    indexes = {
        @Index(name = "idx_custom_field_loan_id", columnList = "loan_id"),
        @Index(name = "idx_custom_field_position_date", columnList = "position_date")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomField {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "custom_field_id")
    private UUID customFieldId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;
    
    @Column(name = "position_date")
    private LocalDate positionDate;
    
    @Column(name = "field_name")
    private String fieldName;
    
    @Column(name = "field_value", columnDefinition = "TEXT")
    private String fieldValue;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
