# OAuth2 Keycloak Integration - Design Document

## Overview

This design establishes a comprehensive OAuth2 authentication and authorization system using Keycloak as the centralized identity provider for the Risk Valuation Platform. The system supports three authentication flows:

1. **User Authentication (Authorization Code Flow)**: React frontend users log in via Keycloak
2. **Service-to-Service Authentication (Client Credentials Flow)**: Microservices authenticate with each other
3. **Token Validation (Resource Server)**: All microservices validate tokens and enforce RBAC

The design ensures:
- Multi-tenant data isolation via tenant context in token claims
- Explicit tenant routing via X-TENANT-ID headers
- Role-based access control (RBAC) for authorization
- Audit logging for compliance
- Seamless token refresh and expiration handling

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                     React Frontend (OAuth2 Client)              │
│  - User Login (Authorization Code Flow)                         │
│  - Token Management (Access + Refresh)                          │
│  - X-TENANT-ID Header Propagation                               │
│  - Role-Based UI Rendering                                      │
└────────────────────────────┬────────────────────────────────────┘
                             │
                    HTTP Requests with:
                    - Authorization: Bearer <token>
                    - X-TENANT-ID: <tenant_id>
                             │
        ┌────────────────────┼────────────────────┐
        │                    │                    │
        ▼                    ▼                    ▼
┌──────────────────┐ ┌──────────────────┐ ┌──────────────────┐
│  Position Mgmt   │ │ Assumption Mgmt  │ │  Model Mgmt      │
│  Service         │ │  Service         │ │  Service         │
│ (Resource Server)│ │ (Resource Server)│ │ (Resource Server)│
│                  │ │                  │ │                  │
│ - Validate Token │ │ - Validate Token │ │ - Validate Token │
│ - Extract Tenant │ │ - Extract Tenant │ │ - Extract Tenant │
│ - Enforce RBAC   │ │ - Enforce RBAC   │ │ - Enforce RBAC   │
│ - Route to Schema│ │ - Route to Schema│ │ - Route to Schema│
└────────┬─────────┘ └────────┬─────────┘ └────────┬─────────┘
         │                    │                    │
         │ Service-to-Service │                    │
         │ Calls (Client      │                    │
         │ Credentials Flow)  │                    │
         └────────┬───────────┴────────────────────┘
                  │
                  ▼
        ┌─────────────────────┐
        │     Keycloak        │
        │  (OAuth2 Provider)  │
        │                     │
        │ - User Management   │
        │ - Role Management   │
        │ - Token Issuance    │
        │ - Token Validation  │
        │ - Audit Logging     │
        └─────────────────────┘
                  │
                  ▼
        ┌─────────────────────┐
        │   PostgreSQL DB     │
        │  (Keycloak Backend) │
        └─────────────────────┘
```

### Authentication Flows

#### 1. User Login Flow (Authorization Code Flow)

```
User → React Frontend → Keycloak Login → User Credentials
                            ↓
                    Keycloak Validates
                            ↓
                    Issues Authorization Code
                            ↓
React Frontend exchanges code for tokens (Access + Refresh)
                            ↓
Frontend stores tokens securely
                            ↓
Frontend redirects to dashboard
```

#### 2. Service-to-Service Flow (Client Credentials Flow)

```
Service A needs to call Service B
                ↓
Service A requests token from Keycloak
(using client_id + client_secret)
                ↓
Keycloak validates credentials
                ↓
Keycloak issues access token with service claims
                ↓
Service A calls Service B with token
                ↓
Service B validates token with Keycloak
                ↓
Service B processes request with tenant context
```

#### 3. Token Validation Flow (Resource Server)

```
Request arrives at microservice
                ↓
Extract Authorization header (Bearer token)
                ↓
Validate token signature with Keycloak public key
                ↓
Extract claims (user_id, tenant_id, roles)
                ↓
Extract X-TENANT-ID header
                ↓
Validate tenant_id matches token claim
                ↓
