package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.PaymentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for PaymentSchedule entity.
 * Provides database access for payment schedule data.
 * 
 * All queries are automatically tenant-aware through Hibernate's schema-per-tenant
 * multi-tenancy configuration. The TenantContext determines which schema is queried.
 */
@Repository
public interface PaymentScheduleRepository extends JpaRepository<PaymentSchedule, UUID> {
    
    /**
     * Find all payment schedules for a specific loan.
     * Tenant-aware: only returns schedules from current tenant's schema.
     */
    List<PaymentSchedule> findByLoanLoanId(String loanId);
    
    /**
     * Find all payment schedules for a specific position file.
     * Tenant-aware: only returns schedules from current tenant's schema.
     */
    List<PaymentSchedule> findByLoanPositionPositionId(UUID positionId);
    
    /**
     * Find all payment schedules for multiple loans.
     * Tenant-aware: only returns schedules from current tenant's schema.
     */
    List<PaymentSchedule> findByLoanLoanIdIn(List<String> loanIds);
    
    /**
     * Find a payment schedule by ID.
     * Tenant-aware: only returns schedule from current tenant's schema.
     */
    Optional<PaymentSchedule> findById(UUID id);
    
    /**
     * Find all payment schedules.
     * Tenant-aware: only returns schedules from current tenant's schema.
     */
    List<PaymentSchedule> findAll();
}
