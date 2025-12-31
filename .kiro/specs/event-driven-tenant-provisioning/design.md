# Event-Driven Tenant Provisioning - Design Document

## Overview

The Event-Driven Tenant Provisioning system extends the existing Tenant Management Service with asynchronous event publishing capabilities. When tenant lifecycle operations occur (create, update, delete, activate, deactivate), the service publishes immutable events to a message broker (Kafka or RabbitMQ). This enables downstream services to react to tenant changes without tight coupling.

The design focuses on:
- **Event Publishing**: Publishing tenant lifecycle events to a message broker
- **Event Schema**: Well-defined, versioned event structures with JSON serialization
- **Event Ordering**: Maintaining event order per tenant using partition keys
- **Event Persistence**: Storing all events in an event store for audit trails
- **Observability**: Metrics, logging, and monitoring of event flow
- **Resilience**: Retry logic, dead letter queues, and error handling

## Architecture

### High-Level Event Flow

```
┌─────────────────────────────────────────────────────────────────┐
│          Tenant Management Service                              │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ REST API Layer                                           │  │
│  │ POST /api/tenants (create)                               │  │
│  │ PUT /api/tenants/{id} (update)                           │  │
│  │ DELETE /api/tenants/{id} (delete)                        │  │
│  │ POST /api/tenants/{id}/activate                          │  │
│  │ POST /api/tenants/{id}/deactivate                        │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Service Layer (TenantService)                            │  │
│  │ - createTenant()                                         │  │
│  │ - updateTenant()                                         │  │
│  │ - deleteTenant()                                         │  │
│  │ - activateTenant()                                       │  │
│  │ - deactivateTenant()                                     │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Event Publishing Layer                                   │  │
│  │ - EventPublisher (publishes to broker)                   │  │
│  │ - EventStore (persists events)                           │  │
│  │ - EventMetricsCollector (tracks metrics)                 │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Message Broker (Kafka/RabbitMQ)                          │  │
│  │ Topics:                                                  │  │
│  │ - tenant.created                                         │  │
│  │ - tenant.updated                                         │  │
│  │ - tenant.deleted                                         │  │
│  │ - tenant.activated                                       │  │
│  │ - tenant.deactivated                                     │  │
│  │ - tenant.events.dlq (dead letter queue)                  │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Event Listener Layer (for consumer completion events)    │  │
│  │ - EventListener (subscribes to consumer events)          │  │
│  │ - EventHandler (processes received events)               │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Database                                                 │  │
│  │ - public.tenant (metadata)                               │  │
│  │ - public.event_store (persisted events)                  │  │
│  │ - public.event_sequence (sequence tracking)              │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
                         ↓
        ┌────────────────┼────────────────┐
        ↓                ↓                ↓
   [Future]         [Future]         [Future]
   Position         Assumption       Model
   Service          Service          Service
   (subscribes)     (subscribes)     (subscribes)
```

### Component Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                 Tenant Management Service                       │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ TenantController                                         │  │
│  │ (existing - no changes)                                  │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ TenantService                                            │  │
│  │ (modified to publish events)                             │  │
│  │ - createTenant() → publishes TenantCreatedEvent          │  │
│  │ - updateTenant() → publishes TenantUpdatedEvent          │  │
│  │ - deleteTenant() → publishes TenantDeletedEvent          │  │
│  │ - activateTenant() → publishes TenantActivatedEvent      │  │
│  │ - deactivateTenant() → publishes TenantDeactivatedEvent  │  │
│  └──────────────────────────────────────────────────────────┘  │
│         ↓                              ↓                        │
│  ┌──────────────────┐        ┌──────────────────────────────┐  │
│  │ SchemaService    │        │ EventPublisher               │  │
│  │ (existing)       │        │ - publishEvent()             │  │
│  │                  │        │ - retryFailedEvents()        │  │
│  │ - createSchema   │        │ - handlePublishFailure()     │  │
│  │ - dropSchema     │        └──────────────────────────────┘  │
│  └──────────────────┘                  ↓                       │
│                          ┌──────────────────────────────────┐  │
│                          │ EventStore                       │  │
│                          │ - persistEvent()                 │  │
│                          │ - queryEvents()                  │  │
│                          │ - getEventSequence()             │  │
│                          └──────────────────────────────────┘  │
│                                       ↓                        │
│                          ┌──────────────────────────────────┐  │
│                          │ EventMetricsCollector            │  │
│                          │ - recordEventPublished()         │  │
│                          │ - recordEventFailure()           │  │
│                          │ - getMetrics()                   │  │
│                          └──────────────────────────────────┘  │
│                                       ↓                        │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ EventListener (for consumer events)                      │  │
│  │ - onTenantSchemaInitialized()                            │  │
│  │ - onTenantProvisioningCompleted()                        │  │
│  │ - onTenantProvisioningFailed()                           │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ PostgreSQL Database                                      │  │
│  │ - public.tenant (existing)                               │  │
│  │ - public.event_store (new)                               │  │
│  │ - public.event_sequence (new)                            │  │
│  │ - public.event_metrics (new)                             │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

