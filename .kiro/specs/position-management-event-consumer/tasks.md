# Implementation Plan: Position Management Service - Event Consumer Integration

## Overview

This implementation plan breaks down the event consumer integration into discrete, manageable coding tasks. Each task builds incrementally on previous tasks, with testing integrated throughout to validate correctness properties.

---

## Tasks

- [x] 1. Set up event consumer infrastructure and database schema

  - [x] 1.1 Create database migration for event consumption tables
    - Create migration script for event_consumption_log table
    - Create migration script for dead_letter_queue table
    - Create migration script for tenant_event_audit_log table
    - Add indexes for efficient querying by event_id, tenant_id, and timestamp
    - _Requirements: 8.1, 8.2, 8.3_

  - [x] 1.2 Create event entity classes and repositories
    - Create EventConsumptionLog entity with JPA annotations
    - Create DeadLetterQueue entity with JPA annotations
    - Create TenantEventAuditLog entity with JPA annotations
    - Create EventConsumptionLogRepository interface
    - Create DeadLetterQueueRepository interface
    - Create TenantEventAuditLogRepository interface
    - _Requirements: 8.1, 8.2, 8.3_

  - [ ]* 1.3 Write unit tests for entity classes and repositories
    - Test EventConsumptionLog entity mapping
    - Test DeadLetterQueue entity mapping
    - Test TenantEventAuditLog entity mapping
    - Test repository save and query operations
    - _Requirements: 8.1, 8.2, 8.3_

- [x] 2. Implement event listener and basic event consumption

  - [x] 2.1 Create TenantEvent base class and TenantCreatedEvent
    - Create abstract TenantEvent class with common fields (eventId, tenantId, timestamp, version, source)
    - Create TenantCreatedEvent extending TenantEvent with tenant-specific fields
    - Add JSON serialization annotations for Kafka deserialization
    - _Requirements: 1.1, 1.2, 7.1_

  - [x] 2.2 Create TenantEventListener with Kafka listener
    - Create TenantEventListener component with @KafkaListener annotation
    - Configure listener to consume from tenant-events topic
    - Implement onTenantEvent method to route events to processor
    - Add error handling for deserialization failures
    - _Requirements: 1.1, 2.1, 2.2_

  - [x] 2.3 Create TenantEventProcessor for event orchestration
    - Create TenantEventProcessor service
    - Implement processEvent method to orchestrate event processing
    - Implement idempotency check using event ID
    - Implement event acknowledgment logic
    - _Requirements: 1.1, 1.7, 3.1, 3.2_

  - [ ]* 2.4 Write unit tests for event listener and processor
    - Test event deserialization with valid events
    - Test event deserialization with invalid events
    - Test event routing to processor
    - Test idempotency check logic
    - _Requirements: 1.1, 1.2, 3.1, 3.2_

- [ ] 3. Implement idempotent event processing

  - [x] 3.1 Create event processing state tracking
    - Implement markEventAsProcessed method in TenantEventProcessor
    - Implement isEventProcessed method using EventConsumptionLogRepository
    - Add logic to check for duplicate events before processing
    - _Requirements: 3.1, 3.2, 3.3, 3.6_

  - [x] 3.2 Implement event processing state persistence
    - Create EventConsumptionLog entry when event is processed
    - Store event ID, tenant ID, event type, status, and timestamp
    - Handle database errors gracefully
    - _Requirements: 3.4, 3.6_

  - [ ]* 3.3 Write property test for idempotent event processing
    - **Feature: position-management-event-consumer, Property 2: Idempotent Event Processing**
    - Generate random TenantCreatedEvent objects
    - Process same event multiple times
    - Verify event is only processed once
    - Verify event is acknowledged only once
    - _Requirements: 3.1, 3.2, 3.3, 3.6, 3.7_

