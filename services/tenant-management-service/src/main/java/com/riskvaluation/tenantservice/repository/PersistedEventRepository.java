package com.riskvaluation.tenantservice.repository;

import com.riskvaluation.tenantservice.entity.PersistedEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for persisted events.
 */
@Repository
public interface PersistedEventRepository extends JpaRepository<PersistedEvent, String> {

    /**
     * Find all events for a specific tenant
     */
    List<PersistedEvent> findByTenantIdOrderBySequenceNumberAsc(String tenantId);

    /**
     * Find all events of a specific type
     */
    List<PersistedEvent> findByEventTypeOrderByTimestampDesc(String eventType);

    /**
     * Find events by tenant and event type
     */
    List<PersistedEvent> findByTenantIdAndEventTypeOrderBySequenceNumberAsc(String tenantId, String eventType);

    /**
     * Query events with pagination
     */
    @Query("SELECT e FROM PersistedEvent e WHERE " +
            "(:tenantId IS NULL OR e.tenantId = :tenantId) AND " +
            "(:eventType IS NULL OR e.eventType = :eventType) AND " +
            "(:userId IS NULL OR e.userId = :userId) AND " +
            "(:startDate IS NULL OR e.timestamp >= :startDate) AND " +
            "(:endDate IS NULL OR e.timestamp <= :endDate) " +
            "ORDER BY e.timestamp DESC")
    Page<PersistedEvent> findEvents(
            @Param("tenantId") String tenantId,
            @Param("eventType") String eventType,
            @Param("userId") String userId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable
    );

    /**
     * Find events within a date range
     */
    List<PersistedEvent> findByTimestampBetweenOrderByTimestampAsc(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Count events by tenant
     */
    long countByTenantId(String tenantId);

    /**
     * Count events by event type
     */
    long countByEventType(String eventType);
}
