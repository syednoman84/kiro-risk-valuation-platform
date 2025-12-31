package com.riskvaluation.positionservice.entity;

/**
 * Enum representing the status of an upload queue message.
 */
public enum QueueStatus {
    PENDING,      // Waiting to be processed
    PROCESSING,   // Currently being processed
    COMPLETED,    // Successfully processed
    FAILED        // Processing failed
}
