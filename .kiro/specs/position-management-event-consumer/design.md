# Position Management Service - Event Consumer Integration Design

## Overview

The Position Management Service will be enhanced to consume tenant lifecycle events published by the Tenant Management Service. This integration enables the Position Management Service to react asynchronously to tenant changes, maintaining consistency across the platform without requiring synchronous API calls.

The event consumer will:
- Listen to tenant events (TenantCreatedEvent) from the message broker
- Process events idempotently to handle duplicates
- Initialize and manage tenant-specific resources
- Maintain a cache of tenant metadata for fast lookups
- Provide a reusable pattern for other services to implement schema initialization
- Support retroactive initialization for new services joining an existing system

The design follows event-driven architecture principles with emphasis on resilience, observability, and extensibility.

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                 Tenant Management Service                       │
│                                                                 │
│  Publishes Events:                                              │
│  - TenantCreatedEvent                                           │
│  - TenantUpdatedEvent                                           │
│  - TenantDeletedEvent                                           │
│  - TenantActivatedEvent                                         │
│  - TenantDeactivatedEvent                                       │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ↓ Events via Message Broker
        ┌────────────────────────────────────┐
        │  Kafka / RabbitMQ                  │
        │  Topic: tenant-events              │
        │  Consumer Group: position-service  │
        └────────────────────┬───────────────┘
                             │
                             ↓
┌─────────────────────────────────────────────────────────────────┐
│          Position Management Service                            │
│              (Event Consumer)                                   │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Event Listener Layer                                     │  │
│  │ - TenantEventListener (Spring @KafkaListener)            │  │
│  │ - Event deserialization and routing                      │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Event Processing Layer                                   │  │
│  │ - TenantEventProcessor (orchestrates processing)         │  │
│  │ - Idempotency check (event ID tracking)                  │  │
│  │ - Retry logic with exponential backoff                   │  │
│  │ - Dead letter queue handling                             │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Schema Initialization Layer                              │  │
│  │ - TenantSchemaInitializer (interface)                    │  │
│  │ - PositionServiceSchemaInitializer (implementation)      │  │
│  │ - RetroactiveInitializer (for new services)              │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Tenant Cache Layer                                       │  │
│  │ - TenantCache (in-memory cache with TTL)                 │  │
│  │ - Cache invalidation on updates                          │  │
│  │ - Cache initialization on startup                        │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Persistence Layer                                        │  │
│  │ - EventConsumptionLog (tracks processed events)          │  │
│  │ - DeadLetterQueue (failed events)                        │  │
│  │ - TenantEventAuditLog (audit trail)                      │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Database Access Layer                                    │  │
│  │ - EventConsumptionLogRepository                          │  │
│  │ - DeadLetterQueueRepository                              │  │
│  │ - TenantEventAuditLogRepository                          │  │
│  └──────────────────────────────────────────────────────────┘  │
└────────────────────────┬────────────────────────────────────────┘
                         │
        ┌────────────────┼────────────────┐
        ↓                ↓                ↓
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│ PostgreSQL   │  │ Tenant       │  │ Monitoring   │
│ (Position    │  │ Management   │  │ (Prometheus) │
│  Service)    │  │ Service      │  │              │
│              │  │              │  │              │
│ public       │  │ Provides:    │  │ Metrics:     │
│ schema       │  │ - Tenant     │  │ - Event      │
│              │  │   metadata   │  │   count      │
│ tenant_abc   │  │ - Schema     │  │ - Latency    │
│ tenant_xyz   │  │   names      │  │ - Error rate │
│              │  │              │  │              │
│ event_       │  │              │  │              │
│ consumption_ │  │              │  │              │
│ log          │  │              │  │              │
│              │  │              │  │              │
│ dead_letter_ │  │              │  │              │
│ queue        │  │              │  │              │
└──────────────┘  └──────────────┘  └──────────────┘
```

### Component Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                 Position Management Service                     │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ TenantEventListener                                      │  │
│  │ @KafkaListener(topics = "tenant-events")                 │  │
│  │ - onTenantCreatedEvent(TenantCreatedEvent)               │  │
│  │ - onTenantUpdatedEvent(TenantUpdatedEvent)               │  │
│  │ - onTenantDeletedEvent(TenantDeletedEvent)               │  │
│  │ - onTenantActivatedEvent(TenantActivatedEvent)           │  │
│  │ - onTenantDeactivatedEvent(TenantDeactivatedEvent)       │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ TenantEventProcessor                                     │  │
│  │ - processEvent(TenantEvent): void                        │  │
│  │ - checkIdempotency(String eventId): boolean              │  │
│  │ - markEventAsProcessed(String eventId): void             │  │
│  │ - handleProcessingFailure(TenantEvent, Exception): void  │  │
│  │ - retryWithBackoff(TenantEvent): void                    │  │
│  └──────────────────────────────────────────────────────────┘  │
│         ↓                              ↓                        │
│  ┌──────────────────┐        ┌──────────────────┐              │
│  │ TenantSchema     │        │ TenantCache      │              │
│  │ Initializer      │        │                  │              │
│  │ (interface)      │        │ - get(tenantId)  │              │
│  │                  │        │ - put(tenant)    │              │
│  │ - initialize     │        │ - remove(id)     │              │
│  │   (tenantId)     │        │ - getAll()       │              │
│  │                  │        │ - invalidate()   │              │
│  └──────────────────┘        └──────────────────┘              │
│         ↓                              ↓                        │
│  ┌──────────────────┐        ┌──────────────────┐              │
│  │ Position         │        │ Tenant           │              │
│  │ Service Schema   │        │ Management       │              │
│  │ Initializer      │        │ Service Client   │              │
│  │ (impl)           │        │                  │              │
│  │                  │        │ - getTenant()    │              │
│  │ - initialize     │        │ - listTenants()  │              │
│  │   (tenantId)     │        │                  │              │
│  └──────────────────┘        └──────────────────┘              │
│         ↓                              ↓                        │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Repositories                                             │  │
│  │ - EventConsumptionLogRepository                          │  │
│  │ - DeadLetterQueueRepository                              │  │
│  │ - TenantEventAuditLogRepository                          │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ PostgreSQL Database                                      │  │
│  │ - event_consumption_log                                  │  │
│  │ - dead_letter_queue                                      │  │
│  │ - tenant_event_audit_log                                 │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

## Components and Interfaces

### 1. TenantEventListener

**Responsibility:** Listen to tenant events from the message broker and route them to the processor

```java
@Component
public class TenantEventListener {
    
