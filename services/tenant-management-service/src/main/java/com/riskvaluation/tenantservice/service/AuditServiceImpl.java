package com.riskvaluation.tenantservice.service;

import com.riskvaluation.tenantservice.dto.AuditLogFilter;
import com.riskvaluation.tenantservice.entity.AuditLog;
import com.riskvaluation.tenantservice.repository.AuditLogRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Implementation of AuditService for audit logging operations.
 * 
 * Handles creation and querying of audit logs for all tenant management operations.
 * Provides comprehensive filtering capabilities for audit trail analysis.
 */
@Slf4j
@Service
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;

    @Autowired
    public AuditServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Log a tenant management operation.
     * 
     * Creates an audit log entry with complete operation details including
     * user information, action, resource, status, and timestamp.
     * 
     * @param tenantId the tenant ID being operated on
     * @param userId the ID of the user performing the operation
     * @param username the username of the user performing the operation
     * @param action the action performed (CREATE, UPDATE, DELETE, ACTIVATE, DEACTIVATE)
     * @param resource the resource being operated on (e.g., "TENANT")
     * @param status the operation status (SUCCESS, FAILURE)
     * @param details additional operation details
     */
    @Override
    public void logOperation(String tenantId, String userId, String username, 
                            String action, String resource, String status, String details) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .tenantId(tenantId)
                    .userId(userId)
                    .username(username)
                    .action(action)
                    .resource(resource)
                    .status(status)
                    .details(details)
                    .timestamp(LocalDateTime.now())
                    .build();
            
            auditLogRepository.save(auditLog);
            
            log.debug("Logged {} operation for tenant {} by user {}", action, tenantId, username);
        } catch (Exception e) {
            log.error("Failed to log operation: {} for tenant {} by user {}: {}", 
                    action, tenantId, username, e.getMessage(), e);
            // Don't throw exception - audit logging should not fail the main operation
        }
    }

    /**
     * Query audit logs with filtering and pagination.
     * 
     * Supports complex filtering by tenant, user, action, status, and date range.
     * Returns results in descending order by timestamp (most recent first).
     * 
     * @param filter the filter criteria
     * @param pageable pagination information
     * @return page of audit logs matching the filter
     */
    @Override
    public Page<AuditLog> queryLogs(AuditLogFilter filter, Pageable pageable) {
        try {
            // If all filter criteria are provided
            if (filter.getTenantId() != null && filter.getAction() != null && filter.getStatus() != null) {
                return auditLogRepository.findByTenantIdAndActionAndStatus(
                        filter.getTenantId(), filter.getAction(), filter.getStatus(), pageable);
            }
            
            // If tenant ID and date range are provided
            if (filter.getTenantId() != null && filter.getStartDate() != null && filter.getEndDate() != null) {
                return auditLogRepository.findByTenantIdAndTimestampBetween(
                        filter.getTenantId(), filter.getStartDate(), filter.getEndDate(), pageable);
            }
            
            // If tenant ID and action are provided
            if (filter.getTenantId() != null && filter.getAction() != null) {
                return auditLogRepository.findByTenantIdAndAction(
                        filter.getTenantId(), filter.getAction(), pageable);
            }
            
            // If tenant ID and status are provided
            if (filter.getTenantId() != null && filter.getStatus() != null) {
                return auditLogRepository.findByTenantIdAndStatus(
                        filter.getTenantId(), filter.getStatus(), pageable);
            }
            
            // If tenant ID and user ID are provided
            if (filter.getTenantId() != null && filter.getUserId() != null) {
                return auditLogRepository.findByTenantIdAndUserId(
                        filter.getTenantId(), filter.getUserId(), pageable);
            }
            
            // If only tenant ID is provided
            if (filter.getTenantId() != null) {
                return auditLogRepository.findByTenantId(filter.getTenantId(), pageable);
            }
            
            // If only user ID is provided
            if (filter.getUserId() != null) {
                return auditLogRepository.findByUserId(filter.getUserId(), pageable);
            }
            
            // If only action is provided
            if (filter.getAction() != null) {
                return auditLogRepository.findByAction(filter.getAction(), pageable);
            }
            
            // If only status is provided
            if (filter.getStatus() != null) {
                return auditLogRepository.findByStatus(filter.getStatus(), pageable);
            }
            
            // If date range is provided
            if (filter.getStartDate() != null && filter.getEndDate() != null) {
                return auditLogRepository.findByTimestampBetween(
                        filter.getStartDate(), filter.getEndDate(), pageable);
            }
            
            // No filters provided - return all logs
            return auditLogRepository.findAll(pageable);
        } catch (Exception e) {
            log.error("Failed to query audit logs with filter {}: {}", filter, e.getMessage(), e);
            throw new RuntimeException("Failed to query audit logs: " + e.getMessage(), e);
        }
    }

    /**
     * Get all audit logs for a specific tenant.
     * 
     * @param tenantId the tenant ID to filter by
     * @return list of audit logs for the tenant
     */
    @Override
    public List<AuditLog> getLogsByTenant(String tenantId) {
        try {
            return auditLogRepository.findByTenantId(tenantId);
        } catch (Exception e) {
            log.error("Failed to get audit logs for tenant {}: {}", tenantId, e.getMessage(), e);
            throw new RuntimeException("Failed to get audit logs for tenant: " + e.getMessage(), e);
        }
    }

    /**
     * Get all audit logs for a specific user.
     * 
     * @param userId the user ID to filter by
     * @return list of audit logs for the user
     */
    @Override
    public List<AuditLog> getLogsByUser(String userId) {
        try {
            return auditLogRepository.findByUserId(userId);
        } catch (Exception e) {
            log.error("Failed to get audit logs for user {}: {}", userId, e.getMessage(), e);
            throw new RuntimeException("Failed to get audit logs for user: " + e.getMessage(), e);
        }
    }
}
