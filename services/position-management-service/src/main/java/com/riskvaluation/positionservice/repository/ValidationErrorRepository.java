package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.ValidationError;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for ValidationError entity.
 * Provides database access for validation error data.
 */
@Repository
public interface ValidationErrorRepository extends JpaRepository<ValidationError, UUID> {
    
    /**
     * Find all validation errors for a specific position file.
     */
    List<ValidationError> findByPositionPositionId(UUID positionId);
    
    /**
     * Find all validation errors for a specific position file with pagination.
     */
    Page<ValidationError> findByPositionPositionId(UUID positionId, Pageable pageable);
    
    /**
     * Find validation errors by CSV file name.
     */
    List<ValidationError> findByPositionPositionIdAndCsvFile(UUID positionId, String csvFile);
    
    /**
     * Count validation errors for a specific position file.
     */
    long countByPositionPositionId(UUID positionId);
}