## Components and Interfaces

### 1. EventPublisher

**Responsibility:** Publish events to the message broker with retry logic and error handling

```java
@Service
public class EventPublisher {
    
    // Publish event to broker
    public void publishEvent(TenantEvent event) throws EventPublishingException
    
    // Publish with retry logic
    public void publishEventWithRetry(TenantEvent event, int maxRetries)
    
    // Handle publishing failure
    private void handlePublishFailure(TenantEvent event, Exception ex)
    
    // Send to dead letter queue
    private void sendToDeadLetterQueue(TenantEvent event, String reason)
}
```

### 2. EventStore

**Responsibility:** Persist events to database for audit trail and replay

```java
@Service
public class EventStore {
    
    // Persist event
    public void persistEvent(TenantEvent event)
    
    // Query events by tenant
    public List<TenantEvent> getEventsByTenant(String tenantId)
    
    // Query events by type
    public List<TenantEvent> getEventsByType(String eventType)
    
    // Query events with filters
    public Page<TenantEvent> queryEvents(EventFilter filter, Pageable pageable)
    
    // Get next sequence number for tenant
    public long getNextSequenceNumber(String tenantId)
    
    // Get event by ID
    public TenantEvent getEventById(String eventId)
}
```

### 3. EventMetricsCollector

**Responsibility:** Track and report metrics about event publishing

```java
@Service
public class EventMetricsCollector {
    
    // Record successful event publication
    public void recordEventPublished(String eventType, long latencyMs)
    
    // Record failed event publication
    public void recordEventFailure(String eventType, String reason)
    
    // Record event retry
    public void recordEventRetry(String eventType, int attemptNumber)
    
    // Get metrics summary
    public EventMetrics getMetrics()
    
    // Get metrics by event type
    public EventMetrics getMetricsByType(String eventType)
}
```

### 4. EventListener

**Responsibility:** Listen for and handle events from consumer services

```java
@Service
public class EventListener {
    
    // Handle tenant schema initialized event
    @KafkaListener(topics = "tenant.schema.initialized")
    public void onTenantSchemaInitialized(TenantSchemaInitializedEvent event)
    
    // Handle tenant provisioning completed event
    @KafkaListener(topics = "tenant.provisioning.completed")
    public void onTenantProvisioningCompleted(TenantProvisioningCompletedEvent event)
    
    // Handle tenant provisioning failed event
    @KafkaListener(topics = "tenant.provisioning.failed")
    public void onTenantProvisioningFailed(TenantProvisioningFailedEvent event)
}
```

### 5. Modified TenantService

**Responsibility:** Existing service modified to publish events after operations

```java
@Service
public class TenantService {
    
    // Create tenant and publish event
    public Tenant createTenant(TenantRequest request, String userId, String username) {
        // existing logic
        Tenant tenant = // create tenant
        // NEW: publish event
        eventPublisher.publishEvent(new TenantCreatedEvent(tenant, userId, username))
        return tenant
    }
    
    // Update tenant and publish event
    public Tenant updateTenant(String tenantId, TenantRequest request, String userId, String username) {
        // existing logic
        Tenant tenant = // update tenant
        // NEW: publish event
        eventPublisher.publishEvent(new TenantUpdatedEvent(tenant, changes, userId, username))
        return tenant
    }
    
    // Delete tenant and publish event
    public void deleteTenant(String tenantId, String userId, String username) {
        // existing logic
        // delete tenant
        // NEW: publish event
        eventPublisher.publishEvent(new TenantDeletedEvent(tenantId, userId, username))
    }
    
    // Activate tenant and publish event
    public Tenant activateTenant(String tenantId, String userId, String username) {
        // existing logic
        Tenant tenant = // activate tenant
        // NEW: publish event
        eventPublisher.publishEvent(new TenantActivatedEvent(tenant, userId, username))
        return tenant
    }
    
    // Deactivate tenant and publish event
    public Tenant deactivateTenant(String tenantId, String userId, String username) {
        // existing logic
        Tenant tenant = // deactivate tenant
        // NEW: publish event
        eventPublisher.publishEvent(new TenantDeactivatedEvent(tenant, userId, username))
        return tenant
    }
}
```

## Data Models

### Event Base Class