    @KafkaListener(
        topics = "${kafka.tenant-events.topic:tenant-events}",
        groupId = "${kafka.consumer-group:position-service}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onTenantEvent(TenantEvent event) {
        // Route event to processor based on event type
    }
}
```

### 2. TenantEventProcessor

**Responsibility:** Orchestrate event processing with idempotency, retry logic, and error handling

```java
@Service
public class TenantEventProcessor {
    
    // Process event with idempotency check
    public void processEvent(TenantEvent event)
    
    // Check if event was already processed
    public boolean isEventProcessed(String eventId)
    
    // Mark event as processed
    public void markEventAsProcessed(String eventId)
    
    // Handle processing failure with retry
    public void handleProcessingFailure(TenantEvent event, Exception ex)
    
    // Retry with exponential backoff
    public void retryWithBackoff(TenantEvent event, int retryCount)
    
    // Send to dead letter queue
    public void sendToDeadLetterQueue(TenantEvent event, Exception ex)
}
```

### 3. TenantSchemaInitializer Interface

**Responsibility:** Define contract for services to implement schema initialization

```java
public interface TenantSchemaInitializer {
    
    // Initialize schema for a tenant
    void initializeSchema(String tenantId, String schemaName) throws Exception
    
    // Get service name for logging
    String getServiceName()
    
    // Check if schema exists
    boolean schemaExists(String tenantId)
}
```

### 4. PositionServiceSchemaInitializer

**Responsibility:** Implement schema initialization for Position Management Service

```java
@Component
public class PositionServiceSchemaInitializer implements TenantSchemaInitializer {
    
