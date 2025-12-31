package com.riskvaluation.tenantservice.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Service for collecting and tracking event publishing metrics.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventMetricsCollector {

    private final MeterRegistry meterRegistry;

    private final ConcurrentHashMap<String, AtomicLong> eventCountByType = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicLong> failureCountByType = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicLong> retryCountByType = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Timer> latencyTimerByType = new ConcurrentHashMap<>();

    /**
     * Record successful event publication
     */
    public void recordEventPublished(String eventType, long latencyMs) {
        // Increment counter
        eventCountByType.computeIfAbsent(eventType, k -> new AtomicLong(0)).incrementAndGet();

        // Record latency
        Timer timer = latencyTimerByType.computeIfAbsent(eventType, k ->
                Timer.builder("event.publish.latency")
                        .tag("eventType", eventType)
                        .register(meterRegistry)
        );
        timer.record(latencyMs, java.util.concurrent.TimeUnit.MILLISECONDS);

        // Record counter metric
        Counter.builder("event.published")
                .tag("eventType", eventType)
                .register(meterRegistry)
                .increment();

        log.debug("Event published metric recorded: eventType={}, latency={}ms", eventType, latencyMs);
    }

    /**
     * Record failed event publication
     */
    public void recordEventFailure(String eventType, String reason) {
        failureCountByType.computeIfAbsent(eventType, k -> new AtomicLong(0)).incrementAndGet();

        Counter.builder("event.publish.failure")
                .tag("eventType", eventType)
                .tag("reason", reason != null ? reason : "unknown")
                .register(meterRegistry)
                .increment();

        log.debug("Event failure metric recorded: eventType={}, reason={}", eventType, reason);
    }

    /**
     * Record event retry
     */
    public void recordEventRetry(String eventType, int attemptNumber) {
        retryCountByType.computeIfAbsent(eventType, k -> new AtomicLong(0)).incrementAndGet();

        Counter.builder("event.publish.retry")
                .tag("eventType", eventType)
                .tag("attempt", String.valueOf(attemptNumber))
                .register(meterRegistry)
                .increment();

        log.debug("Event retry metric recorded: eventType={}, attempt={}", eventType, attemptNumber);
    }

    /**
     * Get total events published by type
     */
    public long getTotalPublishedByType(String eventType) {
        return eventCountByType.getOrDefault(eventType, new AtomicLong(0)).get();
    }

    /**
     * Get total failures by type
     */
    public long getTotalFailuresByType(String eventType) {
        return failureCountByType.getOrDefault(eventType, new AtomicLong(0)).get();
    }

    /**
     * Get total retries by type
     */
    public long getTotalRetriesByType(String eventType) {
        return retryCountByType.getOrDefault(eventType, new AtomicLong(0)).get();
    }

    /**
     * Get success rate for event type
     */
    public double getSuccessRateByType(String eventType) {
        long total = getTotalPublishedByType(eventType);
        long failures = getTotalFailuresByType(eventType);

        if (total == 0) {
            return 0.0;
        }

        return ((double) (total - failures) / total) * 100;
    }

    /**
     * Get average latency for event type
     */
    public double getAverageLatencyByType(String eventType) {
        Timer timer = latencyTimerByType.get(eventType);
        if (timer == null) {
            return 0.0;
        }
        return timer.mean(java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    /**
     * Get metrics summary
     */
    public EventMetricsSummary getMetricsSummary() {
        EventMetricsSummary summary = new EventMetricsSummary();

        eventCountByType.forEach((eventType, count) -> {
            summary.addMetric(eventType,
                    count.get(),
                    getTotalFailuresByType(eventType),
                    getTotalRetriesByType(eventType),
                    getSuccessRateByType(eventType),
                    getAverageLatencyByType(eventType)
            );
        });

        return summary;
    }

    /**
     * Metrics summary DTO
     */
    public static class EventMetricsSummary {
        private final ConcurrentHashMap<String, EventTypeMetrics> metrics = new ConcurrentHashMap<>();

        public void addMetric(String eventType, long published, long failures, long retries,
                            double successRate, double avgLatency) {
            metrics.put(eventType, new EventTypeMetrics(eventType, published, failures, retries, successRate, avgLatency));
        }

        public ConcurrentHashMap<String, EventTypeMetrics> getMetrics() {
            return metrics;
        }

        public static class EventTypeMetrics {
            public final String eventType;
            public final long published;
            public final long failures;
            public final long retries;
            public final double successRate;
            public final double avgLatency;

            public EventTypeMetrics(String eventType, long published, long failures, long retries,
                                   double successRate, double avgLatency) {
                this.eventType = eventType;
                this.published = published;
                this.failures = failures;
                this.retries = retries;
                this.successRate = successRate;
                this.avgLatency = avgLatency;
            }
        }
    }
}
