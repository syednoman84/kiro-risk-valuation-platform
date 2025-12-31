package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Response object for payment schedule data.
 * 
 * Contains scheduled payment information for a loan.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentScheduleResponse {
    
    /**
     * The unique identifier for the payment schedule.
     */
    private UUID paymentScheduleId;
    
    /**
     * The position date for the payment schedule.
     */
    private LocalDate positionDate;
    
    /**
     * The start date of the payment schedule.
     */
    private LocalDate startDate;
    
    /**
     * The end date of the payment schedule.
     */
    private LocalDate endDate;
    
    /**
     * The interest rate for this payment schedule.
     */
    private BigDecimal interestRate;
    
    /**
     * The payment frequency (e.g., MONTHLY, QUARTERLY, ANNUAL).
     */
    private String frequency;
    
    /**
     * The payment type (e.g., PRINCIPAL_AND_INTEREST, INTEREST_ONLY).
     */
    private String paymentType;
    
    /**
     * The number of payments.
     */
    private Integer numPayments;
    
    /**
     * The payment amount.
     */
    private BigDecimal amount;
}
