package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Response object for loan data retrieval.
 * 
 * Contains complete loan information including core loan data and all related
 * payment schedules, custom fields, and rate schedules.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanResponse {
    
    /**
     * The unique identifier for the loan.
     */
    private String loanId;
    
    /**
     * The position date for the loan data.
     */
    private LocalDate positionDate;
    
    /**
     * The current loan balance.
     */
    private BigDecimal currentLoanBalance;
    
    /**
     * The original loan balance.
     */
    private BigDecimal originalLoanBalance;
    
    /**
     * The loan term in months.
     */
    private Integer term;
    
    /**
     * The loan maturity date.
     */
    private LocalDate maturityDate;
    
    /**
     * The interest rate.
     */
    private BigDecimal interestRate;
    
    /**
     * Payment schedules for this loan.
     */
    private List<PaymentScheduleResponse> paymentSchedules;
    
    /**
     * Custom fields for this loan.
     */
    private Map<String, String> customFields;
    
    /**
     * Rate schedules for this loan.
     */
    private List<RateScheduleResponse> rateSchedules;
}