- [x] 4. Implement retry logic and dead letter queue

  - [x] 4.1 Create retry logic with exponential backoff
    - Implement retryWithBackoff method in TenantEventProcessor
    - Configure max retries (3) and backoff parameters
    - Implement exponential backoff calculation
    - _Requirements: 1.6, 4.1_

  - [x] 4.2 Implement dead letter queue handling
    - Implement sendToDeadLetterQueue method
    - Create DeadLetterQueue entry with original event and error details
    - Log failure with error details
    - _Requirements: 4.2, 4.3, 4.4_

  - [x] 4.3 Implement error handling in event processor
    - Implement handleProcessingFailure method
    - Catch exceptions during event processing
    - Invoke retry logic on failure
    - Send to DLQ after max retries exhausted
    - _Requirements: 1.6, 4.1, 4.2_

  - [ ]* 4.4 Write property test for retry and dead letter queue behavior
    - **Feature: position-management-event-consumer, Property 3: Retry and Dead Letter Queue Behavior**
    - Simulate event processing failures
    - Verify retry with exponential backoff
    - Verify event sent to DLQ after max retries
    - Verify original event and error info preserved in DLQ
    - _Requirements: 1.6, 4.1, 4.2, 4.3, 4.4_

- [x] 5. Implement tenant schema initialization

  - [x] 5.1 Create TenantSchemaInitializer interface
    - Create interface with initializeSchema, getServiceName, and schemaExists methods
    - Add documentation for service implementations
    - _Requirements: 9.1, 9.2_

  - [x] 5.2 Create PositionServiceSchemaInitializer implementation
    - Implement TenantSchemaInitializer for Position Management Service
    - Create tenant-specific tables (position_files, loans, payment_schedules, custom_fields, rate_schedules)
    - Implement schema existence check
    - _Requirements: 9.3, 9.5_

  - [x] 5.3 Integrate schema initializers into event processor
    - Autowire List<TenantSchemaInitializer> in TenantEventProcessor
    - Invoke all initializers when processing TenantCreatedEvent
    - Handle initialization failures with retry logic
    - Log which services successfully initialized schemas
    - _Requirements: 9.3, 9.5, 9.7_

  - [ ]* 5.4 Write property test for schema initialization completeness
    - **Feature: position-management-event-consumer, Property 5: Schema Initialization Completeness**
    - Create mock TenantSchemaInitializer implementations
    - Process TenantCreatedEvent
    - Verify all initializers are invoked
    - Verify all schemas exist after processing
    - _Requirements: 9.3, 9.5, 9.8_

- [x] 6. Implement tenant cache

  - [x] 6.1 Create TenantCache component
    - Create TenantCache class with in-memory cache (ConcurrentHashMap)
    - Implement get, put, remove, getAll, and invalidate methods
    - Add TTL support for cache entries
    - _Requirements: 6.1, 6.2, 6.3, 6.4_

  - [x] 6.2 Integrate cache into event processor
    - Cache tenant metadata when TenantCreatedEvent is processed
    - Update cache when TenantUpdatedEvent is processed
    - Remove from cache when TenantDeletedEvent is processed
    - _Requirements: 6.1, 6.2, 6.3_

  - [x] 6.3 Create TenantManagementServiceClient for cache initialization
    - Create client to call Tenant Management Service
    - Implement method to fetch all active tenants
    - Handle service unavailability gracefully
    - _Requirements: 6.7_

  - [x] 6.4 Implement cache initialization on startup
    - Create initialization logic to load all active tenants on service startup
    - Call TenantManagementServiceClient to fetch tenants
    - Populate cache with tenant metadata
    - _Requirements: 6.7_

  - [ ]* 6.5 Write property test for tenant cache consistency
    - **Feature: position-management-event-consumer, Property 4: Tenant Cache Consistency**
    - Add tenant via event
    - Verify tenant is cached
    - Update tenant via event
    - Verify cache is updated
    - Query cache and verify metadata matches
    - _Requirements: 6.1, 6.2, 6.4, 6.5, 6.6_

