package com.riskvaluation.positionservice.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.riskvaluation.positionservice.cache.TenantCache;
import com.riskvaluation.positionservice.entity.EventConsumptionLog;
import com.riskvaluation.positionservice.event.TenantCreatedEvent;
import com.riskvaluation.positionservice.event.TenantEventProcessor;
import com.riskvaluation.positionservice.event.TenantSchemaInitializer;
import com.riskvaluation.positionservice.metrics.AlertService;
import com.riskvaluation.positionservice.metrics.EventProcessingMetrics;
import com.riskvaluation.positionservice.repository.DeadLetterQueueRepository;
import com.riskvaluation.positionservice.repository.EventConsumptionLogRepository;
import com.riskvaluation.positionservice.repository.TenantEventAuditLogRepository;
import com.riskvaluation.positionservice.service.EventAuditLoggingService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

/**
 * Integration tests for idempotent event processing.
 * 
 * Tests cover:
 * - Event processing state tracking (Requirement 3.1)
 * - Event processing state persistence (Requirement 3.2)
 * - Idempotent event processing (Requirement 3.3)
 * - Event acknowledgment (Requirement 3.7)
 * 
 * Requirements Addressed:
 * - Requirement 3.1: Idempotent event processing
 * - Requirement 3.2: Event ID detection for duplicates
 * - Requirement 3.3: Duplicate event handling
 * - Requirement 3.4: Event processing state persistence
 * - Requirement 3.6: Event marking as processed
 * - Requirement 3.7: Failure handling without marking as processed
 */
@Slf4j
@ExtendWith(MockitoExtension.class)
@DisplayName("Idempotent Event Processing Tests")
public class IdempotentEventProcessingTest {

    @Mock
    private EventConsumptionLogRepository eventConsumptionLogRepository;

    @Mock
    private DeadLetterQueueRepository deadLetterQueueRepository;

    private ObjectMapper objectMapper;

    private TenantEventProcessor eventProcessor;

    private static final String TENANT_ABC = "ABC";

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
        
