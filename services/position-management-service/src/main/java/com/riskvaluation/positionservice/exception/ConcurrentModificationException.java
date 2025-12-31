package com.riskvaluation.positionservice.exception;

import java.util.UUID;

/**
 * Exception thrown when a position file is being modified by another request.
 */
public class ConcurrentModificationException extends PositionServiceException {

    public ConcurrentModificationException(UUID positionId) {
        super("CONCURRENT_MODIFICATION", 
            "Position file is currently being modified by another request. Please try again later.");
    }

    public ConcurrentModificationException(String message) {
        super("CONCURRENT_MODIFICATION", message);
    }
}
