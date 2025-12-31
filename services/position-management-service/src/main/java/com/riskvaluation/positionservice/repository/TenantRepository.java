package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.Tenant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for Tenant entity.
 * 
 * Provides database operations for tenant metadata stored in the public schema.
 */
@Repository
public interface TenantRepository extends JpaRepository<Tenant, String> {

    /**
     * Find a tenant by ID.
     * 
     * @param tenantId The tenant ID (3-letter string)
     * @return Optional containing the tenant if found
     */
    Optional<Tenant> findByTenantId(String tenantId);

    /**
     * Find all active tenants.
     * 
     * @param isActive Whether the tenant is active
     * @param pageable Pagination information
     * @return Page of active tenants
     */
    Page<Tenant> findByIsActive(Boolean isActive, Pageable pageable);

    /**
     * Check if a tenant exists by ID.
     * 
     * @param tenantId The tenant ID
     * @return true if tenant exists, false otherwise
     */
    boolean existsByTenantId(String tenantId);
}