        eventProcessor = new TenantEventProcessor(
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

    // ==================== Event Processing State Tracking Tests ====================

    @Test
    @DisplayName("State tracking - Should check if event has been processed")
    void testIsEventProcessedCheck() {
        // Arrange
        String eventId = UUID.randomUUID().toString();
        when(eventConsumptionLogRepository.existsByEventId(eventId)).thenReturn(true);

        // Act
        boolean isProcessed = eventProcessor.isEventProcessed(eventId);

        // Assert
        assertTrue(isProcessed);
        verify(eventConsumptionLogRepository, times(1)).existsByEventId(eventId);
    }

    @Test
    @DisplayName("State tracking - Should return false for unprocessed event")
    void testIsEventProcessedReturnsFalseForNewEvent() {
        // Arrange
        String eventId = UUID.randomUUID().toString();
        when(eventConsumptionLogRepository.existsByEventId(eventId)).thenReturn(false);

        // Act
        boolean isProcessed = eventProcessor.isEventProcessed(eventId);

        // Assert
        assertFalse(isProcessed);
        verify(eventConsumptionLogRepository, times(1)).existsByEventId(eventId);
    }

    @Test
    @DisplayName("State tracking - Should detect duplicate events by event ID")
    void testDuplicateEventDetectionByEventId() {
        // Arrange
        String eventId = UUID.randomUUID().toString();
        
        when(eventConsumptionLogRepository.existsByEventId(eventId)).thenReturn(true);

        // Act
        boolean isDuplicate = eventProcessor.isEventProcessed(eventId);

        // Assert
        assertTrue(isDuplicate);
        verify(eventConsumptionLogRepository, times(1)).existsByEventId(eventId);
    }

    // ==================== Event Processing State Persistence Tests ====================

    @Test
    @DisplayName("State persistence - Should create EventConsumptionLog entry")
    void testMarkEventAsProcessedCreatesLogEntry() {
        // Arrange
        String eventId = UUID.randomUUID().toString();
        String tenantId = TENANT_ABC;
        
        TenantCreatedEvent event = new TenantCreatedEvent();
        event.setEventId(eventId);
        event.setTenantId(tenantId);
        event.setTimestamp(LocalDateTime.now());
        event.setVersion(1);
        event.setSource("tenant-management-service");
        event.setTenantName("Test Tenant");
        event.setSchemaName("tenant_abc");
        
        EventConsumptionLog expectedLog = EventConsumptionLog.builder()
            .eventId(eventId)
            .tenantId(tenantId)
            .eventType("TenantCreatedEvent")
            .status("SUCCESS")
            .details(null)
            .build();

        when(eventConsumptionLogRepository.save(any(EventConsumptionLog.class)))
            .thenReturn(expectedLog);

        // Act
        eventProcessor.markEventAsProcessed(event, "SUCCESS", null);

        // Assert
        ArgumentCaptor<EventConsumptionLog> captor = ArgumentCaptor.forClass(EventConsumptionLog.class);
        verify(eventConsumptionLogRepository, times(1)).save(captor.capture());
        
        EventConsumptionLog savedLog = captor.getValue();
        assertEquals(eventId, savedLog.getEventId());
        assertEquals(tenantId, savedLog.getTenantId());
        assertEquals("TenantCreatedEvent", savedLog.getEventType());
        assertEquals("SUCCESS", savedLog.getStatus());
    }

    @Test
    @DisplayName("State persistence - Should store event ID for idempotency")
    void testEventIdStoredForIdempotency() {
        // Arrange
        String eventId = UUID.randomUUID().toString();
        String tenantId = TENANT_ABC;
        
        TenantCreatedEvent event = new TenantCreatedEvent();
        event.setEventId(eventId);
        event.setTenantId(tenantId);
        event.setTimestamp(LocalDateTime.now());
        event.setVersion(1);
        event.setSource("tenant-management-service");
        event.setTenantName("Test Tenant");
        event.setSchemaName("tenant_abc");

        when(eventConsumptionLogRepository.save(any(EventConsumptionLog.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        eventProcessor.markEventAsProcessed(event, "SUCCESS", null);

        // Assert
        ArgumentCaptor<EventConsumptionLog> captor = ArgumentCaptor.forClass(EventConsumptionLog.class);
        verify(eventConsumptionLogRepository, times(1)).save(captor.capture());
        
        EventConsumptionLog savedLog = captor.getValue();
        assertEquals(eventId, savedLog.getEventId());
    }

    @Test
    @DisplayName("State persistence - Should store tenant ID")
    void testTenantIdStored() {
        // Arrange
        String eventId = UUID.randomUUID().toString();
        String tenantId = "XYZ";
        
        TenantCreatedEvent event = new TenantCreatedEvent();
        event.setEventId(eventId);
        event.setTenantId(tenantId);
        event.setTimestamp(LocalDateTime.now());
        event.setVersion(1);
        event.setSource("tenant-management-service");
        event.setTenantName("Test Tenant");
        event.setSchemaName("tenant_xyz");

        when(eventConsumptionLogRepository.save(any(EventConsumptionLog.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        eventProcessor.markEventAsProcessed(event, "SUCCESS", null);

        // Assert
        ArgumentCaptor<EventConsumptionLog> captor = ArgumentCaptor.forClass(EventConsumptionLog.class);
        verify(eventConsumptionLogRepository, times(1)).save(captor.capture());
        
        EventConsumptionLog savedLog = captor.getValue();
        assertEquals(tenantId, savedLog.getTenantId());
    }

    @Test
    @DisplayName("State persistence - Should store event type")
    void testEventTypeStored() {
        // Arrange
        String eventId = UUID.randomUUID().toString();
        String tenantId = TENANT_ABC;
        
        TenantCreatedEvent event = new TenantCreatedEvent();
        event.setEventId(eventId);
        event.setTenantId(tenantId);
        event.setTimestamp(LocalDateTime.now());
        event.setVersion(1);
        event.setSource("tenant-management-service");
        event.setTenantName("Test Tenant");
        event.setSchemaName("tenant_abc");

        when(eventConsumptionLogRepository.save(any(EventConsumptionLog.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        eventProcessor.markEventAsProcessed(event, "SUCCESS", null);

        // Assert
        ArgumentCaptor<EventConsumptionLog> captor = ArgumentCaptor.forClass(EventConsumptionLog.class);
        verify(eventConsumptionLogRepository, times(1)).save(captor.capture());
        
        EventConsumptionLog savedLog = captor.getValue();
        assertEquals("TenantCreatedEvent", savedLog.getEventType());
    }

    @Test
    @DisplayName("State persistence - Should store processing status")
    void testProcessingStatusStored() {
        // Arrange
        String eventId = UUID.randomUUID().toString();
        String tenantId = TENANT_ABC;
        String status = "SUCCESS";
        
        TenantCreatedEvent event = new TenantCreatedEvent();
        event.setEventId(eventId);
        event.setTenantId(tenantId);
        event.setTimestamp(LocalDateTime.now());
        event.setVersion(1);
        event.setSource("tenant-management-service");
        event.setTenantName("Test Tenant");
        event.setSchemaName("tenant_abc");

        when(eventConsumptionLogRepository.save(any(EventConsumptionLog.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        eventProcessor.markEventAsProcessed(event, status, null);

        // Assert
        ArgumentCaptor<EventConsumptionLog> captor = ArgumentCaptor.forClass(EventConsumptionLog.class);
        verify(eventConsumptionLogRepository, times(1)).save(captor.capture());
        
        EventConsumptionLog savedLog = captor.getValue();
        assertEquals(status, savedLog.getStatus());
    }

    @Test
    @DisplayName("State persistence - Should store timestamp")
    void testTimestampStored() {
        // Arrange
        String eventId = UUID.randomUUID().toString();
        String tenantId = TENANT_ABC;
        
        TenantCreatedEvent event = new TenantCreatedEvent();
        event.setEventId(eventId);
        event.setTenantId(tenantId);
        event.setTimestamp(LocalDateTime.now());
        event.setVersion(1);
        event.setSource("tenant-management-service");
        event.setTenantName("Test Tenant");
        event.setSchemaName("tenant_abc");

        when(eventConsumptionLogRepository.save(any(EventConsumptionLog.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        eventProcessor.markEventAsProcessed(event, "SUCCESS", null);

        // Assert
        ArgumentCaptor<EventConsumptionLog> captor = ArgumentCaptor.forClass(EventConsumptionLog.class);
        verify(eventConsumptionLogRepository, times(1)).save(captor.capture());
        
        EventConsumptionLog savedLog = captor.getValue();
        assertNotNull(savedLog.getProcessedAt());
    }
}
