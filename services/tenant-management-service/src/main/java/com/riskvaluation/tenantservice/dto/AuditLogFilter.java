package com.riskvaluation.tenantservice.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Filter DTO for querying audit logs.
 * All fields are optional and can be combined for complex queries.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogFilter {

    /**
     * Filter by tenant ID.
     */
    private String tenantId;

    /**
     * Filter by user ID.
     */
    private String userId;

    /**
     * Filter by action (CREATE, UPDATE, DELETE, ACTIVATE, DEACTIVATE).
     */
    private String action;

    /**
     * Filter by resource type (e.g., TENANT).
     */
    private String resource;

    /**
     * Filter by operation status (SUCCESS, FAILURE).
     */
    private String status;

    /**
     * Start date for filtering operations.
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startDate;

    /**
     * End date for filtering operations.
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime endDate;
}
