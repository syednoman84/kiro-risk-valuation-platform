package com.riskvaluation.tenantservice.repository;

import com.riskvaluation.tenantservice.entity.Tenant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Tenant entity.
 * Provides CRUD operations and custom query methods for tenant management.
 */
@Repository
public interface TenantRepository extends JpaRepository<Tenant, String> {

    /**
     * Find all active tenants with pagination support.
     *
     * @param pageable pagination information
     * @return page of active tenants
     */
    @Query("SELECT t FROM Tenant t WHERE t.active = true ORDER BY t.tenantId ASC")
    Page<Tenant> findAllActive(Pageable pageable);

    /**
     * Find all tenants (active and inactive) with pagination support.
     *
     * @param pageable pagination information
     * @return page of all tenants
     */
    @Query("SELECT t FROM Tenant t ORDER BY t.tenantId ASC")
    Page<Tenant> findAllTenants(Pageable pageable);

    /**
     * Find a tenant by its schema name.
     *
     * @param schemaName the schema name to search for
     * @return optional containing the tenant if found
     */
    Optional<Tenant> findBySchemaName(String schemaName);

    /**
     * Find all active tenants without pagination.
     *
     * @return list of active tenants
     */
    @Query("SELECT t FROM Tenant t WHERE t.active = true ORDER BY t.tenantId ASC")
    List<Tenant> findAllActiveTenants();

    /**
     * Find tenants by name (case-insensitive partial match).
     *
     * @param name the name pattern to search for
     * @param pageable pagination information
     * @return page of matching tenants
     */
    @Query("SELECT t FROM Tenant t WHERE LOWER(t.name) LIKE LOWER(CONCAT('%', :name, '%')) ORDER BY t.tenantId ASC")
    Page<Tenant> findByNameContainingIgnoreCase(@Param("name") String name, Pageable pageable);

    /**
     * Find active tenants by name (case-insensitive partial match).
     *
     * @param name the name pattern to search for
     * @param pageable pagination information
     * @return page of matching active tenants
     */
    @Query("SELECT t FROM Tenant t WHERE t.active = true AND LOWER(t.name) LIKE LOWER(CONCAT('%', :name, '%')) ORDER BY t.tenantId ASC")
    Page<Tenant> findActiveByNameContainingIgnoreCase(@Param("name") String name, Pageable pageable);

    /**
     * Check if a tenant with the given ID exists.
     *
     * @param tenantId the tenant ID to check
     * @return true if tenant exists, false otherwise
     */
    boolean existsByTenantId(String tenantId);

    /**
     * Check if a tenant with the given schema name exists.
     *
     * @param schemaName the schema name to check
     * @return true if schema exists, false otherwise
     */
    boolean existsBySchemaName(String schemaName);

    /**
     * Count all active tenants.
     *
     * @return count of active tenants
     */
    @Query("SELECT COUNT(t) FROM Tenant t WHERE t.active = true")
    long countActiveTenants();
}
