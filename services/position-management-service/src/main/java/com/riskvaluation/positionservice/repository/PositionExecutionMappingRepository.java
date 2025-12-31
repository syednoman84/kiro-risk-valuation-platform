package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.PositionExecutionMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for PositionExecutionMapping entity.
 * Provides database access for position-execution mappings.
 */
@Repository
public interface PositionExecutionMappingRepository extends JpaRepository<PositionExecutionMapping, UUID> {
    
    /**
     * Find all execution mappings for a specific position file.
     */
    List<PositionExecutionMapping> findByPositionPositionId(UUID positionId);
    
    /**
     * Find a specific mapping by position ID and execution ID.
     */
    Optional<PositionExecutionMapping> findByPositionPositionIdAndExecutionId(UUID positionId, UUID executionId);
    
    /**
     * Check if a position file is used in any execution.
     */
    boolean existsByPositionPositionId(UUID positionId);
    
    /**
     * Count how many executions use a specific position file.
     */
    long countByPositionPositionId(UUID positionId);
    
    /**
     * Delete all mappings for a specific execution.
     */
    void deleteByExecutionId(UUID executionId);
}
