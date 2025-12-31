package com.riskvaluation.tenantservice.controller;

import com.riskvaluation.tenantservice.dto.TenantRequest;
import com.riskvaluation.tenantservice.dto.TenantResponse;
import com.riskvaluation.tenantservice.entity.Tenant;
import com.riskvaluation.tenantservice.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for Tenant Management Service.
 * 
 * This controller provides endpoints for managing tenants:
 * - Create new tenants
 * - Retrieve tenant information
 * - Update tenant details
 * - Delete tenants
 * - List all tenants
 * - Activate/deactivate tenants
 * 
 * All endpoints require OAuth2 authentication via Keycloak.
 * Role-based access control is enforced via @PreAuthorize annotations.
 * 
 * Requirements Addressed:
 * - Requirement 1: Tenant creation and initialization
 * - Requirement 2: Tenant retrieval and listing
 * - Requirement 3: Tenant updates
 * - Requirement 4: Tenant deletion and schema cleanup
 * - Requirement 6: OAuth2 authentication and authorization
 * - Requirement 10: Error handling and validation
 */
@Slf4j
@RestController
@RequestMapping("/api/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    /**
     * Create a new tenant.
     * 
     * POST /api/tenants
     * 
     * Creates a new tenant with the provided information. Automatically:
     * - Validates tenant ID format (3 uppercase letters)
     * - Checks for duplicate tenant IDs
     * - Creates a PostgreSQL schema for the tenant
     * - Logs the operation
     * 
     * @param request the tenant creation request
     * @param authentication the authenticated user
     * @return 201 Created with the created tenant
     * @throws IllegalArgumentException if tenant ID is invalid or already exists
     * @throws RuntimeException if schema creation fails
     * 
     * Validates: Requirements 1.1, 1.2, 1.3, 1.4, 1.5
     */
    @PostMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<TenantResponse> createTenant(
            @Valid @RequestBody TenantRequest request,
            Authentication authentication) {
        
        log.info("Creating tenant: {}", request.getTenantId());
        
        String userId = extractUserId(authentication);
        String username = extractUsername(authentication);
        
        Tenant createdTenant = tenantService.createTenant(request, userId, username);
        TenantResponse response = mapToResponse(createdTenant);
        
        log.info("Tenant created successfully: {}", createdTenant.getTenantId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get a tenant by ID.
     * 
     * GET /api/tenants/{id}
     * 
     * Retrieves the complete tenant information including:
     * - Tenant ID, name, schema name
     * - Active status
     * - Creation and update timestamps
     * 
     * @param id the tenant ID
     * @return 200 OK with the tenant information
     * @throws IllegalArgumentException if tenant not found
     * 
     * Validates: Requirements 2.1, 2.2, 2.5
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<TenantResponse> getTenant(@PathVariable String id) {
        
        log.info("Retrieving tenant: {}", id);
        
        Tenant tenant = tenantService.getTenant(id);
        TenantResponse response = mapToResponse(tenant);
        
        log.info("Tenant retrieved successfully: {}", id);
        return ResponseEntity.ok(response);
    }

    /**
     * Update a tenant.
     * 
     * PUT /api/tenants/{id}
     * 
     * Updates tenant information such as:
     * - Tenant name
     * - Description
     * 
     * Note: Tenant ID and schema name cannot be changed after creation.
     * 
     * @param id the tenant ID
     * @param request the update request
     * @param authentication the authenticated user
     * @return 200 OK with the updated tenant
     * @throws IllegalArgumentException if tenant not found or request is invalid
     * 
     * Validates: Requirements 3.1, 3.4, 3.5
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<TenantResponse> updateTenant(
            @PathVariable String id,
            @Valid @RequestBody TenantRequest request,
            Authentication authentication) {
        
        log.info("Updating tenant: {}", id);
        
        String userId = extractUserId(authentication);
        String username = extractUsername(authentication);
        
        Tenant updatedTenant = tenantService.updateTenant(id, request, userId, username);
        TenantResponse response = mapToResponse(updatedTenant);
        
        log.info("Tenant updated successfully: {}", id);
        return ResponseEntity.ok(response);
    }

    /**
     * Delete a tenant.
     * 
     * DELETE /api/tenants/{id}
     * 
     * Deletes a tenant and cleans up:
     * - Tenant metadata from public schema
     * - PostgreSQL schema and all its data
     * - Associated audit logs
     * 
     * @param id the tenant ID
     * @param authentication the authenticated user
     * @return 204 No Content
     * @throws IllegalArgumentException if tenant not found
     * @throws RuntimeException if schema deletion fails
     * 
     * Validates: Requirements 4.1, 4.2, 4.3, 4.4, 4.5
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<Void> deleteTenant(
            @PathVariable String id,
            Authentication authentication) {
        
        log.info("Deleting tenant: {}", id);
        
        String userId = extractUserId(authentication);
        String username = extractUsername(authentication);
        
        tenantService.deleteTenant(id, userId, username);
        
        log.info("Tenant deleted successfully: {}", id);
        return ResponseEntity.noContent().build();
    }

    /**
     * List all tenants.
     * 
     * GET /api/tenants
     * 
     * Returns a paginated list of all tenants with their metadata.
     * 
     * Query Parameters:
     * - page: page number (default: 0)
     * - size: page size (default: 20)
     * 
     * @param page the page number (default: 0)
     * @param size the page size (default: 20)
     * @return 200 OK with paginated list of tenants
     * 
     * Validates: Requirements 2.3, 2.4
     */
    @GetMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<Page<TenantResponse>> listTenants(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("Listing tenants - page: {}, size: {}", page, size);
        
        Pageable pageable = PageRequest.of(page, size);
        Page<Tenant> tenants = tenantService.listTenants(pageable);
        Page<TenantResponse> response = tenants.map(this::mapToResponse);
        
        log.info("Retrieved {} tenants", tenants.getTotalElements());
        return ResponseEntity.ok(response);
    }

    /**
     * Activate a tenant.
     * 
     * POST /api/tenants/{id}/activate
     * 
     * Sets the tenant's active status to true, allowing operations on the tenant.
     * 
     * @param id the tenant ID
     * @param authentication the authenticated user
     * @return 200 OK with the activated tenant
     * @throws IllegalArgumentException if tenant not found
     * 
     * Validates: Requirements 3.2, 11.4, 11.5
     */
    @PostMapping("/{id}/activate")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<TenantResponse> activateTenant(
            @PathVariable String id,
            Authentication authentication) {
        
        log.info("Activating tenant: {}", id);
        
        String userId = extractUserId(authentication);
        String username = extractUsername(authentication);
        
        Tenant activatedTenant = tenantService.activateTenant(id, userId, username);
        TenantResponse response = mapToResponse(activatedTenant);
        
        log.info("Tenant activated successfully: {}", id);
        return ResponseEntity.ok(response);
    }

    /**
     * Deactivate a tenant.
     * 
     * POST /api/tenants/{id}/deactivate
     * 
     * Sets the tenant's active status to false, preventing operations on the tenant
     * (except for admin operations).
     * 
     * @param id the tenant ID
     * @param authentication the authenticated user
     * @return 200 OK with the deactivated tenant
     * @throws IllegalArgumentException if tenant not found
     * 
     * Validates: Requirements 3.3, 11.3, 11.5
     */
    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<TenantResponse> deactivateTenant(
            @PathVariable String id,
            Authentication authentication) {
        
        log.info("Deactivating tenant: {}", id);
        
        String userId = extractUserId(authentication);
        String username = extractUsername(authentication);
        
        Tenant deactivatedTenant = tenantService.deactivateTenant(id, userId, username);
        TenantResponse response = mapToResponse(deactivatedTenant);
        
        log.info("Tenant deactivated successfully: {}", id);
        return ResponseEntity.ok(response);
    }

    /**
     * Extract user ID from JWT token.
     * 
     * @param authentication the authentication object
     * @return the user ID
     */
    private String extractUserId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getClaimAsString("sub");
        }
        return "unknown";
    }

    /**
     * Extract username from JWT token.
     * 
     * @param authentication the authentication object
     * @return the username
     */
    private String extractUsername(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getClaimAsString("preferred_username");
        }
        return "unknown";
    }

    /**
     * Map Tenant entity to TenantResponse DTO.
     * 
     * @param tenant the tenant entity
     * @return the response DTO
     */
    private TenantResponse mapToResponse(Tenant tenant) {
        return TenantResponse.builder()
                .tenantId(tenant.getTenantId())
                .name(tenant.getName())
                .schemaName(tenant.getSchemaName())
                .active(tenant.isActive())
                .createdAt(tenant.getCreatedAt())
                .updatedAt(tenant.getUpdatedAt())
                .description(tenant.getDescription())
                .build();
    }
}
