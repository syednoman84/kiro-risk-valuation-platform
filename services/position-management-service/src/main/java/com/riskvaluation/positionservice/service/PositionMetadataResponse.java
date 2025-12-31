package com.riskvaluation.positionservice.service;

import com.riskvaluation.positionservice.entity.UploadStatus;
import com.riskvaluation.positionservice.entity.ValidationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Response object for position file metadata retrieval.
 * 
 * Contains complete metadata about a position file including validation status,
 * upload progress, and record counts.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PositionMetadataResponse {
    
    /**
     * The unique identifier for the position file.
     */
    private UUID positionId;
    
    /**
     * The name of the position file.
     */
    private String name;
    
    /**
     * The timestamp when the position file was uploaded.
     */
    private LocalDateTime uploadTimestamp;
    
    /**
     * The size of the uploaded file in bytes.
     */
    private Long fileSize;
    
    /**
     * The total number of loans in the position file.
     */
    private Integer loanCount;
    
    /**
     * Whether the position file is used in any model execution.
     */
    private Boolean usedInExecution;
    
    /**
     * The validation status of the position file (VALID, INVALID, PARTIAL).
     */
    private ValidationStatus validationStatus;
    
    /**
     * The upload status of the position file (IN_PROGRESS, COMPLETED, FAILED, PARTIAL_ERROR).
     */
    private UploadStatus uploadStatus;
    
    /**
     * The upload progress percentage (0-100).
     */
    private Integer uploadProgress;
    
    /**
     * The position date for the data.
     */
    private LocalDate positionDate;
    
    /**
     * Record counts for each CSV file.
     */
    private Map<String, Integer> recordCounts;
    
    /**
     * Validation errors if any.
     */
    private List<ValidationErrorResponse> validationErrors;
}