```java
@Data
@NoArgsConstructor
public abstract class TenantEvent {
    
    @Id
    private String eventId;                    // Unique event ID (UUID)
    
    @Column(nullable = false)
    private String eventType;                  // Event type (e.g., TENANT_CREATED)
    
    @Column(nullable = false)
    private String tenantId;                   // Tenant ID
    
    @Column(nullable = false)
    private LocalDateTime timestamp;           // Event timestamp
    
    @Column(nullable = false)
    private String source;                     // Source service (tenant-management-service)
    
    @Column(nullable = false)
    private int version;                       // Event schema version
    
    @Column(nullable = false)
    private long sequenceNumber;               // Sequence number per tenant
    
    @Column
    private String userId;                     // User who triggered the event
    
    @Column
    private String username;                   // Username
    
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> payload;       // Event-specific data as JSON
}
```

### Specific Event Classes

```java
@Data
@EqualsAndHashCode(callSuper = true)
public class TenantCreatedEvent extends TenantEvent {
    private String tenantName;
    private String schemaName;
    private String description;
}

@Data
@EqualsAndHashCode(callSuper = true)
public class TenantUpdatedEvent extends TenantEvent {
    private Map<String, Object> changes;       // Fields that changed
    private String tenantName;
    private String description;
}

@Data
@EqualsAndHashCode(callSuper = true)
public class TenantDeletedEvent extends TenantEvent {
    private String deletedTenantId;
}

@Data
@EqualsAndHashCode(callSuper = true)
public class TenantActivatedEvent extends TenantEvent {
    private String tenantName;
}

@Data
@EqualsAndHashCode(callSuper = true)
public class TenantDeactivatedEvent extends TenantEvent {
    private String tenantName;
}
```

### EventStore Entity

```java
@Entity
@Table(name = "event_store", schema = "public")
public class PersistedEvent {
    
    @Id
    private String eventId;
    
    @Column(nullable = false)
    private String eventType;
    
    @Column(nullable = false)
    private String tenantId;
    
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @Column(nullable = false)
    private String source;
    
    @Column(nullable = false)
    private int version;
    
    @Column(nullable = false)
    private long sequenceNumber;
    
    @Column
    private String userId;
    
    @Column
    private String username;
    
    @Column(columnDefinition = "jsonb")
    private String eventPayload;               // JSON serialized event
    
    @Column(nullable = false)
    private LocalDateTime createdAt;
}
```

### EventSequence Entity

```java
@Entity
@Table(name = "event_sequence", schema = "public")
public class EventSequence {
    
    @Id
    private String tenantId;
    
    @Column(nullable = false)
    private long nextSequenceNumber;
    
    @Column(nullable = false)
    private LocalDateTime lastUpdated;
}
```

### EventMetrics Entity

```java
@Entity
@Table(name = "event_metrics", schema = "public")
public class EventMetrics {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(nullable = false)
    private String eventType;
    
    @Column(nullable = false)
    private long totalPublished;
    
    @Column(nullable = false)
    private long totalFailed;
    
    @Column(nullable = false)
    private long totalRetried;
    
    @Column(nullable = false)
    private double averageLatencyMs;
    
    @Column(nullable = false)
    private LocalDateTime lastUpdated;
}
```

### EventFilter DTO

```java
@Data
public class EventFilter {
    private String tenantId;
    private String eventType;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String userId;
}
```

## Correctness Properties

A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.

### Property 1: Event Publication on Tenant Creation
*For any* successful tenant creation, the system should publish a TenantCreatedEvent to the message broker with the correct tenant ID and metadata.
**Validates: Requirements 1.1, 1.6**

### Property 2: Event Publication on Tenant Update
*For any* successful tenant update, the system should publish a TenantUpdatedEvent containing all changed fields.
**Validates: Requirements 1.2, 1.6**

### Property 3: Event Publication on Tenant Deletion
*For any* successful tenant deletion, the system should publish a TenantDeletedEvent with the deleted tenant ID.
**Validates: Requirements 1.3, 1.6**

### Property 4: Event Publication on Tenant Activation
*For any* successful tenant activation, the system should publish a TenantActivatedEvent.
**Validates: Requirements 1.4, 1.6**

### Property 5: Event Publication on Tenant Deactivation
*For any* successful tenant deactivation, the system should publish a TenantDeactivatedEvent.
**Validates: Requirements 1.5, 1.6**

### Property 6: Event Serialization Round Trip
*For any* published event, serializing it to JSON and then deserializing it should produce an equivalent event object.
**Validates: Requirements 2.1, 2.2, 2.3**

### Property 7: Event Ordering Per Tenant
*For any* sequence of events published for the same tenant, they should appear in the event store in the same order they were published.
**Validates: Requirements 3.1, 3.2, 3.4**

### Property 8: Parallel Publishing for Different Tenants
*For any* set of events published concurrently for different tenants, all events should be successfully published without conflicts.
**Validates: Requirements 3.3**

### Property 9: Event Persistence Completeness
*For any* published event, it should be persisted to the event store with all metadata (timestamp, source, version, sequence number).
**Validates: Requirements 5.1, 5.2**

