package com.riskvaluation.positionservice.queue;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * RabbitMQ-backed implementation of UploadQueueProvider.
 * Stub for future implementation - currently disabled.
 * 
 * To enable RabbitMQ queue provider, set:
 * upload.queue.provider=rabbitmq
 * 
 * Requires:
 * - RabbitMQ server running
 * - spring-boot-starter-amqp dependency
 * - RabbitMQ connection configuration
 */
@Slf4j
@Component
@ConditionalOnProperty(
    name = "upload.queue.provider",
    havingValue = "rabbitmq"
)
public class RabbitMQUploadQueueProvider implements UploadQueueProvider {
    
    public RabbitMQUploadQueueProvider() {
        log.warn("RabbitMQ upload queue provider is not yet implemented. Please use 'database' provider.");
    }
    
    @Override
    public void enqueue(UploadQueueMessage message) {
        // TODO: Implement RabbitMQ enqueue
        throw new UnsupportedOperationException("RabbitMQ queue provider is not yet implemented");
    }
    
    @Override
    public List<UploadQueueMessage> dequeue(int maxMessages) {
        // TODO: Implement RabbitMQ dequeue
        throw new UnsupportedOperationException("RabbitMQ queue provider is not yet implemented");
    }
    
    @Override
    public void markProcessing(String messageId) {
        // TODO: Implement RabbitMQ mark processing
        throw new UnsupportedOperationException("RabbitMQ queue provider is not yet implemented");
    }
    
    @Override
    public void markCompleted(String messageId) {
        // TODO: Implement RabbitMQ mark completed
        throw new UnsupportedOperationException("RabbitMQ queue provider is not yet implemented");
    }
    
    @Override
    public void markFailed(String messageId, String errorMessage) {
        // TODO: Implement RabbitMQ mark failed
        throw new UnsupportedOperationException("RabbitMQ queue provider is not yet implemented");
    }
}
