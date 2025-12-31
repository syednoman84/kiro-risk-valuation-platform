package com.riskvaluation.positionservice.service;

import com.riskvaluation.positionservice.entity.Tenant;
import com.riskvaluation.positionservice.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Service for managing tenant metadata.
 * 
 * Handles CRUD operations for tenant information stored in the public schema.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantManagementService {

    private final TenantRepository tenantRepository;
    private final TenantSchemaService tenantSchemaService;

    /**
     * Create a new tenant.
     * 
     * Creates both the tenant metadata record and the tenant schema.
     * 
     * @param tenantId The tenant ID (3-letter string)
     * @param name The tenant name
     * @param description Optional tenant description
     * @return The created tenant
     */
    @Transactional
    public Tenant createTenant(String tenantId, String name, String description) {
        log.info("Creating tenant: {} with name: {}", tenantId, name);

        // Check if tenant already exists
        if (tenantRepository.existsByTenantId(tenantId)) {
            log.warn("Tenant already exists: {}", tenantId);
            throw new IllegalArgumentException("Tenant with ID '" + tenantId + "' already exists");
        }

        // Create tenant schema
        boolean schemaCreated = tenantSchemaService.createTenantSchema(tenantId);
        if (!schemaCreated) {
            log.error("Failed to create schema for tenant: {}", tenantId);
            throw new RuntimeException("Failed to create tenant schema");
        }

        // Initialize tenant schema with tables
        boolean schemaInitialized = tenantSchemaService.initializeTenantSchema(tenantId);
        if (!schemaInitialized) {
            log.error("Failed to initialize schema for tenant: {}", tenantId);
            throw new RuntimeException("Failed to initialize tenant schema");
        }

        // Create tenant metadata record
        Tenant tenant = Tenant.builder()
                .tenantId(tenantId)
                .name(name)
                .description(description)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Tenant savedTenant = tenantRepository.save(tenant);
        log.info("Tenant created successfully: {} ({})", tenantId, name);

        return savedTenant;
    }

    /**
     * Get a tenant by ID.
     * 
     * @param tenantId The tenant ID
     * @return Optional containing the tenant if found
     */
    public Optional<Tenant> getTenant(String tenantId) {
        return tenantRepository.findByTenantId(tenantId);
    }

    /**
     * Get all active tenants.
     * 
     * @param pageable Pagination information
     * @return Page of active tenants
     */
    public Page<Tenant> getAllActiveTenants(Pageable pageable) {
        return tenantRepository.findByIsActive(true, pageable);
    }

    /**
     * Update a tenant.
     * 
     * @param tenantId The tenant ID
     * @param name The new tenant name
     * @param description The new tenant description
     * @return The updated tenant
     */
    @Transactional
    public Tenant updateTenant(String tenantId, String name, String description) {
        log.info("Updating tenant: {}", tenantId);

        Tenant tenant = tenantRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Tenant not found: " + tenantId));

        tenant.setName(name);
        tenant.setDescription(description);
        tenant.setUpdatedAt(LocalDateTime.now());

        Tenant updatedTenant = tenantRepository.save(tenant);
        log.info("Tenant updated successfully: {}", tenantId);

        return updatedTenant;
    }

    /**
     * Deactivate a tenant.
     * 
     * @param tenantId The tenant ID
     * @return The deactivated tenant
     */
    @Transactional
    public Tenant deactivateTenant(String tenantId) {
        log.info("Deactivating tenant: {}", tenantId);

        Tenant tenant = tenantRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Tenant not found: " + tenantId));

        tenant.setIsActive(false);
        tenant.setUpdatedAt(LocalDateTime.now());

        Tenant updatedTenant = tenantRepository.save(tenant);
        log.info("Tenant deactivated successfully: {}", tenantId);

        return updatedTenant;
    }

    /**
     * Delete a tenant.
     * 
     * Deletes both the tenant metadata record and the tenant schema.
     * WARNING: This operation is irreversible and deletes all tenant data.
     * 
     * @param tenantId The tenant ID
     */
    @Transactional
    public void deleteTenant(String tenantId) {
        log.info("Deleting tenant: {}", tenantId);

        // Check if tenant exists
        if (!tenantRepository.existsByTenantId(tenantId)) {
            log.warn("Tenant not found: {}", tenantId);
            throw new IllegalArgumentException("Tenant not found: " + tenantId);
        }

        // Delete tenant schema (WARNING: Deletes all data!)
        boolean schemaDeleted = tenantSchemaService.deleteTenantSchema(tenantId);
        if (!schemaDeleted) {
            log.error("Failed to delete schema for tenant: {}", tenantId);
            throw new RuntimeException("Failed to delete tenant schema");
        }

        // Delete tenant metadata record
        tenantRepository.deleteById(tenantId);
        log.info("Tenant deleted successfully: {}", tenantId);
    }

    /**
     * Check if a tenant exists.
     * 
     * @param tenantId The tenant ID
     * @return true if tenant exists, false otherwise
     */
    public boolean tenantExists(String tenantId) {
        return tenantRepository.existsByTenantId(tenantId);
    }
}