    @Override
    public void initializeSchema(String tenantId, String schemaName) throws Exception {
        // Create tenant-specific tables for position management
        // - position_files
        // - loans
        // - payment_schedules
        // - custom_fields
        // - rate_schedules
    }
    
    @Override
    public String getServiceName() {
        return "position-management-service"
    }
    
    @Override
    public boolean schemaExists(String tenantId) {
        // Check if schema exists in database
    }
}
```

### 5. TenantCache

**Responsibility:** Maintain in-memory cache of tenant metadata

```java
@Component
public class TenantCache {
    
    // Get tenant from cache
    public Optional<TenantMetadata> get(String tenantId)
    
    // Put tenant in cache
    public void put(TenantMetadata tenant)
    
    // Remove tenant from cache
    public void remove(String tenantId)
    
    // Get all cached tenants
    public Collection<TenantMetadata> getAll()
    
    // Invalidate entire cache
    public void invalidate()
    
    // Initialize cache on startup
    public void initialize()
}
```

### 6. RetroactiveInitializer

**Responsibility:** Initialize schemas for all existing tenants when a new service starts

```java
@Component
public class RetroactiveInitializer {
    
    // Initialize schemas for all existing tenants
    public void initializeExistingTenants()
    
    // Process tenants sequentially
    private void processTenantSequentially(List<TenantMetadata> tenants)
    
    // Handle initialization failure
    private void handleInitializationFailure(String tenantId, Exception ex)
}
```

## Data Models

### TenantEvent (Base Class)

```java
@Data
public abstract class TenantEvent {
    private String eventId;              // Unique event identifier
    private String tenantId;             // Tenant being operated on
    private LocalDateTime timestamp;     // Event timestamp
    private int version;                 // Event schema version
    private String source;               // Source service (tenant-management-service)
}
```

### TenantCreatedEvent

```java
@Data
public class TenantCreatedEvent extends TenantEvent {
    private String tenantName;           // Tenant name
    private String schemaName;           // PostgreSQL schema name
    private String description;          // Optional description
}
```

### EventConsumptionLog Entity

```java
@Entity
@Table(name = "event_consumption_log", schema = "public")
public class EventConsumptionLog {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(nullable = false, unique = true)
    private String eventId;              // Event ID for idempotency
    
    @Column(nullable = false)
    private String tenantId;             // Tenant ID
    
    @Column(nullable = false)
    private String eventType;            // Event type (TenantCreatedEvent, etc.)
    
    @Column(nullable = false)
    private LocalDateTime processedAt;   // Processing timestamp
    
    @Column(nullable = false)
    private String status;               // SUCCESS, FAILURE, PENDING
    
    @Column
    private String details;              // Additional details
}
```

### DeadLetterQueue Entity

```java
@Entity
@Table(name = "dead_letter_queue", schema = "public")
public class DeadLetterQueue {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(nullable = false)
    private String eventId;              // Original event ID
    
    @Column(nullable = false)
    private String tenantId;             // Tenant ID
    
    @Column(nullable = false)
    private String eventType;            // Event type
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String eventPayload;         // Original event as JSON
    
    @Column(nullable = false)
    private String errorMessage;         // Error that caused failure
    
    @Column(nullable = false)
    private int retryCount;              // Number of retries attempted
    
    @Column(nullable = false)
    private LocalDateTime createdAt;     // When event was sent to DLQ
    
    @Column
    private LocalDateTime retriedAt;     // When event was manually retried
}
```

### TenantEventAuditLog Entity

```java
@Entity
@Table(name = "tenant_event_audit_log", schema = "public")
public class TenantEventAuditLog {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(nullable = false)
    private String eventId;              // Event ID
    
    @Column(nullable = false)
    private String tenantId;             // Tenant ID
    
    @Column(nullable = false)
    private String eventType;            // Event type
    
    @Column(nullable = false)
    private String action;               // Action performed (CREATED, UPDATED, DELETED, etc.)
    
    @Column(nullable = false)
    private String status;               // SUCCESS, FAILURE
    
    @Column
    private String details;              // Additional details
    
