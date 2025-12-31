# Tenant Management Service - Architecture Overview

## System Architecture

The Tenant Management Service is a Spring Boot microservice that provides centralized tenant lifecycle management for the Risk Valuation platform. It integrates with Keycloak for OAuth2 authentication and PostgreSQL for data persistence.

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

## Component Architecture

### 1. REST API Layer (TenantController)

**Responsibility:** Handle HTTP requests and responses

**Key Responsibilities:**
- Receive HTTP requests from clients
- Validate request format and parameters
- Extract authentication information from JWT tokens
- Delegate business logic to service layer
- Return appropriate HTTP responses and status codes
- Handle CORS and security headers

**Key Methods:**
- `createTenant(TenantRequest)` - POST /api/tenants
- `getTenant(String id)` - GET /api/tenants/{id}
- `updateTenant(String id, TenantRequest)` - PUT /api/tenants/{id}
- `deleteTenant(String id)` - DELETE /api/tenants/{id}
- `listTenants(Pageable)` - GET /api/tenants
- `activateTenant(String id)` - POST /api/tenants/{id}/activate
- `deactivateTenant(String id)` - POST /api/tenants/{id}/deactivate

**Security:**
- All endpoints require OAuth2 authentication
- Role-based access control via @PreAuthorize annotations
- TENANT_ADMIN role required for create/update/delete operations
- ADMIN role required for list operations

### 2. Service Layer

#### TenantService

**Responsibility:** Business logic for tenant operations

**Key Responsibilities:**
- Validate tenant data
- Manage tenant lifecycle (create, read, update, delete)
- Coordinate with SchemaService for schema management
- Coordinate with AuditService for audit logging
- Handle error conditions and rollback

**Key Methods:**
- `createTenant(TenantRequest, userId, username)` - Creates tenant and schema
- `getTenant(String tenantId)` - Retrieves tenant metadata
- `updateTenant(String tenantId, TenantRequest, userId, username)` - Updates tenant
- `deleteTenant(String tenantId, userId, username)` - Deletes tenant and schema
- `listTenants(Pageable)` - Lists all tenants with pagination
- `activateTenant(String tenantId, userId, username)` - Activates tenant
- `deactivateTenant(String tenantId, userId, username)` - Deactivates tenant
- `validateTenant(String tenantId)` - Validates tenant exists and is active

**Validation:**
- Tenant ID must be exactly 3 letters
- Tenant ID must be unique
- Tenant name must not be empty
- Tenant must exist before update/delete

#### SchemaService

**Responsibility:** PostgreSQL schema management

**Key Responsibilities:**
- Create PostgreSQL schemas for new tenants
- Drop PostgreSQL schemas when tenants are deleted
- Verify schema existence
- Handle schema operation errors

**Key Methods:**
- `createSchema(String tenantId)` - Creates schema named tenant_<id>
- `dropSchema(String tenantId)` - Drops schema and all data
- `schemaExists(String tenantId)` - Checks if schema exists
- `getSchemaName(String tenantId)` - Returns schema name

**Schema Naming Convention:**
- Format: `tenant_<id>` (lowercase)
- Example: `tenant_abc`, `tenant_xyz`

#### AuditService

**Responsibility:** Audit logging for all operations

**Key Responsibilities:**
- Log all tenant operations (create, update, delete, activate, deactivate)
- Capture user information (ID, username)
- Capture operation details and status
- Support audit log queries and filtering

**Key Methods:**
- `logOperation(tenantId, userId, username, action, resource, status, details)` - Logs operation
- `queryLogs(AuditLogFilter, Pageable)` - Queries audit logs with filtering
- `getLogsByTenant(String tenantId)` - Gets logs for specific tenant
- `getLogsByUser(String userId)` - Gets logs for specific user

**Audit Log Fields:**
- Tenant ID
- User ID and username
- Action (CREATE, UPDATE, DELETE, ACTIVATE, DEACTIVATE)
- Resource (tenant ID)
- Status (SUCCESS, FAILURE)
- Details (additional information)
- Timestamp

