package com.riskvaluation.positionservice.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Service for emitting alerts when event processing fails.
 * 
 * This service tracks alert events and exposes them as metrics that can be
 * monitored by alerting systems like Prometheus AlertManager.
 */
@Component
@RequiredArgsConstructor
public class AlertService {
    
    private static final Logger log = LoggerFactory.getLogger(AlertService.class);
    
    private final MeterRegistry meterRegistry;
    
    private static final String METRIC_PREFIX = "event.processing.alert";
    private static final String TAG_EVENT_TYPE = "eventType";
    private static final String TAG_SEVERITY = "severity";
    
    /**
     * Emit an alert for event processing failure.
     * 
     * This method records an alert metric that can be monitored by alerting systems.
     * The alert includes the event type, error message, and severity level.
     * 
     * @param eventType The type of event that failed
     * @param errorMessage The error message describing the failure
     * @param severity The severity level (ERROR, CRITICAL)
     */
    public void emitProcessingFailureAlert(String eventType, String errorMessage, String severity) {
        try {
            log.warn(
                "Emitting event processing failure alert: eventType={}, severity={}, error={}",
                eventType,
                severity,
                errorMessage
            );
            
            // Increment alert counter
            Counter.builder(METRIC_PREFIX + ".failure")
                .tag(TAG_EVENT_TYPE, eventType)
                .tag(TAG_SEVERITY, severity)
                .description("Number of event processing failure alerts emitted")
                .register(meterRegistry)
                .increment();
        } catch (Exception e) {
            log.error(
                "Failed to emit processing failure alert: eventType={}, error={}",
                eventType,
                e.getMessage(),
                e
            );
        }
    }
    
    /**
     * Emit an alert for dead letter queue entry.
     * 
     * This method records an alert metric when an event is sent to the dead letter queue.
     * 
     * @param eventType The type of event sent to DLQ
     * @param errorMessage The error message describing why it was sent to DLQ
     */
    public void emitDeadLetterQueueAlert(String eventType, String errorMessage) {
        try {
            log.error(
                "Emitting dead letter queue alert: eventType={}, error={}",
                eventType,
                errorMessage
            );
            
            // Increment DLQ alert counter
            Counter.builder(METRIC_PREFIX + ".dead.letter.queue")
                .tag(TAG_EVENT_TYPE, eventType)
                .tag(TAG_SEVERITY, "CRITICAL")
                .description("Number of dead letter queue alerts emitted")
                .register(meterRegistry)
                .increment();
        } catch (Exception e) {
            log.error(
                "Failed to emit dead letter queue alert: eventType={}, error={}",
                eventType,
                e.getMessage(),
                e
            );
        }
    }
    
    /**
     * Emit an alert for retry exhaustion.
     * 
     * This method records an alert metric when all retries are exhausted for an event.
     * 
     * @param eventType The type of event that exhausted retries
     * @param maxRetries The maximum number of retries attempted
     * @param errorMessage The error message from the last retry attempt
     */
    public void emitRetryExhaustedAlert(String eventType, int maxRetries, String errorMessage) {
        try {
            log.error(
                "Emitting retry exhausted alert: eventType={}, maxRetries={}, error={}",
                eventType,
                maxRetries,
                errorMessage
            );
            
            // Increment retry exhausted alert counter
            Counter.builder(METRIC_PREFIX + ".retry.exhausted")
                .tag(TAG_EVENT_TYPE, eventType)
                .tag(TAG_SEVERITY, "CRITICAL")
                .description("Number of retry exhausted alerts emitted")
                .register(meterRegistry)
                .increment();
        } catch (Exception e) {
            log.error(
                "Failed to emit retry exhausted alert: eventType={}, error={}",
                eventType,
                e.getMessage(),
                e
            );
        }
    }
    
    /**
     * Emit an alert for unsupported event version.
     * 
     * This method records an alert metric when an event with an unsupported version is received.
     * 
     * @param eventType The type of event with unsupported version
     * @param version The unsupported version number
     */
    public void emitUnsupportedVersionAlert(String eventType, int version) {
        try {
            log.warn(
                "Emitting unsupported event version alert: eventType={}, version={}",
                eventType,
                version
            );
            
            // Increment unsupported version alert counter
            Counter.builder(METRIC_PREFIX + ".unsupported.version")
                .tag(TAG_EVENT_TYPE, eventType)
                .tag(TAG_SEVERITY, "ERROR")
                .description("Number of unsupported event version alerts emitted")
                .register(meterRegistry)
                .increment();
        } catch (Exception e) {
            log.error(
                "Failed to emit unsupported version alert: eventType={}, error={}",
                eventType,
                e.getMessage(),
                e
            );
        }
    }
}
