package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.RateSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for RateSchedule entity.
 * Provides database access for rate schedule data.
 * 
 * All queries are automatically tenant-aware through Hibernate's schema-per-tenant
 * multi-tenancy configuration. The TenantContext determines which schema is queried.
 */
@Repository
public interface RateScheduleRepository extends JpaRepository<RateSchedule, UUID> {
    
    /**
     * Find all rate schedules for a specific loan.
     * Tenant-aware: only returns schedules from current tenant's schema.
     */
    List<RateSchedule> findByLoanLoanId(String loanId);
    
    /**
     * Find all rate schedules for a specific position file.
     * Tenant-aware: only returns schedules from current tenant's schema.
     */
    List<RateSchedule> findByLoanPositionPositionId(UUID positionId);
    
    /**
     * Find all rate schedules for multiple loans.
     * Tenant-aware: only returns schedules from current tenant's schema.
     */
    List<RateSchedule> findByLoanLoanIdIn(List<String> loanIds);
    
    /**
     * Find a rate schedule by ID.
     * Tenant-aware: only returns schedule from current tenant's schema.
     */
    Optional<RateSchedule> findById(UUID id);
    
    /**
     * Find all rate schedules.
     * Tenant-aware: only returns schedules from current tenant's schema.
     */
    List<RateSchedule> findAll();
}
