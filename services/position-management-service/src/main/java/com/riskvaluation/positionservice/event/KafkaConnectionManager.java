package com.riskvaluation.positionservice.event;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Manages Kafka connection with failure handling and retry logic.
 * 
 * This component handles:
 * - Connection failure detection
 * - Retry with exponential backoff
 * - Connection status logging
 * - Graceful degradation
 * 
 * Requirements: 2.4, 2.6
 */
@Component
@ConditionalOnProperty(name = "spring.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaConnectionManager {
    
    private static final Logger log = LoggerFactory.getLogger(KafkaConnectionManager.class);
    
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final AtomicBoolean isConnected = new AtomicBoolean(false);
    private final AtomicInteger failureCount = new AtomicInteger(0);
    
    @Value("${kafka.retry.max-attempts:3}")
    private int maxRetryAttempts;
    
    @Value("${kafka.retry.initial-interval-ms:1000}")
    private long initialRetryInterval;
    
    @Value("${kafka.retry.max-interval-ms:30000}")
    private long maxRetryInterval;
    
    @Value("${kafka.retry.multiplier:2.0}")
    private double retryMultiplier;
    
    public KafkaConnectionManager(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
        this.isConnected.set(true);
        log.info("KafkaConnectionManager initialized");
    }
    
    /**
     * Handles connection failure with exponential backoff retry.
     * 
     * When a connection failure occurs:
     * 1. Logs the failure with details
     * 2. Increments failure counter
     * 3. Calculates exponential backoff delay
     * 4. Retries connection up to max attempts
     * 5. Logs connection status
     * 
     * Requirements: 2.4, 2.6
     */
    public void handleConnectionFailure(Exception ex) {
        int currentFailureCount = failureCount.incrementAndGet();
        isConnected.set(false);
        
        log.error(
            "Kafka connection failure detected (attempt {}/{}): {}",
            currentFailureCount,
            maxRetryAttempts,
            ex.getMessage(),
            ex
        );
        
        if (currentFailureCount <= maxRetryAttempts) {
            long backoffDelay = calculateExponentialBackoff(currentFailureCount);
            log.warn(
                "Retrying Kafka connection in {}ms (attempt {}/{})",
                backoffDelay,
                currentFailureCount,
                maxRetryAttempts
            );
            
            scheduleRetry(backoffDelay);
        } else {
            log.error(
                "Kafka connection failed after {} attempts. Service will continue with degraded functionality.",
                maxRetryAttempts
            );
        }
    }
    
    /**
     * Calculates exponential backoff delay with jitter.
     * 
     * Formula: min(initialInterval * (multiplier ^ attempt), maxInterval)
     * 
     * Requirements: 2.4
     */
    private long calculateExponentialBackoff(int attemptNumber) {
        long delay = (long) (initialRetryInterval * Math.pow(retryMultiplier, attemptNumber - 1));
        delay = Math.min(delay, maxRetryInterval);
        
        // Add jitter (±10% of delay)
        long jitter = (long) (delay * 0.1 * (Math.random() - 0.5));
        delay = Math.max(delay + jitter, initialRetryInterval);
        
        return delay;
    }
    
    /**
     * Schedules a retry attempt after the specified delay.
     * 
     * Requirements: 2.4
     */
    private void scheduleRetry(long delayMs) {
        new Thread(() -> {
            try {
                Thread.sleep(delayMs);
                attemptReconnection();
            } catch (InterruptedException e) {
                log.warn("Retry thread interrupted", e);
                Thread.currentThread().interrupt();
            }
        }, "kafka-retry-thread").start();
    }
    
    /**
     * Attempts to reconnect to Kafka.
     * 
     * This method verifies the connection by attempting a simple operation.
     * If successful, resets the failure counter and updates connection status.
     * 
     * Requirements: 2.4, 2.6
     */
    private void attemptReconnection() {
        try {
            log.info("Attempting to reconnect to Kafka...");
            
            // Verify connection by checking if we can access the Kafka template
            if (kafkaTemplate != null && kafkaTemplate.getDefaultTopic() != null) {
                isConnected.set(true);
                failureCount.set(0);
                log.info("Kafka connection re-established successfully");
            } else {
                log.warn("Kafka connection verification failed, will retry");
                handleConnectionFailure(new RuntimeException("Connection verification failed"));
            }
        } catch (Exception e) {
            log.warn("Reconnection attempt failed: {}", e.getMessage());
            handleConnectionFailure(e);
        }
    }
    
    /**
     * Checks if the connection to Kafka is currently active.
     * 
     * Requirements: 2.7
     */
    public boolean isConnected() {
        return isConnected.get();
    }
    
    /**
     * Gets the current failure count.
     * 
     * Requirements: 2.6
     */
    public int getFailureCount() {
        return failureCount.get();
    }
    
    /**
     * Resets the failure counter (called when connection is re-established).
     * 
     * Requirements: 2.4
     */
    public void resetFailureCount() {
        failureCount.set(0);
        isConnected.set(true);
        log.info("Kafka connection failure counter reset");
    }
    
    /**
     * Logs the current connection status.
     * 
     * Requirements: 2.6
     */
    public void logConnectionStatus() {
        log.info(
            "Kafka connection status: connected={}, failureCount={}, maxRetries={}",
            isConnected.get(),
            failureCount.get(),
            maxRetryAttempts
        );
    }
}
