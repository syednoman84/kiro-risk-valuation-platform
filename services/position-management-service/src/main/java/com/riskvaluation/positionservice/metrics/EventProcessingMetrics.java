package com.riskvaluation.positionservice.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Service for collecting and emitting event processing metrics.
 * 
 * This service uses Micrometer to track:
 * - Event count per event type
 * - Processing latency per event type
 * - Success/failure rates per event type
 * - Dead letter queue entries
 * 
 * Metrics are exposed via the /actuator/prometheus endpoint.
 */
@Component
@RequiredArgsConstructor
public class EventProcessingMetrics {
    
    private final MeterRegistry meterRegistry;
    
    private static final String METRIC_PREFIX = "event.processing";
    private static final String TAG_EVENT_TYPE = "eventType";
    private static final String TAG_STATUS = "status";
    
    /**
     * Record the start of event processing.
     * 
     * Returns a Timer.Sample that should be stopped after processing completes.
     * 
     * @param eventType The type of event being processed
     * @return Timer.Sample to be stopped after processing
     */
    public Timer.Sample startEventProcessing(String eventType) {
        return Timer.start(meterRegistry);
    }
    
    /**
     * Record successful event processing.
     * 
     * Increments the success counter and records the processing latency.
     * 
     * @param eventType The type of event that was processed
     * @param sample The Timer.Sample from startEventProcessing
     */
    public void recordEventProcessingSuccess(String eventType, Timer.Sample sample) {
        // Increment success counter
        Counter.builder(METRIC_PREFIX + ".success")
            .tag(TAG_EVENT_TYPE, eventType)
            .description("Number of successfully processed events")
            .register(meterRegistry)
            .increment();
        
        // Record latency
        sample.stop(Timer.builder(METRIC_PREFIX + ".latency")
            .tag(TAG_EVENT_TYPE, eventType)
            .description("Event processing latency in seconds")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry));
    }
    
    /**
     * Record failed event processing.
     * 
     * Increments the failure counter and records the processing latency.
     * 
     * @param eventType The type of event that failed
     * @param sample The Timer.Sample from startEventProcessing
     */
    public void recordEventProcessingFailure(String eventType, Timer.Sample sample) {
        // Increment failure counter
        Counter.builder(METRIC_PREFIX + ".failure")
            .tag(TAG_EVENT_TYPE, eventType)
            .description("Number of failed event processing attempts")
            .register(meterRegistry)
            .increment();
        
        // Record latency
        sample.stop(Timer.builder(METRIC_PREFIX + ".latency")
            .tag(TAG_EVENT_TYPE, eventType)
            .description("Event processing latency in seconds")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry));
    }
    
    /**
     * Record an event sent to the dead letter queue.
     * 
     * @param eventType The type of event sent to DLQ
     */
    public void recordDeadLetterQueueEntry(String eventType) {
        Counter.builder(METRIC_PREFIX + ".dead.letter.queue")
            .tag(TAG_EVENT_TYPE, eventType)
            .description("Number of events sent to dead letter queue")
            .register(meterRegistry)
            .increment();
    }
    
    /**
     * Record a retry attempt.
     * 
     * @param eventType The type of event being retried
     * @param retryCount The retry attempt number
     */
    public void recordRetryAttempt(String eventType, int retryCount) {
        Counter.builder(METRIC_PREFIX + ".retry")
            .tag(TAG_EVENT_TYPE, eventType)
            .tag("retryCount", String.valueOf(retryCount))
            .description("Number of retry attempts")
            .register(meterRegistry)
            .increment();
    }
    
    /**
     * Record an idempotent event (duplicate).
     * 
     * @param eventType The type of event that was a duplicate
     */
    public void recordIdempotentEvent(String eventType) {
        Counter.builder(METRIC_PREFIX + ".idempotent")
            .tag(TAG_EVENT_TYPE, eventType)
            .description("Number of duplicate events detected (idempotent)")
            .register(meterRegistry)
            .increment();
    }
    
    /**
     * Record an unsupported event version.
     * 
     * @param eventType The type of event with unsupported version
     * @param version The unsupported version number
     */
    public void recordUnsupportedEventVersion(String eventType, int version) {
        Counter.builder(METRIC_PREFIX + ".unsupported.version")
            .tag(TAG_EVENT_TYPE, eventType)
            .tag("version", String.valueOf(version))
            .description("Number of events with unsupported versions")
            .register(meterRegistry)
            .increment();
    }
}
