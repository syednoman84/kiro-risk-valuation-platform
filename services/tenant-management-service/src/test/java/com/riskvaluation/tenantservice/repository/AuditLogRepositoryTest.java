package com.riskvaluation.tenantservice.repository;

import com.riskvaluation.tenantservice.entity.AuditLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for AuditLogRepository.
 * Tests CRUD operations and custom query methods for audit logs.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@ActiveProfiles("test")
class AuditLogRepositoryTest {

    @Autowired
    private AuditLogRepository auditLogRepository;

    private AuditLog testAuditLog;

    @BeforeEach
    void setUp() {
        testAuditLog = AuditLog.builder()
                .tenantId("ABC")
                .userId("user123")
                .username("testuser")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .details("Tenant created successfully")
                .timestamp(LocalDateTime.now())
                .build();
    }

    @Test
    void testSaveAuditLog() {
        AuditLog saved = auditLogRepository.save(testAuditLog);

        assertNotNull(saved);
        assertNotNull(saved.getId());
        assertEquals("ABC", saved.getTenantId());
        assertEquals("user123", saved.getUserId());
        assertEquals("testuser", saved.getUsername());
        assertEquals("CREATE", saved.getAction());
        assertEquals("TENANT", saved.getResource());
        assertEquals("SUCCESS", saved.getStatus());
    }

    @Test
    void testFindAuditLogById() {
        AuditLog saved = auditLogRepository.save(testAuditLog);

        AuditLog found = auditLogRepository.findById(saved.getId()).orElseThrow();

        assertEquals(saved.getId(), found.getId());
        assertEquals("ABC", found.getTenantId());
    }

    @Test
    void testFindByTenantId() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user2")
                .username("user2")
                .action("UPDATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log3 = AuditLog.builder()
                .tenantId("DEF")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);
        auditLogRepository.save(log3);

        List<AuditLog> logs = auditLogRepository.findByTenantId("ABC");

        assertEquals(2, logs.size());
        assertTrue(logs.stream().allMatch(log -> "ABC".equals(log.getTenantId())));
    }

    @Test
    void testFindByTenantIdWithPagination() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user2")
                .username("user2")
                .action("UPDATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = auditLogRepository.findByTenantId("ABC", pageable);

        assertEquals(2, page.getTotalElements());
    }

    @Test
    void testFindByUserId() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user123")
                .username("testuser")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("DEF")
                .userId("user123")
                .username("testuser")
                .action("UPDATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log3 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user456")
                .username("otheruser")
                .action("DELETE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);
        auditLogRepository.save(log3);

        List<AuditLog> logs = auditLogRepository.findByUserId("user123");

        assertEquals(2, logs.size());
        assertTrue(logs.stream().allMatch(log -> "user123".equals(log.getUserId())));
    }

    @Test
    void testFindByAction() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("DEF")
                .userId("user2")
                .username("user2")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log3 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user3")
                .username("user3")
                .action("DELETE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);
        auditLogRepository.save(log3);

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = auditLogRepository.findByAction("CREATE", pageable);

        assertEquals(2, page.getTotalElements());
        assertTrue(page.getContent().stream().allMatch(log -> "CREATE".equals(log.getAction())));
    }

    @Test
    void testFindByStatus() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("DEF")
                .userId("user2")
                .username("user2")
                .action("CREATE")
                .resource("TENANT")
                .status("FAILURE")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = auditLogRepository.findByStatus("SUCCESS", pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals("SUCCESS", page.getContent().get(0).getStatus());
    }

    @Test
    void testFindByTimestampBetween() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime oneHourAgo = now.minusHours(1);
        LocalDateTime oneHourLater = now.plusHours(1);

        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(now)
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("DEF")
                .userId("user2")
                .username("user2")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(now.minusDays(1))
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = auditLogRepository.findByTimestampBetween(oneHourAgo, oneHourLater, pageable);

        assertEquals(1, page.getTotalElements());
    }

    @Test
    void testFindByTenantIdAndAction() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user2")
                .username("user2")
                .action("UPDATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = auditLogRepository.findByTenantIdAndAction("ABC", "CREATE", pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals("CREATE", page.getContent().get(0).getAction());
    }

    @Test
    void testFindByTenantIdAndStatus() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user2")
                .username("user2")
                .action("UPDATE")
                .resource("TENANT")
                .status("FAILURE")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = auditLogRepository.findByTenantIdAndStatus("ABC", "SUCCESS", pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals("SUCCESS", page.getContent().get(0).getStatus());
    }

    @Test
    void testFindByTenantIdAndUserId() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user2")
                .username("user2")
                .action("UPDATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = auditLogRepository.findByTenantIdAndUserId("ABC", "user1", pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals("user1", page.getContent().get(0).getUserId());
    }

    @Test
    void testFindByTenantIdAndActionAndStatus() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user2")
                .username("user2")
                .action("CREATE")
                .resource("TENANT")
                .status("FAILURE")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = auditLogRepository.findByTenantIdAndActionAndStatus("ABC", "CREATE", "SUCCESS", pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals("SUCCESS", page.getContent().get(0).getStatus());
    }

    @Test
    void testFindByTenantIdAndTimestampBetween() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime oneHourAgo = now.minusHours(1);
        LocalDateTime oneHourLater = now.plusHours(1);

        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(now)
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user2")
                .username("user2")
                .action("UPDATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(now.minusDays(1))
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<AuditLog> page = auditLogRepository.findByTenantIdAndTimestampBetween("ABC", oneHourAgo, oneHourLater, pageable);

        assertEquals(1, page.getTotalElements());
    }

    @Test
    void testCountByTenantId() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user2")
                .username("user2")
                .action("UPDATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        long count = auditLogRepository.countByTenantId("ABC");

        assertEquals(2, count);
    }

    @Test
    void testCountByUserId() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("DEF")
                .userId("user1")
                .username("user1")
                .action("UPDATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);

        long count = auditLogRepository.countByUserId("user1");

        assertEquals(2, count);
    }

    @Test
    void testCountFailuresByTenantId() {
        AuditLog log1 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user1")
                .username("user1")
                .action("CREATE")
                .resource("TENANT")
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log2 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user2")
                .username("user2")
                .action("UPDATE")
                .resource("TENANT")
                .status("FAILURE")
                .timestamp(LocalDateTime.now())
                .build();
        AuditLog log3 = AuditLog.builder()
                .tenantId("ABC")
                .userId("user3")
                .username("user3")
                .action("DELETE")
                .resource("TENANT")
                .status("FAILURE")
                .timestamp(LocalDateTime.now())
                .build();

        auditLogRepository.save(log1);
        auditLogRepository.save(log2);
        auditLogRepository.save(log3);

        long count = auditLogRepository.countFailuresByTenantId("ABC");

        assertEquals(2, count);
    }
}
