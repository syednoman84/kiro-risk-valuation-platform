package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.DeadLetterQueue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repository for DeadLetterQueue entity.
 * Provides database access for dead letter queue data.
 */
@Repository
public interface DeadLetterQueueRepository extends JpaRepository<DeadLetterQueue, UUID> {
    
    /**
     * Find all dead letter queue entries for a specific tenant with pagination.
     */
    Page<DeadLetterQueue> findByTenantId(String tenantId, Pageable pageable);
    
    /**
     * Find all dead letter queue entries for a specific event type with pagination.
     */
    Page<DeadLetterQueue> findByEventType(String eventType, Pageable pageable);
    
    /**
     * Find all dead letter queue entries for a specific tenant and event type with pagination.
     */
    Page<DeadLetterQueue> findByTenantIdAndEventType(String tenantId, String eventType, Pageable pageable);
    
    /**
     * Find all dead letter queue entries created within a date range with pagination.
     */
    Page<DeadLetterQueue> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    /**
     * Find all dead letter queue entries for a specific tenant created within a date range with pagination.
     */
    Page<DeadLetterQueue> findByTenantIdAndCreatedAtBetween(String tenantId, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    /**
     * Find all dead letter queue entries that have not been retried yet.
     */
    List<DeadLetterQueue> findByRetriedAtIsNull();
    
    /**
     * Find all dead letter queue entries for a specific event ID.
     */
    List<DeadLetterQueue> findByEventId(String eventId);
}
