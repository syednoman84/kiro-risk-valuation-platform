package com.riskvaluation.positionservice.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.riskvaluation.positionservice.cache.TenantCache;
import com.riskvaluation.positionservice.cache.TenantMetadata;
import com.riskvaluation.positionservice.entity.DeadLetterQueue;
import com.riskvaluation.positionservice.entity.EventConsumptionLog;
import com.riskvaluation.positionservice.metrics.AlertService;
import com.riskvaluation.positionservice.metrics.EventProcessingMetrics;
import com.riskvaluation.positionservice.repository.DeadLetterQueueRepository;
import com.riskvaluation.positionservice.repository.EventConsumptionLogRepository;
import com.riskvaluation.positionservice.service.EventAuditLoggingService;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for orchestrating tenant event processing.
 * 
 * This service handles the core logic for processing tenant events, including:
 * - Idempotency checking to prevent duplicate processing
 * - Retry logic with exponential backoff for transient failures
 * - Dead letter queue handling for permanent failures
 * - Event acknowledgment and state tracking
 * 
 * The processor ensures that each event is processed exactly once, even if
 * the same event is received multiple times from the message broker.
 */
@Service
@RequiredArgsConstructor
public class TenantEventProcessor {
    
    private static final Logger log = LoggerFactory.getLogger(TenantEventProcessor.class);
    
    private final EventConsumptionLogRepository eventConsumptionLogRepository;
    private final DeadLetterQueueRepository deadLetterQueueRepository;
    private final ObjectMapper objectMapper;
    private final List<TenantSchemaInitializer> schemaInitializers;
    private final TenantCache tenantCache;
    private final EventAuditLoggingService auditLoggingService;
    private final EventProcessingMetrics metrics;
    private final AlertService alertService;
    
    @Value("${event-processing.max-retries:3}")
    private int maxRetries;
    
    @Value("${event-processing.initial-backoff-ms:1000}")
    private long initialBackoffMs;
    
    @Value("${event-processing.max-backoff-ms:30000}")
    private long maxBackoffMs;
    
    @Value("${event-processing.backoff-multiplier:2.0}")
    private double backoffMultiplier;
    
