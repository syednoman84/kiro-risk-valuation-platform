# Tenant Management Service - Design Document

## Overview

The Tenant Management Service is a Spring Boot microservice that provides centralized tenant lifecycle management for the Risk Valuation platform. It handles tenant creation, retrieval, updates, deletion, and PostgreSQL schema management. The service uses OAuth2 for authentication and authorization, integrating with Keycloak for identity management.

The service is designed to be:
- **Stateless**: Can be scaled horizontally
- **Resilient**: Handles failures gracefully with proper rollback
- **Secure**: OAuth2 authentication and RBAC enforcement
- **Observable**: Comprehensive audit logging and error handling
- **Maintainable**: Clear separation of concerns and well-documented APIs

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                    Keycloak Server                              │
│              (OAuth2 Identity Provider)                         │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ↓ JWT Token Validation
┌─────────────────────────────────────────────────────────────────┐
│          Tenant Management Service                              │
│              (http://localhost:8081)                            │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ REST API Layer                                           │  │
│  │ - POST   /api/tenants                                    │  │
│  │ - GET    /api/tenants/{id}                               │  │
│  │ - PUT    /api/tenants/{id}                               │  │
│  │ - DELETE /api/tenants/{id}                               │  │
│  │ - GET    /api/tenants                                    │  │
│  │ - POST   /api/tenants/{id}/activate                      │  │
│  │ - POST   /api/tenants/{id}/deactivate                    │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Service Layer                                            │  │
│  │ - TenantService (CRUD operations)                        │  │
│  │ - SchemaService (Schema management)                      │  │
│  │ - AuditService (Audit logging)                           │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Repository Layer                                         │  │
│  │ - TenantRepository (Tenant metadata)                     │  │
│  │ - AuditLogRepository (Audit logs)                        │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Database Access Layer                                    │  │
│  │ - JdbcTemplate (Schema operations)                       │  │
│  │ - EntityManager (ORM operations)                         │  │
│  └──────────────────────────────────────────────────────────┘  │
└────────────────────────┬────────────────────────────────────────┘
                         │
        ┌────────────────┼────────────────┐
        ↓                ↓                ↓
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│ PostgreSQL   │  │ Position     │  │ Assumption   │
│ (Tenants)    │  │ Service      │  │ Service      │
│              │  │              │  │              │
│ public       │  │ Calls Tenant │  │ Calls Tenant │
│ schema       │  │ Service for  │  │ Service for  │
│ - tenant     │  │ validation   │  │ validation   │
│ - audit_log  │  │              │  │              │
│              │  │              │  │              │
│ tenant_abc   │  │              │  │              │
│ tenant_xyz   │  │              │  │              │
└──────────────┘  └──────────────┘  └──────────────┘
```

### Component Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                 Tenant Management Service                       │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ TenantController                                         │  │
│  │ - createTenant(TenantRequest)                            │  │
│  │ - getTenant(String id)                                   │  │
│  │ - updateTenant(String id, TenantRequest)                 │  │
│  │ - deleteTenant(String id)                                │  │
│  │ - listTenants(Pageable)                                  │  │
│  │ - activateTenant(String id)                              │  │
│  │ - deactivateTenant(String id)                            │  │
│  └──────────────────────────────────────────────────────────┘  │
│                         ↓                                       │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ TenantService                                            │  │
│  │ - createTenant(TenantRequest): Tenant                    │  │
│  │ - getTenant(String id): Tenant                           │  │
│  │ - updateTenant(String id, TenantRequest): Tenant         │  │
│  │ - deleteTenant(String id): void                          │  │
│  │ - listTenants(Pageable): Page<Tenant>                    │  │
│  │ - activateTenant(String id): Tenant                      │  │
│  │ - deactivateTenant(String id): Tenant                    │  │
│  │ - validateTenant(String id): Tenant                      │  │
│  └──────────────────────────────────────────────────────────┘  │
│         ↓                              ↓                        │
│  ┌──────────────────┐        ┌──────────────────┐              │
│  │ SchemaService    │        │ AuditService     │              │
│  │                  │        │                  │              │
│  │ - createSchema   │        │ - logOperation   │              │
│  │ - dropSchema     │        │ - queryLogs      │              │
│  │ - schemaExists   │        │ - filterLogs     │              │
│  └──────────────────┘        └──────────────────┘              │
│         ↓                              ↓                        │
│  ┌──────────────────┐        ┌──────────────────┐              │
│  │ TenantRepository │        │ AuditLogRepository│             │
│  │                  │        │                  │              │
│  │ - save(Tenant)   │        │ - save(AuditLog) │              │
│  │ - findById(id)   │        │ - findAll()      │              │
│  │ - delete(Tenant) │        │ - findByTenant() │              │
│  │ - findAll()      │        │ - findByUser()   │              │
│  └──────────────────┘        └──────────────────┘              │
│         ↓                              ↓                        │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ PostgreSQL Database                                      │  │
│  │ - public.tenant (metadata)                               │  │
│  │ - public.audit_log (audit logs)                          │  │
│  │ - tenant_abc, tenant_xyz, ... (tenant schemas)           │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

## Components and Interfaces

### 1. TenantController

**Responsibility:** Handle HTTP requests and responses for tenant operations

**Endpoints:**

```java
@RestController
@RequestMapping("/api/tenants")
public class TenantController {
    
    // Create tenant
    @PostMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<TenantResponse> createTenant(
        @RequestBody TenantRequest request,
        @AuthenticationPrincipal Jwt jwt)
    
    // Get tenant by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ANALYST') or hasRole('VIEWER')")
    public ResponseEntity<TenantResponse> getTenant(@PathVariable String id)
    
    // Update tenant
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<TenantResponse> updateTenant(
        @PathVariable String id,
        @RequestBody TenantRequest request,
        @AuthenticationPrincipal Jwt jwt)
    
    // Delete tenant
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<Void> deleteTenant(
        @PathVariable String id,
        @AuthenticationPrincipal Jwt jwt)
    
    // List tenants
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<TenantResponse>> listTenants(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size)
    
    // Activate tenant
    @PostMapping("/{id}/activate")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<TenantResponse> activateTenant(
        @PathVariable String id,
        @AuthenticationPrincipal Jwt jwt)
    
    // Deactivate tenant
    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<TenantResponse> deactivateTenant(
        @PathVariable String id,
        @AuthenticationPrincipal Jwt jwt)
}
```

### 2. TenantService

**Responsibility:** Business logic for tenant operations

```java
@Service
public class TenantService {
    
    // Create new tenant
    public Tenant createTenant(TenantRequest request, String userId, String username)
    
    // Get tenant by ID
    public Tenant getTenant(String tenantId)
    
    // Update tenant
    public Tenant updateTenant(String tenantId, TenantRequest request, String userId, String username)
    
    // Delete tenant
    public void deleteTenant(String tenantId, String userId, String username)
    
    // List all tenants
    public Page<Tenant> listTenants(Pageable pageable)
    
    // Activate tenant
    public Tenant activateTenant(String tenantId, String userId, String username)
    
    // Deactivate tenant
    public Tenant deactivateTenant(String tenantId, String userId, String username)
    
    // Validate tenant exists and is active
    public Tenant validateTenant(String tenantId)
}
```

### 3. SchemaService

**Responsibility:** PostgreSQL schema management

```java
@Service
public class SchemaService {
    
    // Create schema for tenant
    public void createSchema(String tenantId)
    
    // Drop schema for tenant
    public void dropSchema(String tenantId)
    
    // Check if schema exists
    public boolean schemaExists(String tenantId)
    
    // Get schema name for tenant
    public String getSchemaName(String tenantId)
}
```

### 4. AuditService

**Responsibility:** Audit logging for all operations

```java
@Service
public class AuditService {
    
    // Log operation
    public void logOperation(String tenantId, String userId, String username, 
                            String action, String resource, String status, String details)
    
    // Query audit logs
    public Page<AuditLog> queryLogs(AuditLogFilter filter, Pageable pageable)
    
    // Get logs by tenant
    public List<AuditLog> getLogsByTenant(String tenantId)
    
    // Get logs by user
    public List<AuditLog> getLogsByUser(String userId)
}
```

## Data Models

### Tenant Entity

```java
@Entity
@Table(name = "tenant", schema = "public")
public class Tenant {
    
    @Id
    private String tenantId;           // 3-letter unique identifier
    
    @Column(nullable = false)
    private String name;               // Tenant name
    
    @Column(nullable = false)
    private String schemaName;         // PostgreSQL schema name
    
    @Column(nullable = false)
    private boolean isActive;          // Active status
    
    @Column(nullable = false)
    private LocalDateTime createdAt;   // Creation timestamp
    
    @Column(nullable = false)
    private LocalDateTime updatedAt;   // Last update timestamp
    
    @Column
    private String description;        // Optional description
}
```

### AuditLog Entity

```java
@Entity
@Table(name = "audit_log", schema = "public")
public class AuditLog {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(nullable = false)
    private String tenantId;           // Tenant being operated on
    
    @Column(nullable = false)
    private String userId;             // User performing action
    
    @Column(nullable = false)
    private String username;           // Username
    
    @Column(nullable = false)
    private String action;             // CREATE, UPDATE, DELETE, ACTIVATE, DEACTIVATE
    
    @Column(nullable = false)
    private String resource;           // Resource being operated on
    
    @Column(nullable = false)
    private String status;             // SUCCESS, FAILURE
    
    @Column
    private String details;            // Additional details
    
    @Column(nullable = false)
    private LocalDateTime timestamp;   // Operation timestamp
}
```

### Request/Response DTOs

```java
public class TenantRequest {
    private String tenantId;           // 3-letter ID
    private String name;               // Tenant name
    private String description;        // Optional description
}

public class TenantResponse {
    private String tenantId;
    private String name;
    private String schemaName;
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String description;
}

public class AuditLogFilter {
    private String tenantId;
    private String userId;
    private String action;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
}
```

## Correctness Properties

A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.

### Property 1: Tenant Creation Idempotency
*For any* valid tenant request, creating a tenant and then attempting to create the same tenant again should result in a conflict error (409), not a duplicate creation.
**Validates: Requirements 1.3, 1.4**

### Property 2: Schema Creation Consistency
*For any* tenant creation, if the tenant metadata is successfully stored in the public schema, then the corresponding PostgreSQL schema must exist and be accessible.
**Validates: Requirements 1.2, 8.1, 8.2**

### Property 3: Tenant Retrieval Completeness
*For any* created tenant, retrieving that tenant by ID should return all metadata including tenant ID, name, schema name, and status.
**Validates: Requirements 2.1, 2.5**

### Property 4: Tenant Isolation
*For any* two different tenants, querying one tenant's schema should never return data from another tenant's schema.
**Validates: Requirements 8.3, 8.5**

### Property 5: Deletion Cleanup
*For any* deleted tenant, the tenant metadata should be removed from the public schema AND the corresponding PostgreSQL schema should be dropped.
**Validates: Requirements 4.1, 4.2, 4.5**

### Property 6: Status Consistency
*For any* tenant, if the tenant's active status is false, then all requests for that tenant (except admin operations) should be rejected with a 403 Forbidden error.
**Validates: Requirements 3.3, 11.3**

### Property 7: Audit Log Completeness
*For any* tenant operation (create, update, delete, activate, deactivate), an audit log entry should be created with user ID, username, action, resource, status, and timestamp.
**Validates: Requirements 9.1, 9.2, 9.3, 9.4, 9.5**

### Property 8: Authorization Enforcement
*For any* request without admin role attempting to create a tenant, the system should reject the request with a 403 Forbidden error.
**Validates: Requirements 6.3**

### Property 9: Token Validation
*For any* request without a valid OAuth2 token, the system should reject the request with a 401 Unauthorized error.
**Validates: Requirements 6.1, 6.2**

### Property 10: Inter-Service Validation
*For any* inter-service call with valid service account credentials, the system should authenticate the service and allow the request.
**Validates: Requirements 7.1, 7.2**

## Error Handling

### Error Response Format

```json
{
  "error": "Error Type",
  "message": "Descriptive error message",
  "timestamp": "2024-01-15T10:30:00Z",
  "path": "/api/tenants",
  "status": 400
}
```

### Error Scenarios

| Scenario | HTTP Status | Error Code | Message |
|----------|------------|-----------|---------|
| Invalid tenant ID format | 400 | INVALID_TENANT_ID | Tenant ID must be exactly 3 letters |
| Duplicate tenant ID | 409 | TENANT_ALREADY_EXISTS | Tenant with ID 'ABC' already exists |
| Tenant not found | 404 | TENANT_NOT_FOUND | Tenant 'ABC' not found |
| Missing token | 401 | UNAUTHORIZED | Missing or invalid authentication token |
| Invalid token | 401 | UNAUTHORIZED | Invalid token signature |
| Insufficient permissions | 403 | FORBIDDEN | Insufficient permissions for this operation |
| Tenant inactive | 403 | TENANT_INACTIVE | Tenant 'ABC' is inactive |
| Schema creation failed | 500 | SCHEMA_ERROR | Failed to create schema for tenant |
| Database error | 500 | DATABASE_ERROR | Database operation failed |

## Testing Strategy

### Unit Testing

- Test TenantService business logic
- Test SchemaService schema operations
- Test AuditService logging
- Test validation logic
- Test error handling

### Integration Testing

- Test TenantController endpoints
- Test OAuth2 authentication
- Test RBAC enforcement
- Test database operations
- Test schema creation/deletion
- Test audit logging

### Property-Based Testing

- Property 1: Tenant creation idempotency
- Property 2: Schema creation consistency
- Property 3: Tenant retrieval completeness
- Property 4: Tenant isolation
- Property 5: Deletion cleanup
- Property 6: Status consistency
- Property 7: Audit log completeness
- Property 8: Authorization enforcement
- Property 9: Token validation
- Property 10: Inter-service validation

### Test Framework

- **Unit Tests:** JUnit 5
- **Integration Tests:** Spring Boot Test
- **Property-Based Tests:** QuickTheories or Hypothesis
- **Mocking:** Mockito
- **Database Testing:** Testcontainers (PostgreSQL)

### Test Coverage Goals

- Unit tests: 80%+ coverage
- Integration tests: All endpoints covered
- Property tests: All properties verified with 100+ iterations each