- [x] 7. Implement retroactive initialization for new services

  - [x] 7.1 Create RetroactiveInitializer component
    - Create RetroactiveInitializer service
    - Implement initializeExistingTenants method
    - Query Tenant Management Service for all active tenants
    - _Requirements: 10.2_

  - [x] 7.2 Implement sequential tenant processing
    - Implement processTenantSequentially method
    - Process tenants one at a time to avoid resource contention
    - Invoke TenantSchemaInitializer for each tenant
    - _Requirements: 10.3, 10.4_

  - [x] 7.3 Implement failure handling and logging
    - Implement handleInitializationFailure method
    - Log failures and continue with next tenant
    - Track which tenants failed initialization
    - _Requirements: 10.5_

  - [x] 7.4 Implement startup hook for retroactive initialization
    - Create ApplicationReadyEvent listener
    - Check if retroactive initialization is enabled
    - Invoke RetroactiveInitializer on startup
    - Log completion and transition to normal event consumption
    - _Requirements: 10.6, 10.7_

  - [ ]* 7.5 Write property test for retroactive initialization completeness
    - **Feature: position-management-event-consumer, Property 7: Retroactive Initialization Completeness**
    - Create multiple existing tenants
    - Start service with retroactive initialization enabled
    - Verify all tenants are processed
    - Verify all schemas exist
    - Verify service transitions to normal event consumption
    - _Requirements: 10.2, 10.3, 10.4, 10.6, 10.8_

- [x] 8. Implement event versioning and compatibility

  - [x] 8.1 Add version handling to event processor
    - Check event version in processEvent method
    - Support multiple versions of same event type
    - Log warning for unsupported versions
    - _Requirements: 7.1, 7.2_

  - [x] 8.2 Implement fallback deserialization
    - Attempt deserialization with primary schema
    - If fails, attempt with alternative schemas
    - Log deserialization attempts
    - _Requirements: 7.5_

  - [x] 8.3 Implement unsupported version handling
    - Send unsupported versions to dead letter queue
    - Log warning with version information
    - _Requirements: 7.3_

  - [x]* 8.4 Write property test for event versioning compatibility
    - **Feature: position-management-event-consumer, Property 8: Event Versioning Compatibility**
    - Generate events with different versions
    - Process events with supported versions
    - Verify unsupported versions go to DLQ
    - Verify backward compatibility with older versions
    - _Requirements: 7.1, 7.2, 7.3, 7.4_

- [x] 9. Implement event consumption logging and audit trail

  - [x] 9.1 Create audit logging in event processor
    - Log event consumption with event type, tenant ID, and timestamp
    - Log processing result (success/failure)
    - Log error details on failure
    - _Requirements: 8.1, 8.2, 8.3_

  - [x] 9.2 Create TenantEventAuditLog entries
    - Create audit log entry for each event processed
    - Store event ID, tenant ID, event type, action, status, and timestamp
    - _Requirements: 8.1, 8.5_

  - [x] 9.3 Implement audit log querying
    - Create methods to query audit logs by tenant ID, event type, and date range
    - Implement filtering and sorting
    - Return results in chronological order
    - _Requirements: 8.4, 8.7_

  - [ ]* 9.4 Write property test for audit trail completeness
    - **Feature: position-management-event-consumer, Property 9: Audit Trail Completeness**
    - Process multiple events
    - Query audit logs
    - Verify all events are logged
    - Verify logs contain required information
    - Verify logs are in chronological order
    - _Requirements: 8.1, 8.2, 8.3, 8.5, 8.6, 8.7_

- [x] 10. Implement metrics and monitoring

  - [x] 10.1 Create metrics collection
    - Create metrics for event count, latency, and success rate
    - Use Micrometer for metrics collection
    - Track metrics per event type
    - _Requirements: 5.1, 5.5, 5.6_

  - [x] 10.2 Implement metrics emission
    - Emit metrics after each event is processed
    - Track processing latency
    - Track success/failure rates
    - _Requirements: 5.1, 5.5, 5.6_

  - [x] 10.3 Implement alert emission
    - Emit alerts when event processing fails
    - Include failure details in alert
    - _Requirements: 4.7, 5.2_

  - [x] 10.4 Expose metrics via Prometheus
    - Configure Micrometer to expose metrics via Prometheus endpoint
    - Verify metrics are accessible at /actuator/prometheus
    - _Requirements: 5.7_

  - [ ]* 10.5 Write property test for metrics and monitoring emission
    - **Feature: position-management-event-consumer, Property 11: Metrics and Monitoring Emission**
    - Process multiple events
    - Verify metrics are emitted
    - Verify metrics are queryable
    - Verify error rates are tracked
    - Verify latency is tracked
    - _Requirements: 5.1, 5.4, 5.5, 5.6, 5.7_

