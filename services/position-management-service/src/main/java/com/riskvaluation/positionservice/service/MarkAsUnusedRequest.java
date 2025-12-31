package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Request object for marking a position file as unused in a model execution.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarkAsUnusedRequest {
    
    /**
     * The execution ID that is no longer using this position file.
     */
    private UUID executionId;
}