Check user roles against endpoint requirements
                ↓
If valid: Set TenantContext, process request
If invalid: Return 401/403 error
```

## Components and Interfaces

### 1. Keycloak Server

**Deployment:**
- Docker container with PostgreSQL backend
- Accessible at http://localhost:8180
- Admin console at http://localhost:8180/admin

**Configuration:**
- Realm: "risk-valuation"
- Clients:
  - `position-service` (service account)
  - `assumption-service` (service account)
  - `model-management-service` (service account)
  - `model-execution-service` (service account)
  - `risk-valuation-frontend` (public client for React)

**Roles:**
- `admin`: Full platform access, user management
- `analyst`: Can create and run models
- `viewer`: Read-only access to results

**Token Claims:**
- `sub`: User ID
- `preferred_username`: Username
- `email`: User email
- `tenant_id`: Tenant identifier (3-letter string)
- `roles`: Array of assigned roles
- `service_name`: (For service accounts only)

### 2. Spring Security OAuth2 Resource Server Configuration

**Components:**
- `OAuth2ResourceServerConfiguration`: Configures token validation
- `JwtAuthenticationConverter`: Extracts claims and converts to Spring Security authorities
- `TenantContextFilter`: Extracts tenant ID and sets TenantContext
- `RoleBasedAccessControl`: Enforces RBAC on endpoints

**Interfaces:**

```java
// Token validation
public interface OAuth2TokenValidator {
    boolean validateToken(String token);
    Claims extractClaims(String token);
}

// Tenant context extraction
public interface TenantContextProvider {
    String getTenantId();
    void setTenantId(String tenantId);
}

// RBAC enforcement
public interface RoleBasedAccessControl {
    boolean hasRole(String role);
    boolean hasAnyRole(String... roles);
    void enforceRole(String role);
}
```

### 3. React Frontend Authentication Service

**Components:**
- `AuthService`: Handles OAuth2 flows and token management
- `TokenManager`: Stores and refreshes tokens
- `HttpClient`: Automatically includes auth headers
- `ProtectedRoute`: Guards routes based on authentication
- `RoleBasedComponent`: Conditionally renders based on roles

**Interfaces:**

```typescript
// Authentication service
interface AuthService {
  login(): Promise<void>;
  logout(): Promise<void>;
  refreshToken(): Promise<string>;
  getAccessToken(): string;
  getTenantId(): string;
  getUserRoles(): string[];
  isAuthenticated(): boolean;
}

// HTTP client
interface AuthenticatedHttpClient {
  get<T>(url: string): Promise<T>;
  post<T>(url: string, data: any): Promise<T>;
  put<T>(url: string, data: any): Promise<T>;
  delete<T>(url: string): Promise<T>;
}

// Role checking
interface RoleChecker {
  hasRole(role: string): boolean;
  hasAnyRole(...roles: string[]): boolean;
  canExecuteModel(): boolean;
  canManageUsers(): boolean;
}
```

### 4. Inter-Service Communication Library

**Components:**
- `ServiceAuthClient`: Obtains service tokens from Keycloak
- `ServiceHttpClient`: Makes authenticated calls to other services
- `TenantContextPropagator`: Propagates tenant context across services

**Interfaces:**

```java
// Service authentication
public interface ServiceAuthClient {
    String getServiceToken(String clientId, String clientSecret);
    void refreshServiceToken();
}

// Inter-service calls
public interface ServiceHttpClient {
    <T> T callService(String serviceName, String endpoint, 
                      String tenantId, Class<T> responseType);
    <T> T callService(String serviceName, String endpoint, 
                      String tenantId, Object requestBody, 
                      Class<T> responseType);
}
```

## Data Models

### Keycloak User Model

```
User {
  id: UUID
  username: string (unique)
  email: string (unique)
  firstName: string
  lastName: string
  enabled: boolean
  emailVerified: boolean
  createdTimestamp: long
  attributes: {
    tenant_id: string (3-letter code)
  }
  roles: Role[]
}
```

### Keycloak Role Model

```
Role {
  id: UUID
  name: string (admin, analyst, viewer)
  description: string
  composite: boolean
  permissions: Permission[]
}
```

### OAuth2 Token Claims

```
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

