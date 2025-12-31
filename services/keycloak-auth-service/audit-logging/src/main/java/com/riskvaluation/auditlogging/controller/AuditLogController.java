package com.riskvaluation.auditlogging.controller;

import com.riskvaluation.auditlogging.entity.AuditEventType;
import com.riskvaluation.auditlogging.entity.AuditLog;
import com.riskvaluation.auditlogging.service.AuditLoggingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST controller for audit log queries.
 */
@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {
    private final AuditLoggingService auditLoggingService;

    public AuditLogController(AuditLoggingService auditLoggingService) {
        this.auditLoggingService = auditLoggingService;
    }

    /**
     * Get all audit logs for a user.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<AuditLog>> getAuditLogsByUser(@PathVariable String userId) {
        List<AuditLog> logs = auditLoggingService.findByUserId(userId);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get all audit logs for a tenant.
     */
    @GetMapping("/tenant/{tenantId}")
    public ResponseEntity<List<AuditLog>> getAuditLogsByTenant(@PathVariable String tenantId) {
        List<AuditLog> logs = auditLoggingService.findByTenantId(tenantId);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get audit logs by event type.
     */
    @GetMapping("/event-type/{eventType}")
    public ResponseEntity<List<AuditLog>> getAuditLogsByEventType(@PathVariable AuditEventType eventType) {
        List<AuditLog> logs = auditLoggingService.findByEventType(eventType);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get audit logs within a date range.
     */
    @GetMapping("/date-range")
    public ResponseEntity<List<AuditLog>> getAuditLogsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        List<AuditLog> logs = auditLoggingService.findByDateRange(startTime, endTime);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get audit logs by user and tenant.
     */
    @GetMapping("/user/{userId}/tenant/{tenantId}")
    public ResponseEntity<List<AuditLog>> getAuditLogsByUserAndTenant(
            @PathVariable String userId,
            @PathVariable String tenantId) {
        List<AuditLog> logs = auditLoggingService.findByUserIdAndTenantId(userId, tenantId);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get audit logs by tenant and event type.
     */
    @GetMapping("/tenant/{tenantId}/event-type/{eventType}")
    public ResponseEntity<List<AuditLog>> getAuditLogsByTenantAndEventType(
            @PathVariable String tenantId,
            @PathVariable AuditEventType eventType) {
        List<AuditLog> logs = auditLoggingService.findByTenantIdAndEventType(tenantId, eventType);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get audit logs by user and date range.
     */
    @GetMapping("/user/{userId}/date-range")
    public ResponseEntity<List<AuditLog>> getAuditLogsByUserAndDateRange(
            @PathVariable String userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        List<AuditLog> logs = auditLoggingService.findByUserIdAndDateRange(userId, startTime, endTime);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get audit logs by tenant and date range with pagination.
     */
    @GetMapping("/tenant/{tenantId}/date-range/paginated")
    public ResponseEntity<Page<AuditLog>> getAuditLogsByTenantAndDateRangePaginated(
            @PathVariable String tenantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AuditLog> logs = auditLoggingService.findByTenantIdAndDateRange(tenantId, startTime, endTime, pageable);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get audit logs by multiple filters with pagination.
     */
    @GetMapping("/filter")
    public ResponseEntity<Page<AuditLog>> getAuditLogsByFilters(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) AuditEventType eventType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AuditLog> logs = auditLoggingService.findByFilters(userId, tenantId, eventType, startTime, endTime, pageable);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get audit logs by user role.
     */
    @GetMapping("/role/{role}")
    public ResponseEntity<List<AuditLog>> getAuditLogsByRole(@PathVariable String role) {
        List<AuditLog> logs = auditLoggingService.findByUserRole(role);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get audit logs by tenant and user role.
     */
    @GetMapping("/tenant/{tenantId}/role/{role}")
    public ResponseEntity<List<AuditLog>> getAuditLogsByTenantAndRole(
            @PathVariable String tenantId,
            @PathVariable String role) {
        List<AuditLog> logs = auditLoggingService.findByTenantIdAndUserRole(tenantId, role);
        return ResponseEntity.ok(logs);
    }

    /**
     * Get all audit logs.
     */
    @GetMapping
    public ResponseEntity<List<AuditLog>> getAllAuditLogs() {
        List<AuditLog> logs = auditLoggingService.getAllAuditLogs();
        return ResponseEntity.ok(logs);
    }
}