    @Column(nullable = false)
    private LocalDateTime timestamp;     // Timestamp
}
```

### TenantMetadata (Cache Model)

```java
@Data
public class TenantMetadata {
    private String tenantId;             // Tenant ID
    private String tenantName;           // Tenant name
    private String schemaName;           // PostgreSQL schema name
    private boolean isActive;            // Active status
    private LocalDateTime createdAt;     // Creation timestamp
    private LocalDateTime updatedAt;     // Last update timestamp
}
```

## Correctness Properties

A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.

### Property 1: Event Consumption Completeness
*For any* TenantCreatedEvent published to the message broker, the Position Management Service SHALL consume and process the event, resulting in the tenant being cached and available for future operations.
**Validates: Requirements 1.1, 1.2, 1.5**

### Property 2: Idempotent Event Processing
*For any* event with a given event ID, processing it multiple times SHALL result in the same state as processing it once, with the event being acknowledged only once.
**Validates: Requirements 3.1, 3.2, 3.3, 3.6, 3.7**

### Property 3: Retry and Dead Letter Queue Behavior
*For any* event that fails processing, the system SHALL retry with exponential backoff up to 3 times, and if all retries fail, the event SHALL be sent to the dead letter queue with original event and error information preserved.
**Validates: Requirements 1.6, 4.1, 4.2, 4.3, 4.4**

### Property 4: Tenant Cache Consistency
*For any* tenant in the cache, the cached metadata SHALL match the tenant metadata from the Tenant Management Service, and cache updates SHALL be reflected immediately in subsequent queries.
**Validates: Requirements 6.1, 6.2, 6.4, 6.5, 6.6**

### Property 5: Schema Initialization Completeness
*For any* TenantCreatedEvent processed, all registered TenantSchemaInitializer implementations SHALL be invoked, and all required schemas SHALL exist before the event is acknowledged.
**Validates: Requirements 9.3, 9.5, 9.8**

### Property 6: Independent Schema Creation
*For any* TenantCreatedEvent, multiple TenantSchemaInitializer implementations SHALL create their schemas independently without blocking each other, and failure in one SHALL not prevent others from executing.
**Validates: Requirements 9.6**

### Property 7: Retroactive Initialization Completeness
*For any* new service starting with retroactive initialization enabled, all existing active tenants SHALL have their schemas initialized sequentially, and the service SHALL transition to normal event consumption mode only after all tenants are processed.
**Validates: Requirements 10.2, 10.3, 10.4, 10.6, 10.8**

### Property 8: Event Versioning Compatibility
*For any* event version, the system SHALL deserialize and process it correctly, and unsupported versions SHALL be logged and sent to the dead letter queue without causing service failure.
**Validates: Requirements 7.1, 7.2, 7.3, 7.4**

### Property 9: Audit Trail Completeness
*For any* event consumed, an audit log entry SHALL be created with event ID, tenant ID, event type, action, status, and timestamp, and audit logs SHALL be queryable and returned in chronological order.
**Validates: Requirements 8.1, 8.2, 8.3, 8.5, 8.6, 8.7**

### Property 10: Message Broker Connection Resilience
*For any* message broker connection failure, the service SHALL retry connection with exponential backoff, and once connected, SHALL maintain the connection and continue consuming events.
**Validates: Requirements 2.1, 2.4, 2.7**

### Property 11: Metrics and Monitoring Emission
*For any* event processed, metrics (event count, latency, success rate) SHALL be emitted, and these metrics SHALL be queryable via Prometheus or similar monitoring system.
**Validates: Requirements 5.1, 5.4, 5.5, 5.6, 5.7**

### Property 12: Reusable Schema Initializer Pattern
*For any* service implementing TenantSchemaInitializer, the service SHALL be automatically discovered and invoked by the event consumer without requiring changes to the event consumer code.
**Validates: Requirements 9.1, 9.2, 9.5, 9.7**

## Error Handling

### Error Response Format

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440000",
  "tenantId": "ABC",
  "eventType": "TenantCreatedEvent",
  "error": "Schema initialization failed",
  "message": "Failed to create schema for tenant ABC",
  "timestamp": "2024-01-15T10:30:00Z",
  "retryCount": 3,
  "status": "DEAD_LETTER_QUEUE"
}
```

