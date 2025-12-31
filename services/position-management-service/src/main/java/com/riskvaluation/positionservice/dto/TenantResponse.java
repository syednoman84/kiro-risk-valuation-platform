package com.riskvaluation.positionservice.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for tenant information from Tenant Management Service.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TenantResponse {

    /**
     * Unique 3-letter tenant identifier.
     */
    private String tenantId;

    /**
     * Human-readable name of the tenant.
     */
    private String name;

    /**
     * PostgreSQL schema name for this tenant.
     */
    private String schemaName;

    /**
     * Active status of the tenant.
     */
    private boolean active;

    /**
     * Timestamp when the tenant was created.
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * Timestamp when the tenant was last updated.
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    /**
     * Optional description of the tenant.
     */
    private String description;
}
