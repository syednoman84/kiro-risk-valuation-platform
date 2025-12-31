# Position Management Service - Keycloak Integration Design

## Overview

This design integrates the Position Management Service with the centralized OAuth2 Keycloak authentication and authorization system. The service will enforce OAuth2 token validation, role-based access control (RBAC), multi-tenant data isolation, and audit logging for all position management operations.

The integration leverages:
- **OAuth2 Resource Server Template**: For consistent token validation and tenant context extraction
- **Inter-Service Communication Library**: For secure service-to-service calls with tenant context propagation
- **Audit Logging Service**: For recording all sensitive operations
- **Multi-Tenant Database Schema**: For physical tenant data separation

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                     React Frontend                              │
│  - User Login via Keycloak                                      │
│  - Role-Based UI Rendering                                      │
│  - Position Management Operations                               │
└────────────────────────────┬────────────────────────────────────┘
                             │
                    HTTP Requests with:
                    - Authorization: Bearer <token>
                    - X-TENANT-ID: <tenant_id>
                             │
                             ▼
        ┌────────────────────────────────────────┐
        │  Position Management Service           │
        │  (OAuth2 Resource Server)              │
        │                                        │
        │  - Token Validation                    │
        │  - Tenant Context Extraction           │
        │  - RBAC Enforcement                    │
        │  - Multi-Tenant Schema Routing         │
        │  - Audit Logging                       │
        │  - Inter-Service Communication         │
        └────────────┬─────────────────┬─────────┘
                     │                 │
                     │ Validate Token  │ Call Other Services
                     │ Get Public Key  │ (with tenant context)
                     │                 │
        ┌────────────▼──────┐  ┌──────▼──────────────┐
        │     Keycloak      │  │ Other Services      │
        │  (OAuth2 Provider)│  │ (Model Mgmt, etc)   │
        └───────────────────┘  └─────────────────────┘
                     │
                     ▼
        ┌────────────────────────────────────────┐
        │   PostgreSQL Database                  │
        │  - tenant_abc schema                   │
        │  - tenant_xyz schema                   │
        │  - audit_logs table                    │
        └────────────────────────────────────────┘
```

### Request Flow

```
1. User Request arrives at Position Service
   ├─ Extract Authorization header (Bearer token)
   ├─ Extract X-TENANT-ID header
   │
2. Token Validation
   ├─ Validate token signature with Keycloak public key
   ├─ Extract claims (user_id, tenant_id, roles)
   ├─ Validate token expiration
   │
3. Tenant Context Validation
   ├─ Validate X-TENANT-ID matches token claim
   ├─ Validate tenant ID format (3 letters)
   ├─ Set TenantContext for database routing
   │
4. RBAC Enforcement
   ├─ Extract user roles from token
   ├─ Check if user has required role for endpoint
   ├─ Return 403 if unauthorized
   │
5. Process Request
   ├─ Route database queries to tenant schema
   ├─ Execute business logic
   ├─ Log operation to audit logs
   │
6. Return Response
   ├─ Include X-TENANT-ID header in response
   ├─ Return appropriate HTTP status