### Error Scenarios

| Scenario | Handling | Retry | DLQ |
|----------|----------|-------|-----|
| Event deserialization fails | Log error, attempt alternative schema | Yes (3x) | Yes |
| Schema initialization fails | Log error, retry with backoff | Yes (3x) | Yes |
| Tenant not found in cache | Query Tenant Management Service | Yes (3x) | Yes |
| Database connection fails | Retry with exponential backoff | Yes (3x) | Yes |
| Duplicate event detected | Acknowledge without reprocessing | No | No |
| Unsupported event version | Log warning, send to DLQ | No | Yes |
| Message broker connection fails | Retry connection with backoff | Yes (infinite) | N/A |

## Testing Strategy

### Unit Testing

- Test TenantEventProcessor idempotency logic
- Test TenantCache get/put/remove operations
- Test event deserialization with multiple versions
- Test retry logic with exponential backoff
- Test schema initializer interface implementation
- Test retroactive initialization logic

### Integration Testing

- Test event consumption from Kafka/RabbitMQ
- Test end-to-end event processing flow
- Test schema creation in actual database
- Test cache initialization on startup
- Test dead letter queue handling
- Test metrics emission

### Property-Based Testing

- Property 1: Event consumption completeness
- Property 2: Idempotent event processing
- Property 3: Retry and dead letter queue behavior
- Property 4: Tenant cache consistency
- Property 5: Schema initialization completeness
- Property 6: Independent schema creation
- Property 7: Retroactive initialization completeness
- Property 8: Event versioning compatibility
- Property 9: Audit trail completeness
- Property 10: Message broker connection resilience
- Property 11: Metrics and monitoring emission
- Property 12: Reusable schema initializer pattern

### Test Framework

- **Unit Tests:** JUnit 5
- **Integration Tests:** Spring Boot Test with Testcontainers (Kafka, PostgreSQL)
- **Property-Based Tests:** QuickTheories or Hypothesis
- **Mocking:** Mockito
- **Message Broker Testing:** Embedded Kafka or Testcontainers

### Test Coverage Goals

- Unit tests: 80%+ coverage
- Integration tests: All event types and error scenarios covered
- Property tests: All properties verified with 100+ iterations each
- End-to-end tests: Complete event flow from broker to database

## Configuration

### Application Properties

```yaml
# Kafka Configuration
spring:
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      group-id: position-service
      auto-offset-reset: earliest
      max-poll-records: 100
    producer:
      acks: all
      retries: 3

# Event Consumer Configuration
kafka:
  tenant-events:
    topic: tenant-events
    partition-count: 3
    replication-factor: 1

# Retry Configuration
event-processing:
  max-retries: 3
  initial-backoff-ms: 1000
  max-backoff-ms: 30000
  backoff-multiplier: 2.0

# Cache Configuration
tenant-cache:
  enabled: true
  ttl-minutes: 60
  initial-capacity: 100

# Retroactive Initialization
retroactive-initialization:
  enabled: true
  batch-size: 10
  delay-between-batches-ms: 100
```

## Reusability Pattern for Other Services

The event consumer design is built to be reusable by other services (Assumption Management Service, Model Management Service, Model Execution Service, etc.). Here's how other services can implement this pattern:

### Step 1: Create Service-Specific Schema Initializer

Each service implements the `TenantSchemaInitializer` interface:

```java
@Component
public class AssumptionServiceSchemaInitializer implements TenantSchemaInitializer {
    
    @Override
    public void initializeSchema(String tenantId, String schemaName) throws Exception {
        // Create assumption-specific tables
        // - assumptions
        // - assumption_versions
        // - assumption_metadata
    }
    
    @Override
    public String getServiceName() {
        return "assumption-management-service"
    }
    
    @Override
    public boolean schemaExists(String tenantId) {
        // Check if assumption schema exists
    }
}
```

### Step 2: Reuse Core Event Consumer Components

Services can reuse the core components from Position Management Service by copying the implementation or extracting to a shared module. The core components are:

