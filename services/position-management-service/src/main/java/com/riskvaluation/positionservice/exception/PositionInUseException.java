package com.riskvaluation.positionservice.exception;

import java.util.UUID;

/**
 * Exception thrown when attempting to delete or update a position file that is in use.
 */
public class PositionInUseException extends PositionServiceException {

    public PositionInUseException(UUID positionId) {
        super("POSITION_IN_USE", 
            "Position file is currently used in one or more model executions. Please delete those executions first.");
    }

    public PositionInUseException(String message) {
        super("POSITION_IN_USE", message);
    }
}
