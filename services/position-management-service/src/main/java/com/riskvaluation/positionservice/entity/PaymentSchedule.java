package com.riskvaluation.positionservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing a payment schedule for a loan.
 * Contains scheduled payment information including dates, amounts, and frequency.
 */
@Entity
@Table(
    name = "payment_schedule",
    indexes = {
        @Index(name = "idx_payment_loan_id", columnList = "loan_id"),
        @Index(name = "idx_payment_position_date", columnList = "position_date")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentSchedule {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "payment_schedule_id")
    private UUID paymentScheduleId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;
    
    @Column(name = "position_date")
    private LocalDate positionDate;
    
    @Column(name = "start_date")
    private LocalDate startDate;
    
    @Column(name = "end_date")
    private LocalDate endDate;
    
    @Column(name = "interest_rate")
    private BigDecimal interestRate;
    
    @Column(name = "frequency")
    private String frequency;
    
    @Column(name = "payment_type")
    private String paymentType;
    
    @Column(name = "num_payments")
    private Integer numPayments;
    
    @Column(name = "amount")
    private BigDecimal amount;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
