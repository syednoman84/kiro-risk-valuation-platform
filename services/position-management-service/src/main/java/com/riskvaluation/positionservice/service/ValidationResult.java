package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents the result of a validation operation.
 * Contains information about whether validation passed and any errors encountered.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValidationResult {
    
    private boolean valid;
    private List<ValidationErrorDetail> errors;
    
    /**
     * Creates a successful validation result with no errors.
     */
    public static ValidationResult success() {
        return ValidationResult.builder()
                .valid(true)
                .errors(new ArrayList<>())
                .build();
    }
    
    /**
     * Creates a failed validation result with the given error.
     */
    public static ValidationResult failure(ValidationErrorDetail error) {
        ValidationResult result = ValidationResult.builder()
                .valid(false)
                .errors(new ArrayList<>())
                .build();
        result.errors.add(error);
        return result;
    }
    
    /**
     * Creates a failed validation result with multiple errors.
     */
    public static ValidationResult failure(List<ValidationErrorDetail> errors) {
        return ValidationResult.builder()
                .valid(errors.isEmpty())
                .errors(errors)
                .build();
    }
    
    /**
     * Adds an error to this validation result.
     */
    public void addError(ValidationErrorDetail error) {
        this.errors.add(error);
        this.valid = false;
    }
    
    /**
     * Merges another validation result into this one.
     */
    public void merge(ValidationResult other) {
        if (!other.isValid()) {
            this.valid = false;
            this.errors.addAll(other.getErrors());
        }
    }
    
    /**
     * Represents a single validation error detail.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ValidationErrorDetail {
        private String type;                    // Error type (e.g., INVALID_FILE_FORMAT, MISSING_CSV_FILE)
        private String csvFile;                 // CSV file name (e.g., loans.csv)
        private Integer rowNumber;              // Row number where error occurred (if applicable)
        private String columnName;              // Column name where error occurred (if applicable)
        private String value;                   // The value that caused the error (if applicable)
        private String expectedType;            // Expected data type (if applicable)
        private String description;             // Human-readable error description
    }
}
