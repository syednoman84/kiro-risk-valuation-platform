package com.riskvaluation.positionservice.job;

import com.riskvaluation.positionservice.queue.UploadQueueMessage;

/**
 * Interface for processing upload messages.
 * Handles validation, parsing, and storage of uploaded position files.
 */
public interface UploadProcessor {
    
    /**
     * Process an upload message.
     * Validates the ZIP file, parses CSV files, and stores data to database.
     * 
     * @param message The upload message to process
     * @throws Exception if processing fails
     */
    void processUpload(UploadQueueMessage message) throws Exception;
}