    /**
     * Process a tenant event with idempotency checking and retry logic.
     * 
     * This method implements the core event processing logic:
     * 1. Check event version compatibility
     * 2. Check if the event has already been processed (idempotency check)
     * 3. If already processed, acknowledge and return
     * 4. If not processed, attempt to handle the event with retry logic
     * 5. Mark event as successfully processed
     * 6. Acknowledge the event to the message broker
     * 
     * @param event The tenant event to process
     * @throws RuntimeException if processing fails after all retries
     */
    @Transactional
    public void processEvent(TenantEvent event) {
        Timer.Sample sample = metrics.startEventProcessing(event.getClass().getSimpleName());
        
        try {
            // Step 1: Check event version compatibility
            if (!isEventVersionSupported(event)) {
                log.warn(
                    "Unsupported event version: eventId={}, tenantId={}, eventType={}, version={}",
                    event.getEventId(),
                    event.getTenantId(),
                    event.getClass().getSimpleName(),
                    event.getVersion()
                );
                
                metrics.recordUnsupportedEventVersion(event.getClass().getSimpleName(), event.getVersion());
                alertService.emitUnsupportedVersionAlert(event.getClass().getSimpleName(), event.getVersion());
                
                // Create exception for unsupported version
                IllegalArgumentException versionException = new IllegalArgumentException("Unsupported event version: " + event.getVersion());
                
                // Mark event as failed due to unsupported version
                markEventAsProcessed(event, "FAILURE", "Unsupported event version: " + event.getVersion());
                
                // Send to dead letter queue
                sendToDeadLetterQueue(event, versionException, 0);
                
                metrics.recordDeadLetterQueueEntry(event.getClass().getSimpleName());
                alertService.emitDeadLetterQueueAlert(event.getClass().getSimpleName(), "Unsupported event version: " + event.getVersion());
                metrics.recordEventProcessingFailure(event.getClass().getSimpleName(), sample);
                
                // Throw exception to signal failure
                throw new RuntimeException("Unsupported event version: " + event.getVersion(), versionException);
            }
            
            // Step 2: Check idempotency - has this event been processed before?
            if (isEventProcessed(event.getEventId())) {
                log.info(
                    "Event already processed (idempotent): eventId={}, tenantId={}",
                    event.getEventId(),
                    event.getTenantId()
                );
                metrics.recordIdempotentEvent(event.getClass().getSimpleName());
                metrics.recordEventProcessingSuccess(event.getClass().getSimpleName(), sample);
                // Acknowledge the event without reprocessing
                acknowledgeEvent(event);
                return;
            }
            
            // Step 3: Mark event as being processed
            log.debug(
                "Processing tenant event: eventId={}, tenantId={}, eventType={}, version={}",
                event.getEventId(),
                event.getTenantId(),
                event.getClass().getSimpleName(),
                event.getVersion()
            );
            
            // Step 4: Handle the event based on its type with retry logic
            retryWithBackoff(event, 0);
            
            // Step 5: Mark event as successfully processed
            markEventAsProcessed(event, "SUCCESS", null);
            
            // Step 5b: Log audit entry for successful processing
            auditLoggingService.logEventConsumptionSuccess(event, event.getClass().getSimpleName());
            
            // Step 6: Acknowledge the event to the message broker
            acknowledgeEvent(event);
            
            metrics.recordEventProcessingSuccess(event.getClass().getSimpleName(), sample);
            
            log.info(
                "Successfully processed tenant event: eventId={}, tenantId={}",
                event.getEventId(),
                event.getTenantId()
            );
        } catch (Exception e) {
            log.error(
                "Error processing tenant event after all retries: eventId={}, tenantId={}, error={}",
                event.getEventId(),
                event.getTenantId(),
                e.getMessage(),
                e
            );
            
            // Mark event as failed
            markEventAsProcessed(event, "FAILURE", e.getMessage());
            
            // Log audit entry for failed processing
            auditLoggingService.logEventConsumptionFailure(event, event.getClass().getSimpleName(), e.getMessage());
            
            // Send to dead letter queue
            sendToDeadLetterQueue(event, e, maxRetries);
            
            metrics.recordDeadLetterQueueEntry(event.getClass().getSimpleName());
            alertService.emitDeadLetterQueueAlert(event.getClass().getSimpleName(), e.getMessage());
            alertService.emitRetryExhaustedAlert(event.getClass().getSimpleName(), maxRetries, e.getMessage());
            metrics.recordEventProcessingFailure(event.getClass().getSimpleName(), sample);
            
            // Re-throw to trigger Kafka error handling
            throw new RuntimeException("Failed to process tenant event after all retries: " + e.getMessage(), e);
        }
    }
    
