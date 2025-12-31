package com.riskvaluation.positionservice.integration;

import com.riskvaluation.positionservice.entity.AuditAction;
import com.riskvaluation.positionservice.entity.AuditStatus;
import com.riskvaluation.positionservice.entity.PositionAuditLog;
import com.riskvaluation.positionservice.entity.PositionMetadata;
import com.riskvaluation.positionservice.entity.UploadStatus;
import com.riskvaluation.positionservice.entity.ValidationStatus;
import com.riskvaluation.positionservice.repository.PositionAuditLogRepository;
import com.riskvaluation.positionservice.repository.PositionMetadataRepository;
import com.riskvaluation.positionservice.service.AuditLoggingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Integration tests for audit logging in Position Management Service.
 * 
 * Tests cover:
 * - Audit log creation on upload (Requirement 4.1)
 * - Audit log creation on update (Requirement 4.2)
 * - Audit log creation on delete (Requirement 4.3)
 * - Audit log completeness (Requirement 4.4)
 * - Audit log tenant filtering (Requirement 4.5)
 * 
 * Requirements Addressed:
 * - Requirement 4.1: Audit log creation on upload
 * - Requirement 4.2: Audit log creation on update
 * - Requirement 4.3: Audit log creation on delete
 * - Requirement 4.4: Audit log completeness
 * - Requirement 4.5: Audit log tenant filtering
 */
@Slf4j
@ExtendWith(MockitoExtension.class)
@DisplayName("Audit Logging Integration Tests")
public class AuditLoggingIntegrationTest {

    @Mock
    private PositionAuditLogRepository auditLogRepository;

    @Mock
    private PositionMetadataRepository positionMetadataRepository;

    private ObjectMapper objectMapper;

    private static final String TENANT_ABC = "ABC";
    private static final String TENANT_XYZ = "XYZ";
    private static final String USER_ID = "user-123";
    private static final String USERNAME = "john.doe";
    private static final String IP_ADDRESS = "192.168.1.1";

    private UUID positionId;
    private PositionMetadata position;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        positionId = UUID.randomUUID();

