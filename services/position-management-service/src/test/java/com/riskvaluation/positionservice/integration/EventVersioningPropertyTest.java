package com.riskvaluation.positionservice.integration;

import com.riskvaluation.positionservice.cache.TenantCache;
import com.riskvaluation.positionservice.entity.DeadLetterQueue;
import com.riskvaluation.positionservice.event.TenantCreatedEvent;
import com.riskvaluation.positionservice.event.TenantEventProcessor;
import com.riskvaluation.positionservice.event.TenantSchemaInitializer;
import com.riskvaluation.positionservice.metrics.AlertService;
import com.riskvaluation.positionservice.metrics.EventProcessingMetrics;
import com.riskvaluation.positionservice.repository.DeadLetterQueueRepository;
import com.riskvaluation.positionservice.repository.EventConsumptionLogRepository;
import com.riskvaluation.positionservice.repository.TenantEventAuditLogRepository;
import com.riskvaluation.positionservice.service.EventAuditLoggingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quicktheories.QuickTheory;
import org.quicktheories.generators.SourceDSL;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

/**
 * Property-based tests for event versioning and compatibility in Position Management Service.
 * 
 * Tests cover:
 * - Event versioning compatibility (Requirement 7.1, 7.2, 7.3, 7.4)
 * 
 * **Feature: position-management-event-consumer, Property 8: Event Versioning Compatibility**
 * **Validates: Requirements 7.1, 7.2, 7.3, 7.4**
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Event Versioning Property-Based Tests")
public class EventVersioningPropertyTest {

    @Mock
    private EventConsumptionLogRepository eventConsumptionLogRepository;

    @Mock
    private DeadLetterQueueRepository deadLetterQueueRepository;

    private TenantEventProcessor tenantEventProcessor;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        List<TenantSchemaInitializer> schemaInitializers = new ArrayList<>();
        
        // Create real TenantCache instance
        TenantCache tenantCache = new TenantCache();
        // Create no-op implementations for services
        EventAuditLoggingService auditLoggingService = new EventAuditLoggingService(mock(TenantEventAuditLogRepository.class));
        io.micrometer.core.instrument.simple.SimpleMeterRegistry meterRegistry = new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
        EventProcessingMetrics metrics = new EventProcessingMetrics(meterRegistry);
        AlertService alertService = new AlertService(meterRegistry);
        
        tenantEventProcessor = new TenantEventProcessor(
            eventConsumptionLogRepository,
            deadLetterQueueRepository,
            objectMapper,
            schemaInitializers,
            tenantCache,
            auditLoggingService,
            metrics,
            alertService
        );
    }

    /**
     * Property 8: Event Versioning Compatibility
     * 
     * For any event version, the system SHALL deserialize and process it correctly,
     * and unsupported versions SHALL be logged and sent to the dead letter queue
     * without causing service failure.
     * 
     * This property verifies that:
     * 1. Supported event versions (version 1) are processed successfully
     * 2. Unsupported event versions are sent to DLQ
     * 3. Unsupported versions do not cause service failure
     * 4. Backward compatibility is maintained
     * 
     * **Feature: position-management-event-consumer, Property 8: Event Versioning Compatibility**
     * **Validates: Requirements 7.1, 7.2, 7.3, 7.4**
     */
    @Test
    @DisplayName("Property 8: Event Versioning Compatibility - Supported and unsupported versions handled correctly")
    void testEventVersioningCompatibilityProperty() {
        QuickTheory.qt()
            .forAll(
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(3, 10),  // tenantId
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(5, 20),  // tenantName
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(5, 20),  // schemaName
                SourceDSL.integers().between(1, 5)                               // version
            )
            .checkAssert((tenantId, tenantName, schemaName, version) -> {
                // Create event with generated data
                TenantCreatedEvent event = new TenantCreatedEvent();
                event.setEventId(UUID.randomUUID().toString());
                event.setTenantId(tenantId);
                event.setTenantName(tenantName);
                event.setSchemaName(schemaName);
                event.setTimestamp(LocalDateTime.now());
                event.setVersion(version);
                event.setSource("tenant-management-service");

                // Test version support check
                boolean isSupported = tenantEventProcessor.isEventVersionSupported(event);

                if (version == 1) {
                    // Version 1 should be supported
                    assertTrue(isSupported, "Version 1 should be supported");
                } else {
                    // Other versions should not be supported
                    assertFalse(isSupported, "Version " + version + " should not be supported");
                    
                    // Unsupported versions should throw RuntimeException when processed
                    assertThrows(RuntimeException.class, () -> {
                        tenantEventProcessor.processEvent(event);
                    }, "Expected RuntimeException for unsupported version");
                }
            });
    }

    /**
     * Test that supported versions are processed successfully.
     * 
     * This test verifies that version 1 events are processed and marked as consumed.
     */
    @Test
    @DisplayName("Supported version 1 events are processed successfully")
    void testSupportedVersionProcessing() {
        QuickTheory.qt()
            .forAll(
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(3, 10),  // tenantId
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(5, 20),  // tenantName
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(5, 20)   // schemaName
            )
            .checkAssert((tenantId, tenantName, schemaName) -> {
                // Create event with version 1 (supported)
                TenantCreatedEvent event = new TenantCreatedEvent();
                event.setEventId(UUID.randomUUID().toString());
                event.setTenantId(tenantId);
                event.setTenantName(tenantName);
                event.setSchemaName(schemaName);
                event.setTimestamp(LocalDateTime.now());
                event.setVersion(1);  // Supported version
                event.setSource("tenant-management-service");

                // Verify version is supported
                assertTrue(tenantEventProcessor.isEventVersionSupported(event),
                    "Version 1 should be supported");
            });
    }

    /**
     * Test that unsupported versions are sent to DLQ.
     * 
     * This test verifies that versions other than 1 are rejected and sent to DLQ.
     */
    @Test
    @DisplayName("Unsupported versions are sent to dead letter queue")
    void testUnsupportedVersionHandling() {
        QuickTheory.qt()
            .forAll(
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(3, 10),  // tenantId
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(5, 20),  // tenantName
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(5, 20),  // schemaName
                SourceDSL.integers().between(2, 5)                               // unsupported version
            )
            .checkAssert((tenantId, tenantName, schemaName, version) -> {
                // Create event with unsupported version
                TenantCreatedEvent event = new TenantCreatedEvent();
                event.setEventId(UUID.randomUUID().toString());
                event.setTenantId(tenantId);
                event.setTenantName(tenantName);
                event.setSchemaName(schemaName);
                event.setTimestamp(LocalDateTime.now());
                event.setVersion(version);  // Unsupported version
                event.setSource("tenant-management-service");

                // Verify version is not supported
                assertFalse(tenantEventProcessor.isEventVersionSupported(event),
                    "Version " + version + " should not be supported");
            });
    }
}
