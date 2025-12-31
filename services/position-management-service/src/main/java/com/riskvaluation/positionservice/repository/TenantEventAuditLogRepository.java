package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.TenantEventAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Repository for TenantEventAuditLog entity.
 * Provides database access for tenant event audit log data.
 */
@Repository
public interface TenantEventAuditLogRepository extends JpaRepository<TenantEventAuditLog, UUID> {
    
    /**
     * Find all audit logs for a specific tenant with pagination.
     */
    Page<TenantEventAuditLog> findByTenantId(String tenantId, Pageable pageable);
    
    /**
     * Find all audit logs for a specific event type with pagination.
     */
    Page<TenantEventAuditLog> findByEventType(String eventType, Pageable pageable);
    
    /**
     * Find all audit logs for a specific tenant and event type with pagination.
     */
    Page<TenantEventAuditLog> findByTenantIdAndEventType(String tenantId, String eventType, Pageable pageable);
    
    /**
     * Find all audit logs for a specific action with pagination.
     */
    Page<TenantEventAuditLog> findByAction(String action, Pageable pageable);
    
    /**
     * Find all audit logs for a specific tenant and action with pagination.
     */
    Page<TenantEventAuditLog> findByTenantIdAndAction(String tenantId, String action, Pageable pageable);
    
    /**
     * Find all audit logs within a date range with pagination.
     */
    Page<TenantEventAuditLog> findByTimestampBetween(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    /**
     * Find all audit logs for a specific tenant within a date range with pagination.
     */
    Page<TenantEventAuditLog> findByTenantIdAndTimestampBetween(String tenantId, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    /**
     * Find all audit logs for a specific status with pagination.
     */
    Page<TenantEventAuditLog> findByStatus(String status, Pageable pageable);
    
    /**
     * Find all audit logs for a specific event ID with pagination.
     */
    Page<TenantEventAuditLog> findByEventId(String eventId, Pageable pageable);
}
