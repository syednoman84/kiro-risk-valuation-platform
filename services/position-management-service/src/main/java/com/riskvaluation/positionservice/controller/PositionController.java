package com.riskvaluation.positionservice.controller;

import com.riskvaluation.positionservice.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * REST Controller for Position Management Service.
 * 
 * Provides endpoints for uploading, retrieving, updating, and deleting position files.
 * All endpoints support async processing with progress tracking.
 */
@Slf4j
@RestController
@RequestMapping("/api/positions")
@RequiredArgsConstructor
public class PositionController {
    
    private final PositionService positionService;
    
    /**
     * Upload a new position file asynchronously.
     * 
     * Accepts a ZIP file containing CSV data and initiates async processing.
     * Returns immediately with position ID and IN_PROGRESS status.
     * 
     * @param file The ZIP file to upload
     * @param name The name of the position file
     * @param positionDate The position date
     * @return UploadPositionResponse with position ID and IN_PROGRESS status
     */
    @PreAuthorize("hasRole('ANALYST') or hasRole('ADMIN')")
    @PostMapping("/upload")
    public ResponseEntity<UploadPositionResponse> uploadPosition(
            @RequestParam("file") MultipartFile file,
            @RequestParam("name") String name,
            @RequestParam("positionDate") LocalDate positionDate) {
        
        log.info("Received upload request for position: {}", name);
        
        // Validate input
        if (file == null || file.isEmpty()) {
            log.warn("Upload request received with empty file");
            return ResponseEntity.badRequest().build();
        }
        
        if (name == null || name.trim().isEmpty()) {
            log.warn("Upload request received with empty name");
            return ResponseEntity.badRequest().build();
        }
        
        if (positionDate == null) {
            log.warn("Upload request received with null positionDate");
            return ResponseEntity.badRequest().build();
        }
        
        try {
            UploadPositionResponse response = positionService.uploadPosition(file, name, positionDate);
            log.info("Upload initiated successfully for position: {}", response.getPositionId());
            return ResponseEntity.accepted().body(response);
        } catch (Exception e) {
            log.error("Error uploading position file: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Retrieve position metadata by position ID.
     * 
     * Returns complete metadata including upload status and progress.
     * 
     * @param positionId The position file ID
     * @return PositionMetadataResponse with complete metadata
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/{positionId}")
    public ResponseEntity<PositionMetadataResponse> getPositionMetadata(
            @PathVariable UUID positionId) {
        
        log.info("Received request to get position metadata for: {}", positionId);
        
        try {
            PositionMetadataResponse response = positionService.getPositionMetadata(positionId);
            log.info("Position metadata retrieved successfully for: {}", positionId);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.warn("Position not found: {}", positionId);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Error retrieving position metadata: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * List all position files with pagination.
     * 
     * @param page The page number (0-based)
     * @param size The page size
     * @return Page of PositionMetadataResponse
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<PositionMetadataResponse>> listPositions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("Received request to list positions: page={}, size={}", page, size);
        
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<PositionMetadataResponse> response = positionService.listPositions(pageable);
            log.info("Positions listed successfully: {} total items", response.getTotalElements());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error listing positions: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Search position files by name.
     * 
     * Returns all matching position files regardless of upload status.
     * 
     * @param name The search term for position file name
     * @param page The page number (0-based)
     * @param size The page size
     * @return Page of PositionMetadataResponse
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/search")
    public ResponseEntity<Page<PositionMetadataResponse>> searchPositions(
            @RequestParam("name") String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("Received request to search positions by name: {}", name);
        
        // Validate input
        if (name == null || name.trim().isEmpty()) {
            log.warn("Search request received with empty name");
            return ResponseEntity.badRequest().build();
        }
        
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<PositionMetadataResponse> response = positionService.searchPositions(name, pageable);
            log.info("Positions searched successfully: {} results found", response.getTotalElements());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error searching positions: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Retrieve loans from a position file with pagination.
     * 
     * Only available for position files with uploadStatus = COMPLETED or PARTIAL_ERROR.
     * 
     * @param positionId The position file ID
     * @param page The page number (0-based)
     * @param size The page size
     * @return Page of LoanResponse
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/{positionId}/loans")
    public ResponseEntity<Page<LoanResponse>> getLoans(
            @PathVariable UUID positionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("Received request to get loans for position: {}, page={}, size={}", positionId, page, size);
        
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<LoanResponse> response = positionService.getLoans(positionId, pageable);
            log.info("Loans retrieved successfully for position: {}, {} total items", positionId, response.getTotalElements());
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.warn("Error retrieving loans for position: {}: {}", positionId, e.getMessage());
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.notFound().build();
            }
            if (e.getMessage().contains("not completed")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        } catch (Exception e) {
            log.error("Error retrieving loans for position: {}", positionId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Retrieve a specific loan with all related data.
     * 
     * Only available for position files with uploadStatus = COMPLETED or PARTIAL_ERROR.
     * 
     * @param positionId The position file ID
     * @param loanId The loan ID
     * @return LoanResponse with complete loan data
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/{positionId}/loans/{loanId}")
    public ResponseEntity<LoanResponse> getLoan(
            @PathVariable UUID positionId,
            @PathVariable String loanId) {
        
        log.info("Received request to get loan: {} from position: {}", loanId, positionId);
        
        try {
            LoanResponse response = positionService.getLoan(positionId, loanId);
            log.info("Loan retrieved successfully: {} from position: {}", loanId, positionId);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.warn("Error retrieving loan: {} from position: {}: {}", loanId, positionId, e.getMessage());
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.notFound().build();
            }
            if (e.getMessage().contains("not completed")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        } catch (Exception e) {
            log.error("Error retrieving loan: {} from position: {}", loanId, positionId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Retrieve payment schedules for specified loans.
     * 
     * @param positionId The position file ID
     * @param loanIds Comma-separated list of loan IDs
     * @return List of PaymentScheduleResponse
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/{positionId}/payment-schedules")
    public ResponseEntity<java.util.List<PaymentScheduleResponse>> getPaymentSchedules(
            @PathVariable UUID positionId,
            @RequestParam("loanIds") String loanIds) {
        
        log.info("Received request to get payment schedules for position: {}", positionId);
        
        // Validate input
        if (loanIds == null || loanIds.trim().isEmpty()) {
            log.warn("Payment schedules request received with empty loanIds");
            return ResponseEntity.badRequest().build();
        }
        
        try {
            // Parse comma-separated loan IDs
            java.util.List<String> loanIdList = java.util.Arrays.asList(loanIds.split(","));
            java.util.List<PaymentScheduleResponse> response = positionService.getPaymentSchedules(positionId, loanIdList);
            log.info("Payment schedules retrieved successfully for position: {}, {} schedules found", positionId, response.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error retrieving payment schedules for position: {}", positionId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Retrieve custom fields for specified loans.
     * 
     * @param positionId The position file ID
     * @param loanIds Comma-separated list of loan IDs
     * @return Map of loan ID to custom fields
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/{positionId}/custom-fields")
    public ResponseEntity<java.util.Map<String, java.util.Map<String, String>>> getCustomFields(
            @PathVariable UUID positionId,
            @RequestParam("loanIds") String loanIds) {
        
        log.info("Received request to get custom fields for position: {}", positionId);
        
        // Validate input
        if (loanIds == null || loanIds.trim().isEmpty()) {
            log.warn("Custom fields request received with empty loanIds");
            return ResponseEntity.badRequest().build();
        }
        
        try {
            // Parse comma-separated loan IDs
            java.util.List<String> loanIdList = java.util.Arrays.asList(loanIds.split(","));
            java.util.Map<String, java.util.Map<String, String>> response = positionService.getCustomFields(positionId, loanIdList);
            log.info("Custom fields retrieved successfully for position: {}, {} loans with custom fields", positionId, response.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error retrieving custom fields for position: {}", positionId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Retrieve rate schedules for specified loans.
     * 
     * @param positionId The position file ID
     * @param loanIds Comma-separated list of loan IDs
     * @return List of RateScheduleResponse
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/{positionId}/rate-schedules")
    public ResponseEntity<java.util.List<RateScheduleResponse>> getRateSchedules(
            @PathVariable UUID positionId,
            @RequestParam("loanIds") String loanIds) {
        
        log.info("Received request to get rate schedules for position: {}", positionId);
        
        // Validate input
        if (loanIds == null || loanIds.trim().isEmpty()) {
            log.warn("Rate schedules request received with empty loanIds");
            return ResponseEntity.badRequest().build();
        }
        
        try {
            // Parse comma-separated loan IDs
            java.util.List<String> loanIdList = java.util.Arrays.asList(loanIds.split(","));
            java.util.List<RateScheduleResponse> response = positionService.getRateSchedules(positionId, loanIdList);
            log.info("Rate schedules retrieved successfully for position: {}, {} schedules found", positionId, response.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error retrieving rate schedules for position: {}", positionId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Update a position file.
     * 
     * Supports two types of updates:
     * 1. Metadata-only update (name/date only) - returns immediately without async processing
     * 2. Full update (new ZIP file) - enqueues for async processing with IN_PROGRESS status
     * 
     * Only available for position files that are not used in model executions.
     * 
     * @param positionId The position file ID
     * @param file The new ZIP file (optional for metadata-only updates)
     * @param name The new position file name
     * @param positionDate The new position date
     * @return UploadPositionResponse with status and progress
     */
    @PreAuthorize("hasRole('ANALYST') or hasRole('ADMIN')")
    @PutMapping("/{positionId}")
    public ResponseEntity<?> updatePosition(
            @PathVariable UUID positionId,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam("name") String name,
            @RequestParam("positionDate") LocalDate positionDate) {
        
        log.info("Received update request for position: {}", positionId);
        
        // Validate input
        if (name == null || name.trim().isEmpty()) {
            log.warn("Update request received with empty name");
            return ResponseEntity.badRequest().body(java.util.Map.of(
                "errorCode", "INVALID_INPUT",
                "message", "Position name cannot be empty"
            ));
        }
        
        if (positionDate == null) {
            log.warn("Update request received with null positionDate");
            return ResponseEntity.badRequest().body(java.util.Map.of(
                "errorCode", "INVALID_INPUT",
                "message", "Position date cannot be null"
            ));
        }
        
        try {
            // Check if position can be updated
            if (!positionService.canUpdatePosition(positionId)) {
                log.warn("Update rejected for position {} - position is in use", positionId);
                return ResponseEntity.status(HttpStatus.CONFLICT).body(java.util.Map.of(
                    "errorCode", "POSITION_IN_USE",
                    "message", "Position file is currently used in one or more model executions. Please delete those executions first."
                ));
            }
            
            // Perform update
            UploadPositionResponse response = positionService.updatePosition(positionId, file, name, positionDate);
            log.info("Update initiated successfully for position: {}", positionId);
            
            // Return 202 Accepted for async updates, 200 OK for metadata-only updates
            if (response.getUploadStatus().toString().equals("IN_PROGRESS")) {
                return ResponseEntity.accepted().body(response);
            } else {
                return ResponseEntity.ok(response);
            }
        } catch (RuntimeException e) {
            log.warn("Update validation failed for position: {}: {}", positionId, e.getMessage());
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.notFound().build();
            }
            if (e.getMessage().contains("in use")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(java.util.Map.of(
                    "errorCode", "POSITION_IN_USE",
                    "message", e.getMessage()
                ));
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
                "errorCode", "UPDATE_FAILED",
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            log.error("Error updating position file: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
                "errorCode", "INTERNAL_ERROR",
                "message", "An unexpected error occurred while updating the position file"
            ));
        }
    }
    
    /**
     * Delete a position file.
     * 
     * Removes all associated data including metadata, loans, and related data.
     * Only available for position files that are not used in model executions.
     * 
     * @param positionId The position file ID
     * @return Confirmation response
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{positionId}")
    public ResponseEntity<?> deletePosition(@PathVariable UUID positionId) {
        
        log.info("Received delete request for position: {}", positionId);
        
        try {
            // Check if position can be deleted
            if (!positionService.canDeletePosition(positionId)) {
                log.warn("Delete rejected for position {} - position is in use", positionId);
                return ResponseEntity.status(HttpStatus.CONFLICT).body(java.util.Map.of(
                    "errorCode", "POSITION_IN_USE",
                    "message", "Position file is currently used in one or more model executions. Please delete those executions first."
                ));
            }
            
            // Perform deletion
            positionService.deletePosition(positionId);
            log.info("Position deleted successfully: {}", positionId);
            
            return ResponseEntity.ok(java.util.Map.of(
                "message", "Position file deleted successfully",
                "positionId", positionId
            ));
        } catch (RuntimeException e) {
            log.warn("Delete validation failed for position: {}: {}", positionId, e.getMessage());
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.notFound().build();
            }
            if (e.getMessage().contains("in use")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(java.util.Map.of(
                    "errorCode", "POSITION_IN_USE",
                    "message", e.getMessage()
                ));
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
                "errorCode", "DELETE_FAILED",
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            log.error("Error deleting position file: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
                "errorCode", "INTERNAL_ERROR",
                "message", "An unexpected error occurred while deleting the position file"
            ));
        }
    }
    
    /**
     * Mark a position file as used in a model execution.
     * 
     * Called by Model Execution Service when a model execution is created.
     * Prevents deletion and updates of the position file while it is in use.
     * 
     * @param positionId The position file ID
     * @param request Request containing execution ID
     * @return MarkAsUsedResponse with confirmation
     */
    @PostMapping("/{positionId}/mark-as-used")
    public ResponseEntity<?> markAsUsed(
            @PathVariable UUID positionId,
            @RequestBody MarkAsUsedRequest request) {
        
        log.info("Received request to mark position {} as used in execution: {}", positionId, request.getExecutionId());
        
        // Validate input
        if (request.getExecutionId() == null) {
            log.warn("Mark as used request received with null executionId");
            return ResponseEntity.badRequest().body(java.util.Map.of(
                "errorCode", "INVALID_INPUT",
                "message", "Execution ID cannot be null"
            ));
        }
        
        try {
            MarkAsUsedResponse response = positionService.markAsUsedInExecution(positionId, request.getExecutionId());
            log.info("Position {} marked as used in execution: {}", positionId, request.getExecutionId());
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.warn("Error marking position {} as used: {}", positionId, e.getMessage());
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.notFound().build();
            }
            if (e.getMessage().contains("not completed")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(java.util.Map.of(
                    "errorCode", "POSITION_NOT_READY",
                    "message", e.getMessage()
                ));
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
                "errorCode", "MARK_AS_USED_FAILED",
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            log.error("Error marking position {} as used: {}", positionId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
                "errorCode", "INTERNAL_ERROR",
                "message", "An unexpected error occurred while marking the position as used"
            ));
        }
    }
    
    /**
     * Mark a position file as unused in a model execution.
     * 
     * Called by Model Execution Service when all executions using this position are deleted.
     * Allows deletion and updates of the position file if no other executions reference it.
     * 
     * @param positionId The position file ID
     * @param request Request containing execution ID
     * @return MarkAsUsedResponse with confirmation
     */
    @PostMapping("/{positionId}/mark-as-unused")
    public ResponseEntity<?> markAsUnused(
            @PathVariable UUID positionId,
            @RequestBody MarkAsUnusedRequest request) {
        
        log.info("Received request to mark position {} as unused in execution: {}", positionId, request.getExecutionId());
        
        // Validate input
        if (request.getExecutionId() == null) {
            log.warn("Mark as unused request received with null executionId");
            return ResponseEntity.badRequest().body(java.util.Map.of(
                "errorCode", "INVALID_INPUT",
                "message", "Execution ID cannot be null"
            ));
        }
        
        try {
            MarkAsUsedResponse response = positionService.markAsUnusedInExecution(positionId, request.getExecutionId());
            log.info("Position {} marked as unused in execution: {}", positionId, request.getExecutionId());
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.warn("Error marking position {} as unused: {}", positionId, e.getMessage());
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
                "errorCode", "MARK_AS_UNUSED_FAILED",
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            log.error("Error marking position {} as unused: {}", positionId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(java.util.Map.of(
                "errorCode", "INTERNAL_ERROR",
                "message", "An unexpected error occurred while marking the position as unused"
            ));
        }
    }
    
    /**
     * Retrieve audit logs for a specific position file.
     * 
     * Returns all audit log entries associated with the position file with pagination support.
     * 
     * @param positionId The position file ID
     * @param page The page number (0-based)
     * @param size The page size
     * @return Page of AuditLogResponse
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/{positionId}/audit-logs")
    public ResponseEntity<Page<AuditLogResponse>> getPositionAuditLogs(
            @PathVariable UUID positionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("Received request to get audit logs for position: {}, page={}, size={}", positionId, page, size);
        
        try {
            Page<AuditLogResponse> response = positionService.getAuditLogs(positionId, page, size);
            log.info("Audit logs retrieved successfully for position: {}, {} total items", positionId, response.getTotalElements());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error retrieving audit logs for position: {}", positionId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Retrieve audit logs for a specific user.
     * 
     * Returns all audit log entries created by the specified user with pagination support.
     * 
     * @param userId The user ID
     * @param page The page number (0-based)
     * @param size The page size
     * @return Page of AuditLogResponse
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/audit-logs/user/{userId}")
    public ResponseEntity<Page<AuditLogResponse>> getUserAuditLogs(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("Received request to get audit logs for user: {}, page={}, size={}", userId, page, size);
        
        // Validate input
        if (userId == null || userId.trim().isEmpty()) {
            log.warn("User audit logs request received with empty userId");
            return ResponseEntity.badRequest().build();
        }
        
        try {
            Page<AuditLogResponse> response = positionService.getAuditLogsByUser(userId, page, size);
            log.info("Audit logs retrieved successfully for user: {}, {} total items", userId, response.getTotalElements());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error retrieving audit logs for user: {}", userId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Retrieve audit logs within a date range.
     * 
     * Returns all audit log entries created between the specified dates with pagination support.
     * Date format: yyyy-MM-dd'T'HH:mm:ss (ISO 8601)
     * 
     * @param startDate The start date (inclusive)
     * @param endDate The end date (inclusive)
     * @param page The page number (0-based)
     * @param size The page size
     * @return Page of AuditLogResponse
     */
    @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
    @GetMapping("/audit-logs/date-range")
    public ResponseEntity<Page<AuditLogResponse>> getAuditLogsByDateRange(
            @RequestParam("startDate") String startDate,
            @RequestParam("endDate") String endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("Received request to get audit logs by date range: {} to {}, page={}, size={}", startDate, endDate, page, size);
        
        // Validate input
        if (startDate == null || startDate.trim().isEmpty()) {
            log.warn("Date range audit logs request received with empty startDate");
            return ResponseEntity.badRequest().body(null);
        }
        
        if (endDate == null || endDate.trim().isEmpty()) {
            log.warn("Date range audit logs request received with empty endDate");
            return ResponseEntity.badRequest().body(null);
        }
        
        try {
            // Parse dates from ISO 8601 format
            DateTimeFormatter formatter = DateTimeFormatter.ISO_DATE_TIME;
            LocalDateTime parsedStartDate = LocalDateTime.parse(startDate, formatter);
            LocalDateTime parsedEndDate = LocalDateTime.parse(endDate, formatter);
            
            // Validate date range
            if (parsedStartDate.isAfter(parsedEndDate)) {
                log.warn("Date range audit logs request received with startDate after endDate");
                return ResponseEntity.badRequest().body(null);
            }
            
            Page<AuditLogResponse> response = positionService.getAuditLogsByDateRange(parsedStartDate, parsedEndDate, page, size);
            log.info("Audit logs retrieved successfully for date range: {} to {}, {} total items", startDate, endDate, response.getTotalElements());
            return ResponseEntity.ok(response);
        } catch (java.time.format.DateTimeParseException e) {
            log.warn("Invalid date format in audit logs request: {}", e.getMessage());
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            log.error("Error retrieving audit logs by date range: {} to {}", startDate, endDate, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
