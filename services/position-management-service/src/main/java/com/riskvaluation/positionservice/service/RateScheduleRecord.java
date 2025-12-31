package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Represents a parsed rate schedule record from rateschedule.csv.
 * Contains interest rate schedule information and any parsing errors encountered.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RateScheduleRecord {
    private String loanId;
    private LocalDate positionDate;
    private Integer term;
    private Integer initialFixedRatePeriod;
    private BigDecimal initialInterestRate;
    private String index;
    private BigDecimal margin;
    private BigDecimal rateCap;
    private String adjustmentFrequency;
    
    // Parsing errors for this record
    private List<String> parsingErrors;
    
    /**
     * Check if this record has any parsing errors.
     */
    public boolean hasErrors() {
        return parsingErrors != null && !parsingErrors.isEmpty();
    }
}
