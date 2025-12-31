package com.riskvaluation.tenantservice.repository;

import com.riskvaluation.tenantservice.entity.EventSequence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for event sequence tracking.
 */
@Repository
public interface EventSequenceRepository extends JpaRepository<EventSequence, String> {
}
