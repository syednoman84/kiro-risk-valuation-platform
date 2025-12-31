package com.riskvaluation.positionservice.service;

import com.riskvaluation.positionservice.entity.*;
import com.riskvaluation.positionservice.repository.*;
import com.riskvaluation.positionservice.storage.FileStorageBackend;
import com.riskvaluation.positionservice.storage.StorageException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementation of StorageService.
 * 
 * Handles persistence of position file data to the database and file storage.
 * Uses Spring transactions to ensure data consistency across multiple operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {
    
    private final PositionMetadataRepository positionMetadataRepository;
    private final LoanRepository loanRepository;
    private final PaymentScheduleRepository paymentScheduleRepository;
    private final CustomFieldRepository customFieldRepository;
    private final RateScheduleRepository rateScheduleRepository;
    private final ValidationErrorRepository validationErrorRepository;
    private final FileStorageBackend fileStorageBackend;
    
    @Value("${storage.keep-original-files:false}")
    private boolean keepOriginalFiles;
    
    /**
     * Store position metadata to the database.
     * 
     * @param positionId The position file ID
     * @param name The position file name
     * @param fileSize The size of the uploaded file in bytes
     * @param loanCount The total number of loans in the position file
     */
    @Override
    @Transactional
    public void storePositionMetadata(UUID positionId, String name, Long fileSize, Integer loanCount) {
        log.debug("Storing position metadata for position ID: {}", positionId);
        
        PositionMetadata metadata = PositionMetadata.builder()
            .positionId(positionId)
            .name(name)
            .fileSize(fileSize)
            .loanCount(loanCount)
            .uploadTimestamp(LocalDateTime.now())
            .usedInExecution(false)
            .validationStatus(ValidationStatus.VALID)
            .uploadStatus(UploadStatus.IN_PROGRESS)
            .uploadProgress(0)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        positionMetadataRepository.save(metadata);
        log.info("Position metadata stored successfully for position ID: {}", positionId);
    }
    
    /**
     * Store loans to the database in batch.
     * Uses batch processing to optimize large inserts.
     * 
     * @param positionId The position file ID
     * @param loans The list of loan records to store
     */
    @Override
    @Transactional
    public void storeLoans(UUID positionId, List<LoanRecord> loans) {
        if (loans == null || loans.isEmpty()) {
            log.debug("No loans to store for position ID: {}", positionId);
            return;
        }
        
        log.debug("Storing {} loans for position ID: {}", loans.size(), positionId);
        
        PositionMetadata position = positionMetadataRepository.findById(positionId)
            .orElseThrow(() -> new IllegalArgumentException("Position not found: " + positionId));
        
        // Filter out records with errors and convert to entities
        List<Loan> loanEntities = loans.stream()
            .filter(record -> !record.hasErrors())
            .map(record -> Loan.builder()
                .loanId(record.getLoanId())
                .position(position)
                .positionDate(record.getPositionDate())
                .currentLoanBalance(record.getCurrentLoanBalance())
                .originalLoanBalance(record.getOriginalLoanBalance())
                .term(record.getTerm())
                .maturityDate(record.getMaturityDate())
                .interestRate(record.getInterestRate())
                .createdAt(LocalDateTime.now())
                .build())
            .collect(Collectors.toList());
        
        // Batch insert with configurable batch size (default 20 from application.yml)
        int batchSize = 20;
        for (int i = 0; i < loanEntities.size(); i += batchSize) {
            int end = Math.min(i + batchSize, loanEntities.size());
            List<Loan> batch = loanEntities.subList(i, end);
            loanRepository.saveAll(batch);
            log.debug("Stored batch of {} loans for position ID: {}", batch.size(), positionId);
        }
        
        log.info("Stored {} loans for position ID: {}", loanEntities.size(), positionId);
    }
    
    /**
     * Store payment schedules to the database in batch.
     * Uses batch processing to optimize large inserts.
     * 
     * @param positionId The position file ID
     * @param paymentSchedules The list of payment schedule records to store
     */
    @Override
    @Transactional
    public void storePaymentSchedules(UUID positionId, List<PaymentScheduleRecord> paymentSchedules) {
        if (paymentSchedules == null || paymentSchedules.isEmpty()) {
            log.debug("No payment schedules to store for position ID: {}", positionId);
            return;
        }
        
        log.debug("Storing {} payment schedules for position ID: {}", paymentSchedules.size(), positionId);
        
        // Filter out records with errors and convert to entities
        List<PaymentSchedule> scheduleEntities = paymentSchedules.stream()
            .filter(record -> !record.hasErrors())
            .map(record -> {
                Loan loan = loanRepository.findById(record.getLoanId())
                    .orElseThrow(() -> new IllegalArgumentException("Loan not found: " + record.getLoanId()));
                
                return PaymentSchedule.builder()
                    .loan(loan)
                    .positionDate(record.getPositionDate())
                    .startDate(record.getStartDate())
                    .endDate(record.getEndDate())
                    .interestRate(record.getInterestRate())
                    .frequency(record.getFrequency())
                    .paymentType(record.getPaymentType())
                    .numPayments(record.getNumPayments())
                    .amount(record.getAmount())
                    .createdAt(LocalDateTime.now())
                    .build();
            })
            .collect(Collectors.toList());
        
        // Batch insert with configurable batch size (default 20 from application.yml)
        int batchSize = 20;
        for (int i = 0; i < scheduleEntities.size(); i += batchSize) {
            int end = Math.min(i + batchSize, scheduleEntities.size());
            List<PaymentSchedule> batch = scheduleEntities.subList(i, end);
            paymentScheduleRepository.saveAll(batch);
            log.debug("Stored batch of {} payment schedules for position ID: {}", batch.size(), positionId);
        }
        
        log.info("Stored {} payment schedules for position ID: {}", scheduleEntities.size(), positionId);
    }
    
    /**
     * Store custom fields to the database in batch.
     * Uses batch processing to optimize large inserts.
     * 
     * @param positionId The position file ID
     * @param customFields The list of custom field records to store
     */
    @Override
    @Transactional
    public void storeCustomFields(UUID positionId, List<CustomFieldRecord> customFields) {
        if (customFields == null || customFields.isEmpty()) {
            log.debug("No custom fields to store for position ID: {}", positionId);
            return;
        }
        
        log.debug("Storing {} custom fields for position ID: {}", customFields.size(), positionId);
        
        // Filter out records with errors and convert to entities
        List<CustomField> fieldEntities = customFields.stream()
            .filter(record -> !record.hasErrors())
            .map(record -> {
                Loan loan = loanRepository.findById(record.getLoanId())
                    .orElseThrow(() -> new IllegalArgumentException("Loan not found: " + record.getLoanId()));
                
                return CustomField.builder()
                    .loan(loan)
                    .positionDate(record.getPositionDate())
                    .fieldName(record.getFieldName())
                    .fieldValue(record.getFieldValue())
                    .createdAt(LocalDateTime.now())
                    .build();
            })
            .collect(Collectors.toList());
        
        // Batch insert with configurable batch size (default 20 from application.yml)
        int batchSize = 20;
        for (int i = 0; i < fieldEntities.size(); i += batchSize) {
            int end = Math.min(i + batchSize, fieldEntities.size());
            List<CustomField> batch = fieldEntities.subList(i, end);
            customFieldRepository.saveAll(batch);
            log.debug("Stored batch of {} custom fields for position ID: {}", batch.size(), positionId);
        }
        
        log.info("Stored {} custom fields for position ID: {}", fieldEntities.size(), positionId);
    }
    
    /**
     * Store rate schedules to the database in batch.
     * Uses batch processing to optimize large inserts.
     * 
     * @param positionId The position file ID
     * @param rateSchedules The list of rate schedule records to store
     */
    @Override
    @Transactional
    public void storeRateSchedules(UUID positionId, List<RateScheduleRecord> rateSchedules) {
        if (rateSchedules == null || rateSchedules.isEmpty()) {
            log.debug("No rate schedules to store for position ID: {}", positionId);
            return;
        }
        
        log.debug("Storing {} rate schedules for position ID: {}", rateSchedules.size(), positionId);
        
        // Filter out records with errors and convert to entities
        List<RateSchedule> scheduleEntities = rateSchedules.stream()
            .filter(record -> !record.hasErrors())
            .map(record -> {
                Loan loan = loanRepository.findById(record.getLoanId())
                    .orElseThrow(() -> new IllegalArgumentException("Loan not found: " + record.getLoanId()));
                
                return RateSchedule.builder()
                    .loan(loan)
                    .positionDate(record.getPositionDate())
                    .term(record.getTerm())
                    .initialFixedRatePeriod(record.getInitialFixedRatePeriod())
                    .initialInterestRate(record.getInitialInterestRate())
                    .index(record.getIndex())
                    .margin(record.getMargin())
                    .rateCap(record.getRateCap())
                    .adjustmentFrequency(record.getAdjustmentFrequency())
                    .createdAt(LocalDateTime.now())
                    .build();
            })
            .collect(Collectors.toList());
        
        // Batch insert with configurable batch size (default 20 from application.yml)
        int batchSize = 20;
        for (int i = 0; i < scheduleEntities.size(); i += batchSize) {
            int end = Math.min(i + batchSize, scheduleEntities.size());
            List<RateSchedule> batch = scheduleEntities.subList(i, end);
            rateScheduleRepository.saveAll(batch);
            log.debug("Stored batch of {} rate schedules for position ID: {}", batch.size(), positionId);
        }
        
        log.info("Stored {} rate schedules for position ID: {}", scheduleEntities.size(), positionId);
    }
    
    /**
     * Store the original ZIP file to file storage if configured.
     * 
     * @param positionId The position file ID
     * @param file The ZIP file to store
     */
    @Override
    @Transactional
    public void storeZipFile(UUID positionId, MultipartFile file) {
        if (!keepOriginalFiles) {
            log.debug("Original file storage is disabled, skipping ZIP file storage for position ID: {}", positionId);
            return;
        }
        
        if (file == null || file.isEmpty()) {
            log.warn("Cannot store empty file for position ID: {}", positionId);
            return;
        }
        
        try {
            log.debug("Storing original ZIP file for position ID: {} to backend: {}", 
                positionId, fileStorageBackend.getBackendName());
            fileStorageBackend.storeFile(positionId.toString(), file);
            log.info("Original ZIP file stored successfully for position ID: {}", positionId);
        } catch (StorageException e) {
            log.error("Failed to store ZIP file for position ID: {}", positionId, e);
            throw new RuntimeException("Failed to store ZIP file: " + e.getMessage(), e);
        }
    }
    
    /**
     * Delete all data for a position file including metadata, loans, and related data.
     * 
     * @param positionId The position file ID
     */
    @Override
    @Transactional
    public void deletePositionData(UUID positionId) {
        log.debug("Deleting all data for position ID: {}", positionId);
        
        // Delete validation errors
        List<ValidationError> validationErrors = validationErrorRepository.findByPositionPositionId(positionId);
        if (!validationErrors.isEmpty()) {
            validationErrorRepository.deleteAll(validationErrors);
            log.debug("Deleted {} validation errors for position ID: {}", validationErrors.size(), positionId);
        }
        
        // Delete loans (cascades to payment schedules, custom fields, rate schedules)
        List<Loan> loans = loanRepository.findByPositionPositionId(positionId);
        if (!loans.isEmpty()) {
            loanRepository.deleteAll(loans);
            log.debug("Deleted {} loans for position ID: {}", loans.size(), positionId);
        }
        
        // Delete position metadata
        positionMetadataRepository.deleteById(positionId);
        log.info("Deleted all data for position ID: {}", positionId);
        
        // Delete original ZIP file if stored
        try {
            if (fileStorageBackend.fileExists(positionId.toString())) {
                fileStorageBackend.deleteFile(positionId.toString());
                log.info("Deleted original ZIP file for position ID: {}", positionId);
            }
        } catch (StorageException e) {
            log.warn("Failed to delete ZIP file for position ID: {}", positionId, e);
            // Don't throw exception here as database deletion was successful
        }
    }
    
    /**
     * Update position data by deleting old data and storing new data.
     * 
     * @param positionId The position file ID
     * @param parsedData The newly parsed position data
     */
    @Override
    @Transactional
    public void updatePositionData(UUID positionId, ParsedPositionData parsedData) {
        log.debug("Updating position data for position ID: {}", positionId);
        
        // Delete existing loans (cascades to related data)
        List<Loan> existingLoans = loanRepository.findByPositionPositionId(positionId);
        if (!existingLoans.isEmpty()) {
            loanRepository.deleteAll(existingLoans);
            log.debug("Deleted {} existing loans for position ID: {}", existingLoans.size(), positionId);
        }
        
        // Delete existing validation errors
        List<ValidationError> existingErrors = validationErrorRepository.findByPositionPositionId(positionId);
        if (!existingErrors.isEmpty()) {
            validationErrorRepository.deleteAll(existingErrors);
            log.debug("Deleted {} existing validation errors for position ID: {}", existingErrors.size(), positionId);
        }
        
        // Store new data
        storeLoans(positionId, parsedData.getLoans());
        storePaymentSchedules(positionId, parsedData.getPaymentSchedules());
        storeCustomFields(positionId, parsedData.getCustomFields());
        storeRateSchedules(positionId, parsedData.getRateSchedules());
        
        log.info("Position data updated successfully for position ID: {}", positionId);
    }
}
