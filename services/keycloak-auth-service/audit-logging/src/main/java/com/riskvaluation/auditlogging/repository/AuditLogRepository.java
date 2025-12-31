package com.riskvaluation.auditlogging.repository;

import com.riskvaluation.auditlogging.entity.AuditEventType;
import com.riskvaluation.auditlogging.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for accessing audit log entries with filtering capabilities.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /**
     * Find audit logs by user ID.
     */
    List<AuditLog> findByUserId(String userId);

    /**
     * Find audit logs by tenant ID.
     */
    List<AuditLog> findByTenantId(String tenantId);

    /**
     * Find audit logs by event type.
     */
    List<AuditLog> findByEventType(AuditEventType eventType);

    /**
     * Find audit logs within a date range.
     */
    List<AuditLog> findByTimestampBetween(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * Find audit logs by user ID and tenant ID.
     */
    List<AuditLog> findByUserIdAndTenantId(String userId, String tenantId);

    /**
     * Find audit logs by tenant ID and event type.
     */
    List<AuditLog> findByTenantIdAndEventType(String tenantId, AuditEventType eventType);

    /**
     * Find audit logs by tenant ID and date range with pagination.
     */
    Page<AuditLog> findByTenantIdAndTimestampBetween(String tenantId, LocalDateTime startTime, 
                                                      LocalDateTime endTime, Pageable pageable);

    /**
     * Find audit logs by user ID and date range.
     */
    List<AuditLog> findByUserIdAndTimestampBetween(String userId, LocalDateTime startTime, 
                                                    LocalDateTime endTime);

    /**
     * Complex query to find audit logs with multiple filters.
     */
    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:userId IS NULL OR a.userId = :userId) AND " +
           "(:tenantId IS NULL OR a.tenantId = :tenantId) AND " +
           "(:eventType IS NULL OR a.eventType = :eventType) AND " +
           "(:startTime IS NULL OR a.timestamp >= :startTime) AND " +
           "(:endTime IS NULL OR a.timestamp <= :endTime)")
    Page<AuditLog> findByFilters(@Param("userId") String userId,
                                 @Param("tenantId") String tenantId,
                                 @Param("eventType") AuditEventType eventType,
                                 @Param("startTime") LocalDateTime startTime,
                                 @Param("endTime") LocalDateTime endTime,
                                 Pageable pageable);

    /**
     * Find audit logs by user roles (partial match).
     */
    @Query("SELECT a FROM AuditLog a WHERE a.userRoles LIKE %:role%")
    List<AuditLog> findByUserRolesContaining(@Param("role") String role);

    /**
     * Find audit logs by tenant ID and user roles.
     */
    @Query("SELECT a FROM AuditLog a WHERE a.tenantId = :tenantId AND a.userRoles LIKE %:role%")
    List<AuditLog> findByTenantIdAndUserRolesContaining(@Param("tenantId") String tenantId,
                                                        @Param("role") String role);
}
