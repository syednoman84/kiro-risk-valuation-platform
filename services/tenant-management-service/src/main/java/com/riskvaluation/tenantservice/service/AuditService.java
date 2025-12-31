package com.riskvaluation.tenantservice.service;

import com.riskvaluation.tenantservice.dto.AuditLogFilter;
import com.riskvaluation.tenantservice.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Service interface for audit logging operations.
 * 
 * Handles all audit logging for tenant management operations:
 * - Logging all CRUD operations
 * - Querying audit logs with various filters
 * - Tracking user actions and timestamps
 * 
 * Requirements Addressed:
 * - Requirement 9: Audit logging
 */
public interface AuditService {

    /**
     * Log a tenant management operation.
     * 
     * Creates an audit log entry with complete operation details.
     * 
     * @param tenantId the tenant ID being operated on
     * @param userId the ID of the user performing the operation
     * @param username the username of the user performing the operation
     * @param action the action performed (CREATE, UPDATE, DELETE, ACTIVATE, DEACTIVATE)
     * @param resource the resource being operated on (e.g., "TENANT")
     * @param status the operation status (SUCCESS, FAILURE)
     * @param details additional operation details
     * 
     * Validates: Requirements 9.1, 9.2, 9.3, 9.4, 9.5
     */
    void logOperation(String tenantId, String userId, String username, 
                     String action, String resource, String status, String details);

    /**
     * Query audit logs with filtering and pagination.
     * 
     * Supports complex filtering by tenant, user, action, status, and date range.
     * 
     * @param filter the filter criteria
     * @param pageable pagination information
     * @return page of audit logs matching the filter
     * 
     * Validates: Requirements 9.5
     */
    Page<AuditLog> queryLogs(AuditLogFilter filter, Pageable pageable);

    /**
     * Get all audit logs for a specific tenant.
     * 
     * @param tenantId the tenant ID to filter by
     * @return list of audit logs for the tenant
     * 
     * Validates: Requirements 9.1, 9.5
     */
    List<AuditLog> getLogsByTenant(String tenantId);

    /**
     * Get all audit logs for a specific user.
     * 
     * @param userId the user ID to filter by
     * @return list of audit logs for the user
     * 
     * Validates: Requirements 9.1, 9.5
     */
    List<AuditLog> getLogsByUser(String userId);
}