- **TenantEventListener**: Listen to tenant events (no changes needed)
- **TenantEventProcessor**: Process events with idempotency (no changes needed)
- **TenantCache**: Cache tenant metadata (no changes needed)
- **RetroactiveInitializer**: Initialize existing tenants (no changes needed)
- **Event entities**: EventConsumptionLog, DeadLetterQueue, TenantEventAuditLog (shared)

### Step 3: Configuration

Each service configures its own consumer group:

```yaml
kafka:
  tenant-events:
    topic: tenant-events  # Same topic for all services
  consumer-group: assumption-service  # Service-specific consumer group
```

### Step 4: Auto-Discovery

The event processor automatically discovers all `TenantSchemaInitializer` implementations via Spring's component scanning:

```java
@Service
public class TenantEventProcessor {
    
    @Autowired
    private List<TenantSchemaInitializer> initializers;  // Auto-discovers all implementations
    
    public void processEvent(TenantEvent event) {
        // Invoke all initializers
        for (TenantSchemaInitializer initializer : initializers) {
            initializer.initializeSchema(event.getTenantId(), event.getSchemaName());
        }
    }
}
```

### Implementation Options

**Option 1: Copy Pattern (Recommended for MVP)**
- Each service copies the event consumer components from Position Management Service
- Each service implements its own `TenantSchemaInitializer`
- Pros: Simple, no shared dependencies, each service is independent
- Cons: Code duplication across services

**Option 2: Shared Library (Recommended for Scale)**
- Extract core event consumer components into a shared library module
- Publish to artifact repository (Maven Central, Artifactory, etc.)
- Each service depends on the shared library
- Each service implements service-specific schema initializer
- Pros: No code duplication, consistent behavior, easier maintenance
- Cons: Requires library management and versioning

For this implementation, we'll use **Option 1 (Copy Pattern)** to keep things simple and avoid creating additional dependencies. When the platform scales to multiple services, the components can be extracted into a shared library.

### Service-Specific Implementation

Each service only needs to implement:

```
assumption-management-service/
├── src/main/java/com/riskvaluation/assumptionservice/
│   ├── event/
│   │   ├── TenantEventListener.java (copied from position-service)
│   │   ├── TenantEventProcessor.java (copied from position-service)
│   │   ├── AssumptionServiceSchemaInitializer.java (service-specific)
│   │   └── TenantCache.java (copied from position-service)
│   ├── entity/
│   │   ├── EventConsumptionLog.java (copied from position-service)
│   │   ├── DeadLetterQueue.java (copied from position-service)
│   │   └── TenantEventAuditLog.java (copied from position-service)
│   └── config/
│       └── EventConsumerConfiguration.java (service-specific config)
```

### Benefits of This Reusable Pattern

1. **Clear Template**: Position Management Service serves as a reference implementation
2. **Easy Onboarding**: New services can copy the pattern and implement their schema initializer
3. **Automatic Discovery**: Services are auto-discovered via Spring component scanning
4. **Consistent Behavior**: All services handle events the same way (idempotency, retries, DLQ)
5. **Centralized Monitoring**: All services emit metrics to the same monitoring system
6. **Unified Audit Trail**: All event consumption is logged in the same audit tables
7. **Scalability**: Each service has its own consumer group, enabling independent scaling
8. **Future Extraction**: When multiple services exist, components can be extracted into shared library

### Migration Path for Existing Services

For services that already exist (Position Management Service):

1. Implement event consumer in Position Management Service (this spec)
2. Document the pattern and components clearly
3. When Assumption Management Service is created, copy the pattern
4. When Model Management Service is created, copy the pattern
5. Once 3+ services use the pattern, extract into shared library
6. All services update to depend on shared library

## Deployment Considerations

- Message broker (Kafka or RabbitMQ) must be running and accessible
- Database migrations must be applied for new tables (event_consumption_log, dead_letter_queue, tenant_event_audit_log)
- Consumer group must be configured consistently across service instances
- Monitoring and alerting should be configured for event processing metrics
- Dead letter queue should be monitored for failed events
- Each service should have its own consumer group to enable independent scaling
- Event topic should have sufficient partitions to support all services
