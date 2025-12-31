package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Represents a parsed payment schedule record from paymentschedule.csv.
 * Contains scheduled payment information and any parsing errors encountered.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentScheduleRecord {
    private String loanId;
    private LocalDate positionDate;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal interestRate;
    private String frequency;
    private String paymentType;
    private Integer numPayments;
    private BigDecimal amount;
    
    // Parsing errors for this record
    private List<String> parsingErrors;
    
    /**
     * Check if this record has any parsing errors.
     */
    public boolean hasErrors() {
        return parsingErrors != null && !parsingErrors.isEmpty();
    }
}
