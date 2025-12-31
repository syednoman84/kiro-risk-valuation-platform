package com.riskvaluation.positionservice.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Service interface for managing position files.
 * 
 * Orchestrates the complete lifecycle of position files including upload,
 * validation, parsing, storage, retrieval, and deletion.
 */
public interface PositionService {
    
    /**
     * Upload a new position file asynchronously.
     * 
     * Creates metadata with IN_PROGRESS status and enqueues the file for async processing.
     * Returns immediately with position ID and IN_PROGRESS status.
     * 
     * @param file The ZIP file to upload
     * @param name The name of the position file
     * @param positionDate The position date
     * @return UploadPositionResponse with position ID and IN_PROGRESS status
     */
    UploadPositionResponse uploadPosition(MultipartFile file, String name, LocalDate positionDate);
    
    /**
     * Retrieve position metadata by position ID.
     * 
     * @param positionId The position file ID
     * @return PositionMetadataResponse with complete metadata
     * @throws RuntimeException if position file not found
     */
    PositionMetadataResponse getPositionMetadata(UUID positionId);
    
    /**
     * List all position files with pagination.
     * 
     * @param pageable Pagination parameters
     * @return Page of PositionMetadataResponse
     */
    Page<PositionMetadataResponse> listPositions(Pageable pageable);
    
    /**
     * Search position files by name.
     * 
     * Returns all matching position files regardless of upload status.
     * 
     * @param name The search term for position file name
     * @param pageable Pagination parameters
     * @return Page of PositionMetadataResponse
     */
    Page<PositionMetadataResponse> searchPositions(String name, Pageable pageable);
    
    /**
     * Get loans from a position file with pagination.
     * 
     * Only available for position files with uploadStatus = COMPLETED or PARTIAL_ERROR.
     * 
     * @param positionId The position file ID
     * @param pageable Pagination parameters
     * @return Page of LoanResponse
     * @throws RuntimeException if position file not found or upload not completed
     */
    Page<LoanResponse> getLoans(UUID positionId, Pageable pageable);
    
    /**
     * Get a specific loan with all related data.
     * 
     * Only available for position files with uploadStatus = COMPLETED or PARTIAL_ERROR.
     * 
     * @param positionId The position file ID
     * @param loanId The loan ID
     * @return LoanResponse with complete loan data
     * @throws RuntimeException if position file or loan not found
     */
    LoanResponse getLoan(UUID positionId, String loanId);
    
    /**
     * Get payment schedules for specified loans.
     * 
     * @param positionId The position file ID
     * @param loanIds List of loan IDs
     * @return List of PaymentScheduleResponse
     */
    List<PaymentScheduleResponse> getPaymentSchedules(UUID positionId, List<String> loanIds);
    
    /**
     * Get custom fields for specified loans.
     * 
     * @param positionId The position file ID
     * @param loanIds List of loan IDs
     * @return Map of loan ID to custom fields
     */
    java.util.Map<String, java.util.Map<String, String>> getCustomFields(UUID positionId, List<String> loanIds);
    
    /**
     * Get rate schedules for specified loans.
     * 
     * @param positionId The position file ID
     * @param loanIds List of loan IDs
     * @return List of RateScheduleResponse
     */
    List<RateScheduleResponse> getRateSchedules(UUID positionId, List<String> loanIds);
    
    /**
     * Update a position file.
     * 
     * Supports two types of updates:
     * 1. Metadata-only update (name/date only) - returns immediately without async processing
     * 2. Full update (new ZIP file) - enqueues for async processing with IN_PROGRESS status
     * 
     * @param positionId The position file ID
     * @param file The new ZIP file (optional for metadata-only updates)
     * @param name The new position file name
     * @param positionDate The new position date
     * @return UploadPositionResponse with status and progress
     * @throws RuntimeException if position file not found or is in use
     */
    UploadPositionResponse updatePosition(UUID positionId, MultipartFile file, String name, LocalDate positionDate);
    
    /**
     * Check if a position file can be updated.
     * 
     * Position files cannot be updated if they are used in model executions.
     * 
     * @param positionId The position file ID
     * @return true if position can be updated, false otherwise
     */
    boolean canUpdatePosition(UUID positionId);
    
    /**
     * Check if a position file can be deleted.
     * 
     * Position files cannot be deleted if they are used in model executions.
     * 
     * @param positionId The position file ID
     * @return true if position can be deleted, false otherwise
     */
    boolean canDeletePosition(UUID positionId);
    
    /**
     * Delete a position file.
     * 
     * Removes all associated data including metadata, loans, and related data.
     * 
     * @param positionId The position file ID
     * @throws RuntimeException if position file not found or is in use
     */
    void deletePosition(UUID positionId);
    
    /**
     * Mark a position file as used in a model execution.
     * 
     * Called by Model Execution Service when a model execution is created.
     * 
     * @param positionId The position file ID
     * @param executionId The execution ID
     * @return MarkAsUsedResponse with confirmation
     */
    MarkAsUsedResponse markAsUsedInExecution(UUID positionId, UUID executionId);
    
    /**
     * Mark a position file as unused in a model execution.
     * 
     * Called by Model Execution Service when all executions using this position are deleted.
     * 
     * @param positionId The position file ID
     * @param executionId The execution ID
     * @return MarkAsUsedResponse with confirmation
     */
    MarkAsUsedResponse markAsUnusedInExecution(UUID positionId, UUID executionId);
    
    /**
     * Validate that a position file is ready for execution.
     * 
     * Throws exception if uploadStatus is IN_PROGRESS or FAILED.
     * 
     * @param positionId The position file ID
     * @throws RuntimeException if position file is not ready
     */
    void validatePositionForExecution(UUID positionId);
    
    /**
     * Retrieve audit logs for a specific position file with pagination.
     * 
     * @param positionId The position file ID
     * @param page The page number (0-based)
     * @param size The page size
     * @return Page of AuditLogResponse
     */
    Page<AuditLogResponse> getAuditLogs(UUID positionId, Integer page, Integer size);
    
    /**
     * Retrieve audit logs for a specific user with pagination.
     * 
     * @param userId The user ID
     * @param page The page number (0-based)
     * @param size The page size
     * @return Page of AuditLogResponse
     */
    Page<AuditLogResponse> getAuditLogsByUser(String userId, Integer page, Integer size);
    
    /**
     * Retrieve audit logs within a date range with pagination.
     * 
     * @param startDate The start date (inclusive)
     * @param endDate The end date (inclusive)
     * @param page The page number (0-based)
     * @param size The page size
     * @return Page of AuditLogResponse
     */
    Page<AuditLogResponse> getAuditLogsByDateRange(java.time.LocalDateTime startDate, 
                                                    java.time.LocalDateTime endDate, 
                                                    Integer page, Integer size);
}
