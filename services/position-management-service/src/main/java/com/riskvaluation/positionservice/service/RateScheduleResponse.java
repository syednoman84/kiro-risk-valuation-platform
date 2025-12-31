package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Response object for rate schedule data.
 * 
 * Contains interest rate schedule information for a loan.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateScheduleResponse {
    
    /**
     * The unique identifier for the rate schedule.
     */
    private UUID rateScheduleId;
    
    /**
     * The position date for the rate schedule.
     */
    private LocalDate positionDate;
    
    /**
     * The term for this rate schedule.
     */
    private Integer term;
    
    /**
     * The initial fixed rate period in months.
     */
    private Integer initialFixedRatePeriod;
    
    /**
     * The initial interest rate.
     */
    private BigDecimal initialInterestRate;
    
    /**
     * The index used for rate adjustments.
     */
    private String index;
    
    /**
     * The margin added to the index.
     */
    private BigDecimal margin;
    
    /**
     * The rate cap (maximum interest rate).
     */
    private BigDecimal rateCap;
    
    /**
     * The frequency of rate adjustments.
     */
    private String adjustmentFrequency;
}