### Service Account Token Claims

```
{
  "sub": "service-account-position-service",
  "service_name": "position-service",
  "client_id": "position-service",
  "iat": 1234567890,
  "exp": 1234571490,
  "iss": "http://localhost:8180/realms/risk-valuation",
  "aud": "position-service"
}
```

## Correctness Properties

A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.


### Correctness Properties

Property 1: Token Validation Consistency
*For any* valid OAuth2 token issued by Keycloak, when a microservice validates it against Keycloak's public key, the validation SHALL succeed and extract all expected claims (tenant_id, roles, user_id).
**Validates: Requirements 3.1, 3.2**

Property 2: Tenant Context Isolation
*For any* authenticated request with tenant ID "ABC", all database queries executed during that request SHALL only access data in the "tenant_abc" schema, regardless of other concurrent requests with different tenant IDs.
**Validates: Requirements 4.4**

Property 3: X-TENANT-ID Header Propagation
*For any* authenticated request, if the OAuth2 token contains a tenant_id claim, then the X-TENANT-ID header SHALL be automatically added to the request and propagated to all downstream service calls.
**Validates: Requirements 4.3, 5.4, 9.2**

Property 4: Role-Based Access Control Enforcement
*For any* protected endpoint that requires a specific role, if a user lacks that role, the request SHALL be rejected with 403 Forbidden status, regardless of valid authentication.
**Validates: Requirements 15.1, 15.2, 15.3**

Property 5: Token Expiration Handling
*For any* expired OAuth2 token, when a microservice attempts to validate it, the validation SHALL fail and the request SHALL be rejected with 401 Unauthorized status.
**Validates: Requirements 3.4**

Property 6: Service Account Token Uniqueness
*For any* two different service accounts created in Keycloak, their client_id and client_secret values SHALL be unique and not collide.
**Validates: Requirements 2.1, 7.1**

Property 7: Token Claims Consistency
*For any* user with assigned roles, when a token is issued, the token claims SHALL include all assigned roles in the "roles" array, and the roles SHALL match the roles assigned in Keycloak.
**Validates: Requirements 14.2, 14.3**

Property 8: Tenant ID Format Validation
*For any* request with an X-TENANT-ID header, if the tenant ID does not match the format of exactly 3 letters, the request SHALL be rejected with 400 Bad Request status.
**Validates: Requirements 4.2, 4.5**

Property 9: Service-to-Service Token Acquisition
*For any* service account with valid client_id and client_secret, when the service requests a token using client credentials flow, Keycloak SHALL issue a valid access token that can be used to authenticate subsequent requests.
**Validates: Requirements 5.1, 5.2**

Property 10: Token Refresh Success
*For any* valid refresh token, when a client attempts to refresh an expired access token, Keycloak SHALL issue a new valid access token with the same claims as the original token.
**Validates: Requirements 9.4, 9.5, 10.1**

Property 11: User Deactivation Enforcement
*For any* deactivated user, when they attempt to log in or use an existing token, the system SHALL reject the authentication and prevent access to protected resources.
**Validates: Requirements 13.5**

Property 12: Audit Log Completeness
*For any* sensitive operation (login, role assignment, user deactivation), the system SHALL create an audit log entry containing user ID, tenant ID, operation type, timestamp, and outcome.
**Validates: Requirements 17.1, 17.2, 17.3, 17.5**

Property 13: Frontend Token Storage Security
*For any* access token stored by the React frontend, it SHALL be stored in httpOnly cookies or secure storage, not in localStorage or sessionStorage where JavaScript can access it.
**Validates: Requirements 8.4**

