# Risk Valuation Platform - Architecture Overview

## System Architecture

The Risk Valuation Platform is a microservices-based system designed for financial risk valuation and analysis. It uses a distributed architecture with independent services communicating via REST APIs and OAuth2 authentication.

### High-Level Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           External Clients                                  │
│                    (Web UI, Mobile Apps, API Clients)                       │
└────────────────────────────────┬────────────────────────────────────────────┘
                                 │
                    ┌────────────┴────────────┐
                    ↓                         ↓
        ┌──────────────────────┐  ┌──────────────────────┐
        │   API Gateway        │  │   Load Balancer      │
        │   (Optional)         │  │   (Optional)         │
        └──────────┬───────────┘  └──────────┬───────────┘
                   │                         │
        ┌──────────┴─────────────────────────┴──────────┐
        │                                               │
        ↓                                               ↓
┌──────────────────────────────────────────────────────────────────────────┐
│                    Identity & Access Management                          │
│                                                                          │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │                      Keycloak Server                              │ │
│  │                  (OAuth2 Identity Provider)                       │ │
│  │                                                                  │ │
│  │  - User Authentication                                          │ │
│  │  - Token Generation & Validation                                │ │
│  │  - Role Management (TENANT_ADMIN, ADMIN, ANALYST, VIEWER)       │ │
│  │  - Realm Configuration                                          │ │
│  │  - Client Credentials Management                                │ │
│  └────────────────────────────────────────────────────────────────────┘ │
│                                                                          │
└──────────────────────────────────────────────────────────────────────────┘
                                 │
        ┌────────────────────────┼────────────────────────┐
        │                        │                        │
        ↓                        ↓                        ↓
┌──────────────────┐  ┌──────────────────┐  ┌──────────────────┐
│ Tenant Service   │  │ Position Service │  │ Audit Service    │
│ (Port 8081)      │  │ (Port 8080)      │  │ (Port 8082)      │
│                  │  │                  │  │                  │
│ Manages:         │  │ Manages:         │  │ Manages:         │
│ - Tenants        │  │ - Positions      │  │ - Audit Logs     │
│ - Schemas        │  │ - Files          │  │ - Operations     │
│ - Isolation      │  │ - Validation     │  │ - Compliance     │
│ - Activation     │  │ - Parsing        │  │                  │
└────────┬─────────┘  └────────┬─────────┘  └────────┬─────────┘
         │                     │                     │
         │ Calls for tenant    │ Calls for audit     │
         │ validation          │ logging             │
         │                     │                     │
         └─────────────────────┼─────────────────────┘
                               │
        ┌──────────────────────┼──────────────────────┐
        │                      │                      │
        ↓                      ↓                      ↓
┌──────────────────┐  ┌──────────────────┐  ┌──────────────────┐
│ Tenant DB        │  │ Position DB      │  │ Audit DB         │
│ (PostgreSQL)     │  │ (PostgreSQL)     │  │ (PostgreSQL)     │
│ Port: 5435       │  │ Port: 5432       │  │ Port: 5434       │
│                  │  │                  │  │                  │
│ Schemas:         │  │ Schemas:         │  │ Schemas:         │
│ - public         │  │ - public         │  │ - public         │
│ - tenant_abc     │  │ - position data  │  │ - audit_logs     │
│ - tenant_xyz     │  │ - metadata       │  │ - events         │
│ - ...            │  │                  │  │                  │
└──────────────────┘  └──────────────────┘  └──────────────────┘
```

## Service Architecture

### 1. Tenant Management Service

**Purpose:** Centralized tenant lifecycle management

**Responsibilities:**
- Create, retrieve, update, and delete tenants
- Manage PostgreSQL schemas for tenant isolation
- Validate tenant context for other services
- Maintain tenant metadata and status
- Audit all tenant operations

**Key Components:**
- REST API Layer (TenantController)
- Service Layer (TenantService, SchemaService, AuditService)
- Repository Layer (TenantRepository, AuditLogRepository)
- Database Layer (PostgreSQL)

**Database Schema:**
```
public.tenant
├── tenant_id (PK)
├── name
├── schema_name
├── is_active
├── created_at
├── updated_at
└── description

public.audit_log
├── id (PK)
├── tenant_id (FK)
├── user_id
├── username
├── action
├── resource
├── status
├── details
└── timestamp
```

**Tenant Schemas:**
```
tenant_abc
├── (inherited from template)
└── (tenant-specific data)