### 3. Repository Layer

#### TenantRepository

**Responsibility:** Data access for tenant metadata

**Key Methods:**
- `save(Tenant)` - Saves or updates tenant
- `findById(String id)` - Retrieves tenant by ID
- `delete(Tenant)` - Deletes tenant
- `findAll()` - Retrieves all tenants
- `findAll(Pageable)` - Retrieves tenants with pagination

**Database Table:**
```sql
CREATE TABLE public.tenant (
  tenant_id VARCHAR(3) PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  schema_name VARCHAR(255) NOT NULL,
  is_active BOOLEAN NOT NULL DEFAULT true,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL,
  description TEXT
);
```

#### AuditLogRepository

**Responsibility:** Data access for audit logs

**Key Methods:**
- `save(AuditLog)` - Saves audit log
- `findAll()` - Retrieves all audit logs
- `findAll(Pageable)` - Retrieves audit logs with pagination
- `findByTenantId(String tenantId)` - Finds logs by tenant
- `findByUserId(String userId)` - Finds logs by user

**Database Table:**
```sql
CREATE TABLE public.audit_log (
  id UUID PRIMARY KEY,
  tenant_id VARCHAR(3) NOT NULL,
  user_id VARCHAR(255) NOT NULL,
  username VARCHAR(255) NOT NULL,
  action VARCHAR(50) NOT NULL,
  resource VARCHAR(255) NOT NULL,
  status VARCHAR(50) NOT NULL,
  details TEXT,
  timestamp TIMESTAMP NOT NULL
);
```

## Data Flow

### Tenant Creation Flow

```
1. Client sends POST /api/tenants with TenantRequest
   ↓
2. TenantController receives request
   - Validates authentication (OAuth2 token)
   - Validates authorization (TENANT_ADMIN role)
   ↓
3. TenantService.createTenant() is called
   - Validates tenant data (ID format, uniqueness, name)
   - Calls TenantRepository.save() to store metadata
   - Calls SchemaService.createSchema() to create PostgreSQL schema
   - Calls AuditService.logOperation() to log the operation
   ↓
4. SchemaService.createSchema() executes
   - Generates schema name (tenant_<id>)
   - Executes CREATE SCHEMA SQL command
   - Initializes schema with required tables
   ↓
5. AuditService.logOperation() executes
   - Creates AuditLog entity with operation details
   - Calls AuditLogRepository.save() to store log
   ↓
6. TenantController returns 201 Created with TenantResponse
```

### Tenant Retrieval Flow

```
1. Client sends GET /api/tenants/{id}
   ↓
2. TenantController receives request
   - Validates authentication (OAuth2 token)
   ↓
3. TenantService.getTenant() is called
   - Calls TenantRepository.findById()
   - Validates tenant exists
   - Validates tenant is active
   ↓
4. TenantRepository.findById() executes
   - Queries database for tenant metadata
   - Returns Tenant entity or empty
   ↓
5. TenantController returns 200 OK with TenantResponse
```

### Tenant Deletion Flow

```
1. Client sends DELETE /api/tenants/{id}
   ↓
2. TenantController receives request
   - Validates authentication (OAuth2 token)
   - Validates authorization (TENANT_ADMIN role)
   ↓
3. TenantService.deleteTenant() is called
   - Calls TenantRepository.findById() to verify tenant exists
   - Calls SchemaService.dropSchema() to drop PostgreSQL schema
   - Calls TenantRepository.delete() to remove metadata
   - Calls AuditService.logOperation() to log the operation
   ↓
4. SchemaService.dropSchema() executes
   - Generates schema name (tenant_<id>)
   - Executes DROP SCHEMA ... CASCADE SQL command
   ↓
5. TenantRepository.delete() executes
   - Deletes tenant record from database
   ↓
6. AuditService.logOperation() executes
   - Creates AuditLog entity with operation details
   - Calls AuditLogRepository.save() to store log
   ↓
7. TenantController returns 204 No Content
```

