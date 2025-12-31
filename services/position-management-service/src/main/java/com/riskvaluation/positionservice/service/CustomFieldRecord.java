package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * Represents a parsed custom field record from customfields.csv.
 * Contains custom field key-value pairs and any parsing errors encountered.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomFieldRecord {
    private String loanId;
    private LocalDate positionDate;
    private String fieldName;
    private String fieldValue;
    
    // Parsing errors for this record
    private List<String> parsingErrors;
    
    /**
     * Check if this record has any parsing errors.
     */
    public boolean hasErrors() {
        return parsingErrors != null && !parsingErrors.isEmpty();
    }
}
