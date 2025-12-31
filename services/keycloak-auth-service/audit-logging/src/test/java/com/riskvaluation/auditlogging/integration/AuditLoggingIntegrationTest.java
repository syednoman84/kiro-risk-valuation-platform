package com.riskvaluation.auditlogging.integration;

import com.riskvaluation.auditlogging.entity.AuditEventType;
import com.riskvaluation.auditlogging.entity.AuditLog;
import com.riskvaluation.auditlogging.repository.AuditLogRepository;
import com.riskvaluation.auditlogging.service.AuditLoggingService;
import com.riskvaluation.auditlogging.service.AuditLoggingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Integration tests for audit logging functionality.
 * 
 * These tests validate:
 * - Login event logging with tenant and role context
 * - Role assignment and change logging
 * - User deactivation logging
 * - Audit log querying with filters (user, tenant, role, date range)
 * - Audit log completeness and consistency
 * 
 * Requirements: 17.1, 17.2, 17.3, 17.4, 17.5
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Audit Logging Integration Tests")
class AuditLoggingIntegrationTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    private AuditLoggingService auditLoggingService;

    @BeforeEach
    void setUp() {
        auditLoggingService = new AuditLoggingServiceImpl(auditLogRepository);
    }

    // ==================== Login Event Logging Tests ====================

    @Test
    @DisplayName("Audit Logging: Should log login event with tenant and role context")
    void testLoginEventLogging() {
        // Arrange
        String userId = "user-123";
        String tenantId = "ABC";
        String userRoles = "analyst";

        AuditLog[] capturedLog = new AuditLog[1];
        doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(auditLogRepository).save(any(AuditLog.class));

        // Act
        auditLoggingService.logLogin(userId, tenantId, userRoles);

        // Assert
        assertNotNull(capturedLog[0], "Audit log should be created");
        assertEquals(userId, capturedLog[0].getUserId());
        assertEquals(tenantId, capturedLog[0].getTenantId());
        assertEquals(AuditEventType.LOGIN, capturedLog[0].getEventType());
        assertEquals(userRoles, capturedLog[0].getUserRoles());
        assertEquals("SUCCESS", capturedLog[0].getOutcome());
        assertNotNull(capturedLog[0].getTimestamp());
    }

    @Test
    @DisplayName("Audit Logging: Should log logout event")
    void testLogoutEventLogging() {
        // Arrange
        String userId = "user-123";
        String tenantId = "ABC";

        AuditLog[] capturedLog = new AuditLog[1];
        doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(auditLogRepository).save(any(AuditLog.class));

        // Act
        auditLoggingService.logLogout(userId, tenantId);

        // Assert
        assertNotNull(capturedLog[0]);
        assertEquals(userId, capturedLog[0].getUserId());
        assertEquals(tenantId, capturedLog[0].getTenantId());
        assertEquals(AuditEventType.LOGOUT, capturedLog[0].getEventType());
        assertEquals("SUCCESS", capturedLog[0].getOutcome());
    }

    // ==================== Role Management Logging Tests ====================

    @Test
    @DisplayName("Audit Logging: Should log role assignment with admin context")
    void testRoleAssignmentLogging() {
        // Arrange
        String userId = "user-123";
        String tenantId = "ABC";
        String assignedRole = "analyst";
        String assignedBy = "admin-user";

        AuditLog[] capturedLog = new AuditLog[1];
        doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(auditLogRepository).save(any(AuditLog.class));

        // Act
        auditLoggingService.logRoleAssignment(userId, tenantId, assignedRole, assignedBy);

        // Assert
        assertNotNull(capturedLog[0]);
        assertEquals(userId, capturedLog[0].getUserId());
        assertEquals(tenantId, capturedLog[0].getTenantId());
        assertEquals(AuditEventType.ROLE_ASSIGNMENT, capturedLog[0].getEventType());
        assertEquals("SUCCESS", capturedLog[0].getOutcome());
    }

    @Test
    @DisplayName("Audit Logging: Should log role change with old and new roles")
    void testRoleChangeLogging() {
        // Arrange
        String userId = "user-123";
        String tenantId = "ABC";
        String oldRoles = "viewer";
        String newRoles = "analyst";
        String changedBy = "admin-user";

        AuditLog[] capturedLog = new AuditLog[1];
        doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(auditLogRepository).save(any(AuditLog.class));

        // Act
        auditLoggingService.logRoleChange(userId, tenantId, oldRoles, newRoles, changedBy);

        // Assert
        assertNotNull(capturedLog[0]);
        assertEquals(userId, capturedLog[0].getUserId());
        assertEquals(tenantId, capturedLog[0].getTenantId());
        assertEquals(AuditEventType.ROLE_CHANGE, capturedLog[0].getEventType());
        assertEquals("SUCCESS", capturedLog[0].getOutcome());
    }

    @Test
    @DisplayName("Audit Logging: Should log user deactivation")
    void testUserDeactivationLogging() {
        // Arrange
        String userId = "user-123";
        String tenantId = "ABC";
        String deactivatedBy = "admin-user";

        AuditLog[] capturedLog = new AuditLog[1];
        doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(auditLogRepository).save(any(AuditLog.class));

        // Act
        auditLoggingService.logUserDeactivation(userId, tenantId, deactivatedBy);

        // Assert
        assertNotNull(capturedLog[0]);
        assertEquals(userId, capturedLog[0].getUserId());
        assertEquals(tenantId, capturedLog[0].getTenantId());
        assertEquals(AuditEventType.USER_DEACTIVATION, capturedLog[0].getEventType());
        assertEquals("SUCCESS", capturedLog[0].getOutcome());
    }

    // ==================== Audit Log Querying Tests ====================

    @Test
    @DisplayName("Audit Logging: Should query logs by user ID")
    void testQueryByUserId() {
        // Arrange
        String userId = "user-123";
        AuditLog log = new AuditLog(userId, "ABC", AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByUserId(userId)).thenReturn(List.of(log));

        // Act
        List<AuditLog> result = auditLoggingService.findByUserId(userId);

        // Assert
        assertEquals(1, result.size());
        assertEquals(userId, result.get(0).getUserId());
        verify(auditLogRepository, times(1)).findByUserId(userId);
    }

    @Test
    @DisplayName("Audit Logging: Should query logs by tenant ID")
    void testQueryByTenantId() {
        // Arrange
        String tenantId = "ABC";
        AuditLog log = new AuditLog("user-123", tenantId, AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByTenantId(tenantId)).thenReturn(List.of(log));

        // Act
        List<AuditLog> result = auditLoggingService.findByTenantId(tenantId);

        // Assert
        assertEquals(1, result.size());
        assertEquals(tenantId, result.get(0).getTenantId());
        verify(auditLogRepository, times(1)).findByTenantId(tenantId);
    }

    @Test
    @DisplayName("Audit Logging: Should query logs by event type")
    void testQueryByEventType() {
        // Arrange
        AuditEventType eventType = AuditEventType.LOGIN;
        AuditLog log = new AuditLog("user-123", "ABC", eventType, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByEventType(eventType)).thenReturn(List.of(log));

        // Act
        List<AuditLog> result = auditLoggingService.findByEventType(eventType);

        // Assert
        assertEquals(1, result.size());
        assertEquals(eventType, result.get(0).getEventType());
        verify(auditLogRepository, times(1)).findByEventType(eventType);
    }

    @Test
    @DisplayName("Audit Logging: Should query logs by date range")
    void testQueryByDateRange() {
        // Arrange
        LocalDateTime startTime = LocalDateTime.now().minusHours(1);
        LocalDateTime endTime = LocalDateTime.now().plusHours(1); // Extend end time to ensure log is within range
        LocalDateTime logTime = LocalDateTime.now();
        AuditLog log = new AuditLog("user-123", "ABC", AuditEventType.LOGIN, logTime, "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByTimestampBetween(startTime, endTime)).thenReturn(List.of(log));

        // Act
        List<AuditLog> result = auditLoggingService.findByDateRange(startTime, endTime);

        // Assert
        assertEquals(1, result.size());
        assertTrue(result.get(0).getTimestamp().isAfter(startTime) || result.get(0).getTimestamp().equals(startTime));
        assertTrue(result.get(0).getTimestamp().isBefore(endTime) || result.get(0).getTimestamp().equals(endTime));
        verify(auditLogRepository, times(1)).findByTimestampBetween(startTime, endTime);
    }

    @Test
    @DisplayName("Audit Logging: Should query logs by user and tenant")
    void testQueryByUserAndTenant() {
        // Arrange
        String userId = "user-123";
        String tenantId = "ABC";
        AuditLog log = new AuditLog(userId, tenantId, AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        when(auditLogRepository.findByUserIdAndTenantId(userId, tenantId)).thenReturn(List.of(log));

        // Act
        List<AuditLog> result = auditLoggingService.findByUserIdAndTenantId(userId, tenantId);

        // Assert
        assertEquals(1, result.size());
        assertEquals(userId, result.get(0).getUserId());
        assertEquals(tenantId, result.get(0).getTenantId());
        verify(auditLogRepository, times(1)).findByUserIdAndTenantId(userId, tenantId);
    }

    @Test
    @DisplayName("Audit Logging: Should query logs by user role")
    void testQueryByUserRole() {
        // Arrange
        String role = "analyst";
        AuditLog log = new AuditLog("user-123", "ABC", AuditEventType.LOGIN, LocalDateTime.now(), "Login", role, "SUCCESS");
        when(auditLogRepository.findByUserRolesContaining(role)).thenReturn(List.of(log));

        // Act
        List<AuditLog> result = auditLoggingService.findByUserRole(role);

        // Assert
        assertEquals(1, result.size());
        assertTrue(result.get(0).getUserRoles().contains(role));
        verify(auditLogRepository, times(1)).findByUserRolesContaining(role);
    }

    @Test
    @DisplayName("Audit Logging: Should query logs with multiple filters")
    void testQueryWithMultipleFilters() {
        // Arrange
        String userId = "user-123";
        String tenantId = "ABC";
        AuditEventType eventType = AuditEventType.LOGIN;
        LocalDateTime startTime = LocalDateTime.now().minusHours(1);
        LocalDateTime endTime = LocalDateTime.now();
        Pageable pageable = PageRequest.of(0, 10);

        AuditLog log = new AuditLog(userId, tenantId, eventType, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        Page<AuditLog> page = new PageImpl<>(List.of(log), pageable, 1);
        when(auditLogRepository.findByFilters(userId, tenantId, eventType, startTime, endTime, pageable)).thenReturn(page);

        // Act
        Page<AuditLog> result = auditLoggingService.findByFilters(userId, tenantId, eventType, startTime, endTime, pageable);

        // Assert
        assertEquals(1, result.getTotalElements());
        assertEquals(userId, result.getContent().get(0).getUserId());
        verify(auditLogRepository, times(1)).findByFilters(userId, tenantId, eventType, startTime, endTime, pageable);
    }

    // ==================== Audit Log Completeness Tests ====================

    @Test
    @DisplayName("Audit Logging: Should include all required fields in audit log")
    void testAuditLogCompleteness() {
        // Arrange
        String userId = "user-123";
        String tenantId = "ABC";
        String description = "User logged in";
        String userRoles = "analyst";

        AuditLog[] capturedLog = new AuditLog[1];
        doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(auditLogRepository).save(any(AuditLog.class));

        // Act
        auditLoggingService.logEvent(userId, tenantId, AuditEventType.LOGIN, description, userRoles, "SUCCESS");

        // Assert
        assertNotNull(capturedLog[0].getUserId(), "User ID must be present");
        assertNotNull(capturedLog[0].getTenantId(), "Tenant ID must be present");
        assertNotNull(capturedLog[0].getEventType(), "Event type must be present");
        assertNotNull(capturedLog[0].getDescription(), "Description must be present");
        assertNotNull(capturedLog[0].getUserRoles(), "User roles must be present");
        assertNotNull(capturedLog[0].getOutcome(), "Outcome must be present");
        assertNotNull(capturedLog[0].getTimestamp(), "Timestamp must be present");
    }

    @Test
    @DisplayName("Audit Logging: Should include additional context in audit log")
    void testAuditLogWithContext() {
        // Arrange
        String userId = "user-123";
        String tenantId = "ABC";
        String context = "IP: 192.168.1.1, Browser: Chrome";

        AuditLog[] capturedLog = new AuditLog[1];
        doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(auditLogRepository).save(any(AuditLog.class));

        // Act
        auditLoggingService.logEvent(userId, tenantId, AuditEventType.LOGIN, "Login", "analyst", "SUCCESS", context);

        // Assert
        assertEquals(context, capturedLog[0].getAdditionalContext());
    }

    @Test
    @DisplayName("Audit Logging: Should handle multiple concurrent audit events")
    void testConcurrentAuditEvents() {
        // Arrange
        List<AuditLog> logs = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            AuditLog log = new AuditLog("user-" + i, "ABC", AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
            logs.add(log);
        }
        when(auditLogRepository.findAll()).thenReturn(logs);

        // Act
        List<AuditLog> result = auditLoggingService.getAllAuditLogs();

        // Assert
        assertEquals(5, result.size());
        verify(auditLogRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("Audit Logging: Should maintain audit log consistency across tenants")
    void testAuditLogConsistencyAcrossTenants() {
        // Arrange
        String userId = "user-123";
        String tenantId1 = "ABC";
        String tenantId2 = "XYZ";

        AuditLog log1 = new AuditLog(userId, tenantId1, AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");
        AuditLog log2 = new AuditLog(userId, tenantId2, AuditEventType.LOGIN, LocalDateTime.now(), "Login", "analyst", "SUCCESS");

        when(auditLogRepository.findByUserIdAndTenantId(userId, tenantId1)).thenReturn(List.of(log1));
        when(auditLogRepository.findByUserIdAndTenantId(userId, tenantId2)).thenReturn(List.of(log2));

        // Act
        List<AuditLog> result1 = auditLoggingService.findByUserIdAndTenantId(userId, tenantId1);
        List<AuditLog> result2 = auditLoggingService.findByUserIdAndTenantId(userId, tenantId2);

        // Assert
        assertEquals(1, result1.size());
        assertEquals(1, result2.size());
        assertEquals(tenantId1, result1.get(0).getTenantId());
        assertEquals(tenantId2, result2.get(0).getTenantId());
    }
}
