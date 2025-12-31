package com.riskvaluation.positionservice.repository;

import com.riskvaluation.positionservice.entity.QueueStatus;
import com.riskvaluation.positionservice.entity.UploadQueue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for UploadQueue entity.
 * Provides database access for upload queue messages.
 */
@Repository
public interface UploadQueueRepository extends JpaRepository<UploadQueue, UUID> {
    
    /**
     * Find all pending uploads.
     */
    List<UploadQueue> findByStatus(QueueStatus status);
    
    /**
     * Find pending uploads with a limit.
     */
    List<UploadQueue> findByStatusOrderByCreatedAtAsc(QueueStatus status);
    
    /**
     * Find uploads by position ID.
     */
    List<UploadQueue> findByPositionId(UUID positionId);
    
    /**
     * Find uploads by position ID and status.
     */
    List<UploadQueue> findByPositionIdAndStatus(UUID positionId, QueueStatus status);
}
