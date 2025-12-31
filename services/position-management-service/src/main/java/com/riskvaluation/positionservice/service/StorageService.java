package com.riskvaluation.positionservice.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Service for storing and managing position file data.
 * 
 * Handles persistence of parsed position data to the database and file storage.
 * Provides transaction management for data consistency.
 */
public interface StorageService {
    
    /**
     * Store position metadata to the database.
     * 
     * @param positionId The position file ID
     * @param name The position file name
     * @param fileSize The size of the uploaded file in bytes
     * @param loanCount The total number of loans in the position file
     * @return The stored PositionMetadata
     */
    void storePositionMetadata(UUID positionId, String name, Long fileSize, Integer loanCount);
    
    /**
     * Store loans to the database in batch.
     * 
     * @param positionId The position file ID
     * @param loans The list of loan records to store
     */
    void storeLoans(UUID positionId, List<LoanRecord> loans);
    
    /**
     * Store payment schedules to the database in batch.
     * 
     * @param positionId The position file ID
     * @param paymentSchedules The list of payment schedule records to store
     */
    void storePaymentSchedules(UUID positionId, List<PaymentScheduleRecord> paymentSchedules);
    
    /**
     * Store custom fields to the database in batch.
     * 
     * @param positionId The position file ID
     * @param customFields The list of custom field records to store
     */
    void storeCustomFields(UUID positionId, List<CustomFieldRecord> customFields);
    
    /**
     * Store rate schedules to the database in batch.
     * 
     * @param positionId The position file ID
     * @param rateSchedules The list of rate schedule records to store
     */
    void storeRateSchedules(UUID positionId, List<RateScheduleRecord> rateSchedules);
    
    /**
     * Store the original ZIP file to file storage if configured.
     * 
     * @param positionId The position file ID
     * @param file The ZIP file to store
     */
    void storeZipFile(UUID positionId, MultipartFile file);
    
    /**
     * Delete all data for a position file including metadata, loans, and related data.
     * 
     * @param positionId The position file ID
     */
    void deletePositionData(UUID positionId);
    
    /**
     * Update position data by deleting old data and storing new data.
     * 
     * @param positionId The position file ID
     * @param parsedData The newly parsed position data
     */
    void updatePositionData(UUID positionId, ParsedPositionData parsedData);
}
