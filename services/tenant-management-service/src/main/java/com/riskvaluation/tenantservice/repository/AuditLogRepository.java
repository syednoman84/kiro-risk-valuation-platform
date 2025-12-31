package com.riskvaluation.tenantservice.repository;

import com.riskvaluation.tenantservice.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repository for AuditLog entity.
 * Provides CRUD operations and custom query methods for audit log management.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    /**
     * Find all audit logs for a specific tenant with pagination.
     *
     * @param tenantId the tenant ID to filter by
     * @param pageable pagination information
     * @return page of audit logs for the tenant
     */
    @Query("SELECT a FROM AuditLog a WHERE a.tenantId = :tenantId ORDER BY a.timestamp DESC")
    Page<AuditLog> findByTenantId(@Param("tenantId") String tenantId, Pageable pageable);

    /**
     * Find all audit logs for a specific tenant without pagination.
     *
     * @param tenantId the tenant ID to filter by
     * @return list of audit logs for the tenant
     */
    @Query("SELECT a FROM AuditLog a WHERE a.tenantId = :tenantId ORDER BY a.timestamp DESC")
    List<AuditLog> findByTenantId(@Param("tenantId") String tenantId);

    /**
     * Find all audit logs for a specific user with pagination.
     *
     * @param userId the user ID to filter by
     * @param pageable pagination information
     * @return page of audit logs for the user
     */
    @Query("SELECT a FROM AuditLog a WHERE a.userId = :userId ORDER BY a.timestamp DESC")
    Page<AuditLog> findByUserId(@Param("userId") String userId, Pageable pageable);

    /**
     * Find all audit logs for a specific user without pagination.
     *
     * @param userId the user ID to filter by
     * @return list of audit logs for the user
     */
    @Query("SELECT a FROM AuditLog a WHERE a.userId = :userId ORDER BY a.timestamp DESC")
    List<AuditLog> findByUserId(@Param("userId") String userId);

    /**
     * Find audit logs by action type with pagination.
     *
     * @param action the action to filter by (CREATE, UPDATE, DELETE, ACTIVATE, DEACTIVATE)
     * @param pageable pagination information
     * @return page of audit logs with the specified action
     */
    @Query("SELECT a FROM AuditLog a WHERE a.action = :action ORDER BY a.timestamp DESC")
    Page<AuditLog> findByAction(@Param("action") String action, Pageable pageable);

    /**
     * Find audit logs by status with pagination.
     *
     * @param status the status to filter by (SUCCESS, FAILURE)
     * @param pageable pagination information
     * @return page of audit logs with the specified status
     */
    @Query("SELECT a FROM AuditLog a WHERE a.status = :status ORDER BY a.timestamp DESC")
    Page<AuditLog> findByStatus(@Param("status") String status, Pageable pageable);

    /**
     * Find audit logs within a date range with pagination.
     *
     * @param startDate the start date (inclusive)
     * @param endDate the end date (inclusive)
     * @param pageable pagination information
     * @return page of audit logs within the date range
     */
    @Query("SELECT a FROM AuditLog a WHERE a.timestamp >= :startDate AND a.timestamp <= :endDate ORDER BY a.timestamp DESC")
    Page<AuditLog> findByTimestampBetween(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate, Pageable pageable);

    /**
     * Find audit logs by tenant ID and action with pagination.
     *
     * @param tenantId the tenant ID to filter by
     * @param action the action to filter by
     * @param pageable pagination information
     * @return page of audit logs matching both criteria
     */
    @Query("SELECT a FROM AuditLog a WHERE a.tenantId = :tenantId AND a.action = :action ORDER BY a.timestamp DESC")
    Page<AuditLog> findByTenantIdAndAction(@Param("tenantId") String tenantId, @Param("action") String action, Pageable pageable);

    /**
     * Find audit logs by tenant ID and status with pagination.
     *
     * @param tenantId the tenant ID to filter by
     * @param status the status to filter by
     * @param pageable pagination information
     * @return page of audit logs matching both criteria
     */
    @Query("SELECT a FROM AuditLog a WHERE a.tenantId = :tenantId AND a.status = :status ORDER BY a.timestamp DESC")
    Page<AuditLog> findByTenantIdAndStatus(@Param("tenantId") String tenantId, @Param("status") String status, Pageable pageable);

    /**
     * Find audit logs by tenant ID and user ID with pagination.
     *
     * @param tenantId the tenant ID to filter by
     * @param userId the user ID to filter by
     * @param pageable pagination information
     * @return page of audit logs matching both criteria
     */
    @Query("SELECT a FROM AuditLog a WHERE a.tenantId = :tenantId AND a.userId = :userId ORDER BY a.timestamp DESC")
    Page<AuditLog> findByTenantIdAndUserId(@Param("tenantId") String tenantId, @Param("userId") String userId, Pageable pageable);

    /**
     * Find audit logs by tenant ID, action, and status with pagination.
     *
     * @param tenantId the tenant ID to filter by
     * @param action the action to filter by
     * @param status the status to filter by
     * @param pageable pagination information
     * @return page of audit logs matching all criteria
     */
    @Query("SELECT a FROM AuditLog a WHERE a.tenantId = :tenantId AND a.action = :action AND a.status = :status ORDER BY a.timestamp DESC")
    Page<AuditLog> findByTenantIdAndActionAndStatus(@Param("tenantId") String tenantId, @Param("action") String action, @Param("status") String status, Pageable pageable);

    /**
     * Find audit logs by tenant ID within a date range with pagination.
     *
     * @param tenantId the tenant ID to filter by
     * @param startDate the start date (inclusive)
     * @param endDate the end date (inclusive)
     * @param pageable pagination information
     * @return page of audit logs matching all criteria
     */
    @Query("SELECT a FROM AuditLog a WHERE a.tenantId = :tenantId AND a.timestamp >= :startDate AND a.timestamp <= :endDate ORDER BY a.timestamp DESC")
    Page<AuditLog> findByTenantIdAndTimestampBetween(@Param("tenantId") String tenantId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate, Pageable pageable);

    /**
     * Count audit logs for a specific tenant.
     *
     * @param tenantId the tenant ID to count for
     * @return count of audit logs for the tenant
     */
    @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.tenantId = :tenantId")
    long countByTenantId(@Param("tenantId") String tenantId);

    /**
     * Count audit logs for a specific user.
     *
     * @param userId the user ID to count for
     * @return count of audit logs for the user
     */
    @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.userId = :userId")
    long countByUserId(@Param("userId") String userId);

    /**
     * Count failed operations for a specific tenant.
     *
     * @param tenantId the tenant ID to count for
     * @return count of failed operations for the tenant
     */
    @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.tenantId = :tenantId AND a.status = 'FAILURE'")
    long countFailuresByTenantId(@Param("tenantId") String tenantId);
}
