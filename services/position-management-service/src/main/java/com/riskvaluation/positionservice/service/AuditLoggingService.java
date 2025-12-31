package com.riskvaluation.positionservice.service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;

/**
 * Service interface for audit logging.
 * 
 * Provides methods to log all actions performed on position files for compliance,
 * troubleshooting, and accountability purposes.
 */
public interface AuditLoggingService {

    /**
     * Logs a position file upload action.
     * 
     * @param positionId The position file ID
     * @param userId The user who performed the action
     * @param username The username for easy identification
     * @param fileName The name of the uploaded file
     * @param fileSize The size of the file in bytes
     * @param loanCount The number of loans in the file
     * @param uploadDurationMs The duration of the upload in milliseconds
     * @param validationStatus The validation status (VALID, INVALID, PARTIAL)
     * @param recordCounts Map of record counts per CSV file
     * @param ipAddress The IP address of the request
     */
    void logUpload(UUID positionId, String userId, String username,
                   String fileName, Long fileSize, Integer loanCount,
                   Long uploadDurationMs, String validationStatus,
                   Map<String, Integer> recordCounts, String ipAddress);

    /**
     * Logs a position file update action.
     * 
     * @param positionId The position file ID
     * @param userId The user who performed the action
     * @param username The username for easy identification
     * @param previousFileName The name of the previous file
     * @param newFileName The name of the new file
     * @param fileSize The size of the new file in bytes
     * @param loanCount The number of loans in the new file
     * @param uploadDurationMs The duration of the update in milliseconds
     * @param validationStatus The validation status
     * @param ipAddress The IP address of the request
     */
    void logUpdate(UUID positionId, String userId, String username,
                   String previousFileName, String newFileName, Long fileSize,
                   Integer loanCount, Long uploadDurationMs,
                   String validationStatus, String ipAddress);

    /**
     * Logs a position file deletion action.
     * 
     * @param positionId The position file ID
     * @param userId The user who performed the action
     * @param username The username for easy identification
     * @param fileName The name of the deleted file
     * @param fileSize The size of the deleted file in bytes
     * @param loanCount The number of loans in the deleted file
     * @param reason The reason for deletion
     * @param ipAddress The IP address of the request
     */
    void logDelete(UUID positionId, String userId, String username,
                   String fileName, Long fileSize, Integer loanCount,
                   String reason, String ipAddress);

    /**
     * Logs when a position file is marked as used in a model execution.
     * 
     * @param positionId The position file ID
     * @param userId The user who performed the action
     * @param username The username for easy identification
     * @param executionId The execution ID
     * @param executionName The name of the execution
     * @param ipAddress The IP address of the request
     */
    void logMarkAsUsed(UUID positionId, String userId, String username,
                       UUID executionId, String executionName, String ipAddress);

    /**
     * Logs when a position file is marked as unused in a model execution.
     * 
     * @param positionId The position file ID
     * @param userId The user who performed the action
     * @param username The username for easy identification
     * @param executionId The execution ID
     * @param executionName The name of the execution
     * @param ipAddress The IP address of the request
     */
    void logMarkAsUnused(UUID positionId, String userId, String username,
                         UUID executionId, String executionName, String ipAddress);

    /**
     * Logs a failed operation.
     * 
     * @param positionId The position file ID
     * @param userId The user who performed the action
     * @param username The username for easy identification
     * @param action The action that failed
     * @param errorMessage The error message
     * @param ipAddress The IP address of the request
     */
    void logFailure(UUID positionId, String userId, String username,
                    String action, String errorMessage, String ipAddress);

    /**
     * Logs a position file access/retrieval action.
     * 
     * @param positionId The position file ID
     * @param userId The user who performed the action
     * @param username The username for easy identification
     * @param endpoint The endpoint that was accessed
     * @param ipAddress The IP address of the request
     */
    void logAccess(UUID positionId, String userId, String username,
                   String endpoint, String ipAddress);

    /**
     * Retrieves audit logs for a specific position file with pagination.
     * 
     * @param positionId The position file ID
     * @param page The page number (0-indexed)
     * @param size The page size
     * @return A page of audit log entries for the position file
     */
    Page<AuditLogResponse> getAuditLogs(UUID positionId, Integer page, Integer size);

    /**
     * Retrieves audit logs for a specific user with pagination.
     * 
     * @param userId The user ID
     * @param page The page number (0-indexed)
     * @param size The page size
     * @return A page of audit log entries for the user
     */
    Page<AuditLogResponse> getAuditLogsByUser(String userId, Integer page, Integer size);

    /**
     * Retrieves audit logs within a date range with pagination.
     * 
     * @param startDate The start date (inclusive)
     * @param endDate The end date (inclusive)
     * @param page The page number (0-indexed)
     * @param size The page size
     * @return A page of audit log entries within the date range
     */
    Page<AuditLogResponse> getAuditLogsByDateRange(LocalDateTime startDate, 
                                                    LocalDateTime endDate, 
                                                    Integer page, Integer size);
}
