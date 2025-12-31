package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.EventConsumptionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for EventConsumptionLog entity.
 * Provides database access for event consumption log data.
 */
@Repository
public interface EventConsumptionLogRepository extends JpaRepository<EventConsumptionLog, UUID> {
    
    /**
     * Find an event consumption log by event ID.
     * Used for idempotency checks.
     */
    Optional<EventConsumptionLog> findByEventId(String eventId);
    
    /**
     * Find all event consumption logs for a specific tenant with pagination.
     */
    Page<EventConsumptionLog> findByTenantId(String tenantId, Pageable pageable);
    
    /**
     * Find all event consumption logs for a specific event type with pagination.
     */
    Page<EventConsumptionLog> findByEventType(String eventType, Pageable pageable);
    
    /**
     * Find all event consumption logs for a specific tenant and event type with pagination.
     */
    Page<EventConsumptionLog> findByTenantIdAndEventType(String tenantId, String eventType, Pageable pageable);
    
    /**
     * Find all event consumption logs within a date range with pagination.
     */
    Page<EventConsumptionLog> findByProcessedAtBetween(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    /**
     * Find all event consumption logs for a specific tenant within a date range with pagination.
     */
    Page<EventConsumptionLog> findByTenantIdAndProcessedAtBetween(String tenantId, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    /**
     * Find all event consumption logs with a specific status with pagination.
     */
    Page<EventConsumptionLog> findByStatus(String status, Pageable pageable);
    
    /**
     * Check if an event has been processed (idempotency check).
     */
    boolean existsByEventId(String eventId);
}