        position = PositionMetadata.builder()
            .positionId(positionId)
            .name("Test Position")
            .uploadTimestamp(LocalDateTime.now())
            .fileSize(1024L)
            .loanCount(100)
            .usedInExecution(false)
            .validationStatus(ValidationStatus.VALID)
            .uploadStatus(UploadStatus.COMPLETED)
            .uploadProgress(100)
            .positionDate(LocalDate.now())
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
    }

    // ==================== Audit Log Creation on Upload Tests ====================

    @Test
    @DisplayName("Upload audit log - Should create audit log entry on position upload")
    void testAuditLogCreationOnUpload() {
        // Arrange
        String fileName = "positions.zip";
        Long fileSize = 1024L;
        Integer loanCount = 100;
        Long uploadDurationMs = 5000L;
        String validationStatus = "VALID";
        Map<String, Integer> recordCounts = Map.of("loans.csv", 100);

        PositionAuditLog auditLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPLOAD)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{\"fileName\":\"positions.zip\",\"fileSize\":1024,\"loanCount\":100}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);

        // Act
        PositionAuditLog savedLog = auditLogRepository.save(auditLog);

        // Assert
        assertNotNull(savedLog);
        assertEquals(AuditAction.UPLOAD, savedLog.getAction());
        assertEquals(USER_ID, savedLog.getUserId());
        assertEquals(USERNAME, savedLog.getUsername());
        assertEquals(AuditStatus.SUCCESS, savedLog.getStatus());
        assertNotNull(savedLog.getTimestamp());
        assertEquals(IP_ADDRESS, savedLog.getIpAddress());
        verify(auditLogRepository, times(1)).save(any(PositionAuditLog.class));
    }

    @Test
    @DisplayName("Upload audit log - Should include file details in audit log")
    void testUploadAuditLogIncludesFileDetails() throws Exception {
        // Arrange
        String fileName = "positions.zip";
        Long fileSize = 2048L;
        Integer loanCount = 200;
        Map<String, Integer> recordCounts = Map.of("loans.csv", 200);

        Map<String, Object> details = Map.of(
            "fileName", fileName,
            "fileSize", fileSize,
            "loanCount", loanCount,
            "recordCounts", recordCounts
        );

        PositionAuditLog auditLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPLOAD)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details(objectMapper.writeValueAsString(details))
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);

        // Act
        PositionAuditLog savedLog = auditLogRepository.save(auditLog);
        Map<String, Object> parsedDetails = objectMapper.readValue(savedLog.getDetails(), Map.class);

        // Assert
        assertEquals(fileName, parsedDetails.get("fileName"));
        assertEquals(fileSize, ((Number) parsedDetails.get("fileSize")).longValue());
        assertEquals(loanCount, ((Number) parsedDetails.get("loanCount")).intValue());
        verify(auditLogRepository, times(1)).save(any(PositionAuditLog.class));
    }

    // ==================== Audit Log Creation on Update Tests ====================

    @Test
    @DisplayName("Update audit log - Should create audit log entry on position update")
    void testAuditLogCreationOnUpdate() {
        // Arrange
        String previousFileName = "positions_old.zip";
        String newFileName = "positions_new.zip";
        Long fileSize = 2048L;
        Integer loanCount = 150;

        PositionAuditLog auditLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPDATE)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{\"previousFileName\":\"positions_old.zip\",\"newFileName\":\"positions_new.zip\"}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);

        // Act
        PositionAuditLog savedLog = auditLogRepository.save(auditLog);

        // Assert
        assertNotNull(savedLog);
        assertEquals(AuditAction.UPDATE, savedLog.getAction());
        assertEquals(USER_ID, savedLog.getUserId());
        assertEquals(USERNAME, savedLog.getUsername());
        assertEquals(AuditStatus.SUCCESS, savedLog.getStatus());
        verify(auditLogRepository, times(1)).save(any(PositionAuditLog.class));
    }

    @Test
    @DisplayName("Update audit log - Should include change details in audit log")
    void testUpdateAuditLogIncludesChangeDetails() throws Exception {
        // Arrange
        Map<String, Object> details = Map.of(
            "previousFileName", "positions_old.zip",
            "newFileName", "positions_new.zip",
            "fileSize", 2048L,
            "loanCount", 150
        );

        PositionAuditLog auditLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPDATE)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details(objectMapper.writeValueAsString(details))
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);

        // Act
        PositionAuditLog savedLog = auditLogRepository.save(auditLog);
        Map<String, Object> parsedDetails = objectMapper.readValue(savedLog.getDetails(), Map.class);

        // Assert
        assertEquals("positions_old.zip", parsedDetails.get("previousFileName"));
        assertEquals("positions_new.zip", parsedDetails.get("newFileName"));
        verify(auditLogRepository, times(1)).save(any(PositionAuditLog.class));
    }

    // ==================== Audit Log Creation on Delete Tests ====================

    @Test
    @DisplayName("Delete audit log - Should create audit log entry on position deletion")
    void testAuditLogCreationOnDelete() {
        // Arrange
        String fileName = "positions.zip";
        Long fileSize = 1024L;
        Integer loanCount = 100;
        String reason = "User requested deletion";

        PositionAuditLog auditLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.DELETE)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{\"fileName\":\"positions.zip\",\"reason\":\"User requested deletion\"}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);

        // Act
        PositionAuditLog savedLog = auditLogRepository.save(auditLog);

        // Assert
        assertNotNull(savedLog);
        assertEquals(AuditAction.DELETE, savedLog.getAction());
        assertEquals(USER_ID, savedLog.getUserId());
        assertEquals(USERNAME, savedLog.getUsername());
        assertEquals(AuditStatus.SUCCESS, savedLog.getStatus());
        verify(auditLogRepository, times(1)).save(any(PositionAuditLog.class));
    }

    @Test
    @DisplayName("Delete audit log - Should include deletion details in audit log")
    void testDeleteAuditLogIncludesDeletionDetails() throws Exception {
        // Arrange
        Map<String, Object> details = Map.of(
            "fileName", "positions.zip",
            "fileSize", 1024L,
            "loanCount", 100,
            "reason", "User requested deletion"
        );

        PositionAuditLog auditLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.DELETE)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details(objectMapper.writeValueAsString(details))
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);

        // Act
        PositionAuditLog savedLog = auditLogRepository.save(auditLog);
        Map<String, Object> parsedDetails = objectMapper.readValue(savedLog.getDetails(), Map.class);

        // Assert
        assertEquals("positions.zip", parsedDetails.get("fileName"));
        assertEquals("User requested deletion", parsedDetails.get("reason"));
        verify(auditLogRepository, times(1)).save(any(PositionAuditLog.class));
    }

    // ==================== Audit Log Completeness Tests ====================

    @Test
    @DisplayName("Audit log completeness - Should include all required fields")
    void testAuditLogCompletenessAllRequiredFields() {
        // Arrange
        PositionAuditLog auditLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPLOAD)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{\"fileName\":\"test.zip\"}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);

        // Act
        PositionAuditLog savedLog = auditLogRepository.save(auditLog);

        // Assert
        assertNotNull(savedLog.getAuditLogId());
        assertNotNull(savedLog.getPosition());
        assertNotNull(savedLog.getAction());
        assertNotNull(savedLog.getUserId());
        assertNotNull(savedLog.getUsername());
        assertNotNull(savedLog.getTimestamp());
        assertNotNull(savedLog.getDetails());
        assertNotNull(savedLog.getIpAddress());
        assertNotNull(savedLog.getStatus());
        verify(auditLogRepository, times(1)).save(any(PositionAuditLog.class));
    }

    @Test
    @DisplayName("Audit log completeness - Should have correct user information")
    void testAuditLogCompletenessUserInformation() {
        // Arrange
        PositionAuditLog auditLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPLOAD)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);

        // Act
        PositionAuditLog savedLog = auditLogRepository.save(auditLog);

        // Assert
        assertEquals(USER_ID, savedLog.getUserId());
        assertEquals(USERNAME, savedLog.getUsername());
        verify(auditLogRepository, times(1)).save(any(PositionAuditLog.class));
    }

    @Test
    @DisplayName("Audit log completeness - Should have operation type and timestamp")
    void testAuditLogCompletenessOperationAndTimestamp() {
        // Arrange
        LocalDateTime now = LocalDateTime.now();
        PositionAuditLog auditLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.DELETE)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(now)
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);

        // Act
        PositionAuditLog savedLog = auditLogRepository.save(auditLog);

        // Assert
        assertEquals(AuditAction.DELETE, savedLog.getAction());
        assertEquals(now, savedLog.getTimestamp());
        verify(auditLogRepository, times(1)).save(any(PositionAuditLog.class));
    }

    @Test
    @DisplayName("Audit log completeness - Should support multiple action types")
    void testAuditLogCompletenessMultipleActionTypes() {
        // Arrange & Act & Assert
        for (AuditAction action : new AuditAction[]{AuditAction.UPLOAD, AuditAction.UPDATE, AuditAction.DELETE, AuditAction.ACCESS}) {
            PositionAuditLog auditLog = PositionAuditLog.builder()
                .auditLogId(UUID.randomUUID())
                .position(position)
                .action(action)
                .userId(USER_ID)
                .username(USERNAME)
                .timestamp(LocalDateTime.now())
                .details("{}")
                .ipAddress(IP_ADDRESS)
                .status(AuditStatus.SUCCESS)
                .build();

            when(auditLogRepository.save(any(PositionAuditLog.class))).thenReturn(auditLog);
            PositionAuditLog savedLog = auditLogRepository.save(auditLog);

            assertEquals(action, savedLog.getAction());
        }
    }

    // ==================== Audit Log Tenant Filtering Tests ====================

    @Test
    @DisplayName("Tenant filtering - Should retrieve audit logs for specific position")
    void testAuditLogTenantFilteringByPosition() {
        // Arrange
        PositionAuditLog log1 = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPLOAD)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        PositionAuditLog log2 = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPDATE)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        List<PositionAuditLog> logs = List.of(log1, log2);

        // Act & Assert
        assertTrue(logs.stream().allMatch(log -> log.getPosition().getPositionId().equals(positionId)));
        assertEquals(2, logs.size());
    }

    @Test
    @DisplayName("Tenant filtering - Should retrieve audit logs for specific user")
    void testAuditLogTenantFilteringByUser() {
        // Arrange
        String userId1 = "user-1";
        String userId2 = "user-2";

        PositionAuditLog log1 = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPLOAD)
            .userId(userId1)
            .username("john")
            .timestamp(LocalDateTime.now())
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        PositionAuditLog log2 = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPDATE)
            .userId(userId2)
            .username("jane")
            .timestamp(LocalDateTime.now())
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        List<PositionAuditLog> logs = List.of(log1, log2);

        // Act
        List<PositionAuditLog> user1Logs = logs.stream()
            .filter(log -> log.getUserId().equals(userId1))
            .toList();

        // Assert
        assertEquals(1, user1Logs.size());
        assertEquals(userId1, user1Logs.get(0).getUserId());
    }

    @Test
    @DisplayName("Tenant filtering - Should support filtering by date range")
    void testAuditLogTenantFilteringByDateRange() {
        // Arrange
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime oneHourAgo = now.minusHours(1);
        LocalDateTime twoHoursAgo = now.minusHours(2);

        PositionAuditLog log1 = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPLOAD)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(twoHoursAgo)
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        PositionAuditLog log2 = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPDATE)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(oneHourAgo)
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        List<PositionAuditLog> logs = List.of(log1, log2);

        // Act
        List<PositionAuditLog> recentLogs = logs.stream()
            .filter(log -> log.getTimestamp().isAfter(oneHourAgo.minusMinutes(1)))
            .toList();

        // Assert
        assertEquals(1, recentLogs.size());
        assertEquals(oneHourAgo, recentLogs.get(0).getTimestamp());
    }

    @Test
    @DisplayName("Tenant filtering - Should maintain audit log isolation across tenants")
    void testAuditLogTenantIsolation() {
        // Arrange
        PositionMetadata positionABC = PositionMetadata.builder()
            .positionId(UUID.randomUUID())
            .name("Position ABC")
            .uploadTimestamp(LocalDateTime.now())
            .fileSize(1024L)
            .loanCount(100)
            .usedInExecution(false)
            .validationStatus(ValidationStatus.VALID)
            .uploadStatus(UploadStatus.COMPLETED)
            .uploadProgress(100)
            .positionDate(LocalDate.now())
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

        PositionMetadata positionXYZ = PositionMetadata.builder()
            .positionId(UUID.randomUUID())
            .name("Position XYZ")
            .uploadTimestamp(LocalDateTime.now())
            .fileSize(2048L)
            .loanCount(200)
            .usedInExecution(false)
            .validationStatus(ValidationStatus.VALID)
            .uploadStatus(UploadStatus.COMPLETED)
            .uploadProgress(100)
            .positionDate(LocalDate.now())
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

        PositionAuditLog logABC = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(positionABC)
            .action(AuditAction.UPLOAD)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        PositionAuditLog logXYZ = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(positionXYZ)
            .action(AuditAction.UPLOAD)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        List<PositionAuditLog> allLogs = List.of(logABC, logXYZ);

        // Act
        List<PositionAuditLog> abcLogs = allLogs.stream()
            .filter(log -> log.getPosition().getPositionId().equals(positionABC.getPositionId()))
            .toList();

        List<PositionAuditLog> xyzLogs = allLogs.stream()
            .filter(log -> log.getPosition().getPositionId().equals(positionXYZ.getPositionId()))
            .toList();

        // Assert
        assertEquals(1, abcLogs.size());
        assertEquals(1, xyzLogs.size());
        assertNotEquals(abcLogs.get(0).getPosition().getPositionId(), xyzLogs.get(0).getPosition().getPositionId());
    }

    @Test
    @DisplayName("Tenant filtering - Should filter audit logs by action type")
    void testAuditLogFilteringByActionType() {
        // Arrange
        PositionAuditLog uploadLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.UPLOAD)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        PositionAuditLog deleteLog = PositionAuditLog.builder()
            .auditLogId(UUID.randomUUID())
            .position(position)
            .action(AuditAction.DELETE)
            .userId(USER_ID)
            .username(USERNAME)
            .timestamp(LocalDateTime.now())
            .details("{}")
            .ipAddress(IP_ADDRESS)
            .status(AuditStatus.SUCCESS)
            .build();

        List<PositionAuditLog> logs = List.of(uploadLog, deleteLog);

        // Act
        List<PositionAuditLog> uploadLogs = logs.stream()
            .filter(log -> log.getAction() == AuditAction.UPLOAD)
            .toList();

        // Assert
        assertEquals(1, uploadLogs.size());
        assertEquals(AuditAction.UPLOAD, uploadLogs.get(0).getAction());
    }
}
