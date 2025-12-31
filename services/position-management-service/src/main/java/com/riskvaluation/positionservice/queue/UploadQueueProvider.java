package com.riskvaluation.positionservice.queue;

import java.util.List;

/**
 * Interface for pluggable upload queue providers.
 * Abstracts the underlying queue implementation (database, RabbitMQ, Kafka, etc.)
 */
public interface UploadQueueProvider {
    
    /**
     * Add an upload message to the queue.
     */
    void enqueue(UploadQueueMessage message);
    
    /**
     * Fetch pending uploads from the queue.
     * Returns messages that are not currently being processed.
     */
    List<UploadQueueMessage> dequeue(int maxMessages);
    
    /**
     * Mark an upload as currently being processed.
     */
    void markProcessing(String messageId);
    
    /**
     * Mark an upload as completed successfully.
     */
    void markCompleted(String messageId);
    
    /**
     * Mark an upload as failed with an error message.
     */
    void markFailed(String messageId, String errorMessage);
}