```

## Components and Interfaces

### 1. OAuth2 Resource Server Configuration

**Applied from Template:**
- `OAuth2ResourceServerConfiguration`: Configures Spring Security for OAuth2 token validation
- `JwtAuthenticationConverter`: Extracts claims and converts to Spring Security authorities
- `TenantContextFilter`: Extracts tenant ID and sets TenantContext
- `RoleBasedAccessControlFilter`: Enforces RBAC on endpoints

**Key Configuration:**
```
- Token validation against Keycloak's public key
- Claim extraction: user_id, tenant_id, roles
- Tenant context propagation via ThreadLocal
- RBAC enforcement via @PreAuthorize annotations
```

### 2. Position Management Service Modifications

**New Components:**
- `TenantAwarePositionService`: Extends existing service with tenant filtering
- `AuditLoggingInterceptor`: Logs all position operations
- `InterServicePositionClient`: Calls other services with tenant context

**Modified Components:**
- `PositionController`: Add @PreAuthorize annotations for RBAC
- `PositionService`: Add tenant filtering to all queries
- `PositionRepository`: Add tenant-aware query methods

### 3. Audit Logging Integration

**Audit Events:**
- `POSITION_UPLOADED`: When a position file is uploaded
- `POSITION_UPDATED`: When a position file is updated
- `POSITION_DELETED`: When a position file is deleted
- `POSITION_ACCESSED`: When position data is retrieved
- `AUTHORIZATION_FAILED`: When authorization check fails

**Audit Log Fields:**
- `user_id`: User who performed the operation
- `tenant_id`: Tenant context
- `position_id`: Position file ID
- `operation_type`: Type of operation
- `timestamp`: When the operation occurred
- `details`: Additional context (e.g., old values, new values)

### 4. Multi-Tenant Database Schema

**Schema Routing:**
- Each tenant has a dedicated schema: `tenant_abc`, `tenant_xyz`, etc.
- Position files stored in tenant schema
- Queries automatically routed to correct schema via TenantContext
- Audit logs stored in shared schema with tenant_id filter

**Database Entities:**
- `PositionMetadata`: Position file metadata (in tenant schema)
- `Loan`: Loan records (in tenant schema)
- `PaymentSchedule`: Payment schedules (in tenant schema)
- `RateSchedule`: Rate schedules (in tenant schema)
- `CustomField`: Custom fields (in tenant schema)
- `PositionAuditLog`: Audit logs (in shared schema)

## Data Models

### OAuth2 Token Claims

```json
{
  "sub": "user-uuid",
  "preferred_username": "john.doe",
  "email": "john@example.com",
  "tenant_id": "ABC",
  "roles": ["analyst", "viewer"],
  "iat": 1234567890,
  "exp": 1234571490,
  "iss": "http://localhost:8180/realms/risk-valuation",
  "aud": "position-service"
}
```

### Position Metadata (Tenant Schema)

```
PositionMetadata {
  id: UUID
  name: string
  positionDate: LocalDate
  uploadStatus: UploadStatus (IN_PROGRESS, COMPLETED, PARTIAL_ERROR, FAILED)
  uploadedBy: string (user_id)
  uploadedAt: LocalDateTime
  totalLoans: int
  successfulLoans: int
  failedLoans: int
  createdAt: LocalDateTime
  updatedAt: LocalDateTime
}
```

### Audit Log (Shared Schema)

```
PositionAuditLog {
  id: UUID
  tenantId: string
  userId: string
  positionId: UUID
  operationType: string (UPLOAD, UPDATE, DELETE, ACCESS)
  details: JSON
  timestamp: LocalDateTime
}
```

## Correctness Properties

A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.

### Correctness Properties

Property 1: Unauthenticated Request Rejection
*For any* protected endpoint, if a request arrives without an Authorization header, the system SHALL reject it with 401 Unauthorized status.
**Validates: Requirements 1.1**

Property 2: Invalid Token Rejection
*For any* request with an invalid OAuth2 token, the system SHALL reject it with 401 Unauthorized status.
**Validates: Requirements 1.2**

Property 3: Expired Token Rejection
*For any* request with an expired OAuth2 token, the system SHALL reject it with 401 Unauthorized status.
**Validates: Requirements 1.3**

Property 4: Valid Token Claim Extraction
*For any* valid OAuth2 token, when a request is processed, the system SHALL extract user identity and tenant context from token claims.
**Validates: Requirements 1.4**

Property 5: Viewer Role Upload Rejection
*For any* user with viewer role, when they attempt to upload a position file, the system SHALL reject the request with 403 Forbidden status.
**Validates: Requirements 2.1**

Property 6: Analyst Role Upload Permission
*For any* user with analyst role, when they attempt to upload a position file, the system SHALL allow the request.
**Validates: Requirements 2.2**

Property 7: Admin Role Upload Permission
*For any* user with admin role, when they attempt to upload a position file, the system SHALL allow the request.
**Validates: Requirements 2.3**

Property 8: Viewer Role Retrieval Permission
*For any* user with viewer role, when they attempt to retrieve position data, the system SHALL allow the request.
**Validates: Requirements 2.4**

Property 9: Viewer Role Delete Rejection
*For any* user with viewer role, when they attempt to delete a position file, the system SHALL reject the request with 403 Forbidden status.
**Validates: Requirements 2.5**

Property 10: Tenant Isolation - Same Tenant Access
*For any* user from tenant ABC, when they request position data, the system SHALL only return positions belonging to tenant ABC.
**Validates: Requirements 3.1**

Property 11: Tenant Isolation - Cross-Tenant Access Rejection
*For any* user from tenant ABC, when they attempt to access a position from tenant XYZ, the system SHALL reject the request with 403 Forbidden status.
**Validates: Requirements 3.2**

Property 12: Position Tenant Association
*For any* position file uploaded by a user, the system SHALL automatically associate it with the user's tenant.
**Validates: Requirements 3.3**

Property 13: Query Tenant Filtering
*For any* query for positions, the system SHALL filter results by tenant ID from X-TENANT-ID header.
**Validates: Requirements 3.4**

Property 14: Audit Log Creation on Upload
*For any* position file upload, the system SHALL create an audit log entry with user ID, tenant ID, position ID, and timestamp.
**Validates: Requirements 4.1**

Property 15: Audit Log Creation on Update
*For any* position file update, the system SHALL create an audit log entry with change details.
**Validates: Requirements 4.2**

Property 16: Audit Log Creation on Delete
*For any* position file deletion, the system SHALL create an audit log entry with deletion details.
**Validates: Requirements 4.3**

Property 17: Audit Log Completeness
*For any* audit log entry, it SHALL include user ID, tenant ID, operation type, and timestamp.
**Validates: Requirements 4.4**

Property 18: Audit Log Tenant Filtering
*For any* audit log query, the system SHALL support filtering by tenant ID.
**Validates: Requirements 4.5**

Property 19: Inter-Service X-TENANT-ID Header Propagation
*For any* inter-service call made by Position Management Service, the system SHALL include the X-TENANT-ID header in the request.
**Validates: Requirements 5.1**

Property 20: Inter-Service Authorization Header Propagation
*For any* inter-service call made by Position Management Service, the system SHALL include the OAuth2 token in the Authorization header.
**Validates: Requirements 5.2**

Property 21: Inter-Service Retry Logic
*For any* failed inter-service call, the system SHALL implement retry logic with exponential backoff.
**Validates: Requirements 5.3**

Property 22: Inter-Service Response Propagation
*For any* successful inter-service call, the system SHALL propagate the response to the original caller.
**Validates: Requirements 5.4**

Property 23: OAuth2 Configuration Application
*When* the Position Management Service starts, the system SHALL apply the OAuth2 resource server configuration.
**Validates: Requirements 6.1**

Property 24: Token Validation Against Keycloak
*When* the Position Management Service starts, the system SHALL validate tokens against Keycloak's public key.
**Validates: Requirements 6.2**

Property 25: Tenant Context Extraction on Startup
*When* the Position Management Service starts, the system SHALL extract tenant context from token claims.
**Validates: Requirements 6.3**

Property 26: RBAC Enforcement on Startup
*When* the Position Management Service starts, the system SHALL enforce RBAC on protected endpoints.
**Validates: Requirements 6.4**

Property 27: Token Validation Error Handling
*For any* failed token validation, the system SHALL return 401 Unauthorized with error details.
**Validates: Requirements 7.1**

Property 28: Authorization Error Handling
*For any* failed authorization check, the system SHALL return 403 Forbidden with error details.
**Validates: Requirements 7.2**

Property 29: Missing Tenant Context Error Handling
*For any* request with missing tenant context, the system SHALL return 400 Bad Request with error details.
**Validates: Requirements 7.3**

Property 30: Internal Error Handling
*For any* internal error, the system SHALL return 500 Internal Server Error with error details.
**Validates: Requirements 7.4**

Property 31: Multi-Tenant Schema Storage
*For any* position file uploaded, the system SHALL store it in the tenant's schema.
**Validates: Requirements 8.1**

Property 32: Multi-Tenant Schema Querying
*For any* query for positions, the system SHALL only query the tenant's schema.
**Validates: Requirements 8.2**

Property 33: Tenant ABC Schema Routing
*For any* user from tenant ABC, when they query positions, the system SHALL only access tenant_abc schema.
**Validates: Requirements 8.3**

Property 34: Tenant XYZ Schema Routing
*For any* user from tenant XYZ, when they query positions, the system SHALL only access tenant_xyz schema.
**Validates: Requirements 8.4**

Property 35: Tenant Context Validation
*For any* request with X-TENANT-ID header, the system SHALL validate it matches the tenant_id claim in the OAuth2 token.
**Validates: Requirements 9.1**

Property 36: Tenant Mismatch Rejection
*For any* request with mismatched tenant IDs, the system SHALL reject the request with 403 Forbidden status.
**Validates: Requirements 9.2**

Property 37: Tenant ID Format Validation
*For any* request with invalid tenant ID format, the system SHALL reject the request with 400 Bad Request status.
**Validates: Requirements 9.3**

Property 38: Missing Tenant Context Rejection
*For any* request with missing tenant context, the system SHALL reject the request with 400 Bad Request status.
**Validates: Requirements 9.4**

Property 39: Frontend Role Extraction
*When* the React frontend loads, the system SHALL extract user roles from the access token.
**Validates: Requirements 10.1**

Property 40: Role-Based UI Rendering
*For any* position management UI, the system SHALL conditionally show upload/edit/delete buttons based on user roles.
**Validates: Requirements 10.2**

Property 41: UI Element Disabling for Unauthorized Users
*For any* user lacking permission for an action, the system SHALL disable the UI element or show an appropriate message.
**Validates: Requirements 10.3**

Property 42: UI Update on Role Change
*For any* role change, the system SHALL update the UI to reflect new permissions without requiring page reload.
**Validates: Requirements 10.4**

Property 43: Inter-Service Communication Library Usage
*For any* inter-service call, the system SHALL use the inter-service communication library.
**Validates: Requirements 11.1**

Property 44: Service Token Acquisition
*For any* inter-service call, the system SHALL obtain a service token using client credentials flow.
**Validates: Requirements 11.2**

Property 45: Inter-Service Tenant Context Propagation
*For any* inter-service call, the system SHALL include the X-TENANT-ID header for tenant context propagation.
**Validates: Requirements 11.3**

Property 46: Inter-Service Retry with Exponential Backoff
*For any* failed inter-service call, the system SHALL retry with exponential backoff.
**Validates: Requirements 11.4**

Property 47: Login Event Audit Logging
*For any* user login and service access, the system SHALL log the login event with user ID and tenant ID.
**Validates: Requirements 12.1**

Property 48: Sensitive Operation Audit Logging
*For any* sensitive operation, the system SHALL log the operation with user ID, role, and tenant ID.
**Validates: Requirements 12.2**

Property 49: Failed Authorization Audit Logging
*For any* failed authorization attempt, the system SHALL log the attempt with user ID and reason.
**Validates: Requirements 12.3**

Property 50: Audit Log Filtering
*For any* audit log query, the system SHALL support filtering by user ID, tenant ID, and date range.
**Validates: Requirements 12.4**

## Error Handling

### Authentication Errors

| Error | HTTP Status | Response | Action |
|-------|------------|----------|--------|
| Missing Authorization header | 401 | `{"error": "Unauthorized", "message": "Missing authentication token"}` | Redirect to login |
| Invalid token signature | 401 | `{"error": "Unauthorized", "message": "Invalid token"}` | Redirect to login |
| Expired access token | 401 | `{"error": "Unauthorized", "message": "Token expired"}` | Attempt refresh, redirect if refresh fails |
| Invalid tenant context | 400 | `{"error": "Bad Request", "message": "Invalid tenant context"}` | Show error message |

### Authorization Errors

| Error | HTTP Status | Response | Action |
|-------|------------|----------|--------|
| Missing required role | 403 | `{"error": "Forbidden", "message": "Insufficient permissions"}` | Show error message |
| Tenant mismatch | 403 | `{"error": "Forbidden", "message": "Tenant mismatch"}` | Show error message |
| Position in use | 409 | `{"error": "Conflict", "message": "Position is in use"}` | Show error message |

## Testing Strategy

### Unit Testing

- Token validation with valid, invalid, and expired tokens
- Tenant context extraction and validation
- RBAC enforcement with various role combinations
- Audit log creation and filtering
- Error handling for all error scenarios

### Property-Based Testing

- Token validation consistency across all endpoints
- Tenant isolation across multiple tenants
- RBAC enforcement across all roles
- Audit log completeness and filtering
- Multi-tenant schema routing

### Integration Testing

- End-to-end position upload with authentication
- Position retrieval with tenant isolation
- Position update with audit logging
- Position deletion with audit logging
- Inter-service communication with tenant context
- Role-based UI rendering in React frontend

### Test Configuration

- Property-based tests should run minimum 100 iterations
- Use realistic token expiration times
- Test with multiple tenants and roles
- Simulate network failures for inter-service calls
- Test concurrent requests from multiple tenants

</content>
</invoke>