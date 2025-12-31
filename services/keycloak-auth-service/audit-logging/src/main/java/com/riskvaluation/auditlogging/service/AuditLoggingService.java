package com.riskvaluation.auditlogging.service;

import com.riskvaluation.auditlogging.entity.AuditEventType;
import com.riskvaluation.auditlogging.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service interface for audit logging operations.
 */
public interface AuditLoggingService {

    /**
     * Log a user login event.
     */
    void logLogin(String userId, String tenantId, String userRoles);

    /**
     * Log a user logout event.
     */
    void logLogout(String userId, String tenantId);

    /**
     * Log a role assignment event.
     */
    void logRoleAssignment(String userId, String tenantId, String assignedRole, String assignedBy);

    /**
     * Log a role change event.
     */
    void logRoleChange(String userId, String tenantId, String oldRoles, String newRoles, String changedBy);

    /**
     * Log a user deactivation event.
     */
    void logUserDeactivation(String userId, String tenantId, String deactivatedBy);

    /**
     * Log a generic audit event.
     */
    void logEvent(String userId, String tenantId, AuditEventType eventType, 
                  String description, String userRoles, String outcome);

    /**
     * Log a generic audit event with additional context.
     */
    void logEvent(String userId, String tenantId, AuditEventType eventType, 
                  String description, String userRoles, String outcome, String additionalContext);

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
    List<AuditLog> findByDateRange(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * Find audit logs by user ID and tenant ID.
     */
    List<AuditLog> findByUserIdAndTenantId(String userId, String tenantId);

    /**
     * Find audit logs by tenant ID and event type.
     */
    List<AuditLog> findByTenantIdAndEventType(String tenantId, AuditEventType eventType);

    /**
     * Find audit logs by user ID and date range.
     */
    List<AuditLog> findByUserIdAndDateRange(String userId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * Find audit logs by tenant ID and date range with pagination.
     */
    Page<AuditLog> findByTenantIdAndDateRange(String tenantId, LocalDateTime startTime, 
                                              LocalDateTime endTime, Pageable pageable);

    /**
     * Find audit logs by multiple filters with pagination.
     */
    Page<AuditLog> findByFilters(String userId, String tenantId, AuditEventType eventType,
                                 LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

    /**
     * Find audit logs by user roles.
     */
    List<AuditLog> findByUserRole(String role);

    /**
     * Find audit logs by tenant ID and user role.
     */
    List<AuditLog> findByTenantIdAndUserRole(String tenantId, String role);

    /**
     * Get all audit logs.
     */
    List<AuditLog> getAllAuditLogs();

    /**
     * Delete audit logs older than a specified date.
     */
    void deleteOlderThan(LocalDateTime date);
}
