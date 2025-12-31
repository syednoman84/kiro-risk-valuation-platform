package com.riskvaluation.tenantservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Tenant entity representing an isolated organizational unit.
 * Each tenant has its own PostgreSQL schema for data isolation.
 */
@Entity
@Table(name = "tenant", schema = "public")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tenant {

    /**
     * Unique 3-letter tenant identifier (e.g., ABC, XYZ).
     * Must be exactly 3 uppercase letters.
     */
    @Id
    @Column(name = "tenant_id", length = 3)
    @NotBlank(message = "Tenant ID cannot be blank")
    @Pattern(regexp = "^[A-Z]{3}$", message = "Tenant ID must be exactly 3 uppercase letters")
    private String tenantId;

    /**
     * Human-readable name of the tenant.
     */
    @Column(name = "name", nullable = false)
    @NotBlank(message = "Tenant name cannot be blank")
    @Size(min = 1, max = 255, message = "Tenant name must be between 1 and 255 characters")
    private String name;

    /**
     * PostgreSQL schema name for this tenant (e.g., tenant_abc).
     */
    @Column(name = "schema_name", nullable = false, unique = true)
    @NotBlank(message = "Schema name cannot be blank")
    private String schemaName;

    /**
     * Active status of the tenant.
     * When false, requests for this tenant are rejected (except admin operations).
     */
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    /**
     * Timestamp when the tenant was created.
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Timestamp when the tenant was last updated.
     */
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Optional description of the tenant.
     */
    @Column(name = "description", length = 1000)
    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    /**
     * Set creation and update timestamps before persisting.
     */
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    /**
     * Update the update timestamp before updating.
     */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
