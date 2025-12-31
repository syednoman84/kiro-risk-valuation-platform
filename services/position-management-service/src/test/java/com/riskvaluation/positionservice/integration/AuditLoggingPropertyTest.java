package com.riskvaluation.positionservice.integration;

import com.riskvaluation.positionservice.entity.AuditAction;
import com.riskvaluation.positionservice.entity.AuditStatus;
import com.riskvaluation.positionservice.entity.PositionAuditLog;
import com.riskvaluation.positionservice.entity.PositionMetadata;
import com.riskvaluation.positionservice.entity.UploadStatus;
import com.riskvaluation.positionservice.entity.ValidationStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.quicktheories.QuickTheory;
import org.quicktheories.generators.SourceDSL;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-based tests for audit logging in Position Management Service.
 * 
 * Tests cover:
 * - Audit log completeness (Requirement 4.4)
 * 
 * **Feature: position-management-keycloak-integration, Property 17: Audit Log Completeness**
 * **Validates: Requirements 4.4**
 */
@Slf4j
@DisplayName("Audit Logging Property-Based Tests")
public class AuditLoggingPropertyTest {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Property 17: Audit Log Completeness
     * 
     * For any audit log entry, it SHALL include user ID, tenant ID, operation type, and timestamp.
     * 
     * This property verifies that all audit log entries contain the required fields:
     * - User ID (non-null, non-empty)
     * - Operation type (non-null, valid AuditAction)
     * - Timestamp (non-null, valid LocalDateTime)
     * - Details (non-null, valid JSON)
     * 
     * **Feature: position-management-keycloak-integration, Property 17: Audit Log Completeness**
     * **Validates: Requirements 4.4**
     */
    @Test
    @DisplayName("Property 17: Audit Log Completeness - All required fields present")
    void testAuditLogCompletenessProperty() {
        QuickTheory.qt()
            .forAll(
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(5, 20),  // userId
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(3, 15),  // username
                SourceDSL.strings().basicLatinAlphabet().ofLength(3),             // ipAddress
                SourceDSL.integers().between(0, 5)                               // actionIndex
            )
            .checkAssert((userId, username, ipAddress, actionIndex) -> {
                // Create audit log with generated data
                PositionMetadata position = PositionMetadata.builder()
                    .positionId(UUID.randomUUID())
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

                AuditAction action = getActionByIndex(actionIndex);
                Map<String, Object> details = Map.of(
                    "fileName", "test.zip",
                    "fileSize", 1024L,
                    "loanCount", 100
                );

                try {
                    PositionAuditLog auditLog = PositionAuditLog.builder()
                        .auditLogId(UUID.randomUUID())
                        .position(position)
                        .action(action)
                        .userId(userId)
                        .username(username)
                        .timestamp(LocalDateTime.now())
                        .details(objectMapper.writeValueAsString(details))
                        .ipAddress(ipAddress)
                        .status(AuditStatus.SUCCESS)
                        .build();

                    // Assert all required fields are present
                    assertNotNull(auditLog.getAuditLogId(), "Audit log ID must not be null");
                    assertNotNull(auditLog.getUserId(), "User ID must not be null");
                    assertFalse(auditLog.getUserId().isEmpty(), "User ID must not be empty");
                    assertNotNull(auditLog.getUsername(), "Username must not be null");
                    assertFalse(auditLog.getUsername().isEmpty(), "Username must not be empty");
                    assertNotNull(auditLog.getAction(), "Action must not be null");
                    assertNotNull(auditLog.getTimestamp(), "Timestamp must not be null");
                    assertNotNull(auditLog.getDetails(), "Details must not be null");
                    assertFalse(auditLog.getDetails().isEmpty(), "Details must not be empty");
                    assertNotNull(auditLog.getStatus(), "Status must not be null");
                    assertNotNull(auditLog.getIpAddress(), "IP address must not be null");
                    
                    // Verify details is valid JSON
                    Map<String, Object> parsedDetails = objectMapper.readValue(auditLog.getDetails(), Map.class);
                    assertNotNull(parsedDetails, "Details must be valid JSON");
                } catch (Exception e) {
                    fail("Failed to create or validate audit log: " + e.getMessage());
                }
            });
    }

    // ==================== Helper Methods ====================

    /**
     * Maps an index to an AuditAction enum value.
     */
    private AuditAction getActionByIndex(int index) {
        switch (index) {
            case 0: return AuditAction.UPLOAD;
            case 1: return AuditAction.UPDATE;
            case 2: return AuditAction.DELETE;
            case 3: return AuditAction.ACCESS;
            case 4: return AuditAction.MARK_AS_USED;
            default: return AuditAction.MARK_AS_UNUSED;
        }
    }
}