- [x] 11. Implement message broker connection resilience

  - [x] 11.1 Configure Kafka connection with retry
    - Configure Kafka bootstrap servers
    - Configure consumer group
    - Configure retry settings
    - _Requirements: 2.1, 2.4_

  - [x] 11.2 Implement connection failure handling
    - Handle connection failures gracefully
    - Implement retry with exponential backoff
    - Log connection status
    - _Requirements: 2.4, 2.6_

  - [x] 11.3 Implement connection maintenance
    - Verify connection is maintained during operation
    - Implement health check for message broker connection
    - _Requirements: 2.7_

  - [ ]* 11.4 Write property test for message broker connection resilience
    - **Feature: position-management-event-consumer, Property 10: Message Broker Connection Resilience**
    - Simulate connection failures
    - Verify retry with exponential backoff
    - Verify connection is re-established
    - Verify events are consumed after reconnection
    - _Requirements: 2.1, 2.4, 2.7_

- [x] 12. Implement configuration and application properties

  - [x] 12.1 Create application.yml configuration
    - Configure Kafka bootstrap servers and consumer group
    - Configure retry settings (max retries, backoff parameters)
    - Configure cache settings (TTL, initial capacity)
    - Configure retroactive initialization settings
    - _Requirements: 2.1, 2.2, 2.5_

  - [x] 12.2 Create application-test.yml for testing
    - Configure embedded Kafka for testing
    - Configure test database
    - Configure test-specific settings
    - _Requirements: 2.1, 2.2_

- [x] 13. Checkpoint - Ensure all tests pass

  - Ensure all unit tests pass
  - Ensure all property-based tests pass
  - Ensure all integration tests pass
  - Ask the user if questions arise

- [x] 14. Integration testing and end-to-end validation

  - [x] 14.1 Create integration test for event consumption flow
    - Test complete flow from event publication to database persistence
    - Verify event is consumed and processed
    - Verify idempotency works correctly
    - Verify audit logs are created
    - _Requirements: 1.1, 1.2, 1.5, 1.7, 8.1, 8.2_

  - [x] 14.2 Create integration test for schema initialization
    - Test schema creation when event is processed
    - Verify schema exists in database
    - Verify schema contains required tables
    - _Requirements: 9.3, 9.5, 9.8_

  - [x] 14.3 Create integration test for cache initialization
    - Test cache is populated on startup
    - Verify all active tenants are cached
    - Verify cache is used for tenant lookups
    - _Requirements: 6.7_

  - [x] 14.4 Create integration test for retroactive initialization
    - Test retroactive initialization on startup
    - Verify all existing tenants are processed
    - Verify all schemas are created
    - _Requirements: 10.2, 10.3, 10.4, 10.6, 10.8_

  - [x] 14.5 Create integration test for dead letter queue
    - Test event is sent to DLQ after max retries
    - Verify DLQ contains original event and error info
    - Verify manual retry from DLQ works
    - _Requirements: 4.2, 4.3, 4.4, 4.6_

- [x] 15. Final checkpoint - Ensure all tests pass

  - Ensure all unit tests pass
  - Ensure all property-based tests pass
  - Ensure all integration tests pass
  - Verify code coverage meets targets (80%+)
  - Ask the user if questions arise

---

## Notes

- All property-based tests should run with minimum 100 iterations
- All integration tests should use Testcontainers for Kafka and PostgreSQL
- All error scenarios should be tested
- All metrics should be verified to be emitted correctly
- Configuration should support both Kafka and RabbitMQ (via Spring Cloud Stream abstraction)
