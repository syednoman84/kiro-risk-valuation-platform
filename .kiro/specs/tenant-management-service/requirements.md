# Tenant Management Service - Requirements Document

## Introduction

The Tenant Management Service is a centralized microservice responsible for managing the complete lifecycle of tenants across the entire Risk Valuation platform. As the platform grows to include multiple domain services (Position Management, Assumption Management, Model Management, Model Execution), tenant management must be decoupled from individual services and provided as a shared, reusable service.

This service handles tenant creation, retrieval, updates, deletion, and schema management. It serves as the single source of truth for tenant metadata and ensures consistent tenant handling across all microservices.

## Glossary

- **Tenant**: An isolated organizational unit with its own data schema and configuration
- **Tenant ID**: A unique 3-letter identifier for a tenant (e.g., ABC, XYZ)
- **Schema**: A PostgreSQL schema containing tenant-specific data (e.g., tenant_abc)
- **Tenant Metadata**: Information about a tenant stored in the public schema (tenant ID, name, status, etc.)
- **Tenant Context**: The X-TENANT-ID header and tenant information passed between services
- **Service Account**: OAuth2 credentials used by microservices for inter-service communication
- **OAuth2 Resource Server**: A service that validates JWT tokens and enforces authorization
- **RBAC**: Role-Based Access Control - authorization based on user roles
- **Keycloak**: Identity and access management server providing OAuth2 authentication
- **Inter-Service Communication**: Direct HTTP calls between microservices with service account authentication
- **Schema Isolation**: Complete data separation between tenants at the database schema level

## Requirements

### Requirement 1: Tenant Creation and Initialization

**User Story:** As a platform administrator, I want to create new tenants with unique identifiers and names, so that I can onboard new organizations to the platform.

#### Acceptance Criteria

1. WHEN an authenticated admin user submits a valid tenant creation request THEN the system SHALL create a new tenant with a unique 3-letter ID and store metadata in the public schema
2. WHEN a tenant is created THEN the system SHALL automatically create a corresponding PostgreSQL schema named `tenant_<id>` (e.g., `tenant_abc`)
3. WHEN a tenant creation request contains an invalid tenant ID (not exactly 3 letters) THEN the system SHALL reject the request with a 400 Bad Request error
4. WHEN a tenant creation request contains a duplicate tenant ID THEN the system SHALL reject the request with a 409 Conflict error
5. WHEN a tenant is successfully created THEN the system SHALL return the tenant metadata including tenant ID, name, schema name, and creation timestamp

### Requirement 2: Tenant Retrieval and Listing

**User Story:** As a microservice, I want to retrieve tenant information by ID or list all tenants, so that I can validate tenant context and route requests to the correct schema.

#### Acceptance Criteria

1. WHEN a service requests tenant information by ID THEN the system SHALL return the complete tenant metadata including ID, name, schema name, and status
2. WHEN a service requests a non-existent tenant THEN the system SHALL return a 404 Not Found error
3. WHEN a service requests to list all tenants THEN the system SHALL return a paginated list of all active tenants with their metadata
4. WHEN a service requests tenant information THEN the system SHALL validate the requesting service has appropriate credentials
5. WHEN tenant metadata is retrieved THEN the system SHALL include the tenant's active status and creation/update timestamps

### Requirement 3: Tenant Updates

**User Story:** As a platform administrator, I want to update tenant information such as name and status, so that I can manage tenant configurations.

#### Acceptance Criteria

1. WHEN an authenticated admin user updates a tenant's name THEN the system SHALL update the tenant metadata in the public schema
2. WHEN an authenticated admin user activates a tenant THEN the system SHALL set the tenant's active status to true
3. WHEN an authenticated admin user deactivates a tenant THEN the system SHALL set the tenant's active status to false and prevent new operations on that tenant
4. WHEN a tenant update request is invalid THEN the system SHALL reject the request with a 400 Bad Request error
5. WHEN a tenant is successfully updated THEN the system SHALL return the updated tenant metadata with new timestamps

### Requirement 4: Tenant Deletion and Schema Cleanup

**User Story:** As a platform administrator, I want to delete tenants and clean up their associated schemas, so that I can remove organizations from the platform.

#### Acceptance Criteria

1. WHEN an authenticated admin user deletes a tenant THEN the system SHALL remove the tenant metadata from the public schema
2. WHEN a tenant is deleted THEN the system SHALL drop the corresponding PostgreSQL schema and all its data
3. WHEN a tenant deletion request is submitted for a non-existent tenant THEN the system SHALL return a 404 Not Found error
4. WHEN a tenant is successfully deleted THEN the system SHALL return a confirmation message with the deleted tenant ID
5. WHEN a tenant is deleted THEN the system SHALL clean up all associated audit logs and references

### Requirement 5: Tenant Validation and Context Propagation

**User Story:** As a microservice, I want to validate tenant context and retrieve tenant metadata, so that I can ensure requests are routed to the correct tenant schema.

#### Acceptance Criteria

