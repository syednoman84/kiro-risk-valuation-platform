package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.PositionMetadata;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for PositionMetadata entity.
 * Provides database access for position file metadata.
 * 
 * All queries are automatically tenant-aware through Hibernate's schema-per-tenant
 * multi-tenancy configuration. The TenantContext determines which schema is queried.
 */
@Repository
public interface PositionMetadataRepository extends JpaRepository<PositionMetadata, UUID> {
    
    /**
     * Find position files by name containing the search term (case-insensitive).
     * Tenant-aware: only returns positions from current tenant's schema.
     */
    Page<PositionMetadata> findByNameContainingIgnoreCase(String name, Pageable pageable);
    
    /**
     * Find position files by upload date range.
     * Tenant-aware: only returns positions from current tenant's schema.
     */
    Page<PositionMetadata> findByUploadTimestampBetween(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable);
    
    /**
     * Find position files by loan count range.
     * Tenant-aware: only returns positions from current tenant's schema.
     */
    Page<PositionMetadata> findByLoanCountBetween(Integer minCount, Integer maxCount, Pageable pageable);
    
    /**
     * Find position files that are used in executions.
     * Tenant-aware: only returns positions from current tenant's schema.
     */
    Page<PositionMetadata> findByUsedInExecutionTrue(Pageable pageable);
    
    /**
     * Find position files that are not used in executions.
     * Tenant-aware: only returns positions from current tenant's schema.
     */
    Page<PositionMetadata> findByUsedInExecutionFalse(Pageable pageable);
    
    /**
     * Find all position files for the current tenant.
     * Tenant-aware: only returns positions from current tenant's schema.
     */
    List<PositionMetadata> findAll();
    
    /**
     * Find a position file by ID for the current tenant.
     * Tenant-aware: only returns position from current tenant's schema.
     */
    Optional<PositionMetadata> findById(UUID id);
    
    /**
     * Find position files by position date.
     * Tenant-aware: only returns positions from current tenant's schema.
     */
    List<PositionMetadata> findByPositionDate(LocalDate positionDate);
    
    /**
     * Find position files by upload status.
     * Tenant-aware: only returns positions from current tenant's schema.
     */
    List<PositionMetadata> findByUploadStatus(String uploadStatus);
}
