package com.riskvaluation.positionservice.queue;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Kafka-backed implementation of UploadQueueProvider.
 * Stub for future implementation - currently disabled.
 * 
 * To enable Kafka queue provider, set:
 * upload.queue.provider=kafka
 * 
 * Requires:
 * - Kafka cluster running
 * - spring-kafka dependency
 * - Kafka broker configuration
 */
@Slf4j
@Component
@ConditionalOnProperty(
    name = "upload.queue.provider",
    havingValue = "kafka"
)
public class KafkaUploadQueueProvider implements UploadQueueProvider {
    
    public KafkaUploadQueueProvider() {
        log.warn("Kafka upload queue provider is not yet implemented. Please use 'database' provider.");
    }
    
    @Override
    public void enqueue(UploadQueueMessage message) {
        // TODO: Implement Kafka enqueue
        throw new UnsupportedOperationException("Kafka queue provider is not yet implemented");
    }
    
    @Override
    public List<UploadQueueMessage> dequeue(int maxMessages) {
        // TODO: Implement Kafka dequeue
        throw new UnsupportedOperationException("Kafka queue provider is not yet implemented");
    }
    
    @Override
    public void markProcessing(String messageId) {
        // TODO: Implement Kafka mark processing
        throw new UnsupportedOperationException("Kafka queue provider is not yet implemented");
    }
    
    @Override
    public void markCompleted(String messageId) {
        // TODO: Implement Kafka mark completed
        throw new UnsupportedOperationException("Kafka queue provider is not yet implemented");
    }
    
    @Override
    public void markFailed(String messageId, String errorMessage) {
        // TODO: Implement Kafka mark failed
        throw new UnsupportedOperationException("Kafka queue provider is not yet implemented");
    }
}
