package com.riskvaluation.positionservice.exception;

/**
 * Base exception for Position Management Service.
 * All service-specific exceptions should extend this class.
 */
public class PositionServiceException extends RuntimeException {

    private final String errorCode;

    public PositionServiceException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public PositionServiceException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
