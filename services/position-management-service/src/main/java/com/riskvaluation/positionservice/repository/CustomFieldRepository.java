package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.CustomField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for CustomField entity.
 * Provides database access for custom field data.
 * 
 * All queries are automatically tenant-aware through Hibernate's schema-per-tenant
 * multi-tenancy configuration. The TenantContext determines which schema is queried.
 */
@Repository
public interface CustomFieldRepository extends JpaRepository<CustomField, UUID> {
    
    /**
     * Find all custom fields for a specific loan.
     * Tenant-aware: only returns fields from current tenant's schema.
     */
    List<CustomField> findByLoanLoanId(String loanId);
    
    /**
     * Find all custom fields for a specific position file.
     * Tenant-aware: only returns fields from current tenant's schema.
     */
    List<CustomField> findByLoanPositionPositionId(UUID positionId);
    
    /**
     * Find all custom fields for multiple loans.
     * Tenant-aware: only returns fields from current tenant's schema.
     */
    List<CustomField> findByLoanLoanIdIn(List<String> loanIds);
    
    /**
     * Find a custom field by ID.
     * Tenant-aware: only returns field from current tenant's schema.
     */
    Optional<CustomField> findById(UUID id);
    
    /**
     * Find all custom fields.
     * Tenant-aware: only returns fields from current tenant's schema.
     */
    List<CustomField> findAll();
}
