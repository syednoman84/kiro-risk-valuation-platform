package com.riskvaluation.positionservice.service;

import com.riskvaluation.positionservice.config.AuditLoggingConfiguration;
import com.riskvaluation.positionservice.entity.AuditAction;
import com.riskvaluation.positionservice.entity.AuditStatus;
import com.riskvaluation.positionservice.entity.PositionAuditLog;
import com.riskvaluation.positionservice.repository.PositionAuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementation of AuditLoggingService.
 * 
 * Logs all actions performed on position files for compliance, troubleshooting,
 * and accountability purposes. Supports both sync and async logging.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLoggingServiceImpl implements AuditLoggingService {

    private final PositionAuditLogRepository auditLogRepository;
    private final AuditLoggingConfiguration auditConfig;
    private final ObjectMapper objectMapper;

    @Override
    @Async(value = "scheduledTaskExecutor")
    public void logUpload(UUID positionId, String userId, String username,
                          String fileName, Long fileSize, Integer loanCount,
                          Long uploadDurationMs, String validationStatus,
                          Map<String, Integer> recordCounts, String ipAddress) {
        if (!auditConfig.isEnabled()) {
            return;
        }

        try {
            Map<String, Object> details = Map.of(
                "fileName", fileName,
                "fileSize", fileSize,
                "loanCount", loanCount,
                "uploadDurationMs", uploadDurationMs,
                "validationStatus", validationStatus,
                "recordCounts", recordCounts
            );

            PositionAuditLog auditLog = PositionAuditLog.builder()
                .auditLogId(UUID.randomUUID())
                .action(AuditAction.UPLOAD)
                .userId(userId)
                .username(username)
                .timestamp(LocalDateTime.now())
                .details(objectMapper.writeValueAsString(details))
                .ipAddress(ipAddress)
                .status(AuditStatus.SUCCESS)
                .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log created for upload action on position {}", positionId);
        } catch (Exception e) {
            log.error("Failed to log upload action for position {}", positionId, e);
        }
    }

    @Override
    @Async(value = "scheduledTaskExecutor")
    public void logUpdate(UUID positionId, String userId, String username,
                          String previousFileName, String newFileName, Long fileSize,
                          Integer loanCount, Long uploadDurationMs,
                          String validationStatus, String ipAddress) {
        if (!auditConfig.isEnabled()) {
            return;
        }

        try {
            Map<String, Object> details = Map.of(
                "previousFileName", previousFileName,
                "newFileName", newFileName,
                "fileSize", fileSize,
                "loanCount", loanCount,
                "uploadDurationMs", uploadDurationMs,
                "validationStatus", validationStatus
            );

            PositionAuditLog auditLog = PositionAuditLog.builder()
                .auditLogId(UUID.randomUUID())
                .action(AuditAction.UPDATE)
                .userId(userId)
                .username(username)
                .timestamp(LocalDateTime.now())
                .details(objectMapper.writeValueAsString(details))
                .ipAddress(ipAddress)
                .status(AuditStatus.SUCCESS)
                .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log created for update action on position {}", positionId);
        } catch (Exception e) {
            log.error("Failed to log update action for position {}", positionId, e);
        }
    }

    @Override
    @Async(value = "scheduledTaskExecutor")
    public void logDelete(UUID positionId, String userId, String username,
                          String fileName, Long fileSize, Integer loanCount,
                          String reason, String ipAddress) {
        if (!auditConfig.isEnabled()) {
            return;
        }

        try {
            Map<String, Object> details = Map.of(
                "fileName", fileName,
                "fileSize", fileSize,
                "loanCount", loanCount,
                "reason", reason
            );

            PositionAuditLog auditLog = PositionAuditLog.builder()
                .auditLogId(UUID.randomUUID())
                .action(AuditAction.DELETE)
                .userId(userId)
                .username(username)
                .timestamp(LocalDateTime.now())
                .details(objectMapper.writeValueAsString(details))
                .ipAddress(ipAddress)
                .status(AuditStatus.SUCCESS)
                .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log created for delete action on position {}", positionId);
        } catch (Exception e) {
            log.error("Failed to log delete action for position {}", positionId, e);
        }
    }

    @Override
    @Async(value = "scheduledTaskExecutor")
    public void logMarkAsUsed(UUID positionId, String userId, String username,
                              UUID executionId, String executionName, String ipAddress) {
        if (!auditConfig.isEnabled()) {
            return;
        }

        try {
            Map<String, Object> details = Map.of(
                "executionId", executionId,
                "executionName", executionName
            );

            PositionAuditLog auditLog = PositionAuditLog.builder()
                .auditLogId(UUID.randomUUID())
                .action(AuditAction.MARK_AS_USED)
                .userId(userId)
                .username(username)
                .timestamp(LocalDateTime.now())
                .details(objectMapper.writeValueAsString(details))
                .ipAddress(ipAddress)
                .status(AuditStatus.SUCCESS)
                .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log created for mark as used action on position {}", positionId);
        } catch (Exception e) {
            log.error("Failed to log mark as used action for position {}", positionId, e);
        }
    }

    @Override
    @Async(value = "scheduledTaskExecutor")
    public void logMarkAsUnused(UUID positionId, String userId, String username,
                                UUID executionId, String executionName, String ipAddress) {
        if (!auditConfig.isEnabled()) {
            return;
        }

        try {
            Map<String, Object> details = Map.of(
                "executionId", executionId,
                "executionName", executionName
            );

            PositionAuditLog auditLog = PositionAuditLog.builder()
                .auditLogId(UUID.randomUUID())
                .action(AuditAction.MARK_AS_UNUSED)
                .userId(userId)
                .username(username)
                .timestamp(LocalDateTime.now())
                .details(objectMapper.writeValueAsString(details))
                .ipAddress(ipAddress)
                .status(AuditStatus.SUCCESS)
                .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log created for mark as unused action on position {}", positionId);
        } catch (Exception e) {
            log.error("Failed to log mark as unused action for position {}", positionId, e);
        }
    }

    @Override
    @Async(value = "scheduledTaskExecutor")
    public void logFailure(UUID positionId, String userId, String username,
                           String action, String errorMessage, String ipAddress) {
        if (!auditConfig.isEnabled()) {
            return;
        }

        try {
            Map<String, Object> details = Map.of(
                "action", action,
                "errorMessage", errorMessage
            );

            PositionAuditLog auditLog = PositionAuditLog.builder()
                .auditLogId(UUID.randomUUID())
                .action(AuditAction.valueOf(action.toUpperCase()))
                .userId(userId)
                .username(username)
                .timestamp(LocalDateTime.now())
                .details(objectMapper.writeValueAsString(details))
                .ipAddress(ipAddress)
                .status(AuditStatus.FAILURE)
                .errorMessage(errorMessage)
                .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log created for failed action on position {}", positionId);
        } catch (Exception e) {
            log.error("Failed to log failure action for position {}", positionId, e);
        }
    }

    @Override
    @Async(value = "scheduledTaskExecutor")
    public void logAccess(UUID positionId, String userId, String username,
                          String endpoint, String ipAddress) {
        if (!auditConfig.isEnabled()) {
            return;
        }

        try {
            Map<String, Object> details = Map.of(
                "endpoint", endpoint
            );

            PositionAuditLog auditLog = PositionAuditLog.builder()
                .auditLogId(UUID.randomUUID())
                .action(AuditAction.ACCESS)
                .userId(userId)
                .username(username)
                .timestamp(LocalDateTime.now())
                .details(objectMapper.writeValueAsString(details))
                .ipAddress(ipAddress)
                .status(AuditStatus.SUCCESS)
                .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log created for access action on position {}", positionId);
        } catch (Exception e) {
            log.error("Failed to log access action for position {}", positionId, e);
        }
    }

    @Override
    public Page<AuditLogResponse> getAuditLogs(UUID positionId, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<PositionAuditLog> auditLogs = auditLogRepository.findByPositionPositionId(positionId, pageable);
        return auditLogs.map(this::convertToResponse);
    }

    @Override
    public Page<AuditLogResponse> getAuditLogsByUser(String userId, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<PositionAuditLog> auditLogs = auditLogRepository.findByUserId(userId, pageable);
        return auditLogs.map(this::convertToResponse);
    }

    @Override
    public Page<AuditLogResponse> getAuditLogsByDateRange(LocalDateTime startDate, 
                                                           LocalDateTime endDate, 
                                                           Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<PositionAuditLog> auditLogs = auditLogRepository.findByTimestampBetween(startDate, endDate, pageable);
        return auditLogs.map(this::convertToResponse);
    }

    /**
     * Converts a PositionAuditLog entity to an AuditLogResponse DTO.
     * 
     * @param auditLog The audit log entity
     * @return The audit log response DTO
     */
    private AuditLogResponse convertToResponse(PositionAuditLog auditLog) {
        try {
            Map<String, Object> details = objectMapper.readValue(
                auditLog.getDetails(), 
                Map.class
            );
            
            return AuditLogResponse.builder()
                .auditLogId(auditLog.getAuditLogId())
                .positionId(auditLog.getPosition() != null ? auditLog.getPosition().getPositionId() : null)
                .action(auditLog.getAction().toString())
                .userId(auditLog.getUserId())
                .username(auditLog.getUsername())
                .timestamp(auditLog.getTimestamp())
                .details(details)
                .ipAddress(auditLog.getIpAddress())
                .status(auditLog.getStatus().toString())
                .errorMessage(auditLog.getErrorMessage())
                .build();
        } catch (Exception e) {
            log.error("Failed to convert audit log to response", e);
            // Return a basic response with the details as a string
            return AuditLogResponse.builder()
                .auditLogId(auditLog.getAuditLogId())
                .positionId(auditLog.getPosition() != null ? auditLog.getPosition().getPositionId() : null)
                .action(auditLog.getAction().toString())
                .userId(auditLog.getUserId())
                .username(auditLog.getUsername())
                .timestamp(auditLog.getTimestamp())
                .details(Map.of("rawDetails", auditLog.getDetails()))
                .ipAddress(auditLog.getIpAddress())
                .status(auditLog.getStatus().toString())
                .errorMessage(auditLog.getErrorMessage())
                .build();
        }
    }
}
