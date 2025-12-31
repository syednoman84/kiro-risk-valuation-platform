package com.riskvaluation.positionservice.service;

import com.riskvaluation.positionservice.entity.TenantEventAuditLog;
import com.riskvaluation.positionservice.repository.TenantEventAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;

/**
 * Service for querying tenant event audit logs.
 * 
 * This service provides methods to query audit logs by various criteria including
 * tenant ID, event type, date range, and action. All results are returned in
 * chronological order (newest first).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogQueryService {
    
    private static final Logger log = LoggerFactory.getLogger(AuditLogQueryService.class);
    
    private final TenantEventAuditLogRepository auditLogRepository;
    
    /**
     * Query audit logs by tenant ID with pagination and sorting.
     * 
     * @param tenantId The tenant ID to filter by
     * @param page The page number (0-based)
     * @param pageSize The number of records per page
     * @return Page of audit logs for the tenant, sorted by timestamp descending
     */
    public Page<TenantEventAuditLog> queryByTenantId(String tenantId, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        
        log.debug(
            "Querying audit logs by tenant ID: tenantId={}, page={}, pageSize={}",
            tenantId,
            page,
            pageSize
        );
        
        return auditLogRepository.findByTenantId(tenantId, pageable);
    }
    
    /**
     * Query audit logs by event type with pagination and sorting.
     * 
     * @param eventType The event type to filter by
     * @param page The page number (0-based)
     * @param pageSize The number of records per page
     * @return Page of audit logs for the event type, sorted by timestamp descending
     */
    public Page<TenantEventAuditLog> queryByEventType(String eventType, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        
        log.debug(
            "Querying audit logs by event type: eventType={}, page={}, pageSize={}",
            eventType,
            page,
            pageSize
        );
        
        return auditLogRepository.findByEventType(eventType, pageable);
    }
    
    /**
     * Query audit logs by tenant ID and event type with pagination and sorting.
     * 
     * @param tenantId The tenant ID to filter by
     * @param eventType The event type to filter by
     * @param page The page number (0-based)
     * @param pageSize The number of records per page
     * @return Page of audit logs matching both criteria, sorted by timestamp descending
     */
    public Page<TenantEventAuditLog> queryByTenantIdAndEventType(String tenantId, String eventType, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        
        log.debug(
            "Querying audit logs by tenant ID and event type: tenantId={}, eventType={}, page={}, pageSize={}",
            tenantId,
            eventType,
            page,
            pageSize
        );
        
        return auditLogRepository.findByTenantIdAndEventType(tenantId, eventType, pageable);
    }
    
    /**
     * Query audit logs by date range with pagination and sorting.
     * 
     * @param startDate The start date (inclusive)
     * @param endDate The end date (inclusive)
     * @param page The page number (0-based)
     * @param pageSize The number of records per page
     * @return Page of audit logs within the date range, sorted by timestamp descending
     */
    public Page<TenantEventAuditLog> queryByDateRange(LocalDateTime startDate, LocalDateTime endDate, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        
        log.debug(
            "Querying audit logs by date range: startDate={}, endDate={}, page={}, pageSize={}",
            startDate,
            endDate,
            page,
            pageSize
        );
        
        return auditLogRepository.findByTimestampBetween(startDate, endDate, pageable);
    }
    
    /**
     * Query audit logs by tenant ID and date range with pagination and sorting.
     * 
     * @param tenantId The tenant ID to filter by
     * @param startDate The start date (inclusive)
     * @param endDate The end date (inclusive)
     * @param page The page number (0-based)
     * @param pageSize The number of records per page
     * @return Page of audit logs for the tenant within the date range, sorted by timestamp descending
     */
    public Page<TenantEventAuditLog> queryByTenantIdAndDateRange(String tenantId, LocalDateTime startDate, LocalDateTime endDate, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        
        log.debug(
            "Querying audit logs by tenant ID and date range: tenantId={}, startDate={}, endDate={}, page={}, pageSize={}",
            tenantId,
            startDate,
            endDate,
            page,
            pageSize
        );
        
        return auditLogRepository.findByTenantIdAndTimestampBetween(tenantId, startDate, endDate, pageable);
    }
    
    /**
     * Query audit logs by action with pagination and sorting.
     * 
     * @param action The action to filter by
     * @param page The page number (0-based)
     * @param pageSize The number of records per page
     * @return Page of audit logs for the action, sorted by timestamp descending
     */
    public Page<TenantEventAuditLog> queryByAction(String action, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        
        log.debug(
            "Querying audit logs by action: action={}, page={}, pageSize={}",
            action,
            page,
            pageSize
        );
        
        return auditLogRepository.findByAction(action, pageable);
    }
    
    /**
     * Query audit logs by tenant ID and action with pagination and sorting.
     * 
     * @param tenantId The tenant ID to filter by
     * @param action The action to filter by
     * @param page The page number (0-based)
     * @param pageSize The number of records per page
     * @return Page of audit logs for the tenant and action, sorted by timestamp descending
     */
    public Page<TenantEventAuditLog> queryByTenantIdAndAction(String tenantId, String action, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        
        log.debug(
            "Querying audit logs by tenant ID and action: tenantId={}, action={}, page={}, pageSize={}",
            tenantId,
            action,
            page,
            pageSize
        );
        
        return auditLogRepository.findByTenantIdAndAction(tenantId, action, pageable);
    }
    
    /**
     * Query audit logs by status with pagination and sorting.
     * 
     * @param status The status to filter by (SUCCESS or FAILURE)
     * @param page The page number (0-based)
     * @param pageSize The number of records per page
     * @return Page of audit logs with the status, sorted by timestamp descending
     */
    public Page<TenantEventAuditLog> queryByStatus(String status, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        
        log.debug(
            "Querying audit logs by status: status={}, page={}, pageSize={}",
            status,
            page,
            pageSize
        );
        
        return auditLogRepository.findByStatus(status, pageable);
    }
    
    /**
     * Query audit logs by event ID with pagination and sorting.
     * 
     * @param eventId The event ID to filter by
     * @param page The page number (0-based)
     * @param pageSize The number of records per page
     * @return Page of audit logs for the event ID, sorted by timestamp descending
     */
    public Page<TenantEventAuditLog> queryByEventId(String eventId, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        
        log.debug(
            "Querying audit logs by event ID: eventId={}, page={}, pageSize={}",
            eventId,
            page,
            pageSize
        );
        
        return auditLogRepository.findByEventId(eventId, pageable);
    }
}
