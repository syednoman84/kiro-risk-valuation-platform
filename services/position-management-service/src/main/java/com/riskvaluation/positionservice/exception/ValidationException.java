package com.riskvaluation.positionservice.exception;

import java.util.ArrayList;
import java.util.List;

/**
 * Exception thrown when position file validation fails.
 * Includes detailed validation error information.
 */
public class ValidationException extends PositionServiceException {

    private final List<ValidationErrorDetail> validationErrors;

    public ValidationException(String message) {
        super("VALIDATION_ERROR", message);
        this.validationErrors = new ArrayList<>();
    }

    public ValidationException(String message, List<ValidationErrorDetail> validationErrors) {
        super("VALIDATION_ERROR", message);
        this.validationErrors = validationErrors != null ? validationErrors : new ArrayList<>();
    }

    public ValidationException(String message, Throwable cause) {
        super("VALIDATION_ERROR", message, cause);
        this.validationErrors = new ArrayList<>();
    }

    public List<ValidationErrorDetail> getValidationErrors() {
        return validationErrors;
    }

    /**
     * Represents a single validation error detail.
     */
    public static class ValidationErrorDetail {
        private final String type;
        private final String file;
        private final String column;
        private final Integer row;
        private final String value;
        private final String expectedType;
        private final String description;

        public ValidationErrorDetail(String type, String file, String description) {
            this(type, file, null, null, null, null, description);
        }

        public ValidationErrorDetail(String type, String file, String column, String description) {
            this(type, file, column, null, null, null, description);
        }

        public ValidationErrorDetail(String type, String file, String column, Integer row, String value, String expectedType, String description) {
            this.type = type;
            this.file = file;
            this.column = column;
            this.row = row;
            this.value = value;
            this.expectedType = expectedType;
            this.description = description;
        }

        public String getType() {
            return type;
        }

        public String getFile() {
            return file;
        }

        public String getColumn() {
            return column;
        }

        public Integer getRow() {
            return row;
        }

        public String getValue() {
            return value;
        }

        public String getExpectedType() {
            return expectedType;
        }

        public String getDescription() {
            return description;
        }
    }
}
