package com.riskvaluation.auditlogging.service;

import com.riskvaluation.auditlogging.entity.AuditEventType;
import com.riskvaluation.auditlogging.entity.AuditLog;
import com.riskvaluation.auditlogging.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLoggingServiceImplTest {
    @Mock
    private AuditLogRepository auditLogRepository;

    private AuditLoggingService auditLoggingService;

    @BeforeEach
    void setUp() {
        auditLoggingService = new AuditLoggingServiceImpl(auditLogRepository);
    }

    @Test
    void testLogLogin() {
        String userId = "user123";
        String tenantId = "ABC";
        String userRoles = "analyst";

        auditLoggingService.logLogin(userId, tenantId, userRoles);

        verify(auditLogRepository, times(1)).save(argThat(log ->
            log.getUserId().equals(userId) &&
            log.getTenantId().equals(tenantId) &&
            log.getEventType() == AuditEventType.LOGIN &&
            log.getOutcome().equals("SUCCESS")
        ));
    }

    @Test
    void testLogLogout() {
        String userId = "user123";
        String tenantId = "ABC";

        auditLoggingService.logLogout(userId, tenantId);

        verify(auditLogRepository, times(1)).save(argThat(log ->
            log.getUserId().equals(userId) &&
            log.getTenantId().equals(tenantId) &&
            log.getEventType() == AuditEventType.LOGOUT &&
            log.getOutcome().equals("SUCCESS")
        ));
    }

    @Test
    void testLogRoleAssignment() {
        String userId = "user123";
        String tenantId = "ABC";
        String assignedRole = "admin";
        String assignedBy = "admin-user";

        auditLoggingService.logRoleAssignment(userId, tenantId, assignedRole, assignedBy);

        verify(auditLogRepository, times(1)).save(argThat(log ->
            log.getUserId().equals(userId) &&
            log.getTenantId().equals(tenantId) &&
            log.getEventType() == AuditEventType.ROLE_ASSIGNMENT &&
            log.getOutcome().equals("SUCCESS")
        ));
    }

    @Test
    void testLogRoleChange() {
        String userId = "user123";
        String tenantId = "ABC";
        String oldRoles = "viewer";
        String newRoles = "analyst";
        String changedBy = "admin-user";

        auditLoggingService.logRoleChange(userId, tenantId, oldRoles, newRoles, changedBy);

        verify(auditLogRepository, times(1)).save(argThat(log ->
            log.getUserId().equals(userId) &&
            log.getTenantId().equals(tenantId) &&
            log.getEventType() == AuditEventType.ROLE_CHANGE &&
            log.getOutcome().equals("SUCCESS")
        ));
    }

    @Test
    void testLogUserDeactivation() {
        String userId = "user123";
        String tenantId = "ABC";
        String deactivatedBy = "admin-user";

        auditLoggingService.logUserDeactivation(userId, tenantId, deactivatedBy);

        verify(auditLogRepository, times(1)).save(argThat(log ->
            log.getUserId().equals(userId) &&
            log.getTenantId().equals(tenantId) &&
            log.getEventType() == AuditEventType.USER_DEACTIVATION &&
            log.getOutcome().equals("SUCCESS")
        ));
    }

    @Test
    void testLogEvent() {
        String userId = "user123";
        String tenantId = "ABC";
        AuditEventType eventType = AuditEventType.LOGIN;
        String description = "User logged in";
        String userRoles = "analyst";
        String outcome = "SUCCESS";

        auditLoggingService.logEvent(userId, tenantId, eventType, description, userRoles, outcome);

        verify(auditLogRepository, times(1)).save(argThat(log ->
            log.getUserId().equals(userId) &&
            log.getTenantId().equals(tenantId) &&
            log.getEventType() == eventType &&
            log.getDescription().equals(description) &&
            log.getUserRoles().equals(userRoles) &&
            log.getOutcome().equals(outcome)
        ));
    }

    @Test
    void testLogEventWithContext() {
        String userId = "user123";
        String tenantId = "ABC";
        AuditEventType eventType = AuditEventType.LOGIN;
        String description = "User logged in";
        String userRoles = "analyst";
        String outcome = "SUCCESS";
        String context = "IP: 192.168.1.1";

        auditLoggingService.logEvent(userId, tenantId, eventType, description, userRoles, outcome, context);

        verify(auditLogRepository, times(1)).save(argThat(log ->
            log.getUserId().equals(userId) &&
            log.getTenantId().equals(tenantId) &&
            log.getAdditionalContext().equals(context)
        ));
    }

    @Test
    void testFindByUserId() {
        String userId = "user123";
        AuditLog log = new AuditLog(userId, "ABC", AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByUserId(userId)).thenReturn(Arrays.asList(log));

        List<AuditLog> result = auditLoggingService.findByUserId(userId);

        assertEquals(1, result.size());
        assertEquals(userId, result.get(0).getUserId());
        verify(auditLogRepository, times(1)).findByUserId(userId);
    }

    @Test
    void testFindByTenantId() {
        String tenantId = "ABC";
        AuditLog log = new AuditLog("user123", tenantId, AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByTenantId(tenantId)).thenReturn(Arrays.asList(log));

        List<AuditLog> result = auditLoggingService.findByTenantId(tenantId);

        assertEquals(1, result.size());
        assertEquals(tenantId, result.get(0).getTenantId());
        verify(auditLogRepository, times(1)).findByTenantId(tenantId);
    }

    @Test
    void testFindByEventType() {
        AuditEventType eventType = AuditEventType.LOGIN;
        AuditLog log = new AuditLog("user123", "ABC", eventType, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByEventType(eventType)).thenReturn(Arrays.asList(log));

        List<AuditLog> result = auditLoggingService.findByEventType(eventType);

        assertEquals(1, result.size());
        assertEquals(eventType, result.get(0).getEventType());
        verify(auditLogRepository, times(1)).findByEventType(eventType);
    }

    @Test
    void testFindByDateRange() {
        LocalDateTime startTime = LocalDateTime.now().minusHours(1);
        LocalDateTime endTime = LocalDateTime.now();
        AuditLog log = new AuditLog("user123", "ABC", AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByTimestampBetween(startTime, endTime)).thenReturn(Arrays.asList(log));

        List<AuditLog> result = auditLoggingService.findByDateRange(startTime, endTime);

        assertEquals(1, result.size());
        verify(auditLogRepository, times(1)).findByTimestampBetween(startTime, endTime);
    }

    @Test
    void testFindByUserIdAndTenantId() {
        String userId = "user123";
        String tenantId = "ABC";
        AuditLog log = new AuditLog(userId, tenantId, AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByUserIdAndTenantId(userId, tenantId)).thenReturn(Arrays.asList(log));

        List<AuditLog> result = auditLoggingService.findByUserIdAndTenantId(userId, tenantId);

        assertEquals(1, result.size());
        assertEquals(userId, result.get(0).getUserId());
        assertEquals(tenantId, result.get(0).getTenantId());
        verify(auditLogRepository, times(1)).findByUserIdAndTenantId(userId, tenantId);
    }

    @Test
    void testFindByFilters() {
        String userId = "user123";
        String tenantId = "ABC";
        AuditEventType eventType = AuditEventType.LOGIN;
        LocalDateTime startTime = LocalDateTime.now().minusHours(1);
        LocalDateTime endTime = LocalDateTime.now();
        Pageable pageable = PageRequest.of(0, 10);

        AuditLog log = new AuditLog(userId, tenantId, eventType, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        Page<AuditLog> page = new PageImpl<>(Arrays.asList(log), pageable, 1);
        when(auditLogRepository.findByFilters(userId, tenantId, eventType, startTime, endTime, pageable)).thenReturn(page);

        Page<AuditLog> result = auditLoggingService.findByFilters(userId, tenantId, eventType, startTime, endTime, pageable);

        assertEquals(1, result.getTotalElements());
        verify(auditLogRepository, times(1)).findByFilters(userId, tenantId, eventType, startTime, endTime, pageable);
    }

    @Test
    void testFindByUserRole() {
        String role = "analyst";
        AuditLog log = new AuditLog("user123", "ABC", AuditEventType.LOGIN, LocalDateTime.now(), "Login", role, "SUCCESS");
        when(auditLogRepository.findByUserRolesContaining(role)).thenReturn(Arrays.asList(log));

        List<AuditLog> result = auditLoggingService.findByUserRole(role);

        assertEquals(1, result.size());
        verify(auditLogRepository, times(1)).findByUserRolesContaining(role);
    }

    @Test
    void testGetAllAuditLogs() {
        AuditLog log1 = new AuditLog("user123", "ABC", AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        AuditLog log2 = new AuditLog("user456", "XYZ", AuditEventType.LOGOUT, LocalDateTime.now(), "Logout", "viewer", "SUCCESS");
        when(auditLogRepository.findAll()).thenReturn(Arrays.asList(log1, log2));

        List<AuditLog> result = auditLoggingService.getAllAuditLogs();

        assertEquals(2, result.size());
        verify(auditLogRepository, times(1)).findAll();
    }
}