## Security Architecture

### OAuth2 Authentication

The service uses Spring Security OAuth2 Resource Server to validate JWT tokens from Keycloak:

1. Client obtains JWT token from Keycloak
2. Client includes token in Authorization header
3. Service validates token signature using Keycloak's public key
4. Service extracts user information from token claims
5. Service enforces role-based access control

### Role-Based Access Control (RBAC)

Roles are defined in Keycloak and enforced via @PreAuthorize annotations:

- **TENANT_ADMIN**: Can create, update, delete, activate, deactivate tenants
- **ADMIN**: Can list all tenants
- **ANALYST**: Can retrieve tenant information
- **VIEWER**: Can retrieve tenant information (read-only)

### Tenant Isolation

Each tenant has its own PostgreSQL schema:

- Tenant data is completely isolated at the database level
- Queries to one tenant's schema cannot access another tenant's data
- Schema names follow the pattern: `tenant_<id>`

## Error Handling

### Exception Hierarchy

```
Exception
├── TenantServiceException (base exception)
│   ├── TenantNotFoundException
│   ├── TenantAlreadyExistsException
│   ├── InvalidTenantIdException
│   ├── SchemaOperationException
│   └── AuditLoggingException
└── GlobalExceptionHandler (catches and converts to HTTP responses)
```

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

## Performance Considerations

### Database Indexing

- Tenant ID is primary key (indexed)
- Audit log queries are indexed by tenant_id and user_id
- Timestamps are indexed for range queries

### Caching

- Tenant metadata could be cached to reduce database queries
- Cache invalidation on tenant updates
- Consider Redis for distributed caching

### Connection Pooling

- HikariCP connection pool (default in Spring Boot)
- Configurable pool size and timeout
- Connection validation queries

## Deployment Architecture

### Docker Deployment

The service is deployed as a Docker container:

```dockerfile
FROM openjdk:17-slim
COPY target/tenant-management-service.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Docker Compose

Multi-container deployment with PostgreSQL:

```yaml
version: '3.8'
services:
  tenant-service:
    build: .
    ports:
      - "8081:8081"
    environment:
      - SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/tenant_service
      - SPRING_DATASOURCE_USERNAME=postgres
      - SPRING_DATASOURCE_PASSWORD=postgres
    depends_on:
      - postgres
  
  postgres:
    image: postgres:14
    ports:
      - "5432:5432"
    environment:
      - POSTGRES_DB=tenant_service
      - POSTGRES_PASSWORD=postgres
```

### Kubernetes Deployment

For production Kubernetes deployment:

- Deployment with replicas for high availability
- Service for load balancing
- ConfigMap for configuration
- Secret for sensitive data (database credentials, OAuth2 secrets)
- PersistentVolume for database storage

## Integration with Other Services

### Position Management Service

The Position Service calls the Tenant Management Service to:

1. Validate tenant context (X-TENANT-ID header)
2. Retrieve tenant metadata (schema name)
3. Route requests to correct tenant schema

**Integration Points:**
- TenantServiceClient in Position Service
- Inter-service communication using service account credentials
- Retry logic with exponential backoff

### Future Services

Other domain services (Assumption Management, Model Management, Model Execution) will integrate similarly:

1. Call Tenant Service to validate tenant
2. Retrieve schema name for routing
3. Execute queries in tenant-specific schema

## Monitoring and Observability

### Logging

- Application logs to console and file
- Structured logging with tenant context
- Audit logs for all operations

### Metrics

- Request count and latency
- Database query performance
- Schema operation duration
- Error rates

### Health Checks

- Database connectivity check
- Keycloak connectivity check
- Application readiness probe

## Next Steps

- Read [SETUP.md](SETUP.md) for setup instructions
- Read [API.md](API.md) for API documentation
- Read [MIGRATION.md](MIGRATION.md) for migration guide
- Read [TROUBLESHOOTING.md](TROUBLESHOOTING.md) for common issues
