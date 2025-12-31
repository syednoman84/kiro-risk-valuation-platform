package com.riskvaluation.positionservice.entity;

/**
 * Enum representing the status of a position file upload.
 */
public enum UploadStatus {
    IN_PROGRESS,      // Upload is currently happening
    COMPLETED,        // Upload finished successfully
    FAILED,           // Upload failed due to critical validation errors
    PARTIAL_ERROR     // Upload completed but some records had validation errors
}
