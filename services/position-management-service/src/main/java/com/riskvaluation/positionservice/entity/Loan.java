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
 * Entity representing a loan from a position file.
 * Contains core loan information and relationships to payment schedules, custom fields, and rate schedules.
 */
@Entity
@Table(
    name = "loan",
    indexes = {
        @Index(name = "idx_loan_id", columnList = "loan_id"),
        @Index(name = "idx_position_id", columnList = "position_id"),
        @Index(name = "idx_loan_position_date", columnList = "position_id, position_date")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Loan {
    
    @Id
    @Column(name = "loan_id")
    private String loanId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "position_id", nullable = false)
    private PositionMetadata position;
    
    @Column(name = "position_date")
    private LocalDate positionDate;
    
    @Column(name = "current_loan_balance")
    private BigDecimal currentLoanBalance;
    
    @Column(name = "original_loan_balance")
    private BigDecimal originalLoanBalance;
    
    @Column(name = "term")
    private Integer term;
    
    @Column(name = "maturity_date")
    private LocalDate maturityDate;
    
    @Column(name = "interest_rate")
    private BigDecimal interestRate;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PaymentSchedule> paymentSchedules;
    
    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CustomField> customFields;
    
    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RateSchedule> rateSchedules;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
