package com.riskvaluation.positionservice.service;

import com.riskvaluation.positionservice.entity.TenantEventAuditLog;
import com.riskvaluation.positionservice.event.TenantEvent;
import com.riskvaluation.positionservice.repository.TenantEventAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Service for logging tenant event consumption and processing.
 * 
 * This service handles the creation of audit log entries for all tenant events,
 * providing a complete audit trail for compliance and troubleshooting purposes.
 */
@Service
@RequiredArgsConstructor
public class EventAuditLoggingService {
    
    private static final Logger log = LoggerFactory.getLogger(EventAuditLoggingService.class);
    
    private final TenantEventAuditLogRepository auditLogRepository;
    
    /**
     * Log event consumption with success status.
     * 
     * This method creates an audit log entry when an event is successfully processed.
     * It records the event type, tenant ID, timestamp, and processing result.
     * 
     * @param event The tenant event that was processed
     * @param action The action performed (e.g., CREATED, UPDATED, DELETED)
     */
    @Transactional
    public void logEventConsumptionSuccess(TenantEvent event, String action) {
        try {
            TenantEventAuditLog auditLog = TenantEventAuditLog.builder()
                .eventId(event.getEventId())
                .tenantId(event.getTenantId())
                .eventType(event.getClass().getSimpleName())
                .action(action)
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
            
            auditLogRepository.save(auditLog);
            
            log.debug(
                "Logged event consumption success: eventId={}, tenantId={}, eventType={}, action={}",
                event.getEventId(),
                event.getTenantId(),
                event.getClass().getSimpleName(),
                action
            );
        } catch (Exception e) {
            log.error(
                "Failed to log event consumption success: eventId={}, tenantId={}, error={}",
                event.getEventId(),
                event.getTenantId(),
                e.getMessage(),
                e
            );
            // Don't throw - we don't want audit logging failures to break event processing
        }
    }
    
    /**
     * Log event consumption with failure status.
     * 
     * This method creates an audit log entry when event processing fails.
     * It records the event type, tenant ID, timestamp, and error details.
     * 
     * @param event The tenant event that failed processing
     * @param action The action that was attempted
     * @param errorMessage The error message describing the failure
     */
    @Transactional
    public void logEventConsumptionFailure(TenantEvent event, String action, String errorMessage) {
        try {
            TenantEventAuditLog auditLog = TenantEventAuditLog.builder()
                .eventId(event.getEventId())
                .tenantId(event.getTenantId())
                .eventType(event.getClass().getSimpleName())
                .action(action)
                .status("FAILURE")
                .details(errorMessage)
                .timestamp(LocalDateTime.now())
                .build();
            
            auditLogRepository.save(auditLog);
            
            log.debug(
                "Logged event consumption failure: eventId={}, tenantId={}, eventType={}, action={}, error={}",
                event.getEventId(),
                event.getTenantId(),
                event.getClass().getSimpleName(),
                action,
                errorMessage
            );
        } catch (Exception e) {
            log.error(
                "Failed to log event consumption failure: eventId={}, tenantId={}, error={}",
                event.getEventId(),
                event.getTenantId(),
                e.getMessage(),
                e
            );
            // Don't throw - we don't want audit logging failures to break event processing
        }
    }
    
    /**
     * Log event consumption with custom details.
     * 
     * This method creates an audit log entry with custom details for more complex scenarios.
     * 
     * @param event The tenant event that was processed
     * @param action The action performed
     * @param status The processing status (SUCCESS or FAILURE)
     * @param details Additional details about the processing
     */
    @Transactional
    public void logEventConsumption(TenantEvent event, String action, String status, String details) {
        try {
            TenantEventAuditLog auditLog = TenantEventAuditLog.builder()
                .eventId(event.getEventId())
                .tenantId(event.getTenantId())
                .eventType(event.getClass().getSimpleName())
                .action(action)
                .status(status)
                .details(details)
                .timestamp(LocalDateTime.now())
                .build();
            
            auditLogRepository.save(auditLog);
            
            log.debug(
                "Logged event consumption: eventId={}, tenantId={}, eventType={}, action={}, status={}",
                event.getEventId(),
                event.getTenantId(),
                event.getClass().getSimpleName(),
                action,
                status
            );
        } catch (Exception e) {
            log.error(
                "Failed to log event consumption: eventId={}, tenantId={}, error={}",
                event.getEventId(),
                event.getTenantId(),
                e.getMessage(),
                e
            );
            // Don't throw - we don't want audit logging failures to break event processing
        }
    }
}
