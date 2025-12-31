package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Represents a parsed loan record from loans.csv.
 * Contains core loan information and any parsing errors encountered.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanRecord {
    private String loanId;
    private LocalDate positionDate;
    private BigDecimal currentLoanBalance;
    private BigDecimal originalLoanBalance;
    private Integer term;
    private LocalDate maturityDate;
    private BigDecimal interestRate;
    
    // Parsing errors for this record
    private List<String> parsingErrors;
    
    /**
     * Check if this record has any parsing errors.
     */
    public boolean hasErrors() {
        return parsingErrors != null && !parsingErrors.isEmpty();
    }
}
