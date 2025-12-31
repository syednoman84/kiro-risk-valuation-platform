package com.riskvaluation.auditlogging.service;

import com.riskvaluation.auditlogging.entity.AuditEventType;
import com.riskvaluation.auditlogging.entity.AuditLog;
import com.riskvaluation.auditlogging.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Implementation of the audit logging service.
 */
@Service
@Transactional
public class AuditLoggingServiceImpl implements AuditLoggingService {
    private static final Logger logger = LoggerFactory.getLogger(AuditLoggingServiceImpl.class);

    private final AuditLogRepository auditLogRepository;

    public AuditLoggingServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    public void logLogin(String userId, String tenantId, String userRoles) {
        logEvent(userId, tenantId, AuditEventType.LOGIN, 
                "User logged in", userRoles, "SUCCESS");
        logger.info("Login event logged for user: {} in tenant: {}", userId, tenantId);
    }

    @Override
    public void logLogout(String userId, String tenantId) {
        logEvent(userId, tenantId, AuditEventType.LOGOUT, 
                "User logged out", null, "SUCCESS");
        logger.info("Logout event logged for user: {} in tenant: {}", userId, tenantId);
    }

    @Override
    public void logRoleAssignment(String userId, String tenantId, String assignedRole, String assignedBy) {
        String description = String.format("Role '%s' assigned to user", assignedRole);
        logEvent(userId, tenantId, AuditEventType.ROLE_ASSIGNMENT, 
                description, assignedRole, "SUCCESS", 
                String.format("Assigned by: %s", assignedBy));
        logger.info("Role assignment logged for user: {} in tenant: {}", userId, tenantId);
    }

    @Override
    public void logRoleChange(String userId, String tenantId, String oldRoles, String newRoles, String changedBy) {
        String description = String.format("User roles changed from '%s' to '%s'", oldRoles, newRoles);
        logEvent(userId, tenantId, AuditEventType.ROLE_CHANGE, 
                description, newRoles, "SUCCESS", 
                String.format("Changed by: %s, Old roles: %s", changedBy, oldRoles));
        logger.info("Role change logged for user: {} in tenant: {}", userId, tenantId);
    }

    @Override
    public void logUserDeactivation(String userId, String tenantId, String deactivatedBy) {
        logEvent(userId, tenantId, AuditEventType.USER_DEACTIVATION, 
                "User account deactivated", null, "SUCCESS", 
                String.format("Deactivated by: %s", deactivatedBy));
        logger.info("User deactivation logged for user: {} in tenant: {}", userId, tenantId);
    }

    @Override
    public void logEvent(String userId, String tenantId, AuditEventType eventType, 
                        String description, String userRoles, String outcome) {
        logEvent(userId, tenantId, eventType, description, userRoles, outcome, null);
    }

    @Override
    public void logEvent(String userId, String tenantId, AuditEventType eventType, 
                        String description, String userRoles, String outcome, String additionalContext) {
        AuditLog auditLog = new AuditLog(userId, tenantId, eventType, LocalDateTime.now(), 
                                         description, userRoles, outcome);
        auditLog.setAdditionalContext(additionalContext);
        auditLogRepository.save(auditLog);
        logger.debug("Audit event logged: {} for user: {} in tenant: {}", 
                    eventType, userId, tenantId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByUserId(String userId) {
        return auditLogRepository.findByUserId(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByTenantId(String tenantId) {
        return auditLogRepository.findByTenantId(tenantId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByEventType(AuditEventType eventType) {
        return auditLogRepository.findByEventType(eventType);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByDateRange(LocalDateTime startTime, LocalDateTime endTime) {
        return auditLogRepository.findByTimestampBetween(startTime, endTime);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByUserIdAndTenantId(String userId, String tenantId) {
        return auditLogRepository.findByUserIdAndTenantId(userId, tenantId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByTenantIdAndEventType(String tenantId, AuditEventType eventType) {
        return auditLogRepository.findByTenantIdAndEventType(tenantId, eventType);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByUserIdAndDateRange(String userId, LocalDateTime startTime, LocalDateTime endTime) {
        return auditLogRepository.findByUserIdAndTimestampBetween(userId, startTime, endTime);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLog> findByTenantIdAndDateRange(String tenantId, LocalDateTime startTime, 
                                                     LocalDateTime endTime, Pageable pageable) {
        return auditLogRepository.findByTenantIdAndTimestampBetween(tenantId, startTime, endTime, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLog> findByFilters(String userId, String tenantId, AuditEventType eventType,
                                        LocalDateTime startTime, LocalDateTime endTime, Pageable pageable) {
        return auditLogRepository.findByFilters(userId, tenantId, eventType, startTime, endTime, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByUserRole(String role) {
        return auditLogRepository.findByUserRolesContaining(role);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findByTenantIdAndUserRole(String tenantId, String role) {
        return auditLogRepository.findByTenantIdAndUserRolesContaining(tenantId, role);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> getAllAuditLogs() {
        return auditLogRepository.findAll();
    }

    @Override
    public void deleteOlderThan(LocalDateTime date) {
        List<AuditLog> oldLogs = auditLogRepository.findByTimestampBetween(
            LocalDateTime.of(1970, 1, 1, 0, 0), date);
        auditLogRepository.deleteAll(oldLogs);
        logger.info("Deleted {} audit logs older than {}", oldLogs.size(), date);
    }
}
