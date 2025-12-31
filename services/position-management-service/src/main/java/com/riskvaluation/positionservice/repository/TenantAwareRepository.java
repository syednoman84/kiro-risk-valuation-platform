package com.riskvaluation.positionservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.UUID;

/**
 * Base repository interface for tenant-aware entities.
 * 
 * Provides common methods for tenant-scoped queries.
 * All repositories should extend this interface to ensure tenant isolation.
 * 
 * @param <T> The entity type
 * @param <ID> The ID type
 */
@NoRepositoryBean
public interface TenantAwareRepository<T, ID> extends JpaRepository<T, ID> {
    // Marker interface for tenant-aware repositories
    // Actual tenant filtering is handled by the TenantContext and service layer
}