    /**
     * Retry event processing with exponential backoff.
     * 
     * This method implements exponential backoff retry logic:
     * - Attempts to process the event
     * - On failure, calculates backoff time using exponential formula
     * - Sleeps for the calculated backoff time
     * - Retries up to maxRetries times
     * - Throws exception if all retries are exhausted
     * 
     * @param event The tenant event to process
     * @param retryCount Current retry attempt number (0-based)
     * @throws Exception if processing fails after all retries
     */
    public void retryWithBackoff(TenantEvent event, int retryCount) throws Exception {
        try {
            handleEventByType(event);
        } catch (Exception e) {
            if (retryCount < maxRetries) {
                long backoffMs = calculateBackoff(retryCount);
                log.warn(
                    "Event processing failed, retrying after {}ms: eventId={}, tenantId={}, retryCount={}, error={}",
                    backoffMs,
                    event.getEventId(),
                    event.getTenantId(),
                    retryCount + 1,
                    e.getMessage()
                );
                
                metrics.recordRetryAttempt(event.getClass().getSimpleName(), retryCount + 1);
                
                try {
                    Thread.sleep(backoffMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Retry sleep interrupted", ie);
                }
                
                // Recursive call for next retry
                retryWithBackoff(event, retryCount + 1);
            } else {
                log.error(
                    "Event processing failed after {} retries: eventId={}, tenantId={}, error={}",
                    maxRetries,
                    event.getEventId(),
                    event.getTenantId(),
                    e.getMessage(),
                    e
                );
                throw e;
            }
        }
    }
    
    /**
     * Calculate exponential backoff time.
     * 
     * Formula: min(initialBackoff * (multiplier ^ retryCount), maxBackoff)
     * 
     * @param retryCount Current retry attempt number (0-based)
     * @return Backoff time in milliseconds
     */
    private long calculateBackoff(int retryCount) {
        long backoffMs = (long) (initialBackoffMs * Math.pow(backoffMultiplier, retryCount));
        return Math.min(backoffMs, maxBackoffMs);
    }
    
    /**
     * Send event to dead letter queue for manual investigation and retry.
     * 
     * This method is called when event processing fails after all retries.
     * It stores the original event and error information for later manual retry.
     * 
     * @param event The tenant event that failed processing
     * @param exception The exception that caused the failure
     * @param retryCount Number of retries attempted
     */
    @Transactional
    public void sendToDeadLetterQueue(TenantEvent event, Exception exception, int retryCount) {
        try {
            String eventPayload = objectMapper.writeValueAsString(event);
            String errorMessage = exception.getMessage() != null ? exception.getMessage() : exception.getClass().getSimpleName();
            
            DeadLetterQueue dlqEntry = DeadLetterQueue.builder()
                .eventId(event.getEventId())
                .tenantId(event.getTenantId())
                .eventType(event.getClass().getSimpleName())
                .eventPayload(eventPayload)
                .errorMessage(errorMessage)
                .retryCount(retryCount)
                .createdAt(LocalDateTime.now())
                .build();
            
            deadLetterQueueRepository.save(dlqEntry);
            
            log.error(
                "Event sent to dead letter queue: eventId={}, tenantId={}, eventType={}, retryCount={}",
                event.getEventId(),
                event.getTenantId(),
                event.getClass().getSimpleName(),
                retryCount
            );
        } catch (Exception e) {
            log.error(
                "Failed to send event to dead letter queue: eventId={}, tenantId={}, error={}",
                event.getEventId(),
                event.getTenantId(),
                e.getMessage(),
                e
            );
            // Don't throw - we don't want to fail the entire process if DLQ fails
        }
    }
    
    /**
     * Handle processing failure with retry and DLQ logic.
     * 
     * This method is called when event processing fails. It orchestrates
     * the retry logic and dead letter queue handling.
     * 
     * @param event The tenant event that failed
     * @param exception The exception that caused the failure
     */
    public void handleProcessingFailure(TenantEvent event, Exception exception) {
        log.error(
            "Processing failure for event: eventId={}, tenantId={}, error={}",
            event.getEventId(),
            event.getTenantId(),
            exception.getMessage(),
            exception
        );
        
        // Retry logic is handled in retryWithBackoff method
        // This method is here for explicit failure handling if needed
    }
    
    /**
     * Check if an event has already been processed.
     * 
     * This method queries the event consumption log to determine if the event
     * with the given ID has been processed before. This is used for idempotency
     * checking to prevent duplicate processing.
     * 
     * @param eventId The unique event ID
     * @return true if the event has been processed, false otherwise
     */
    public boolean isEventProcessed(String eventId) {
        return eventConsumptionLogRepository.existsByEventId(eventId);
    }
    
    /**
     * Check if an event version is supported.
     * 
     * This method validates that the event version is compatible with the current
     * event consumer implementation. Unsupported versions are logged and sent to
     * the dead letter queue.
     * 
     * Supported versions:
     * - Version 1: Initial version of all event types
     * 
     * @param event The tenant event to check
     * @return true if the event version is supported, false otherwise
     */
    public boolean isEventVersionSupported(TenantEvent event) {
        // Currently support version 1 for all event types
        // This can be extended to support multiple versions with version-specific handlers
        int supportedVersion = 1;
        
        if (event.getVersion() != supportedVersion) {
            log.warn(
                "Event version not supported: eventType={}, version={}, supportedVersion={}",
                event.getClass().getSimpleName(),
                event.getVersion(),
                supportedVersion
            );
            return false;
        }
        
        return true;
    }
    
    /**
     * Attempt to deserialize event payload with fallback schemas.
     * 
     * This method attempts to deserialize an event payload using the primary schema.
     * If deserialization fails, it attempts to deserialize with alternative schemas
     * to support backward compatibility with older event versions.
     * 
     * @param eventPayload The raw event payload as JSON string
     * @param primaryEventType The primary event type to deserialize to
     * @return The deserialized event, or null if all deserialization attempts fail
     */
    public TenantEvent deserializeEventWithFallback(String eventPayload, Class<? extends TenantEvent> primaryEventType) {
        // Attempt deserialization with primary schema
        try {
            log.debug(
                "Attempting deserialization with primary schema: eventType={}",
                primaryEventType.getSimpleName()
            );
            
            TenantEvent event = objectMapper.readValue(eventPayload, primaryEventType);
            
            log.debug(
                "Successfully deserialized event with primary schema: eventType={}",
                primaryEventType.getSimpleName()
            );
            
            return event;
        } catch (Exception e) {
            log.warn(
                "Failed to deserialize event with primary schema: eventType={}, error={}",
                primaryEventType.getSimpleName(),
                e.getMessage()
            );
        }
        
        // Attempt deserialization with base TenantEvent type (fallback)
        try {
            log.debug(
                "Attempting deserialization with fallback schema: eventType=TenantEvent"
            );
            
            TenantEvent event = objectMapper.readValue(eventPayload, TenantEvent.class);
            
            log.warn(
                "Successfully deserialized event with fallback schema: eventType={}, actualType={}",
                primaryEventType.getSimpleName(),
                event.getClass().getSimpleName()
            );
            
            return event;
        } catch (Exception e) {
            log.error(
                "Failed to deserialize event with fallback schema: eventType={}, error={}",
                primaryEventType.getSimpleName(),
                e.getMessage(),
                e
            );
        }
        
        return null;
    }
    
    /**
     * Mark an event as processed in the database.
     * 
     * This method creates an EventConsumptionLog entry to track that the event
     * has been processed. This is used for idempotency checking and audit purposes.
     * 
     * @param event The tenant event that was processed
     * @param status The processing status (SUCCESS or FAILURE)
     * @param details Additional details about the processing result
     */
    @Transactional
    public void markEventAsProcessed(TenantEvent event, String status, String details) {
        EventConsumptionLog consumptionLog = EventConsumptionLog.builder()
            .eventId(event.getEventId())
            .tenantId(event.getTenantId())
            .eventType(event.getClass().getSimpleName())
            .processedAt(LocalDateTime.now())
            .status(status)
            .details(details)
            .build();
        
        eventConsumptionLogRepository.save(consumptionLog);
        
        log.debug(
            "Marked event as processed: eventId={}, status={}",
            event.getEventId(),
            status
        );
    }
    
    /**
     * Handle the event based on its type.
     * 
     * This method routes the event to the appropriate handler based on its type.
     * Currently, it handles TenantCreatedEvent. Other event types can be added
     * as needed.
     * 
     * @param event The tenant event to handle
     * @throws Exception if handling fails
     */
    private void handleEventByType(TenantEvent event) throws Exception {
        if (event instanceof TenantCreatedEvent) {
            handleTenantCreatedEvent((TenantCreatedEvent) event);
        } else if (event instanceof TenantUpdatedEvent) {
            handleTenantUpdatedEvent((TenantUpdatedEvent) event);
        } else if (event instanceof TenantDeletedEvent) {
            handleTenantDeletedEvent((TenantDeletedEvent) event);
        } else if (event instanceof TenantActivatedEvent) {
            handleTenantActivatedEvent((TenantActivatedEvent) event);
        } else if (event instanceof TenantDeactivatedEvent) {
            handleTenantDeactivatedEvent((TenantDeactivatedEvent) event);
        } else {
            throw new IllegalArgumentException("Unknown event type: " + event.getClass().getSimpleName());
        }
    }
    
    /**
     * Handle TenantCreatedEvent.
     * 
     * When a tenant is created, this handler will be invoked to initialize
     * tenant-specific resources. This method invokes all registered TenantSchemaInitializer
     * implementations to create service-specific schemas and caches the tenant metadata.
     * 
     * @param event The TenantCreatedEvent to handle
     * @throws Exception if handling fails
     */
    private void handleTenantCreatedEvent(TenantCreatedEvent event) throws Exception {
        log.info(
            "Handling TenantCreatedEvent: tenantId={}, tenantName={}, schemaName={}",
            event.getTenantId(),
            event.getTenantName(),
            event.getSchemaName()
        );
        
        // Invoke all registered TenantSchemaInitializer implementations
        if (schemaInitializers == null || schemaInitializers.isEmpty()) {
            log.warn(
                "No TenantSchemaInitializer implementations found for tenantId={}",
                event.getTenantId()
            );
        } else {
            for (TenantSchemaInitializer initializer : schemaInitializers) {
                try {
                    log.debug(
                        "Invoking schema initializer: service={}, tenantId={}",
                        initializer.getServiceName(),
                        event.getTenantId()
                    );
                    
                    initializer.initializeSchema(event.getTenantId(), event.getSchemaName());
                    
                    log.info(
                        "Successfully initialized schema: service={}, tenantId={}",
                        initializer.getServiceName(),
                        event.getTenantId()
                    );
                } catch (Exception e) {
                    log.error(
                        "Failed to initialize schema: service={}, tenantId={}, error={}",
                        initializer.getServiceName(),
                        event.getTenantId(),
                        e.getMessage(),
                        e
                    );
                    throw e;
                }
            }
            
            log.info(
                "All schema initializers completed successfully for tenantId={}",
                event.getTenantId()
            );
        }
        
        // Cache the tenant metadata
        TenantMetadata tenantMetadata = TenantMetadata.builder()
            .tenantId(event.getTenantId())
            .tenantName(event.getTenantName())
            .schemaName(event.getSchemaName())
            .isActive(true)
            .createdAt(event.getTimestamp())
            .updatedAt(event.getTimestamp())
            .build();
        
        tenantCache.put(tenantMetadata);
        
        log.info(
            "Cached tenant metadata: tenantId={}, tenantName={}",
            event.getTenantId(),
            event.getTenantName()
        );
    }
    
    /**
     * Handle TenantUpdatedEvent.
     * 
     * When a tenant is updated, this handler will be invoked to update
     * tenant-specific resources and update the cache.
     * 
     * @param event The TenantUpdatedEvent to handle
     * @throws Exception if handling fails
     */
    private void handleTenantUpdatedEvent(TenantUpdatedEvent event) throws Exception {
        log.info(
            "Handling TenantUpdatedEvent: tenantId={}",
            event.getTenantId()
        );
        
        // Update the cache with the new tenant metadata
        tenantCache.get(event.getTenantId()).ifPresentOrElse(
            existingMetadata -> {
                // Update existing cache entry
                existingMetadata.setUpdatedAt(event.getTimestamp());
                tenantCache.put(existingMetadata);
                log.info(
                    "Updated cached tenant metadata: tenantId={}",
                    event.getTenantId()
                );
            },
            () -> {
                // If tenant not in cache, log warning
                log.warn(
                    "Tenant not found in cache for update: tenantId={}",
                    event.getTenantId()
                );
            }
        );
    }
    
    /**
     * Handle TenantDeletedEvent.
     * 
     * When a tenant is deleted, this handler will be invoked to clean up
     * tenant-specific resources and remove from cache.
     * 
     * @param event The TenantDeletedEvent to handle
     * @throws Exception if handling fails
     */
    private void handleTenantDeletedEvent(TenantDeletedEvent event) throws Exception {
        log.info(
            "Handling TenantDeletedEvent: tenantId={}",
            event.getTenantId()
        );
        
        // Remove the tenant from cache
        tenantCache.remove(event.getTenantId());
        
        log.info(
            "Removed tenant from cache: tenantId={}",
            event.getTenantId()
        );
    }
    
    /**
     * Handle TenantActivatedEvent.
     * 
     * When a tenant is activated, this handler will be invoked to enable
     * tenant-specific resources.
     * 
     * @param event The TenantActivatedEvent to handle
     * @throws Exception if handling fails
     */
    private void handleTenantActivatedEvent(TenantActivatedEvent event) throws Exception {
        log.info(
            "Handling TenantActivatedEvent: tenantId={}",
            event.getTenantId()
        );
        
        // TODO: Enable tenant-specific resources
    }
    
    /**
     * Handle TenantDeactivatedEvent.
     * 
     * When a tenant is deactivated, this handler will be invoked to disable
     * tenant-specific resources.
     * 
     * @param event The TenantDeactivatedEvent to handle
     * @throws Exception if handling fails
     */
    private void handleTenantDeactivatedEvent(TenantDeactivatedEvent event) throws Exception {
        log.info(
            "Handling TenantDeactivatedEvent: tenantId={}",
            event.getTenantId()
        );
        
        // TODO: Disable tenant-specific resources
    }
    
    /**
     * Acknowledge the event to the message broker.
     * 
     * This method signals to the message broker that the event has been
     * successfully processed and can be removed from the queue. In Kafka,
     * this is done automatically by Spring Kafka when the listener method
     * completes successfully.
     * 
     * @param event The event to acknowledge
     */
    private void acknowledgeEvent(TenantEvent event) {
        log.debug(
            "Acknowledging event to message broker: eventId={}, tenantId={}",
            event.getEventId(),
            event.getTenantId()
        );
        // Spring Kafka handles acknowledgment automatically when the listener method completes
        // without throwing an exception. This method is here for documentation purposes.
    }
}
