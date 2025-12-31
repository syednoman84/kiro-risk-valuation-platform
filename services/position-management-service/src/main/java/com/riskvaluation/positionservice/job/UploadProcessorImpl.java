package com.riskvaluation.positionservice.job;

import com.riskvaluation.positionservice.entity.PositionMetadata;
import com.riskvaluation.positionservice.entity.UploadStatus;
import com.riskvaluation.positionservice.entity.ValidationStatus;
import com.riskvaluation.positionservice.queue.UploadQueueMessage;
import com.riskvaluation.positionservice.repository.PositionMetadataRepository;
import com.riskvaluation.positionservice.service.AuditLoggingService;
import com.riskvaluation.positionservice.service.ParsedPositionData;
import com.riskvaluation.positionservice.service.ParsingService;
import com.riskvaluation.positionservice.service.StorageService;
import com.riskvaluation.positionservice.service.ValidationResult;
import com.riskvaluation.positionservice.service.ValidationService;
import com.riskvaluation.positionservice.storage.FileStorageBackend;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipFile;

/**
 * Implementation of UploadProcessor.
 * Handles the actual processing of upload messages.
 * 
 * Orchestrates validation, parsing, and storage of uploaded position files.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UploadProcessorImpl implements UploadProcessor {
    
    private final ValidationService validationService;
    private final ParsingService parsingService;
    private final StorageService storageService;
    private final PositionMetadataRepository positionMetadataRepository;
    private final AuditLoggingService auditLoggingService;
    private final FileStorageBackend fileStorageBackend;
    
    @Override
    public void processUpload(UploadQueueMessage message) throws Exception {
        UUID positionId = message.getPositionId();
        String filePath = message.getFilePath();
        
        log.info("Processing upload for position: {}", positionId);
        
        long startTime = System.currentTimeMillis();
        
        try {
            // Load the temporary file
            File tempFile = new File(filePath);
            if (!tempFile.exists()) {
                throw new IllegalArgumentException("Temporary file not found: " + filePath);
            }
            
            log.debug("Temporary file loaded for position: {}", positionId);
            
            // Update progress to 10%
            updateProgress(positionId, 10);
            
            // Validate ZIP file
            log.debug("Validating ZIP file for position: {}", positionId);
            ValidationResult zipValidation = validationService.validateZipFile(null);
            if (!zipValidation.isValid()) {
                String errorMsg = zipValidation.getErrors().isEmpty() ? "Unknown error" : 
                    zipValidation.getErrors().get(0).getDescription();
                throw new RuntimeException("ZIP file validation failed: " + errorMsg);
            }
            
            // Update progress to 20%
            updateProgress(positionId, 20);
            
            // Validate required CSV files
            log.debug("Validating required CSV files for position: {}", positionId);
            try (ZipFile zipFile = new ZipFile(tempFile)) {
                ValidationResult csvValidation = validationService.validateRequiredCsvFiles(zipFile);
                if (!csvValidation.isValid()) {
                    String errorMsg = csvValidation.getErrors().isEmpty() ? "Unknown error" : 
                        csvValidation.getErrors().get(0).getDescription();
                    throw new RuntimeException("CSV file validation failed: " + errorMsg);
                }
                
                // Update progress to 30%
                updateProgress(positionId, 30);
                
                // Parse CSV files
                log.debug("Parsing CSV files for position: {}", positionId);
                ParsedPositionData parsedData = parsingService.parsePositionFile(zipFile);
                
                // Update progress to 60%
                updateProgress(positionId, 60);
                
                // Store parsed data to database
                log.debug("Storing parsed data for position: {}", positionId);
                
                // For update operations, delete previous data first
                if (message.getIsUpdate() != null && message.getIsUpdate()) {
                    log.debug("Deleting previous data for update operation on position: {}", positionId);
                    storageService.deletePositionData(positionId);
                }
                
                storageService.storePositionMetadata(positionId, message.getFileName(), tempFile.length(), 
                    parsedData.getLoans() != null ? parsedData.getLoans().size() : 0);
                storageService.storeLoans(positionId, parsedData.getLoans());
                storageService.storePaymentSchedules(positionId, parsedData.getPaymentSchedules());
                storageService.storeCustomFields(positionId, parsedData.getCustomFields());
                storageService.storeRateSchedules(positionId, parsedData.getRateSchedules());
                
                // Update progress to 80%
                updateProgress(positionId, 80);
                
                // Determine upload status based on parsing errors
                UploadStatus uploadStatus = parsedData.hasErrors() ? UploadStatus.PARTIAL_ERROR : UploadStatus.COMPLETED;
                ValidationStatus validationStatus = parsedData.hasErrors() ? ValidationStatus.PARTIAL : ValidationStatus.VALID;
                
                // Update position metadata with final status
                PositionMetadata metadata = positionMetadataRepository.findById(positionId)
                    .orElseThrow(() -> new IllegalArgumentException("Position not found: " + positionId));
                
                metadata.setUploadStatus(uploadStatus);
                metadata.setValidationStatus(validationStatus);
                metadata.setUploadProgress(100);
                metadata.setLoanCount(parsedData.getLoans() != null ? parsedData.getLoans().size() : 0);
                metadata.setUpdatedAt(LocalDateTime.now());
                
                positionMetadataRepository.save(metadata);
                
                log.info("Upload processing completed for position: {} with status: {}", positionId, uploadStatus);
                
                // Log successful upload
                long uploadDurationMs = System.currentTimeMillis() - startTime;
                Map<String, Integer> recordCounts = new HashMap<>();
                recordCounts.put("loans", parsedData.getLoans() != null ? parsedData.getLoans().size() : 0);
                recordCounts.put("paymentSchedules", parsedData.getPaymentSchedules() != null ? parsedData.getPaymentSchedules().size() : 0);
                recordCounts.put("customFields", parsedData.getCustomFields() != null ? parsedData.getCustomFields().size() : 0);
                recordCounts.put("rateSchedules", parsedData.getRateSchedules() != null ? parsedData.getRateSchedules().size() : 0);
                
                auditLoggingService.logUpload(
                    positionId,
                    message.getUserId(),
                    message.getUsername(),
                    message.getFileName(),
                    tempFile.length(),
                    parsedData.getLoans() != null ? parsedData.getLoans().size() : 0,
                    uploadDurationMs,
                    validationStatus.toString(),
                    recordCounts,
                    message.getIpAddress()
                );
            }
            
        } catch (Exception e) {
            log.error("Upload processing failed for position: {}", positionId, e);
            
            // Update position metadata with FAILED status
            try {
                PositionMetadata metadata = positionMetadataRepository.findById(positionId)
                    .orElseThrow(() -> new IllegalArgumentException("Position not found: " + positionId));
                
                metadata.setUploadStatus(UploadStatus.FAILED);
                metadata.setValidationStatus(ValidationStatus.INVALID);
                metadata.setUpdatedAt(LocalDateTime.now());
                
                positionMetadataRepository.save(metadata);
                
                // Log failure
                auditLoggingService.logFailure(
                    positionId,
                    message.getUserId(),
                    message.getUsername(),
                    "UPLOAD",
                    e.getMessage(),
                    message.getIpAddress()
                );
            } catch (Exception logError) {
                log.error("Failed to update position metadata for failed upload: {}", positionId, logError);
            }
            
            throw e;
        } finally {
            // Clean up temporary file
            try {
                fileStorageBackend.deleteTemporaryFile(filePath);
                log.debug("Temporary file deleted: {}", filePath);
            } catch (Exception cleanupError) {
                log.warn("Failed to delete temporary file: {}", filePath, cleanupError);
            }
        }
    }
    
    /**
     * Update the upload progress for a position.
     */
    private void updateProgress(UUID positionId, int progress) {
        try {
            PositionMetadata metadata = positionMetadataRepository.findById(positionId)
                .orElseThrow(() -> new IllegalArgumentException("Position not found: " + positionId));
            
            metadata.setUploadProgress(progress);
            metadata.setUpdatedAt(LocalDateTime.now());
            
            positionMetadataRepository.save(metadata);
            
            log.debug("Upload progress updated for position {}: {}%", positionId, progress);
        } catch (Exception e) {
            log.warn("Failed to update upload progress for position {}: {}", positionId, e.getMessage());
        }
    }
}