1. WHEN a microservice provides a tenant ID THEN the system SHALL validate the tenant exists and is active
2. WHEN a microservice provides an invalid tenant ID format THEN the system SHALL return a 400 Bad Request error
3. WHEN a microservice requests tenant validation THEN the system SHALL return the tenant's schema name for schema routing
4. WHEN a tenant is inactive THEN the system SHALL reject requests for that tenant with a 403 Forbidden error
5. WHEN tenant validation succeeds THEN the system SHALL return complete tenant metadata for the requesting service

### Requirement 6: OAuth2 Authentication and Authorization

**User Story:** As a platform, I want the Tenant Management Service to authenticate requests using OAuth2 tokens from Keycloak, so that only authorized services and users can manage tenants.

#### Acceptance Criteria

1. WHEN a request is received without an Authorization header THEN the system SHALL reject it with a 401 Unauthorized error
2. WHEN a request contains an invalid or expired token THEN the system SHALL reject it with a 401 Unauthorized error
3. WHEN a user without admin role attempts to create a tenant THEN the system SHALL reject the request with a 403 Forbidden error
4. WHEN a service account with appropriate credentials makes an inter-service call THEN the system SHALL validate the service account and allow the request
5. WHEN a request is authenticated and authorized THEN the system SHALL extract user information from the token and include it in audit logs

### Requirement 7: Inter-Service Communication

**User Story:** As a microservice, I want to call the Tenant Management Service with service account credentials, so that I can validate tenant context without user interaction.

#### Acceptance Criteria

1. WHEN a microservice calls the Tenant Management Service using client credentials THEN the system SHALL authenticate the service account and allow the request
2. WHEN a microservice makes an inter-service call THEN the system SHALL propagate the X-TENANT-ID header to maintain tenant context
3. WHEN a microservice call fails THEN the system SHALL return appropriate error responses with retry information
4. WHEN a microservice makes multiple calls THEN the system SHALL implement retry logic with exponential backoff
5. WHEN inter-service communication succeeds THEN the system SHALL return tenant metadata for schema routing

### Requirement 8: Schema Management and Isolation

**User Story:** As the platform, I want the Tenant Management Service to manage PostgreSQL schemas for each tenant, so that data is completely isolated between tenants.

#### Acceptance Criteria

1. WHEN a tenant is created THEN the system SHALL create a new PostgreSQL schema with the naming convention `tenant_<id>`
2. WHEN a schema is created THEN the system SHALL initialize it with the necessary tables and indexes for all domain services
3. WHEN a tenant is deleted THEN the system SHALL drop the corresponding schema and all its data
4. WHEN a schema operation fails THEN the system SHALL rollback the tenant creation and return an error
5. WHEN multiple tenants exist THEN the system SHALL ensure complete data isolation between schemas

### Requirement 9: Audit Logging

**User Story:** As a platform, I want all tenant management operations to be logged, so that I can track who performed what actions and when.

#### Acceptance Criteria

1. WHEN a tenant is created THEN the system SHALL log the operation with user ID, username, action, tenant ID, and timestamp
2. WHEN a tenant is updated THEN the system SHALL log the operation with details of what was changed
3. WHEN a tenant is deleted THEN the system SHALL log the operation with user ID, username, and timestamp
4. WHEN a tenant operation fails THEN the system SHALL log the failure with error details
5. WHEN audit logs are queried THEN the system SHALL support filtering by tenant ID, user, action, and date range

### Requirement 10: Error Handling and Validation

**User Story:** As a consumer of the Tenant Management Service, I want clear error messages and proper HTTP status codes, so that I can handle errors appropriately.

#### Acceptance Criteria

1. WHEN a request contains invalid data THEN the system SHALL return a 400 Bad Request error with a descriptive message
2. WHEN a request is unauthorized THEN the system SHALL return a 401 Unauthorized error
3. WHEN a request is forbidden THEN the system SHALL return a 403 Forbidden error
4. WHEN a resource is not found THEN the system SHALL return a 404 Not Found error
5. WHEN a resource already exists THEN the system SHALL return a 409 Conflict error

### Requirement 11: Tenant Status Management

**User Story:** As a platform administrator, I want to activate and deactivate tenants, so that I can control which tenants are active without deleting them.

#### Acceptance Criteria

1. WHEN a tenant is created THEN the system SHALL set its active status to true by default
2. WHEN an admin deactivates a tenant THEN the system SHALL set its active status to false
3. WHEN a tenant is inactive THEN the system SHALL reject all requests for that tenant except admin operations
4. WHEN an admin activates a tenant THEN the system SHALL set its active status to true
5. WHEN tenant status changes THEN the system SHALL log the status change with timestamp and user information

### Requirement 12: API Documentation and Discoverability

**User Story:** As a developer, I want clear API documentation for the Tenant Management Service, so that I can integrate it with other microservices.

#### Acceptance Criteria

1. WHEN a developer accesses the API documentation THEN the system SHALL provide OpenAPI/Swagger documentation for all endpoints
2. WHEN a developer reviews the documentation THEN the system SHALL include request/response examples for each endpoint
3. WHEN a developer reviews the documentation THEN the system SHALL include error response examples
4. WHEN a developer reviews the documentation THEN the system SHALL include authentication requirements
5. WHEN a developer reviews the documentation THEN the system SHALL include rate limiting and quota information

