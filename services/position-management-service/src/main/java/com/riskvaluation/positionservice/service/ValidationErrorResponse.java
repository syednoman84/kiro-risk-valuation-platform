package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response object for validation errors.
 * 
 * Contains details about validation errors encountered during position file processing.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValidationErrorResponse {
    
    /**
     * The row number where the error occurred (1-based).
     */
    private Integer rowNumber;
    
    /**
     * The column name where the error occurred.
     */
    private String columnName;
    
    /**
     * The error message describing the validation failure.
     */
    private String errorMessage;
    
    /**
     * The CSV file where the error occurred (loans, paymentschedule, customfields, rateschedule).
     */
    private String csvFile;
}