Property 14: Tenant Context Extraction Consistency
*For any* authenticated request, the tenant ID extracted from the X-TENANT-ID header SHALL match the tenant_id claim in the OAuth2 token, ensuring consistency across the request lifecycle.
**Validates: Requirements 4.1, 11.1, 11.2**

Property 15: Role-Based UI Rendering
*For any* React component that checks user roles, if the user lacks the required role, the component SHALL not render the protected UI element or SHALL display an appropriate permission denied message.
**Validates: Requirements 16.3, 16.4**

## Error Handling

### Authentication Errors

| Error | HTTP Status | Response | Action |
|-------|------------|----------|--------|
| Missing Authorization header | 401 | `{"error": "Unauthorized", "message": "Missing authentication token"}` | Redirect to login |
| Invalid token signature | 401 | `{"error": "Unauthorized", "message": "Invalid token"}` | Redirect to login |
| Expired access token | 401 | `{"error": "Unauthorized", "message": "Token expired"}` | Attempt refresh, redirect if refresh fails |
| Invalid refresh token | 401 | `{"error": "Unauthorized", "message": "Refresh token invalid"}` | Redirect to login |
| Deactivated user | 401 | `{"error": "Unauthorized", "message": "User account disabled"}` | Redirect to login |

### Authorization Errors

| Error | HTTP Status | Response | Action |
|-------|------------|----------|--------|
| Missing required role | 403 | `{"error": "Forbidden", "message": "Insufficient permissions"}` | Show error message |
| Missing tenant context | 400 | `{"error": "Bad Request", "message": "Tenant context required"}` | Show error message |
| Invalid tenant ID format | 400 | `{"error": "Bad Request", "message": "Invalid tenant ID format"}` | Show error message |
| Tenant mismatch | 403 | `{"error": "Forbidden", "message": "Tenant mismatch"}` | Show error message |

### Service-to-Service Errors

| Error | HTTP Status | Response | Action |
|-------|------------|----------|--------|
| Service credentials invalid | 401 | `{"error": "Unauthorized", "message": "Invalid service credentials"}` | Log error, alert operator |
| Service token expired | 401 | `{"error": "Unauthorized", "message": "Service token expired"}` | Refresh token, retry request |
| Service unavailable | 503 | `{"error": "Service Unavailable"}` | Retry with exponential backoff |
| Network timeout | N/A | Connection timeout | Retry with exponential backoff |

## Testing Strategy

### Unit Testing

- **Keycloak Configuration**: Verify realm, clients, and roles are created correctly
- **Token Validation**: Test token validation with valid, invalid, and expired tokens
- **Tenant Context Extraction**: Test tenant ID extraction from token claims
- **RBAC Enforcement**: Test role checking with various role combinations
- **Header Propagation**: Test X-TENANT-ID header is added and propagated correctly
- **Error Handling**: Test all error scenarios return correct HTTP status codes

### Property-Based Testing

- **Token Validation Round Trip**: For any valid token issued by Keycloak, validating and extracting claims should produce the same values
- **Tenant Isolation**: For any two requests with different tenant IDs, database queries should only access their respective schemas
- **Role Consistency**: For any user with assigned roles, tokens should contain all assigned roles
- **Header Propagation**: For any authenticated request, X-TENANT-ID header should be present in all downstream calls
- **Token Expiration**: For any expired token, validation should fail consistently

### Integration Testing

- **End-to-End User Login**: User logs in via React frontend, receives tokens, makes API calls
- **Service-to-Service Communication**: Service A calls Service B using client credentials
- **Token Refresh Flow**: Access token expires, refresh token is used to get new token
- **Role-Based Access**: User with viewer role cannot access admin endpoints
- **Tenant Isolation**: User from tenant ABC cannot access tenant XYZ data
- **Audit Logging**: All sensitive operations are logged with correct context

### Test Configuration

- Property-based tests should run minimum 100 iterations
- Use realistic token expiration times (short for testing)
- Test with multiple tenants and roles
- Simulate network failures and timeouts
- Test concurrent requests from multiple services