### Property 10: Event Store Query Ordering
*For any* query of the event store, returned events should be ordered chronologically by timestamp.
**Validates: Requirements 5.4**

### Property 11: Event Store Query Filtering
*For any* set of events in the event store, filtering by tenant ID, event type, or date range should return only matching events.
**Validates: Requirements 5.3, 5.5**

### Property 12: Event Versioning Compatibility
*For any* event with an older schema version, the system should deserialize it correctly with default values for new fields.
**Validates: Requirements 6.1, 6.2, 6.3**

### Property 13: Retry Logic on Publishing Failure
*For any* failed event publication, the system should retry with exponential backoff until success or max retries exceeded.
**Validates: Requirements 1.7**

### Property 14: Dead Letter Queue on Deserialization Failure
*For any* event that fails deserialization, the system should send it to the dead letter queue for manual inspection.
**Validates: Requirements 2.5**

### Property 15: Metrics Collection on Event Publication
*For any* published event, the system should record metrics including event count, latency, and success/failure status.
**Validates: Requirements 4.1, 4.3, 4.5**

## Error Handling

### Event Publishing Errors

| Scenario | Handling | Recovery |
|----------|----------|----------|
| Broker connection failure | Log error, retry with exponential backoff | Automatic retry up to max attempts |
| Serialization failure | Log error, send to DLQ | Manual inspection and retry |
| Deserialization failure | Log error, send to DLQ | Manual inspection and retry |
| Invalid event data | Reject event, log validation error | Caller must fix and retry |
| Database persistence failure | Log error, retry transaction | Automatic retry with backoff |

### Dead Letter Queue Processing

- Events that fail deserialization are sent to `tenant.events.dlq`
- Operators can inspect DLQ events and manually retry or discard
- DLQ events include failure reason and retry count
- Alerts are triggered when DLQ accumulates events

## Testing Strategy

### Unit Testing

- Test EventPublisher with mocked broker
- Test EventStore persistence and queries
- Test EventMetricsCollector metric recording
- Test event serialization/deserialization
- Test retry logic with exponential backoff
- Test event filtering and ordering

### Integration Testing

- Test end-to-end event publishing from TenantService
- Test event persistence to database
- Test event consumption from message broker
- Test metrics collection and reporting
- Test dead letter queue handling
- Test event ordering per tenant

### Property-Based Testing

- Property 1: Event publication on tenant creation
- Property 2: Event publication on tenant update
- Property 3: Event publication on tenant deletion
- Property 4: Event publication on tenant activation
- Property 5: Event publication on tenant deactivation
- Property 6: Event serialization round trip
- Property 7: Event ordering per tenant
- Property 8: Parallel publishing for different tenants
- Property 9: Event persistence completeness
- Property 10: Event store query ordering
- Property 11: Event store query filtering
- Property 12: Event versioning compatibility
- Property 13: Retry logic on publishing failure
- Property 14: Dead letter queue on deserialization failure
- Property 15: Metrics collection on event publication

### Test Framework

- **Unit Tests:** JUnit 5
- **Integration Tests:** Spring Boot Test, Testcontainers (Kafka, PostgreSQL)
- **Property-Based Tests:** QuickTheories
- **Mocking:** Mockito
- **Message Broker Testing:** Embedded Kafka or Testcontainers

### Test Coverage Goals

- Unit tests: 85%+ coverage
- Integration tests: All event publishing paths covered
- Property tests: All 15 properties verified with 100+ iterations each
- Event ordering: Verified with concurrent event generation
- Error scenarios: All retry and DLQ paths tested

## Configuration

### Application Properties

```properties
# Kafka Configuration
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.producer.acks=all
spring.kafka.producer.retries=3
spring.kafka.producer.properties.linger.ms=10

# Event Topics
app.kafka.topics.tenant-created=tenant.created
app.kafka.topics.tenant-updated=tenant.updated
app.kafka.topics.tenant-deleted=tenant.deleted
app.kafka.topics.tenant-activated=tenant.activated
app.kafka.topics.tenant-deactivated=tenant.deactivated
app.kafka.topics.dlq=tenant.events.dlq

# Event Publishing
app.events.retry.max-attempts=3
app.events.retry.initial-delay-ms=100
app.events.retry.max-delay-ms=10000
app.events.retry.multiplier=2.0

# Event Store
app.events.store.retention-days=365
app.events.store.batch-size=100
```

## Deployment Considerations

- Kafka cluster must be deployed and accessible
- PostgreSQL must have event_store and event_sequence tables
- Event topics must be created with appropriate partitioning (by tenant ID)
- Dead letter queue topic must be created
- Monitoring and alerting should be configured for DLQ accumulation
- Event retention policies should be configured based on compliance requirements
