package com.riskvaluation.tenantservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * AuditLog entity for tracking all tenant management operations.
 * Provides complete audit trail for compliance and debugging.
 */
@Entity
@Table(name = "audit_log", schema = "public")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    /**
     * Unique identifier for the audit log entry.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    /**
     * Tenant ID being operated on.
     */
    @Column(name = "tenant_id", nullable = false)
    @NotBlank(message = "Tenant ID cannot be blank")
    private String tenantId;

    /**
     * User ID performing the action.
     */
    @Column(name = "user_id", nullable = false)
    @NotBlank(message = "User ID cannot be blank")
    private String userId;

    /**
     * Username of the user performing the action.
     */
    @Column(name = "username", nullable = false)
    @NotBlank(message = "Username cannot be blank")
    private String username;

    /**
     * Action performed (CREATE, UPDATE, DELETE, ACTIVATE, DEACTIVATE).
     */
    @Column(name = "action", nullable = false)
    @NotBlank(message = "Action cannot be blank")
    private String action;

    /**
     * Resource being operated on (e.g., "TENANT").
     */
    @Column(name = "resource", nullable = false)
    @NotBlank(message = "Resource cannot be blank")
    private String resource;

    /**
     * Status of the operation (SUCCESS, FAILURE).
     */
    @Column(name = "status", nullable = false)
    @NotBlank(message = "Status cannot be blank")
    private String status;

    /**
     * Additional details about the operation.
     */
    @Column(name = "details", columnDefinition = "TEXT")
    private String details;

    /**
     * Timestamp when the operation occurred.
     */
    @Column(name = "timestamp", nullable = false, updatable = false)
    @NotNull(message = "Timestamp cannot be null")
    private LocalDateTime timestamp;

    /**
     * Set timestamp before persisting.
     */
    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }
}
