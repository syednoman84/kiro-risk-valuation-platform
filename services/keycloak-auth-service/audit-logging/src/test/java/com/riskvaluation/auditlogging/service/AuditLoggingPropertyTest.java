package com.riskvaluation.auditlogging.service;

import com.riskvaluation.auditlogging.entity.AuditEventType;
import com.riskvaluation.auditlogging.entity.AuditLog;
import com.riskvaluation.auditlogging.repository.AuditLogRepository;
import net.jqwik.api.*;
import net.jqwik.api.constraints.StringLength;
import org.mockito.Mockito;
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
 * Property-based tests for audit logging service.
 * **Feature: oauth2-keycloak-integration, Property 12: Audit Log Completeness**
 * **Validates: Requirements 17.1, 17.2, 17.3, 17.5**
 */
class AuditLoggingPropertyTest {

    @Property(tries = 100)
    void auditLogCompletenessProperty(
            @ForAll @StringLength(min = 1, max = 50) String userId,
            @ForAll @StringLength(min = 3, max = 3) String tenantId,
            @ForAll @StringLength(min = 1, max = 100) String description,
            @ForAll @StringLength(min = 1, max = 50) String userRoles,
            @ForAll("auditEventTypes") AuditEventType eventType) {

        // Setup
        AuditLogRepository repository = Mockito.mock(AuditLogRepository.class);
        AuditLoggingService service = new AuditLoggingServiceImpl(repository);

        // Capture the saved audit log
        AuditLog[] capturedLog = new AuditLog[1];
        Mockito.doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(repository).save(any(AuditLog.class));

        // Execute
        service.logEvent(userId, tenantId, eventType, description, userRoles, "SUCCESS");

        // Verify completeness: all required fields are present
        assertNotNull(capturedLog[0], "Audit log should be created");
        assertEquals(userId, capturedLog[0].getUserId(), "User ID must be present");
        assertEquals(tenantId, capturedLog[0].getTenantId(), "Tenant ID must be present");
        assertEquals(eventType, capturedLog[0].getEventType(), "Event type must be present");
        assertEquals(description, capturedLog[0].getDescription(), "Description must be present");
        assertEquals(userRoles, capturedLog[0].getUserRoles(), "User roles must be present");
        assertEquals("SUCCESS", capturedLog[0].getOutcome(), "Outcome must be present");
        assertNotNull(capturedLog[0].getTimestamp(), "Timestamp must be present");
    }

    @Property(tries = 100)
    void auditLogFilteringByTenantProperty(
            @ForAll @StringLength(min = 3, max = 3) String tenantId,
            @ForAll List<@StringLength(min = 1, max = 50) String> userIds) {

        // Setup
        AuditLogRepository repository = Mockito.mock(AuditLogRepository.class);
        AuditLoggingService service = new AuditLoggingServiceImpl(repository);

        // Create audit logs for the tenant
        List<AuditLog> logs = new ArrayList<>();
        for (String userId : userIds) {
            AuditLog log = new AuditLog(userId, tenantId, AuditEventType.LOGIN, 
                                       LocalDateTime.now(), "Login", "analyst", "SUCCESS");
            logs.add(log);
        }

        when(repository.findByTenantId(tenantId)).thenReturn(logs);

        // Execute
        List<AuditLog> result = service.findByTenantId(tenantId);

        // Verify: all returned logs belong to the specified tenant
        for (AuditLog log : result) {
            assertEquals(tenantId, log.getTenantId(), 
                        "All returned logs must belong to the specified tenant");
        }
        assertEquals(logs.size(), result.size(), "All logs for tenant should be returned");
    }

    @Property(tries = 100)
    void auditLogFilteringByDateRangeProperty(
            @ForAll @StringLength(min = 1, max = 50) String userId,
            @ForAll @StringLength(min = 3, max = 3) String tenantId) {

        // Setup
        AuditLogRepository repository = Mockito.mock(AuditLogRepository.class);
        AuditLoggingService service = new AuditLoggingServiceImpl(repository);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = now.minusHours(1);
        LocalDateTime endTime = now;

        // Create audit logs within the date range
        List<AuditLog> logs = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            AuditLog log = new AuditLog(userId, tenantId, AuditEventType.LOGIN, 
                                       now.minusMinutes(i * 10), "Login", "analyst", "SUCCESS");
            logs.add(log);
        }

