package com.riskvaluation.positionservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Response DTO for audit log entries.
 * 
 * Represents an audit log entry with all relevant information about an action
 * performed on a position file.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogResponse {
    
    /**
     * Unique identifier for the audit log entry
     */
    private UUID auditLogId;
    
    /**
     * The position file ID associated with this audit log
     */
    private UUID positionId;
    
    /**
     * The action performed (UPLOAD, UPDATE, DELETE, MARK_AS_USED, MARK_AS_UNUSED)
     */
    private String action;
    
    /**
     * The user ID who performed the action
     */
    private String userId;
    
    /**
     * The username for easy identification
     */
    private String username;
    
    /**
     * The timestamp when the action was performed
     */
    private LocalDateTime timestamp;
    
    /**
     * Action-specific details as a JSON object
     */
    private Map<String, Object> details;
    
    /**
     * The IP address from which the request originated
     */
    private String ipAddress;
    
    /**
     * The status of the action (SUCCESS or FAILURE)
     */
    private String status;
    
    /**
     * Error message if the action failed
     */
    private String errorMessage;
}
