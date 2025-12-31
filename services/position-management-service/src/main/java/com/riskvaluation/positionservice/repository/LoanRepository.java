package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.Loan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for Loan entity.
 * Provides database access for loan data.
 * 
 * All queries are automatically tenant-aware through Hibernate's schema-per-tenant
 * multi-tenancy configuration. The TenantContext determines which schema is queried.
 */
@Repository
public interface LoanRepository extends JpaRepository<Loan, String> {
    
    /**
     * Find all loans for a specific position file with pagination.
     * Tenant-aware: only returns loans from current tenant's schema.
     */
    Page<Loan> findByPositionPositionId(UUID positionId, Pageable pageable);
    
    /**
     * Find a specific loan by ID and position ID.
     * Tenant-aware: only returns loan from current tenant's schema.
     */
    Loan findByLoanIdAndPositionPositionId(String loanId, UUID positionId);
    
    /**
     * Find all loans for a specific position file.
     * Tenant-aware: only returns loans from current tenant's schema.
     */
    List<Loan> findByPositionPositionId(UUID positionId);
    
    /**
     * Count loans for a specific position file.
     * Tenant-aware: only counts loans from current tenant's schema.
     */
    long countByPositionPositionId(UUID positionId);
    
    /**
     * Find a loan by ID.
     * Tenant-aware: only returns loan from current tenant's schema.
     */
    Optional<Loan> findById(String loanId);
    
    /**
     * Find all loans for a specific position date.
     * Tenant-aware: only returns loans from current tenant's schema.
     */
    List<Loan> findByPositionDate(LocalDate positionDate);
    
    /**
     * Find loans by position date range.
     * Tenant-aware: only returns loans from current tenant's schema.
     */
    List<Loan> findByPositionDateBetween(LocalDate startDate, LocalDate endDate);
}