        when(repository.findByTimestampBetween(startTime, endTime)).thenReturn(logs);

        // Execute
        List<AuditLog> result = service.findByDateRange(startTime, endTime);

        // Verify: all returned logs are within the date range
        for (AuditLog log : result) {
            assertTrue(log.getTimestamp().isAfter(startTime) || log.getTimestamp().equals(startTime),
                      "Log timestamp must be after or equal to start time");
            assertTrue(log.getTimestamp().isBefore(endTime) || log.getTimestamp().equals(endTime),
                      "Log timestamp must be before or equal to end time");
        }
    }

    @Property(tries = 100)
    void auditLogEventTypeConsistencyProperty(
            @ForAll @StringLength(min = 1, max = 50) String userId,
            @ForAll @StringLength(min = 3, max = 3) String tenantId,
            @ForAll("auditEventTypes") AuditEventType eventType) {

        // Setup
        AuditLogRepository repository = Mockito.mock(AuditLogRepository.class);
        AuditLoggingService service = new AuditLoggingServiceImpl(repository);

        AuditLog[] capturedLog = new AuditLog[1];
        Mockito.doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(repository).save(any(AuditLog.class));

        // Execute
        service.logEvent(userId, tenantId, eventType, "Test event", "analyst", "SUCCESS");

        // Verify: event type is preserved exactly
        assertEquals(eventType, capturedLog[0].getEventType(), 
                    "Event type must be preserved exactly as provided");
    }

    @Property(tries = 100)
    void auditLogUserRolePreservationProperty(
            @ForAll @StringLength(min = 1, max = 50) String userId,
            @ForAll @StringLength(min = 3, max = 3) String tenantId,
            @ForAll @StringLength(min = 1, max = 100) String userRoles) {

        // Setup
        AuditLogRepository repository = Mockito.mock(AuditLogRepository.class);
        AuditLoggingService service = new AuditLoggingServiceImpl(repository);

        AuditLog[] capturedLog = new AuditLog[1];
        Mockito.doAnswer(invocation -> {
            capturedLog[0] = invocation.getArgument(0);
            return capturedLog[0];
        }).when(repository).save(any(AuditLog.class));

        // Execute
        service.logEvent(userId, tenantId, AuditEventType.LOGIN, "Login", userRoles, "SUCCESS");

        // Verify: user roles are preserved exactly
        assertEquals(userRoles, capturedLog[0].getUserRoles(), 
                    "User roles must be preserved exactly as provided");
    }

    @Property(tries = 100)
    void auditLogPaginationProperty(
            @ForAll @StringLength(min = 3, max = 3) String tenantId) {

        // Setup
        AuditLogRepository repository = Mockito.mock(AuditLogRepository.class);
        AuditLoggingService service = new AuditLoggingServiceImpl(repository);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = now.minusHours(1);
        LocalDateTime endTime = now;

        // Create paginated results
        List<AuditLog> logs = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            AuditLog log = new AuditLog("user" + i, tenantId, AuditEventType.LOGIN, 
                                       now.minusMinutes(i), "Login", "analyst", "SUCCESS");
            logs.add(log);
        }

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = new PageImpl<>(logs.subList(0, 10), pageable, 20);
        when(repository.findByTenantIdAndTimestampBetween(tenantId, startTime, endTime, pageable))
            .thenReturn(page);

        // Execute
        Page<AuditLog> result = service.findByTenantIdAndDateRange(tenantId, startTime, endTime, pageable);

        // Verify: pagination works correctly
        assertEquals(10, result.getContent().size(), "Page should contain requested number of items");
        assertEquals(20, result.getTotalElements(), "Total elements should be correct");
        assertEquals(0, result.getNumber(), "Page number should be correct");
    }

    /**
     * Arbitrary for AuditEventType to support property-based testing.
     */
    @Provide
    Arbitrary<AuditEventType> auditEventTypes() {
        return Arbitraries.of(
            AuditEventType.LOGIN,
            AuditEventType.LOGOUT,
            AuditEventType.ROLE_ASSIGNMENT,
            AuditEventType.ROLE_CHANGE,
            AuditEventType.USER_DEACTIVATION,
            AuditEventType.PERMISSION_DENIED,
            AuditEventType.TOKEN_REFRESH,
            AuditEventType.SERVICE_CALL,
            AuditEventType.DATA_ACCESS
        );
    }
}
