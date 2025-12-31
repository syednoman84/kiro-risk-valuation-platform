# Position Management Service - Keycloak Integration Requirements

## Introduction

This feature integrates the Position Management Service with the centralized OAuth2 Keycloak authentication and authorization system. The service will enforce OAuth2 token validation, role-based access control (RBAC), multi-tenant data isolation, and audit logging for all position management operations. All authenticated endpoints will require valid OAuth2 tokens and will enforce tenant context via X-TENANT-ID headers.

## Glossary

- **Position Management Service**: Microservice responsible for managing loan position files, including upload, retrieval, update, and deletion
- **OAuth2 Token**: JWT token issued by Keycloak containing user identity, roles, and tenant context
- **X-TENANT-ID Header**: HTTP header containing the tenant identifier for explicit tenant context propagation
- **Resource Server**: A service that validates OAuth2 tokens and protects resources (Position Management Service in this case)
- **RBAC (Role-Based Access Control)**: Authorization mechanism where users are assigned roles that determine what actions they can perform
- **Role**: A collection of permissions that define what a user can do (admin, analyst, viewer)
- **Tenant Context**: The tenant identifier extracted from OAuth2 token claims and propagated through X-TENANT-ID header
- **Audit Logging**: Recording of all sensitive operations (upload, update, delete) with user, tenant, and timestamp information
- **Position File**: A ZIP file containing CSV data representing loan positions for a specific date
- **Loan**: Individual loan record within a position file
- **Upload Status**: Current state of position file processing (IN_PROGRESS, COMPLETED, PARTIAL_ERROR, FAILED)

## Requirements

### Requirement 1

**User Story:** As a Position Management Service, I want to validate OAuth2 tokens from Keycloak, so that only authenticated users can access position management endpoints.

#### Acceptance Criteria

1. WHEN an unauthenticated request arrives at a protected endpoint THEN the system SHALL reject it with 401 Unauthorized status
2. WHEN a request with an invalid token arrives THEN the system SHALL reject it with 401 Unauthorized status
3. WHEN a request with an expired token arrives THEN the system SHALL reject it with 401 Unauthorized status
4. WHEN a request with a valid token arrives THEN the system SHALL extract user identity and tenant context from token claims

### Requirement 2

**User Story:** As a Position Management Service, I want to enforce role-based access control on endpoints, so that only users with appropriate roles can perform sensitive operations.

#### Acceptance Criteria

1. WHEN a user with viewer role attempts to upload a position file THEN the system SHALL reject the request with 403 Forbidden status
2. WHEN a user with analyst role attempts to upload a position file THEN the system SHALL allow the request
3. WHEN a user with admin role attempts to upload a position file THEN the system SHALL allow the request
4. WHEN a user with viewer role attempts to retrieve position data THEN the system SHALL allow the request
5. WHEN a user with viewer role attempts to delete a position file THEN the system SHALL reject the request with 403 Forbidden status

### Requirement 3

**User Story:** As a Position Management Service, I want to enforce tenant isolation, so that users can only access position data belonging to their tenant.

#### Acceptance Criteria

1. WHEN a user from tenant ABC requests position data THEN the system SHALL only return positions belonging to tenant ABC
2. WHEN a user from tenant ABC attempts to access a position from tenant XYZ THEN the system SHALL reject the request with 403 Forbidden status
3. WHEN a position file is uploaded THEN the system SHALL automatically associate it with the user's tenant
4. WHEN querying positions THEN the system SHALL filter results by tenant ID from X-TENANT-ID header

### Requirement 4

**User Story:** As a platform operator, I want to audit all position management operations, so that I can track who performed what actions and when.

#### Acceptance Criteria

1. WHEN a position file is uploaded THEN the system SHALL create an audit log entry with user ID, tenant ID, position ID, and timestamp
2. WHEN a position file is updated THEN the system SHALL create an audit log entry with change details
3. WHEN a position file is deleted THEN the system SHALL create an audit log entry with deletion details
4. WHEN audit logs are queried THEN the system SHALL include user ID, tenant ID, operation type, and timestamp
5. WHEN audit logs are queried THEN the system SHALL support filtering by tenant ID

### Requirement 5

**User Story:** As a Position Management Service, I want to propagate tenant context to inter-service calls, so that other services can enforce tenant isolation.

