package com.riskvaluation.positionservice.service;

import com.riskvaluation.positionservice.entity.*;
import com.riskvaluation.positionservice.queue.UploadQueueMessage;
import com.riskvaluation.positionservice.queue.UploadQueueProvider;
import com.riskvaluation.positionservice.repository.*;
import com.riskvaluation.positionservice.security.UserContextExtractor;
import com.riskvaluation.positionservice.storage.FileStorageBackend;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementation of PositionService.
 * 
 * Orchestrates the complete lifecycle of position files including upload,
 * validation, parsing, storage, retrieval, and deletion.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PositionServiceImpl implements PositionService {
    
    private final PositionMetadataRepository positionMetadataRepository;
    private final LoanRepository loanRepository;
    private final PaymentScheduleRepository paymentScheduleRepository;
    private final CustomFieldRepository customFieldRepository;
    private final RateScheduleRepository rateScheduleRepository;
    private final PositionExecutionMappingRepository positionExecutionMappingRepository;
    private final UploadQueueProvider uploadQueueProvider;
    private final FileStorageBackend fileStorageBackend;
    private final UserContextExtractor userContextExtractor;
    private final AuditLoggingService auditLoggingService;
    private final StorageService storageService;
    
    @Override
    public UploadPositionResponse uploadPosition(MultipartFile file, String name, LocalDate positionDate) {
        log.info("Starting upload for position file: {}", name);
        
        // Generate position ID
        UUID positionId = UUID.randomUUID();
        
        try {
            // Extract user context
            UserContextExtractor.UserContext userContext = userContextExtractor.getCurrentUserContext();
            
            // Create position metadata with IN_PROGRESS status
            PositionMetadata metadata = PositionMetadata.builder()
                .positionId(positionId)
                .name(name)
                .uploadTimestamp(LocalDateTime.now())
                .fileSize(file.getSize())
                .loanCount(0)  // Will be updated during processing
                .usedInExecution(false)
                .validationStatus(ValidationStatus.VALID)  // Will be updated during processing
                .uploadStatus(UploadStatus.IN_PROGRESS)
                .uploadProgress(0)
                .positionDate(positionDate)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
            
            // Save metadata to database
            positionMetadataRepository.save(metadata);
            log.info("Position metadata created with ID: {}", positionId);
            
            // Store file temporarily
            String filePath = fileStorageBackend.storeTemporaryFile(positionId.toString(), file);
            log.info("Temporary file stored at: {}", filePath);
            
            // Create upload queue message
            UploadQueueMessage queueMessage = UploadQueueMessage.builder()
                .positionId(positionId)
                .fileName(file.getOriginalFilename())
                .filePath(filePath)
                .userId(userContext.getUserId())
                .username(userContext.getUsername())
                .ipAddress(userContext.getIpAddress())
                .build();
            
            // Enqueue for async processing
            uploadQueueProvider.enqueue(queueMessage);
            log.info("Upload enqueued for position: {}", positionId);
            
            // Log upload initiation
            auditLoggingService.logUpload(
                positionId,
                userContext.getUserId(),
                userContext.getUsername(),
                file.getOriginalFilename(),
                file.getSize(),
                0,  // Loan count not yet known
                0L,  // Duration not yet known
                ValidationStatus.VALID.toString(),
                null,  // Record counts not yet known
                userContext.getIpAddress()
            );
            
            // Return response with IN_PROGRESS status
            return UploadPositionResponse.builder()
                .positionId(positionId)
                .uploadStatus(UploadStatus.IN_PROGRESS)
                .uploadProgress(0)
                .message("Upload initiated. Processing in background.")
                .build();
            
        } catch (Exception e) {
            log.error("Failed to upload position file for position: {}", positionId, e);
            
            // Clean up metadata if upload fails
            try {
                positionMetadataRepository.deleteById(positionId);
            } catch (Exception cleanupError) {
                log.error("Failed to clean up metadata for position: {}", positionId, cleanupError);
            }
            
            throw new RuntimeException("Failed to upload position file: " + e.getMessage(), e);
        }
    }
    
    @Override
    @Cacheable(value = "positionMetadata", key = "#positionId")
    public PositionMetadataResponse getPositionMetadata(UUID positionId) {
        log.info("Retrieving position metadata for position: {}", positionId);
        
        PositionMetadata metadata = positionMetadataRepository.findById(positionId)
            .orElseThrow(() -> new RuntimeException("Position file not found: " + positionId));
        
        return mapToPositionMetadataResponse(metadata);
    }
    
    @Override
    public Page<PositionMetadataResponse> listPositions(Pageable pageable) {
        log.info("Listing all positions with pagination: page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());
        
        Page<PositionMetadata> page = positionMetadataRepository.findAll(pageable);
        return page.map(this::mapToPositionMetadataResponse);
    }
    
    @Override
    public Page<PositionMetadataResponse> searchPositions(String name, Pageable pageable) {
        log.info("Searching positions by name: {}", name);
        
        Page<PositionMetadata> page = positionMetadataRepository.findByNameContainingIgnoreCase(name, pageable);
        return page.map(this::mapToPositionMetadataResponse);
    }
    
    @Override
    public Page<LoanResponse> getLoans(UUID positionId, Pageable pageable) {
        log.info("Retrieving loans for position: {}", positionId);
        
        PositionMetadata metadata = positionMetadataRepository.findById(positionId)
            .orElseThrow(() -> new RuntimeException("Position file not found: " + positionId));
        
        // Check if upload is completed
        if (metadata.getUploadStatus() != UploadStatus.COMPLETED && 
            metadata.getUploadStatus() != UploadStatus.PARTIAL_ERROR) {
            throw new RuntimeException("Position file upload not completed. Current status: " + metadata.getUploadStatus());
        }
        
        Page<Loan> page = loanRepository.findByPositionPositionId(positionId, pageable);
        return page.map(this::mapToLoanResponse);
    }
    
    @Override
    public LoanResponse getLoan(UUID positionId, String loanId) {
        log.info("Retrieving loan: {} from position: {}", loanId, positionId);
        
        PositionMetadata metadata = positionMetadataRepository.findById(positionId)
            .orElseThrow(() -> new RuntimeException("Position file not found: " + positionId));
        
        // Check if upload is completed
        if (metadata.getUploadStatus() != UploadStatus.COMPLETED && 
            metadata.getUploadStatus() != UploadStatus.PARTIAL_ERROR) {
            throw new RuntimeException("Position file upload not completed. Current status: " + metadata.getUploadStatus());
        }
        
        Loan loan = loanRepository.findByLoanIdAndPositionPositionId(loanId, positionId);
        if (loan == null) {
            throw new RuntimeException("Loan not found: " + loanId);
        }
        
        return mapToLoanResponse(loan);
    }
    
    @Override
    public List<PaymentScheduleResponse> getPaymentSchedules(UUID positionId, List<String> loanIds) {
        log.info("Retrieving payment schedules for {} loans in position: {}", loanIds.size(), positionId);
        
        List<PaymentSchedule> schedules = paymentScheduleRepository.findByLoanLoanIdIn(loanIds);
        return schedules.stream()
            .map(this::mapToPaymentScheduleResponse)
            .collect(Collectors.toList());
    }
    
    @Override
    public Map<String, Map<String, String>> getCustomFields(UUID positionId, List<String> loanIds) {
        log.info("Retrieving custom fields for {} loans in position: {}", loanIds.size(), positionId);
        
        List<CustomField> customFields = customFieldRepository.findByLoanLoanIdIn(loanIds);
        
        Map<String, Map<String, String>> result = new HashMap<>();
        for (CustomField field : customFields) {
            String loanId = field.getLoan().getLoanId();
            result.computeIfAbsent(loanId, k -> new HashMap<>())
                .put(field.getFieldName(), field.getFieldValue());
        }
        
        return result;
    }
    
    @Override
    public List<RateScheduleResponse> getRateSchedules(UUID positionId, List<String> loanIds) {
        log.info("Retrieving rate schedules for {} loans in position: {}", loanIds.size(), positionId);
        
        List<RateSchedule> schedules = rateScheduleRepository.findByLoanLoanIdIn(loanIds);
        return schedules.stream()
            .map(this::mapToRateScheduleResponse)
            .collect(Collectors.toList());
    }
    
    /**
     * Map PositionMetadata entity to PositionMetadataResponse DTO.
     */
    private PositionMetadataResponse mapToPositionMetadataResponse(PositionMetadata metadata) {
        Map<String, Integer> recordCounts = new HashMap<>();
        if (metadata.getLoans() != null) {
            recordCounts.put("loans", metadata.getLoans().size());
            
            // Count payment schedules
            int paymentScheduleCount = metadata.getLoans().stream()
                .mapToInt(loan -> loan.getPaymentSchedules() != null ? loan.getPaymentSchedules().size() : 0)
                .sum();
            recordCounts.put("paymentSchedules", paymentScheduleCount);
            
            // Count custom fields
            int customFieldCount = metadata.getLoans().stream()
                .mapToInt(loan -> loan.getCustomFields() != null ? loan.getCustomFields().size() : 0)
                .sum();
            recordCounts.put("customFields", customFieldCount);
            
            // Count rate schedules
            int rateScheduleCount = metadata.getLoans().stream()
                .mapToInt(loan -> loan.getRateSchedules() != null ? loan.getRateSchedules().size() : 0)
                .sum();
            recordCounts.put("rateSchedules", rateScheduleCount);
        }
        
        List<ValidationErrorResponse> validationErrors = new ArrayList<>();
        if (metadata.getValidationErrors() != null) {
            validationErrors = metadata.getValidationErrors().stream()
                .map(this::mapToValidationErrorResponse)
                .collect(Collectors.toList());
        }
        
        return PositionMetadataResponse.builder()
            .positionId(metadata.getPositionId())
            .name(metadata.getName())
            .uploadTimestamp(metadata.getUploadTimestamp())
            .fileSize(metadata.getFileSize())
            .loanCount(metadata.getLoanCount())
            .usedInExecution(metadata.getUsedInExecution())
            .validationStatus(metadata.getValidationStatus())
            .uploadStatus(metadata.getUploadStatus())
            .uploadProgress(metadata.getUploadProgress())
            .positionDate(metadata.getPositionDate())
            .recordCounts(recordCounts)
            .validationErrors(validationErrors)
            .build();
    }
    
    /**
     * Map Loan entity to LoanResponse DTO.
     */
    private LoanResponse mapToLoanResponse(Loan loan) {
        Map<String, String> customFieldsMap = new HashMap<>();
        if (loan.getCustomFields() != null) {
            customFieldsMap = loan.getCustomFields().stream()
                .collect(Collectors.toMap(CustomField::getFieldName, CustomField::getFieldValue));
        }
        
        List<PaymentScheduleResponse> paymentSchedules = new ArrayList<>();
        if (loan.getPaymentSchedules() != null) {
            paymentSchedules = loan.getPaymentSchedules().stream()
                .map(this::mapToPaymentScheduleResponse)
                .collect(Collectors.toList());
        }
        
        List<RateScheduleResponse> rateSchedules = new ArrayList<>();
        if (loan.getRateSchedules() != null) {
            rateSchedules = loan.getRateSchedules().stream()
                .map(this::mapToRateScheduleResponse)
                .collect(Collectors.toList());
        }
        
        return LoanResponse.builder()
            .loanId(loan.getLoanId())
            .positionDate(loan.getPositionDate())
            .currentLoanBalance(loan.getCurrentLoanBalance())
            .originalLoanBalance(loan.getOriginalLoanBalance())
            .term(loan.getTerm())
            .maturityDate(loan.getMaturityDate())
            .interestRate(loan.getInterestRate())
            .paymentSchedules(paymentSchedules)
            .customFields(customFieldsMap)
            .rateSchedules(rateSchedules)
            .build();
    }
    
    /**
     * Map PaymentSchedule entity to PaymentScheduleResponse DTO.
     */
    private PaymentScheduleResponse mapToPaymentScheduleResponse(PaymentSchedule schedule) {
        return PaymentScheduleResponse.builder()
            .paymentScheduleId(schedule.getPaymentScheduleId())
            .positionDate(schedule.getPositionDate())
            .startDate(schedule.getStartDate())
            .endDate(schedule.getEndDate())
            .interestRate(schedule.getInterestRate())
            .frequency(schedule.getFrequency())
            .paymentType(schedule.getPaymentType())
            .numPayments(schedule.getNumPayments())
            .amount(schedule.getAmount())
            .build();
    }
    
    /**
     * Map RateSchedule entity to RateScheduleResponse DTO.
     */
    private RateScheduleResponse mapToRateScheduleResponse(RateSchedule schedule) {
        return RateScheduleResponse.builder()
            .rateScheduleId(schedule.getRateScheduleId())
            .positionDate(schedule.getPositionDate())
            .term(schedule.getTerm())
            .initialFixedRatePeriod(schedule.getInitialFixedRatePeriod())
            .initialInterestRate(schedule.getInitialInterestRate())
            .index(schedule.getIndex())
            .margin(schedule.getMargin())
            .rateCap(schedule.getRateCap())
            .adjustmentFrequency(schedule.getAdjustmentFrequency())
            .build();
    }
    
    /**
     * Map ValidationError entity to ValidationErrorResponse DTO.
     */
    private ValidationErrorResponse mapToValidationErrorResponse(ValidationError error) {
        return ValidationErrorResponse.builder()
            .rowNumber(error.getRowNumber())
            .columnName(error.getColumnName())
            .errorMessage(error.getErrorMessage())
            .csvFile(error.getCsvFile())
            .build();
    }
    
    @Override
    @CacheEvict(value = "positionMetadata", key = "#positionId")
    public UploadPositionResponse updatePosition(UUID positionId, MultipartFile file, String name, LocalDate positionDate) {
        log.info("Starting update for position: {}", positionId);
        
        try {
            // Verify position exists
            PositionMetadata metadata = positionMetadataRepository.findById(positionId)
                .orElseThrow(() -> new RuntimeException("Position file not found: " + positionId));
            
            // Check if position can be updated
            if (!canUpdatePosition(positionId)) {
                throw new RuntimeException("Position file is currently used in one or more model executions. Please delete those executions first.");
            }
            
            // Extract user context
            UserContextExtractor.UserContext userContext = userContextExtractor.getCurrentUserContext();
            
            // Check if this is a metadata-only update (no file provided)
            if (file == null || file.isEmpty()) {
                log.info("Performing metadata-only update for position: {}", positionId);
                
                // Update metadata directly without async processing
                metadata.setName(name);
                metadata.setPositionDate(positionDate);
                metadata.setUpdatedAt(LocalDateTime.now());
                positionMetadataRepository.save(metadata);
                
                log.info("Metadata-only update completed for position: {}", positionId);
                
                // Log the update
                auditLoggingService.logUpdate(
                    positionId,
                    userContext.getUserId(),
                    userContext.getUsername(),
                    metadata.getName(),
                    name,
                    metadata.getFileSize(),
                    metadata.getLoanCount(),
                    0L,  // No processing time for metadata-only update
                    metadata.getValidationStatus().toString(),
                    userContext.getIpAddress()
                );
                
                // Return success response immediately
                return UploadPositionResponse.builder()
                    .positionId(positionId)
                    .uploadStatus(UploadStatus.COMPLETED)
                    .uploadProgress(100)
                    .message("Metadata updated successfully.")
                    .build();
            }
            
            // Full update with new file - set to IN_PROGRESS and enqueue for async processing
            log.info("Performing full update with new file for position: {}", positionId);
            
            String previousFileName = metadata.getName();
            
            // Update metadata to IN_PROGRESS
            metadata.setName(name);
            metadata.setPositionDate(positionDate);
            metadata.setUploadStatus(UploadStatus.IN_PROGRESS);
            metadata.setUploadProgress(0);
            metadata.setUpdatedAt(LocalDateTime.now());
            positionMetadataRepository.save(metadata);
            
            // Store file temporarily
            String filePath = fileStorageBackend.storeTemporaryFile(positionId.toString(), file);
            log.info("Temporary file stored at: {} for update", filePath);
            
            // Create upload queue message for update
            UploadQueueMessage queueMessage = UploadQueueMessage.builder()
                .positionId(positionId)
                .fileName(file.getOriginalFilename())
                .filePath(filePath)
                .userId(userContext.getUserId())
                .username(userContext.getUsername())
                .ipAddress(userContext.getIpAddress())
                .isUpdate(true)  // Mark as update operation
                .build();
            
            // Enqueue for async processing
            uploadQueueProvider.enqueue(queueMessage);
            log.info("Update enqueued for position: {}", positionId);
            
            // Log the update initiation
            auditLoggingService.logUpdate(
                positionId,
                userContext.getUserId(),
                userContext.getUsername(),
                previousFileName,
                file.getOriginalFilename(),
                file.getSize(),
                0,  // Loan count not yet known
                0L,  // Duration not yet known
                ValidationStatus.VALID.toString(),
                userContext.getIpAddress()
            );
            
            // Return response with IN_PROGRESS status
            return UploadPositionResponse.builder()
                .positionId(positionId)
                .uploadStatus(UploadStatus.IN_PROGRESS)
                .uploadProgress(0)
                .message("Update initiated. Processing in background.")
                .build();
            
        } catch (Exception e) {
            log.error("Failed to update position file for position: {}", positionId, e);
            throw new RuntimeException("Failed to update position file: " + e.getMessage(), e);
        }
    }
    
    @Override
    public boolean canUpdatePosition(UUID positionId) {
        log.debug("Checking if position can be updated: {}", positionId);
        
        // Check if position is used in any execution
        boolean isInUse = positionExecutionMappingRepository.existsByPositionPositionId(positionId);
        
        log.debug("Position {} can be updated: {}", positionId, !isInUse);
        return !isInUse;
    }
    
    @Override
    public boolean canDeletePosition(UUID positionId) {
        log.debug("Checking if position can be deleted: {}", positionId);
        
        // Check if position is used in any execution
        boolean isInUse = positionExecutionMappingRepository.existsByPositionPositionId(positionId);
        
        log.debug("Position {} can be deleted: {}", positionId, !isInUse);
        return !isInUse;
    }
    
    @Override
    @CacheEvict(value = "positionMetadata", key = "#positionId")
    public void deletePosition(UUID positionId) {
        log.info("Starting deletion for position: {}", positionId);
        
        try {
            // Verify position exists
            PositionMetadata metadata = positionMetadataRepository.findById(positionId)
                .orElseThrow(() -> new RuntimeException("Position file not found: " + positionId));
            
            // Check if position can be deleted
            if (!canDeletePosition(positionId)) {
                throw new RuntimeException("Position file is currently used in one or more model executions. Please delete those executions first.");
            }
            
            // Extract user context
            UserContextExtractor.UserContext userContext = userContextExtractor.getCurrentUserContext();
            
            // Store information for audit log before deletion
            String fileName = metadata.getName();
            Long fileSize = metadata.getFileSize();
            Integer loanCount = metadata.getLoanCount();
            
            // Delete all position data via StorageService
            storageService.deletePositionData(positionId);
            log.info("Position data deleted for position: {}", positionId);
            
            // Log the deletion
            auditLoggingService.logDelete(
                positionId,
                userContext.getUserId(),
                userContext.getUsername(),
                fileName,
                fileSize,
                loanCount,
                "User initiated deletion",
                userContext.getIpAddress()
            );
            
            log.info("Position deletion completed for position: {}", positionId);
            
        } catch (Exception e) {
            log.error("Failed to delete position file for position: {}", positionId, e);
            throw new RuntimeException("Failed to delete position file: " + e.getMessage(), e);
        }
    }
    
    @Override
    public MarkAsUsedResponse markAsUsedInExecution(UUID positionId, UUID executionId) {
        log.info("Marking position {} as used in execution: {}", positionId, executionId);
        
        try {
            // Verify position exists
            PositionMetadata metadata = positionMetadataRepository.findById(positionId)
                .orElseThrow(() -> new RuntimeException("Position file not found: " + positionId));
            
            // Extract user context
            UserContextExtractor.UserContext userContext = userContextExtractor.getCurrentUserContext();
            
            // Check if mapping already exists
            if (positionExecutionMappingRepository.findByPositionPositionIdAndExecutionId(positionId, executionId).isPresent()) {
                log.warn("Position {} is already marked as used in execution: {}", positionId, executionId);
                return MarkAsUsedResponse.builder()
                    .positionId(positionId)
                    .usedInExecution(true)
                    .message("Position file is already marked as used in this execution.")
                    .build();
            }
            
            // Create new mapping
            PositionExecutionMapping mapping = PositionExecutionMapping.builder()
                .position(metadata)
                .executionId(executionId)
                .createdAt(LocalDateTime.now())
                .build();
            
            positionExecutionMappingRepository.save(mapping);
            log.info("Position {} marked as used in execution: {}", positionId, executionId);
            
            // Update metadata flag if this is the first execution
            if (positionExecutionMappingRepository.countByPositionPositionId(positionId) == 1) {
                metadata.setUsedInExecution(true);
                positionMetadataRepository.save(metadata);
            }
            
            // Log the action
            auditLoggingService.logMarkAsUsed(
                positionId,
                userContext.getUserId(),
                userContext.getUsername(),
                executionId,
                executionId.toString(),  // Execution name not available here
                userContext.getIpAddress()
            );
            
            return MarkAsUsedResponse.builder()
                .positionId(positionId)
                .usedInExecution(true)
                .message("Position file marked as used in execution.")
                .build();
            
        } catch (Exception e) {
            log.error("Failed to mark position {} as used in execution: {}", positionId, executionId, e);
            throw new RuntimeException("Failed to mark position as used: " + e.getMessage(), e);
        }
    }
    
    @Override
    public MarkAsUsedResponse markAsUnusedInExecution(UUID positionId, UUID executionId) {
        log.info("Marking position {} as unused in execution: {}", positionId, executionId);
        
        try {
            // Verify position exists
            PositionMetadata metadata = positionMetadataRepository.findById(positionId)
                .orElseThrow(() -> new RuntimeException("Position file not found: " + positionId));
            
            // Extract user context
            UserContextExtractor.UserContext userContext = userContextExtractor.getCurrentUserContext();
            
            // Find and delete the mapping
            var mapping = positionExecutionMappingRepository.findByPositionPositionIdAndExecutionId(positionId, executionId);
            if (mapping.isEmpty()) {
                log.warn("Position {} is not marked as used in execution: {}", positionId, executionId);
                return MarkAsUsedResponse.builder()
                    .positionId(positionId)
                    .usedInExecution(false)
                    .message("Position file is not marked as used in this execution.")
                    .build();
            }
            
            positionExecutionMappingRepository.delete(mapping.get());
            log.info("Position {} marked as unused in execution: {}", positionId, executionId);
            
            // Update metadata flag if no more executions use this position
            if (!positionExecutionMappingRepository.existsByPositionPositionId(positionId)) {
                metadata.setUsedInExecution(false);
                positionMetadataRepository.save(metadata);
            }
            
            // Log the action
            auditLoggingService.logMarkAsUnused(
                positionId,
                userContext.getUserId(),
                userContext.getUsername(),
                executionId,
                executionId.toString(),  // Execution name not available here
                userContext.getIpAddress()
            );
            
            return MarkAsUsedResponse.builder()
                .positionId(positionId)
                .usedInExecution(positionExecutionMappingRepository.existsByPositionPositionId(positionId))
                .message("Position file marked as unused in execution.")
                .build();
            
        } catch (Exception e) {
            log.error("Failed to mark position {} as unused in execution: {}", positionId, executionId, e);
            throw new RuntimeException("Failed to mark position as unused: " + e.getMessage(), e);
        }
    }
    
    @Override
    public void validatePositionForExecution(UUID positionId) {
        log.debug("Validating position for execution: {}", positionId);
        
        PositionMetadata metadata = positionMetadataRepository.findById(positionId)
            .orElseThrow(() -> new RuntimeException("Position file not found: " + positionId));
        
        // Check if upload is in progress or failed
        if (metadata.getUploadStatus() == UploadStatus.IN_PROGRESS) {
            throw new RuntimeException("Position file upload is still in progress. Please wait for completion.");
        }
        
        if (metadata.getUploadStatus() == UploadStatus.FAILED) {
            throw new RuntimeException("Position file upload failed. Please upload a valid position file.");
        }
        
        log.debug("Position {} is valid for execution", positionId);
    }
    
    @Override
    public Page<AuditLogResponse> getAuditLogs(UUID positionId, Integer page, Integer size) {
        log.info("Retrieving audit logs for position: {}, page={}, size={}", positionId, page, size);
        
        try {
            // Verify position exists
            positionMetadataRepository.findById(positionId)
                .orElseThrow(() -> new RuntimeException("Position file not found: " + positionId));
            
            // Delegate to audit logging service
            Page<AuditLogResponse> auditLogs = auditLoggingService.getAuditLogs(positionId, page, size);
            log.info("Retrieved {} audit logs for position: {}", auditLogs.getTotalElements(), positionId);
            
            return auditLogs;
        } catch (Exception e) {
            log.error("Failed to retrieve audit logs for position: {}", positionId, e);
            throw new RuntimeException("Failed to retrieve audit logs: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Page<AuditLogResponse> getAuditLogsByUser(String userId, Integer page, Integer size) {
        log.info("Retrieving audit logs for user: {}, page={}, size={}", userId, page, size);
        
        try {
            // Delegate to audit logging service
            Page<AuditLogResponse> auditLogs = auditLoggingService.getAuditLogsByUser(userId, page, size);
            log.info("Retrieved {} audit logs for user: {}", auditLogs.getTotalElements(), userId);
            
            return auditLogs;
        } catch (Exception e) {
            log.error("Failed to retrieve audit logs for user: {}", userId, e);
            throw new RuntimeException("Failed to retrieve audit logs: " + e.getMessage(), e);
        }
    }
    
    @Override
    public Page<AuditLogResponse> getAuditLogsByDateRange(LocalDateTime startDate, LocalDateTime endDate, Integer page, Integer size) {
        log.info("Retrieving audit logs for date range: {} to {}, page={}, size={}", startDate, endDate, page, size);
        
        try {
            // Validate date range
            if (startDate.isAfter(endDate)) {
                throw new RuntimeException("Start date cannot be after end date");
            }
            
            // Delegate to audit logging service
            Page<AuditLogResponse> auditLogs = auditLoggingService.getAuditLogsByDateRange(startDate, endDate, page, size);
            log.info("Retrieved {} audit logs for date range: {} to {}", auditLogs.getTotalElements(), startDate, endDate);
            
            return auditLogs;
        } catch (Exception e) {
            log.error("Failed to retrieve audit logs for date range: {} to {}", startDate, endDate, e);
            throw new RuntimeException("Failed to retrieve audit logs: " + e.getMessage(), e);
        }
    }
}
