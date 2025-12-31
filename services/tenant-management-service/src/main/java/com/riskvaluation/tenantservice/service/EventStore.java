package com.riskvaluation.tenantservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.riskvaluation.tenantservice.entity.EventSequence;
import com.riskvaluation.tenantservice.entity.PersistedEvent;
import com.riskvaluation.tenantservice.event.TenantEvent;
import com.riskvaluation.tenantservice.repository.EventSequenceRepository;
import com.riskvaluation.tenantservice.repository.PersistedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service for persisting and querying events.
 * Provides audit trail and event replay capabilities.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventStore {

    private final PersistedEventRepository eventRepository;
    private final EventSequenceRepository sequenceRepository;
    private final ObjectMapper objectMapper;

    /**
     * Persist an event to the event store
     */
    @Transactional
    public void persistEvent(TenantEvent event) {
        try {
            // Get and increment sequence number for this tenant
            long sequenceNumber = getNextSequenceNumber(event.getTenantId());
            event.setSequenceNumber(sequenceNumber);

            // Serialize event to JSON
            String eventPayload = objectMapper.writeValueAsString(event);

            // Create persisted event entity
            PersistedEvent persistedEvent = new PersistedEvent();
            persistedEvent.setEventId(event.getEventId());
            persistedEvent.setEventType(event.getEventType());
            persistedEvent.setTenantId(event.getTenantId());
            persistedEvent.setTimestamp(event.getTimestamp());
            persistedEvent.setSource(event.getSource());
            persistedEvent.setVersion(event.getVersion());
            persistedEvent.setSequenceNumber(sequenceNumber);
            persistedEvent.setUserId(event.getUserId());
            persistedEvent.setUsername(event.getUsername());
            persistedEvent.setEventPayload(eventPayload);

            // Persist to database
            eventRepository.save(persistedEvent);
            log.debug("Event persisted: eventId={}, eventType={}, tenantId={}, sequenceNumber={}",
                    event.getEventId(), event.getEventType(), event.getTenantId(), sequenceNumber);
        } catch (Exception e) {
            log.error("Failed to persist event: {}", event.getEventId(), e);
            throw new RuntimeException("Failed to persist event", e);
        }
    }

    /**
     * Get next sequence number for a tenant
     */
    @Transactional
    public long getNextSequenceNumber(String tenantId) {
        Optional<EventSequence> sequence = sequenceRepository.findById(tenantId);
        EventSequence eventSequence;

        if (sequence.isPresent()) {
            eventSequence = sequence.get();
        } else {
            eventSequence = new EventSequence(tenantId);
            sequenceRepository.save(eventSequence);
        }

        return eventSequence.getAndIncrement();
    }

    /**
     * Get all events for a tenant
     */
    public List<PersistedEvent> getEventsByTenant(String tenantId) {
        return eventRepository.findByTenantIdOrderBySequenceNumberAsc(tenantId);
    }

    /**
     * Get all events of a specific type
     */
    public List<PersistedEvent> getEventsByType(String eventType) {
        return eventRepository.findByEventTypeOrderByTimestampDesc(eventType);
    }

    /**
     * Get events for a tenant of a specific type
     */
    public List<PersistedEvent> getEventsByTenantAndType(String tenantId, String eventType) {
        return eventRepository.findByTenantIdAndEventTypeOrderBySequenceNumberAsc(tenantId, eventType);
    }

    /**
     * Query events with filters
     */
    public Page<PersistedEvent> queryEvents(String tenantId, String eventType, String userId,
                                           LocalDateTime startDate, LocalDateTime endDate,
                                           Pageable pageable) {
        return eventRepository.findEvents(tenantId, eventType, userId, startDate, endDate, pageable);
    }

    /**
     * Get event by ID
     */
    public Optional<PersistedEvent> getEventById(String eventId) {
        return eventRepository.findById(eventId);
    }

    /**
     * Get events within a date range
     */
    public List<PersistedEvent> getEventsByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return eventRepository.findByTimestampBetweenOrderByTimestampAsc(startDate, endDate);
    }

    /**
     * Count events by tenant
     */
    public long countEventsByTenant(String tenantId) {
        return eventRepository.countByTenantId(tenantId);
    }

    /**
     * Count events by type
     */
    public long countEventsByType(String eventType) {
        return eventRepository.countByEventType(eventType);
    }

    /**
     * Deserialize event from persisted data
     */
    public TenantEvent deserializeEvent(PersistedEvent persistedEvent) {
        try {
            return objectMapper.readValue(persistedEvent.getEventPayload(), TenantEvent.class);
        } catch (Exception e) {
            log.error("Failed to deserialize event: {}", persistedEvent.getEventId(), e);
            throw new RuntimeException("Failed to deserialize event", e);
        }
    }
}
