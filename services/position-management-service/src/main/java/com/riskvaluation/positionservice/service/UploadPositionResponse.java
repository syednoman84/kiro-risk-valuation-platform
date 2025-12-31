package com.riskvaluation.positionservice.service;

import com.riskvaluation.positionservice.entity.UploadStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Response object for position file upload operations.
 * 
 * Returned immediately after upload initiation with position ID and IN_PROGRESS status.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadPositionResponse {
    
    /**
     * The unique identifier for the uploaded position file.
     */
    private UUID positionId;
    
    /**
     * The current upload status (IN_PROGRESS, COMPLETED, FAILED, PARTIAL_ERROR).
     */
    private UploadStatus uploadStatus;
    
    /**
     * The upload progress percentage (0-100).
     */
    private Integer uploadProgress;
    
    /**
     * Message describing the upload status.
     */
    private String message;
}
