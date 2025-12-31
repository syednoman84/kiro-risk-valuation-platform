package com.riskvaluation.tenantservice.service;

import com.riskvaluation.tenantservice.dto.TenantRequest;
import com.riskvaluation.tenantservice.entity.Tenant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service interface for tenant management operations.
 * 
 * Defines the contract for all tenant-related business logic including:
 * - CRUD operations (create, read, update, delete)
 * - Tenant activation/deactivation
 * - Tenant validation for inter-service calls
 * 
 * Requirements Addressed:
 * - Requirement 1: Tenant creation and initialization
 * - Requirement 2: Tenant retrieval and listing
 * - Requirement 3: Tenant updates
 * - Requirement 4: Tenant deletion and schema cleanup
 * - Requirement 5: Tenant validation and context propagation
 */
public interface TenantService {

    /**
     * Create a new tenant with validation and schema initialization.
     * 
     * Validates tenant ID format, checks for duplicates, creates PostgreSQL schema,
     * and logs the operation.
     * 
     * @param request the tenant creation request
     * @param userId the ID of the user performing the operation
     * @param username the username of the user performing the operation
     * @return the created tenant
     * @throws IllegalArgumentException if tenant ID is invalid or already exists
     * @throws RuntimeException if schema creation fails
     * 
     * Validates: Requirements 1.1, 1.2, 1.3, 1.4, 1.5
     */
    Tenant createTenant(TenantRequest request, String userId, String username);

    /**
     * Retrieve a tenant by its ID.
     * 
     * @param tenantId the tenant ID to retrieve
     * @return the tenant
     * @throws IllegalArgumentException if tenant not found
     * 
     * Validates: Requirements 2.1, 2.2, 2.5
     */
    Tenant getTenant(String tenantId);

    /**
     * Update an existing tenant's information.
     * 
     * Updates tenant name, description, and logs the operation.
     * 
     * @param tenantId the tenant ID to update
     * @param request the update request
     * @param userId the ID of the user performing the operation
     * @param username the username of the user performing the operation
     * @return the updated tenant
     * @throws IllegalArgumentException if tenant not found or request is invalid
     * 
     * Validates: Requirements 3.1, 3.4, 3.5
     */
    Tenant updateTenant(String tenantId, TenantRequest request, String userId, String username);

    /**
     * Delete a tenant and clean up its schema.
     * 
     * Removes tenant metadata from public schema, drops the tenant's PostgreSQL schema,
     * and logs the operation.
     * 
     * @param tenantId the tenant ID to delete
     * @param userId the ID of the user performing the operation
     * @param username the username of the user performing the operation
     * @throws IllegalArgumentException if tenant not found
     * @throws RuntimeException if schema deletion fails
     * 
     * Validates: Requirements 4.1, 4.2, 4.3, 4.4, 4.5
     */
    void deleteTenant(String tenantId, String userId, String username);

    /**
     * List all tenants with pagination support.
     * 
     * @param pageable pagination information
     * @return page of tenants
     * 
     * Validates: Requirements 2.3, 2.4
     */
    Page<Tenant> listTenants(Pageable pageable);

    /**
     * Activate a tenant.
     * 
     * Sets the tenant's active status to true and logs the operation.
     * 
     * @param tenantId the tenant ID to activate
     * @param userId the ID of the user performing the operation
     * @param username the username of the user performing the operation
     * @return the activated tenant
     * @throws IllegalArgumentException if tenant not found
     * 
     * Validates: Requirements 3.2, 11.4, 11.5
     */
    Tenant activateTenant(String tenantId, String userId, String username);

    /**
     * Deactivate a tenant.
     * 
     * Sets the tenant's active status to false and logs the operation.
     * 
     * @param tenantId the tenant ID to deactivate
     * @param userId the ID of the user performing the operation
     * @param username the username of the user performing the operation
     * @return the deactivated tenant
     * @throws IllegalArgumentException if tenant not found
     * 
     * Validates: Requirements 3.3, 11.3, 11.5
     */
    Tenant deactivateTenant(String tenantId, String userId, String username);

    /**
     * Validate that a tenant exists and is active.
     * 
     * Used by other microservices to validate tenant context before routing requests.
     * 
     * @param tenantId the tenant ID to validate
     * @return the tenant if valid
     * @throws IllegalArgumentException if tenant not found or is inactive
     * 
     * Validates: Requirements 5.1, 5.2, 5.3, 5.4, 5.5
     */
    Tenant validateTenant(String tenantId);
}