#### Acceptance Criteria

1. WHEN the Position Management Service calls another service THEN the system SHALL include the X-TENANT-ID header in the request
2. WHEN the Position Management Service calls another service THEN the system SHALL include the OAuth2 token in the Authorization header
3. WHEN inter-service calls fail THEN the system SHALL implement retry logic with exponential backoff
4. WHEN inter-service calls succeed THEN the system SHALL propagate the response to the original caller

### Requirement 6

**User Story:** As a developer, I want the Position Management Service to use the OAuth2 resource server template, so that authentication and authorization are consistent across all services.

#### Acceptance Criteria

1. WHEN the Position Management Service starts THEN the system SHALL apply the OAuth2 resource server configuration
2. WHEN the Position Management Service starts THEN the system SHALL validate tokens against Keycloak's public key
3. WHEN the Position Management Service starts THEN the system SHALL extract tenant context from token claims
4. WHEN the Position Management Service starts THEN the system SHALL enforce RBAC on protected endpoints

### Requirement 7

**User Story:** As a Position Management Service, I want to handle authentication errors gracefully, so that clients receive appropriate error messages.

#### Acceptance Criteria

1. WHEN token validation fails THEN the system SHALL return 401 Unauthorized with error details
2. WHEN authorization fails THEN the system SHALL return 403 Forbidden with error details
3. WHEN tenant context is missing THEN the system SHALL return 400 Bad Request with error details
4. WHEN an internal error occurs THEN the system SHALL return 500 Internal Server Error with error details

### Requirement 8

**User Story:** As a Position Management Service, I want to support multi-tenant data isolation at the database level, so that tenant data is physically separated.

#### Acceptance Criteria

1. WHEN a position file is uploaded THEN the system SHALL store it in the tenant's schema
2. WHEN querying positions THEN the system SHALL only query the tenant's schema
3. WHEN a user from tenant ABC queries positions THEN the system SHALL only access tenant_abc schema
4. WHEN a user from tenant XYZ queries positions THEN the system SHALL only access tenant_xyz schema

### Requirement 9

**User Story:** As a Position Management Service, I want to validate tenant context consistency, so that requests cannot be spoofed to access other tenants' data.

#### Acceptance Criteria

1. WHEN a request arrives with X-TENANT-ID header THEN the system SHALL validate it matches the tenant_id claim in the OAuth2 token
2. WHEN tenant IDs do not match THEN the system SHALL reject the request with 403 Forbidden status
3. WHEN tenant ID format is invalid THEN the system SHALL reject the request with 400 Bad Request status
4. WHEN tenant context is missing THEN the system SHALL reject the request with 400 Bad Request status

### Requirement 10

**User Story:** As a Position Management Service, I want to support role-based UI rendering in the frontend, so that users only see actions they are authorized to perform.

#### Acceptance Criteria

1. WHEN the React frontend loads THEN the system SHALL extract user roles from the access token
2. WHEN rendering position management UI THEN the system SHALL conditionally show upload/edit/delete buttons based on user roles
3. WHEN a user lacks permission for an action THEN the system SHALL disable the UI element or show an appropriate message
4. WHEN user roles change THEN the system SHALL update the UI to reflect new permissions without requiring page reload

### Requirement 11

**User Story:** As a Position Management Service, I want to integrate with the inter-service communication library, so that I can securely call other services.

#### Acceptance Criteria

1. WHEN the Position Management Service needs to call another service THEN the system SHALL use the inter-service communication library
2. WHEN calling another service THEN the system SHALL obtain a service token using client credentials flow
3. WHEN calling another service THEN the system SHALL include the X-TENANT-ID header for tenant context propagation
4. WHEN inter-service calls fail THEN the system SHALL retry with exponential backoff

### Requirement 12

**User Story:** As a Position Management Service, I want to log all authentication and authorization events, so that security incidents can be investigated.

#### Acceptance Criteria

1. WHEN a user logs in and accesses the service THEN the system SHALL log the login event with user ID and tenant ID
2. WHEN a user performs a sensitive operation THEN the system SHALL log the operation with user ID, role, and tenant ID
3. WHEN authorization fails THEN the system SHALL log the failed authorization attempt with user ID and reason
4. WHEN audit logs are queried THEN the system SHALL support filtering by user ID, tenant ID, and date range

</content>
</invoke>