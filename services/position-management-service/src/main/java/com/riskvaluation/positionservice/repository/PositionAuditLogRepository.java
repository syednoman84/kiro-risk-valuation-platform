package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.PositionAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Repository for PositionAuditLog entity.
 * Provides database access for audit log data.
 */
@Repository
public interface PositionAuditLogRepository extends JpaRepository<PositionAuditLog, UUID> {
    
    /**
     * Find all audit logs for a specific position file with pagination.
     */
    Page<PositionAuditLog> findByPositionPositionId(UUID positionId, Pageable pageable);
    
    /**
     * Find all audit logs for a specific user with pagination.
     */
    Page<PositionAuditLog> findByUserId(String userId, Pageable pageable);
    
    /**
     * Find all audit logs within a date range with pagination.
     */
    Page<PositionAuditLog> findByTimestampBetween(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    /**
     * Find all audit logs for a specific position file and user.
     */
    Page<PositionAuditLog> findByPositionPositionIdAndUserId(UUID positionId, String userId, Pageable pageable);
}
