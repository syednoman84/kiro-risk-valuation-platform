package com.riskvaluation.tenantservice.service;

import com.riskvaluation.tenantservice.dto.AuditLogFilter;
import com.riskvaluation.tenantservice.entity.AuditLog;
import com.riskvaluation.tenantservice.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuditService.
 * 
 * Tests audit logging operations including:
 * - Logging operations
 * - Querying audit logs with various filters
 * - Getting logs by tenant
 * - Getting logs by user
 */
@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    private AuditService auditService;

    @BeforeEach
    void setUp() {
        auditService = new AuditServiceImpl(auditLogRepository);
    }

    // ==================== Log Operation Tests ====================

    @Test
    void testLogOperation_Success() {
        // Arrange
        AuditLog expectedLog = AuditLog.builder()
                .tenantId("ABC")
                .userId("user123")
                .username("testuser")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .details("Test details")
                .timestamp(LocalDateTime.now())
                .build();

        when(auditLogRepository.save(any(AuditLog.class))).thenReturn(expectedLog);

        // Act
        auditService.logOperation("ABC", "user123", "testuser", "CREATE", "TENANT", "SUCCESS", "Test details");

        // Assert
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog savedLog = captor.getValue();
        assertEquals("ABC", savedLog.getTenantId());
        assertEquals("user123", savedLog.getUserId());
        assertEquals("testuser", savedLog.getUsername());
        assertEquals("CREATE", savedLog.getAction());
        assertEquals("TENANT", savedLog.getResource());
        assertEquals("SUCCESS", savedLog.getStatus());
        assertEquals("Test details", savedLog.getDetails());
    }

    @Test
    void testLogOperation_RepositoryException() {
        // Arrange
        when(auditLogRepository.save(any(AuditLog.class)))
                .thenThrow(new RuntimeException("Database error"));

        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> 
                auditService.logOperation("ABC", "user123", "testuser", "CREATE", "TENANT", "SUCCESS", "Test details")
        );

        verify(auditLogRepository).save(any(AuditLog.class));
    }

    // ==================== Query Logs Tests ====================

    @Test
    void testQueryLogs_NoFilters() {
        // Arrange
        AuditLog log1 = AuditLog.builder()
                .id(UUID.randomUUID())
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        Pageable pageable = PageRequest.of(0, 20);
        Page<AuditLog> expectedPage = new PageImpl<>(Arrays.asList(log1), pageable, 1);

        when(auditLogRepository.findAll(pageable)).thenReturn(expectedPage);

        // Act
        AuditLogFilter filter = new AuditLogFilter();
        Page<AuditLog> result = auditService.queryLogs(filter, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(auditLogRepository).findAll(pageable);
    }

    @Test
    void testQueryLogs_FilterByTenantId() {
        // Arrange
        AuditLog log1 = AuditLog.builder()
                .id(UUID.randomUUID())
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        Pageable pageable = PageRequest.of(0, 20);
        Page<AuditLog> expectedPage = new PageImpl<>(Arrays.asList(log1), pageable, 1);

        when(auditLogRepository.findByTenantId("ABC", pageable)).thenReturn(expectedPage);

        // Act
        AuditLogFilter filter = AuditLogFilter.builder().tenantId("ABC").build();
        Page<AuditLog> result = auditService.queryLogs(filter, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(auditLogRepository).findByTenantId("ABC", pageable);
    }

    @Test
    void testQueryLogs_FilterByTenantIdAndAction() {
        // Arrange
        AuditLog log1 = AuditLog.builder()
                .id(UUID.randomUUID())
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        Pageable pageable = PageRequest.of(0, 20);
        Page<AuditLog> expectedPage = new PageImpl<>(Arrays.asList(log1), pageable, 1);

        when(auditLogRepository.findByTenantIdAndAction("ABC", "CREATE", pageable)).thenReturn(expectedPage);

        // Act
        AuditLogFilter filter = AuditLogFilter.builder()
                .tenantId("ABC")
                .action("CREATE")
                .build();
        Page<AuditLog> result = auditService.queryLogs(filter, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(auditLogRepository).findByTenantIdAndAction("ABC", "CREATE", pageable);
    }

    @Test
    void testQueryLogs_FilterByTenantIdActionAndStatus() {
        // Arrange
        AuditLog log1 = AuditLog.builder()
                .id(UUID.randomUUID())
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        Pageable pageable = PageRequest.of(0, 20);
        Page<AuditLog> expectedPage = new PageImpl<>(Arrays.asList(log1), pageable, 1);

        when(auditLogRepository.findByTenantIdAndActionAndStatus("ABC", "CREATE", "SUCCESS", pageable))
                .thenReturn(expectedPage);

        // Act
        AuditLogFilter filter = AuditLogFilter.builder()
                .tenantId("ABC")
                .action("CREATE")
                .status("SUCCESS")
                .build();
        Page<AuditLog> result = auditService.queryLogs(filter, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(auditLogRepository).findByTenantIdAndActionAndStatus("ABC", "CREATE", "SUCCESS", pageable);
    }

    @Test
    void testQueryLogs_FilterByUserId() {
        // Arrange
        AuditLog log1 = AuditLog.builder()
                .id(UUID.randomUUID())
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        Pageable pageable = PageRequest.of(0, 20);
        Page<AuditLog> expectedPage = new PageImpl<>(Arrays.asList(log1), pageable, 1);

        when(auditLogRepository.findByUserId("user1", pageable)).thenReturn(expectedPage);

        // Act
        AuditLogFilter filter = AuditLogFilter.builder().userId("user1").build();
        Page<AuditLog> result = auditService.queryLogs(filter, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(auditLogRepository).findByUserId("user1", pageable);
    }

    @Test
    void testQueryLogs_FilterByDateRange() {
        // Arrange
        LocalDateTime startDate = LocalDateTime.now().minusDays(1);
        LocalDateTime endDate = LocalDateTime.now();

        AuditLog log1 = AuditLog.builder()
                .id(UUID.randomUUID())
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        Pageable pageable = PageRequest.of(0, 20);
        Page<AuditLog> expectedPage = new PageImpl<>(Arrays.asList(log1), pageable, 1);

        when(auditLogRepository.findByTimestampBetween(startDate, endDate, pageable))
                .thenReturn(expectedPage);

        // Act
        AuditLogFilter filter = AuditLogFilter.builder()
                .startDate(startDate)
                .endDate(endDate)
                .build();
        Page<AuditLog> result = auditService.queryLogs(filter, pageable);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(auditLogRepository).findByTimestampBetween(startDate, endDate, pageable);
    }

    // ==================== Get Logs By Tenant Tests ====================

    @Test
    void testGetLogsByTenant_Success() {
        // Arrange
        AuditLog log1 = AuditLog.builder()
                .id(UUID.randomUUID())
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        List<AuditLog> expectedLogs = Arrays.asList(log1);

        when(auditLogRepository.findByTenantId("ABC")).thenReturn(expectedLogs);

        // Act
        List<AuditLog> result = auditService.getLogsByTenant("ABC");

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("ABC", result.get(0).getTenantId());
        verify(auditLogRepository).findByTenantId("ABC");
    }

    @Test
    void testGetLogsByTenant_Exception() {
        // Arrange
        when(auditLogRepository.findByTenantId("ABC"))
                .thenThrow(new RuntimeException("Database error"));

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, 
                () -> auditService.getLogsByTenant("ABC"));
        
        assertTrue(exception.getMessage().contains("Failed to get audit logs"));
    }

    // ==================== Get Logs By User Tests ====================

    @Test
    void testGetLogsByUser_Success() {
        // Arrange
        AuditLog log1 = AuditLog.builder()
                .id(UUID.randomUUID())
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        List<AuditLog> expectedLogs = Arrays.asList(log1);

        when(auditLogRepository.findByUserId("user1")).thenReturn(expectedLogs);

        // Act
        List<AuditLog> result = auditService.getLogsByUser("user1");

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("user1", result.get(0).getUserId());
        verify(auditLogRepository).findByUserId("user1");
    }

    @Test
    void testGetLogsByUser_Exception() {
        // Arrange
        when(auditLogRepository.findByUserId("user1"))
                .thenThrow(new RuntimeException("Database error"));

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, 
                () -> auditService.getLogsByUser("user1"));
        
        assertTrue(exception.getMessage().contains("Failed to get audit logs"));
    }
}
