package com.riskvaluation.positionservice.entity;

/**
 * Enum representing the validation status of a position file.
 */
public enum ValidationStatus {
    VALID,      // All validations passed
    INVALID,    // Validation failed
    PARTIAL     // Some records had validation errors but file was stored
}
