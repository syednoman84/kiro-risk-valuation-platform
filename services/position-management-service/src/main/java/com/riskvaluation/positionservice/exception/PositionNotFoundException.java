package com.riskvaluation.positionservice.exception;

import java.util.UUID;

/**
 * Exception thrown when a position file is not found.
 */
public class PositionNotFoundException extends PositionServiceException {

    public PositionNotFoundException(UUID positionId) {
        super("POSITION_NOT_FOUND", "Position file not found: " + positionId);
    }

    public PositionNotFoundException(String message) {
        super("POSITION_NOT_FOUND", message);
    }
}
