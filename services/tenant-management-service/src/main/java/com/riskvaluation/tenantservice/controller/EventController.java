package com.riskvaluation.tenantservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.riskvaluation.tenantservice.dto.EventFilterRequest;
import com.riskvaluation.tenantservice.dto.EventResponse;
import com.riskvaluation.tenantservice.entity.PersistedEvent;
import com.riskvaluation.tenantservice.service.EventStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST controller for querying events and audit trails.
 * Provides endpoints for retrieving event history and filtering events.
 */
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@Slf4j
public class EventController {

    private final EventStore eventStore;
    private final ObjectMapper objectMapper;

    /**
     * Query events with filters
     */
    @PostMapping("/query")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<EventResponse>> queryEvents(
            @RequestBody EventFilterRequest filter,
            Pageable pageable) {
        log.info("Querying events with filter: tenantId={}, eventType={}, userId={}",
                filter.getTenantId(), filter.getEventType(), filter.getUserId());

        try {
            Page<PersistedEvent> events = eventStore.queryEvents(
                    filter.getTenantId(),
                    filter.getEventType(),
                    filter.getUserId(),
                    filter.getStartDate(),
                    filter.getEndDate(),
                    pageable
            );

            Page<EventResponse> responses = events.map(this::convertToResponse);
            return ResponseEntity.ok(responses);
        } catch (Exception e) {
            log.error("Failed to query events: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get events for a specific tenant
     */
    @GetMapping("/tenant/{tenantId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ANALYST')")
    public ResponseEntity<List<EventResponse>> getEventsByTenant(
            @PathVariable String tenantId) {
        log.info("Retrieving events for tenant: {}", tenantId);

        try {
            List<PersistedEvent> events = eventStore.getEventsByTenant(tenantId);
            List<EventResponse> responses = events.stream()
                    .map(this::convertToResponse)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(responses);
        } catch (Exception e) {
            log.error("Failed to retrieve events for tenant {}: {}", tenantId, e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get events of a specific type
     */
    @GetMapping("/type/{eventType}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<EventResponse>> getEventsByType(
            @PathVariable String eventType) {
        log.info("Retrieving events of type: {}", eventType);

        try {
            List<PersistedEvent> events = eventStore.getEventsByType(eventType);
            List<EventResponse> responses = events.stream()
                    .map(this::convertToResponse)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(responses);
        } catch (Exception e) {
            log.error("Failed to retrieve events of type {}: {}", eventType, e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get a specific event by ID
     */
    @GetMapping("/{eventId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EventResponse> getEventById(
            @PathVariable String eventId) {
        log.info("Retrieving event: {}", eventId);

        try {
            var event = eventStore.getEventById(eventId);
            if (event.isPresent()) {
                return ResponseEntity.ok(convertToResponse(event.get()));
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Failed to retrieve event {}: {}", eventId, e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get event statistics
     */
    @GetMapping("/stats/tenant/{tenantId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EventStatsResponse> getEventStats(
            @PathVariable String tenantId) {
        log.info("Retrieving event statistics for tenant: {}", tenantId);

        try {
            long eventCount = eventStore.countEventsByTenant(tenantId);
            EventStatsResponse stats = new EventStatsResponse(tenantId, eventCount);
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            log.error("Failed to retrieve event statistics for tenant {}: {}", tenantId, e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Convert PersistedEvent to EventResponse
     */
    private EventResponse convertToResponse(PersistedEvent event) {
        EventResponse response = new EventResponse();
        response.setEventId(event.getEventId());
        response.setEventType(event.getEventType());
        response.setTenantId(event.getTenantId());
        response.setTimestamp(event.getTimestamp());
        response.setSource(event.getSource());
        response.setVersion(event.getVersion());
        response.setSequenceNumber(event.getSequenceNumber());
        response.setUserId(event.getUserId());
        response.setUsername(event.getUsername());

        // Parse JSON payload
        try {
            if (event.getEventPayload() != null) {
                response.setPayload(objectMapper.readValue(event.getEventPayload(), java.util.Map.class));
            }
        } catch (Exception e) {
            log.warn("Failed to parse event payload for event {}: {}", event.getEventId(), e.getMessage());
        }

        return response;
    }

    /**
     * Event statistics response DTO
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class EventStatsResponse {
        private String tenantId;
        private long eventCount;
    }
}
