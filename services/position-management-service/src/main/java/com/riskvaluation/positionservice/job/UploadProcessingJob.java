package com.riskvaluation.positionservice.job;

import com.riskvaluation.positionservice.queue.UploadQueueMessage;
import com.riskvaluation.positionservice.queue.UploadQueueProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Background job for processing pending uploads from the queue.
 * Runs periodically to fetch and process uploads asynchronously.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UploadProcessingJob {
    
    private final UploadQueueProvider uploadQueueProvider;
    private final UploadProcessor uploadProcessor;
    
    /**
     * Process pending uploads from the queue.
     * Runs every 1 second to check for new uploads.
     */
    @Scheduled(fixedDelay = 1000, initialDelay = 5000)
    public void processPendingUploads() {
        try {
            log.debug("Starting upload processing job");
            
            // Fetch up to 10 pending uploads
            List<UploadQueueMessage> pendingUploads = uploadQueueProvider.dequeue(10);
            
            if (pendingUploads.isEmpty()) {
                log.debug("No pending uploads to process");
                return;
            }
            
            log.info("Found {} pending uploads to process", pendingUploads.size());
            
            // Process each upload
            for (UploadQueueMessage message : pendingUploads) {
                try {
                    processUpload(message);
                } catch (Exception e) {
                    log.error("Error processing upload for position: {}", message.getPositionId(), e);
                }
            }
            
            log.debug("Upload processing job completed");
        } catch (Exception e) {
            log.error("Error in upload processing job", e);
        }
    }
    
    /**
     * Process a single upload message.
     */
    private void processUpload(UploadQueueMessage message) {
        String messageId = message.getPositionId().toString();
        
        try {
            log.info("Processing upload for position: {}", message.getPositionId());
            
            // Mark as processing
            uploadQueueProvider.markProcessing(messageId);
            
            // Process the upload
            uploadProcessor.processUpload(message);
            
            // Mark as completed
            uploadQueueProvider.markCompleted(messageId);
            
            log.info("Upload processing completed for position: {}", message.getPositionId());
        } catch (Exception e) {
            log.error("Upload processing failed for position: {}", message.getPositionId(), e);
            
            // Mark as failed with error message
            uploadQueueProvider.markFailed(messageId, e.getMessage());
        }
    }
}