tenant_xyz
├── (inherited from template)
└── (tenant-specific data)
```

**API Endpoints:**
- `POST /api/tenants` - Create tenant
- `GET /api/tenants/{id}` - Get tenant
- `PUT /api/tenants/{id}` - Update tenant
- `DELETE /api/tenants/{id}` - Delete tenant
- `GET /api/tenants` - List tenants
- `POST /api/tenants/{id}/activate` - Activate tenant
- `POST /api/tenants/{id}/deactivate` - Deactivate tenant

### 2. Position Management Service

**Purpose:** Manage loan position files and data

**Responsibilities:**
- Upload and validate position files
- Parse and store loan data
- Retrieve position information
- Track position usage in model executions
- Validate tenant context via Tenant Service
- Route requests to correct tenant schema

**Key Components:**
- REST API Layer (PositionController)
- Service Layer (PositionService, ParsingService, ValidationService)
- Repository Layer (PositionRepository, LoanRepository)
- Storage Layer (FileStorageBackend)
- Database Layer (PostgreSQL)

**Integration with Tenant Service:**
- Calls Tenant Service to validate tenant ID
- Retrieves schema name for data routing
- Propagates tenant context in requests
- Handles tenant validation errors

**Database Schema (per tenant):**
```
tenant_abc.position
├── id (PK)
├── tenant_id
├── file_name
├── file_size
├── upload_date
└── status

tenant_abc.loan
├── id (PK)
├── position_id (FK)
├── loan_data
└── metadata
```

**API Endpoints:**
- `POST /api/positions/upload` - Upload position file
- `GET /api/positions/{id}` - Get position
- `GET /api/positions` - List positions
- `DELETE /api/positions/{id}` - Delete position
- `GET /api/loans` - List loans

### 3. Audit Logging Service

**Purpose:** Centralized audit trail for compliance and monitoring

**Responsibilities:**
- Log all operations from all services
- Provide audit log queries and filtering
- Support compliance reporting
- Track user actions and changes

**Key Components:**
- REST API Layer (AuditLogController)
- Service Layer (AuditLoggingService)
- Repository Layer (AuditLogRepository)
- Database Layer (PostgreSQL)

**Database Schema:**
```
public.audit_log
├── id (PK)
├── tenant_id
├── user_id
├── username
├── action
├── resource
├── status
├── details
└── timestamp
```

**API Endpoints:**
- `POST /api/audit-logs` - Create audit log
- `GET /api/audit-logs` - Query audit logs
- `GET /api/audit-logs/tenant/{tenantId}` - Get logs by tenant
- `GET /api/audit-logs/user/{userId}` - Get logs by user

## Data Flow

### Tenant Creation Flow

```
1. Client → Keycloak: Request OAuth2 token
2. Keycloak → Client: Return access token
3. Client → Tenant Service: POST /api/tenants (with token)
4. Tenant Service → Keycloak: Validate token
5. Keycloak → Tenant Service: Token valid, extract user info
6. Tenant Service → TenantRepository: Save tenant metadata
7. TenantRepository → Tenant DB: INSERT into public.tenant
8. Tenant Service → SchemaService: Create schema
9. SchemaService → Tenant DB: CREATE SCHEMA tenant_abc
10. Tenant Service → AuditService: Log operation
11. AuditService → Tenant DB: INSERT into public.audit_log
12. Tenant Service → Client: Return 201 Created with tenant data
```

### Position Upload Flow

```
1. Client → Keycloak: Request OAuth2 token
2. Keycloak → Client: Return access token
3. Client → Position Service: POST /api/positions/upload (with token, tenant_id)
4. Position Service → Keycloak: Validate token
5. Keycloak → Position Service: Token valid, extract user info
6. Position Service → Tenant Service: GET /api/tenants/{tenant_id}
7. Tenant Service → Tenant DB: SELECT from public.tenant
8. Tenant Service → Position Service: Return tenant data (schema_name)
9. Position Service → Storage: Save file
10. Position Service → Position DB: INSERT into tenant_abc.position
11. Position Service → Audit Service: POST /api/audit-logs
12. Audit Service → Audit DB: INSERT into public.audit_log
13. Position Service → Client: Return 201 Created with position data
```

### Tenant Isolation

```
Tenant ABC Request:
1. Client provides X-TENANT-ID: ABC
2. Position Service validates tenant via Tenant Service
3. Tenant Service returns schema_name: tenant_abc
4. Position Service routes query to tenant_abc schema
5. Query executes in tenant_abc schema only
6. Results returned to client

Tenant XYZ Request:
1. Client provides X-TENANT-ID: XYZ
2. Position Service validates tenant via Tenant Service
3. Tenant Service returns schema_name: tenant_xyz
4. Position Service routes query to tenant_xyz schema
5. Query executes in tenant_xyz schema only
6. Results returned to client

