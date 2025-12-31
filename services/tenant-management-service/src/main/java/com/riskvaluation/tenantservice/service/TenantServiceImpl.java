package com.riskvaluation.tenantservice.service;

import com.riskvaluation.tenantservice.dto.TenantRequest;
import com.riskvaluation.tenantservice.entity.Tenant;
import com.riskvaluation.tenantservice.event.*;
import com.riskvaluation.tenantservice.repository.TenantRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Implementation of TenantService for tenant management operations.
 * 
 * Handles all CRUD operations for tenants including:
 * - Tenant creation with schema initialization
 * - Tenant retrieval and listing
 * - Tenant updates with audit logging
 * - Tenant deletion with schema cleanup
 * - Tenant activation/deactivation
 * - Tenant validation for inter-service calls
 * 
 * All operations are transactional to ensure data consistency.
 */
@Slf4j
@Service
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final SchemaService schemaService;
    private final AuditService auditService;
    private final EventPublisher eventPublisher;

    @Autowired
    public TenantServiceImpl(TenantRepository tenantRepository, 
                           SchemaService schemaService,
                           AuditService auditService,
                           EventPublisher eventPublisher) {
        this.tenantRepository = tenantRepository;
        this.schemaService = schemaService;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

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
     */
    @Override
    @Transactional
    public Tenant createTenant(TenantRequest request, String userId, String username) {
        log.info("Creating tenant {} by user {}", request.getTenantId(), username);
        
        try {
            // Validate tenant ID format (3 uppercase letters)
            if (request.getTenantId() == null || !request.getTenantId().matches("^[A-Z]{3}$")) {
                String errorMsg = "Tenant ID must be exactly 3 uppercase letters";
                log.warn("Invalid tenant ID format: {}", request.getTenantId());
                auditService.logOperation(request.getTenantId(), userId, username, 
                        "CREATE", "TENANT", "FAILURE", errorMsg);
                throw new IllegalArgumentException(errorMsg);
            }
            
            // Check if tenant already exists
            if (tenantRepository.existsByTenantId(request.getTenantId())) {
                String errorMsg = String.format("Tenant with ID '%s' already exists", request.getTenantId());
                log.warn("Tenant already exists: {}", request.getTenantId());
                auditService.logOperation(request.getTenantId(), userId, username, 
                        "CREATE", "TENANT", "FAILURE", errorMsg);
                throw new IllegalArgumentException(errorMsg);
            }
            
            // Create PostgreSQL schema
            String schemaName = schemaService.getSchemaName(request.getTenantId());
            schemaService.createSchema(request.getTenantId());
            
            // Create tenant entity
            Tenant tenant = Tenant.builder()
                    .tenantId(request.getTenantId())
                    .name(request.getName())
                    .schemaName(schemaName)
                    .description(request.getDescription())
                    .active(true)
                    .build();
            
            // Save tenant to database
            Tenant savedTenant = tenantRepository.save(tenant);
            
            // Log successful operation
            String details = String.format("Created tenant with schema %s", schemaName);
            auditService.logOperation(request.getTenantId(), userId, username, 
                    "CREATE", "TENANT", "SUCCESS", details);
            
            // Publish TenantCreatedEvent
            TenantCreatedEvent event = new TenantCreatedEvent(
                    savedTenant.getTenantId(),
                    savedTenant.getName(),
                    savedTenant.getSchemaName(),
                    savedTenant.getDescription(),
                    userId,
                    username
            );
            eventPublisher.publishEvent(event);
            
            log.info("Successfully created tenant {} with schema {}", request.getTenantId(), schemaName);
            return savedTenant;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to create tenant {}: {}", request.getTenantId(), e.getMessage(), e);
            auditService.logOperation(request.getTenantId(), userId, username, 
                    "CREATE", "TENANT", "FAILURE", e.getMessage());
            throw new RuntimeException("Failed to create tenant: " + e.getMessage(), e);
        }
    }

    /**
     * Retrieve a tenant by its ID.
     * 
     * @param tenantId the tenant ID to retrieve
     * @return the tenant
     * @throws IllegalArgumentException if tenant not found
     */
    @Override
    @Transactional(readOnly = true)
    public Tenant getTenant(String tenantId) {
        log.debug("Retrieving tenant {}", tenantId);
        
        Optional<Tenant> tenant = tenantRepository.findById(tenantId);
        if (tenant.isEmpty()) {
            String errorMsg = String.format("Tenant '%s' not found", tenantId);
            log.warn("Tenant not found: {}", tenantId);
            throw new IllegalArgumentException(errorMsg);
        }
        
        return tenant.get();
    }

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
     */
    @Override
    @Transactional
    public Tenant updateTenant(String tenantId, TenantRequest request, String userId, String username) {
        log.info("Updating tenant {} by user {}", tenantId, username);
        
        try {
            // Retrieve existing tenant
            Tenant tenant = getTenant(tenantId);
            
            // Update tenant information
            if (request.getName() != null && !request.getName().isBlank()) {
                tenant.setName(request.getName());
            }
            
            if (request.getDescription() != null) {
                tenant.setDescription(request.getDescription());
            }
            
            // Save updated tenant
            Tenant updatedTenant = tenantRepository.save(tenant);
            
            // Log successful operation
            String details = String.format("Updated tenant name to '%s'", request.getName());
            auditService.logOperation(tenantId, userId, username, 
                    "UPDATE", "TENANT", "SUCCESS", details);
            
            // Publish TenantUpdatedEvent
            Map<String, Object> changes = new HashMap<>();
            if (request.getName() != null && !request.getName().isBlank()) {
                changes.put("name", request.getName());
            }
            if (request.getDescription() != null) {
                changes.put("description", request.getDescription());
            }
            
            TenantUpdatedEvent event = new TenantUpdatedEvent(
                    tenantId,
                    changes,
                    updatedTenant.getName(),
                    updatedTenant.getDescription(),
                    userId,
                    username
            );
            eventPublisher.publishEvent(event);
            
            log.info("Successfully updated tenant {}", tenantId);
            return updatedTenant;
        } catch (IllegalArgumentException e) {
            auditService.logOperation(tenantId, userId, username, 
                    "UPDATE", "TENANT", "FAILURE", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Failed to update tenant {}: {}", tenantId, e.getMessage(), e);
            auditService.logOperation(tenantId, userId, username, 
                    "UPDATE", "TENANT", "FAILURE", e.getMessage());
            throw new RuntimeException("Failed to update tenant: " + e.getMessage(), e);
        }
    }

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
     */
    @Override
    @Transactional
    public void deleteTenant(String tenantId, String userId, String username) {
        log.info("Deleting tenant {} by user {}", tenantId, username);
        
        try {
            // Retrieve existing tenant
            Tenant tenant = getTenant(tenantId);
            
            // Drop PostgreSQL schema
            schemaService.dropSchema(tenantId);
            
            // Delete tenant from database
            tenantRepository.delete(tenant);
            
            // Log successful operation
            String details = String.format("Deleted tenant with schema %s", tenant.getSchemaName());
            auditService.logOperation(tenantId, userId, username, 
                    "DELETE", "TENANT", "SUCCESS", details);
            
            // Publish TenantDeletedEvent
            TenantDeletedEvent event = new TenantDeletedEvent(tenantId, userId, username);
            eventPublisher.publishEvent(event);
            
            log.info("Successfully deleted tenant {}", tenantId);
        } catch (IllegalArgumentException e) {
            auditService.logOperation(tenantId, userId, username, 
                    "DELETE", "TENANT", "FAILURE", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Failed to delete tenant {}: {}", tenantId, e.getMessage(), e);
            auditService.logOperation(tenantId, userId, username, 
                    "DELETE", "TENANT", "FAILURE", e.getMessage());
            throw new RuntimeException("Failed to delete tenant: " + e.getMessage(), e);
        }
    }

    /**
     * List all tenants with pagination support.
     * 
     * @param pageable pagination information
     * @return page of tenants
     */
    @Override
    @Transactional(readOnly = true)
    public Page<Tenant> listTenants(Pageable pageable) {
        log.debug("Listing tenants with pagination: page={}, size={}", 
                pageable.getPageNumber(), pageable.getPageSize());
        
        try {
            return tenantRepository.findAllTenants(pageable);
        } catch (Exception e) {
            log.error("Failed to list tenants: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to list tenants: " + e.getMessage(), e);
        }
    }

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
     */
    @Override
    @Transactional
    public Tenant activateTenant(String tenantId, String userId, String username) {
        log.info("Activating tenant {} by user {}", tenantId, username);
        
        try {
            // Retrieve existing tenant
            Tenant tenant = getTenant(tenantId);
            
            // Set active status to true
            tenant.setActive(true);
            
            // Save updated tenant
            Tenant updatedTenant = tenantRepository.save(tenant);
            
            // Log successful operation
            auditService.logOperation(tenantId, userId, username, 
                    "ACTIVATE", "TENANT", "SUCCESS", "Tenant activated");
            
            // Publish TenantActivatedEvent
            TenantActivatedEvent event = new TenantActivatedEvent(
                    tenantId,
                    updatedTenant.getName(),
                    userId,
                    username
            );
            eventPublisher.publishEvent(event);
            
            log.info("Successfully activated tenant {}", tenantId);
            return updatedTenant;
        } catch (IllegalArgumentException e) {
            auditService.logOperation(tenantId, userId, username, 
                    "ACTIVATE", "TENANT", "FAILURE", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Failed to activate tenant {}: {}", tenantId, e.getMessage(), e);
            auditService.logOperation(tenantId, userId, username, 
                    "ACTIVATE", "TENANT", "FAILURE", e.getMessage());
            throw new RuntimeException("Failed to activate tenant: " + e.getMessage(), e);
        }
    }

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
     */
    @Override
    @Transactional
    public Tenant deactivateTenant(String tenantId, String userId, String username) {
        log.info("Deactivating tenant {} by user {}", tenantId, username);
        
        try {
            // Retrieve existing tenant
            Tenant tenant = getTenant(tenantId);
            
            // Set active status to false
            tenant.setActive(false);
            
            // Save updated tenant
            Tenant updatedTenant = tenantRepository.save(tenant);
            
            // Log successful operation
            auditService.logOperation(tenantId, userId, username, 
                    "DEACTIVATE", "TENANT", "SUCCESS", "Tenant deactivated");
            
            // Publish TenantDeactivatedEvent
            TenantDeactivatedEvent event = new TenantDeactivatedEvent(
                    tenantId,
                    updatedTenant.getName(),
                    userId,
                    username
            );
            eventPublisher.publishEvent(event);
            
            log.info("Successfully deactivated tenant {}", tenantId);
            return updatedTenant;
        } catch (IllegalArgumentException e) {
            auditService.logOperation(tenantId, userId, username, 
                    "DEACTIVATE", "TENANT", "FAILURE", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Failed to deactivate tenant {}: {}", tenantId, e.getMessage(), e);
            auditService.logOperation(tenantId, userId, username, 
                    "DEACTIVATE", "TENANT", "FAILURE", e.getMessage());
            throw new RuntimeException("Failed to deactivate tenant: " + e.getMessage(), e);
        }
    }

    /**
     * Validate that a tenant exists and is active.
     * 
     * Used by other microservices to validate tenant context before routing requests.
     * 
     * @param tenantId the tenant ID to validate
     * @return the tenant if valid
     * @throws IllegalArgumentException if tenant not found or is inactive
     */
    @Override
    @Transactional(readOnly = true)
    public Tenant validateTenant(String tenantId) {
        log.debug("Validating tenant {}", tenantId);
        
        try {
            // Retrieve tenant
            Tenant tenant = getTenant(tenantId);
            
            // Check if tenant is active
            if (!tenant.isActive()) {
                String errorMsg = String.format("Tenant '%s' is inactive", tenantId);
                log.warn("Tenant is inactive: {}", tenantId);
                throw new IllegalArgumentException(errorMsg);
            }
            
            return tenant;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to validate tenant {}: {}", tenantId, e.getMessage(), e);
            throw new RuntimeException("Failed to validate tenant: " + e.getMessage(), e);
        }
    }
}
