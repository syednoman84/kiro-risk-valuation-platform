package com.riskvaluation.positionservice.exception;

/**
 * Exception thrown when a file has an invalid format.
 */
public class InvalidFileFormatException extends PositionServiceException {

    public InvalidFileFormatException(String message) {
        super("INVALID_FILE_FORMAT", message);
    }

    public InvalidFileFormatException(String message, Throwable cause) {
        super("INVALID_FILE_FORMAT", message, cause);
    }
}