Result: Complete data isolation between tenants
```

## Security Architecture

### Authentication Flow

```
1. User/Service → Keycloak: POST /token (credentials)
2. Keycloak: Validate credentials
3. Keycloak → User/Service: Return JWT token
4. User/Service → Service: Include token in Authorization header
5. Service → Keycloak: Validate token signature
6. Keycloak → Service: Token valid, return claims
7. Service: Extract user info and roles from token
8. Service: Enforce RBAC based on roles
9. Service: Process request or return 403 Forbidden
```

### Authorization Model

**Roles:**
- `TENANT_ADMIN` - Can create, update, delete tenants
- `ADMIN` - Can list all tenants and manage system
- `ANALYST` - Can retrieve tenant and position data
- `VIEWER` - Can view data (read-only)

**Enforcement:**
- All endpoints require valid OAuth2 token
- Role-based access control via @PreAuthorize annotations
- Tenant context validation for multi-tenant operations
- Service-to-service authentication via client credentials

### Tenant Isolation

**Database Level:**
- Each tenant has its own PostgreSQL schema
- Queries are scoped to tenant schema
- No cross-tenant data access possible

**Application Level:**
- Tenant context extracted from request headers
- Tenant validation via Tenant Service
- Schema name used for query routing
- Audit logs track all access

## Deployment Architecture

### Docker Compose Deployment

```
docker-compose.yml
├── keycloak-db (PostgreSQL)
├── keycloak (OAuth2 Server)
├── tenant-management-db (PostgreSQL)
├── tenant-management-service (Spring Boot)
├── position-service-db (PostgreSQL)
├── position-service (Spring Boot)
├── audit-logging-db (PostgreSQL)
└── audit-logging-service (Spring Boot)
```

**Network:**
- All services connected via `platform-network` bridge
- Services communicate using container names
- Ports exposed for external access

**Volumes:**
- Database volumes for data persistence
- Application logs volumes

### Kubernetes Deployment (Future)

```
Namespace: risk-valuation
├── Deployments
│   ├── keycloak
│   ├── tenant-management-service
│   ├── position-service
│   └── audit-logging-service
├── Services
│   ├── keycloak-service
│   ├── tenant-service
│   ├── position-service
│   └── audit-service
├── StatefulSets
│   ├── keycloak-db
│   ├── tenant-db
│   ├── position-db
│   └── audit-db
├── ConfigMaps
│   └── application-config
└── Secrets
    ├── database-credentials
    ├── oauth2-credentials
    └── tls-certificates
```

## Integration Points

### Service-to-Service Communication

**Position Service → Tenant Service:**
- Endpoint: `http://tenant-management-service:8081/api/tenants/{id}`
- Method: GET
- Purpose: Validate tenant and retrieve schema name
- Authentication: OAuth2 service account credentials
- Retry: Exponential backoff on failure

**Position Service → Audit Service:**
- Endpoint: `http://audit-logging-service:8082/api/audit-logs`
- Method: POST
- Purpose: Log position operations
- Authentication: OAuth2 service account credentials
- Async: Non-blocking audit logging

### External Integrations (Future)

**AWS S3 Integration:**
- Position files stored in S3 buckets
- Tenant-specific bucket prefixes
- Signed URLs for secure access

**Message Queue Integration:**
- RabbitMQ or Kafka for async processing
- Position upload queue
- Audit log streaming

## Performance Considerations

### Database Optimization

- Indexes on frequently queried columns
- Connection pooling (HikariCP)
- Query optimization and caching
- Schema-per-tenant for isolation

### Caching Strategy

- Tenant metadata caching (Redis)
- Cache invalidation on updates
- Distributed caching for multi-instance deployments

### Scalability

- Stateless services for horizontal scaling
- Load balancing across service instances
- Database read replicas for read-heavy workloads
- Async processing for long-running operations

## Monitoring and Observability

### Logging

- Structured logging with tenant context
- Centralized log aggregation (ELK stack)
- Audit logs for compliance
- Application logs for debugging

### Metrics

- Request count and latency
- Database query performance
- Error rates and types
- Service health checks

### Tracing

- Distributed tracing (Jaeger)
- Request correlation IDs
- Service call tracing
- Performance bottleneck identification

## Disaster Recovery

### Backup Strategy

- Daily database backups
- Backup retention: 30 days
- Backup testing and validation
- Off-site backup storage

### Recovery Procedures

- RTO (Recovery Time Objective): 1 hour
- RPO (Recovery Point Objective): 1 hour
- Automated failover for databases
- Service restart procedures

## Next Steps

1. Review [Tenant Management Service Architecture](services/tenant-management-service/docs/ARCHITECTURE.md)
2. Review [Position Management Service Documentation](services/position-management-service/README.md)
3. Review [Docker Compose Setup](DOCKER_COMPOSE_SETUP.md)
4. Review [Quick Start Guide](QUICK_START.md)
5. Review [End-to-End Testing Guide](END_TO_END_TESTING_GUIDE.md)

## References

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [Spring Security OAuth2](https://spring.io/projects/spring-security-oauth2-resource-server)
- [Keycloak Documentation](https://www.keycloak.org/documentation)
- [PostgreSQL Documentation](https://www.postgresql.org/docs/)
- [Docker Documentation](https://docs.docker.com/)
- [Kubernetes Documentation](https://kubernetes.io/docs/)
