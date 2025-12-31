package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Response object for marking position files as used/unused in model executions.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarkAsUsedResponse {
    
    /**
     * The position file ID.
     */
    private UUID positionId;
    
    /**
     * Whether the position file is currently used in any execution.
     */
    private Boolean usedInExecution;
    
    /**
     * Message describing the operation result.
     */
    private String message;
}
