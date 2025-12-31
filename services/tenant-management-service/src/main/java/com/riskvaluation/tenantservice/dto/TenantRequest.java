package com.riskvaluation.tenantservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for creating or updating a tenant.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TenantRequest {

    /**
     * Unique 3-letter tenant identifier (e.g., ABC, XYZ).
     * Must be exactly 3 uppercase letters.
     */
    @NotBlank(message = "Tenant ID cannot be blank")
    @Pattern(regexp = "^[A-Z]{3}$", message = "Tenant ID must be exactly 3 uppercase letters")
    private String tenantId;

    /**
     * Human-readable name of the tenant.
     */
    @NotBlank(message = "Tenant name cannot be blank")
    @Size(min = 1, max = 255, message = "Tenant name must be between 1 and 255 characters")
    private String name;

    /**
     * Optional description of the tenant.
     */
    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;
}
