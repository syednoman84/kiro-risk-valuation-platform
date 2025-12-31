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
 * Entity representing a rate schedule for a loan.
 * Contains interest rate schedule information including adjustments and caps.
 */
@Entity
@Table(
    name = "rate_schedule",
    indexes = {
        @Index(name = "idx_rate_schedule_loan_id", columnList = "loan_id"),
        @Index(name = "idx_rate_schedule_position_date", columnList = "position_date")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateSchedule {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "rate_schedule_id")
    private UUID rateScheduleId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;
    
    @Column(name = "position_date")
    private LocalDate positionDate;
    
    @Column(name = "term")
    private Integer term;
    
    @Column(name = "initial_fixed_rate_period")
    private Integer initialFixedRatePeriod;
    
    @Column(name = "initial_interest_rate")
    private BigDecimal initialInterestRate;
    
    @Column(name = "index")
    private String index;
    
    @Column(name = "margin")
    private BigDecimal margin;
    
    @Column(name = "rate_cap")
    private BigDecimal rateCap;
    
    @Column(name = "adjustment_frequency")
    private String adjustmentFrequency;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
