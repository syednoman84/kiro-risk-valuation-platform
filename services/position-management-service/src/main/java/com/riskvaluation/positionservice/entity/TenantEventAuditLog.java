package com.riskvaluation.positionservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity representing a tenant event audit log entry.
 * Maintains a complete audit trail of all tenant-related events for compliance and troubleshooting.
 */
@Entity
@Table(
    name = "tenant_event_audit_log",
    schema = "public",
    indexes = {
        @Index(name = "idx_tenant_event_audit_log_event_id", columnList = "event_id"),
        @Index(name = "idx_tenant_event_audit_log_tenant_id", columnList = "tenant_id"),
        @Index(name = "idx_tenant_event_audit_log_timestamp", columnList = "timestamp"),
        @Index(name = "idx_tenant_event_audit_log_event_type", columnList = "event_type"),
        @Index(name = "idx_tenant_event_audit_log_action", columnList = "action")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TenantEventAuditLog {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;
    
    @Column(name = "event_id", nullable = false)
    private String eventId;
    
    @Column(name = "tenant_id", nullable = false)
    private String tenantId;
    
    @Column(name = "event_type", nullable = false)
    private String eventType;
    
    @Column(name = "action", nullable = false)
    private String action;
    
    @Column(name = "status", nullable = false)
    private String status;
    
    @Column(name = "details", columnDefinition = "TEXT")
    private String details;
    
    @Column(name = "timestamp", nullable = false, updatable = false)
    private LocalDateTime timestamp;
    
    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }
}
