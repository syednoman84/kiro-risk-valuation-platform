# OAuth2 Keycloak Integration - Requirements Document

## Introduction

This feature establishes a centralized OAuth2 authentication and authorization system using Keycloak for the Risk Valuation Platform. The system enables secure service-to-service communication using OAuth2 client credentials flow while maintaining multi-tenant data isolation. All authenticated endpoints will include tenant context via X-TENANT-ID header extracted from OAuth2 token claims.

## Glossary

- **Keycloak**: Open-source identity and access management solution providing OAuth2 and OpenID Connect support
- **OAuth2 Client Credentials Flow**: Server-to-server authentication where a service authenticates using client_id and client_secret
- **OAuth2 Authorization Code Flow**: User-facing authentication flow where users log in and grant permissions to applications
- **Realm**: Keycloak's concept of a logical grouping of applications and users (equivalent to a workspace or environment)
- **Client**: An application registered in Keycloak that can request tokens
- **Service Account**: A special type of client used for service-to-service communication
- **Token Claims**: Data embedded in JWT tokens (e.g., tenant ID, user ID, service name)
- **X-TENANT-ID Header**: HTTP header containing the tenant identifier for explicit tenant context propagation
- **Resource Server**: A service that validates OAuth2 tokens and protects resources
- **OAuth2 Client (Frontend)**: A browser-based application (React) that initiates user authentication
- **Access Token**: Short-lived JWT token used to authenticate API requests
- **Refresh Token**: Long-lived token used to obtain new access tokens without re-authentication
- **Risk Valuation Platform**: The multi-service system consisting of Position Management, Assumption Management, Model Management, and Model Execution services
- **RBAC (Role-Based Access Control)**: Authorization mechanism where users are assigned roles that determine what actions they can perform
- **Role**: A collection of permissions that define what a user can do (e.g., admin, analyst, viewer)
- **Permission**: A specific action or resource access right (e.g., create_model, execute_model, view_results)
- **User Management**: System for registering, activating, and managing user accounts and their roles

## Requirements

### Requirement 1

**User Story:** As a platform architect, I want to set up a centralized OAuth2 authentication server, so that all microservices can securely authenticate and communicate with each other.

#### Acceptance Criteria

1. WHEN Keycloak is started via Docker Compose THEN the system SHALL be accessible at http://localhost:8180 with admin console available
2. WHEN Keycloak initializes THEN the system SHALL create a realm named "risk-valuation" with default configuration
3. WHEN the realm is created THEN the system SHALL be ready to register client applications and service accounts
4. WHEN Keycloak is running THEN the system SHALL persist configuration and data to PostgreSQL database for durability

### Requirement 2

**User Story:** As a service developer, I want to register my microservice as an OAuth2 client in Keycloak, so that it can authenticate and validate tokens.

#### Acceptance Criteria

1. WHEN a new client is registered in Keycloak THEN the system SHALL generate a unique client_id and client_secret for that service
2. WHEN a client is configured THEN the system SHALL support OAuth2 client credentials grant type for service-to-service authentication
3. WHEN a client is created THEN the system SHALL allow configuration of token claims including custom attributes like tenant ID
4. WHEN a service requests a token THEN the system SHALL include all configured claims in the JWT token payload

### Requirement 3

**User Story:** As a microservice, I want to validate OAuth2 tokens from Keycloak, so that I can ensure only authenticated requests are processed.

#### Acceptance Criteria

1. WHEN an authenticated request arrives at a microservice THEN the system SHALL validate the OAuth2 token against Keycloak's public key
2. WHEN token validation succeeds THEN the system SHALL extract tenant ID from token claims and make it available to the application
3. WHEN token validation fails THEN the system SHALL reject the request with 401 Unauthorized status
4. WHEN token is expired THEN the system SHALL reject the request with 401 Unauthorized status and clear any cached authentication

### Requirement 4

**User Story:** As a platform operator, I want tenant context to be explicitly visible in request headers, so that I can trace requests across services and ensure proper data isolation.

#### Acceptance Criteria

1. WHEN a request is authenticated THEN the system SHALL extract tenant ID from OAuth2 token claims
2. WHEN tenant ID is extracted THEN the system SHALL validate it matches the expected format (3-letter string)
3. WHEN tenant ID is validated THEN the system SHALL add X-TENANT-ID header to the request for downstream processing
4. WHEN X-TENANT-ID header is present THEN the system SHALL use it to route database queries to the correct tenant schema
5. WHEN a request lacks valid tenant context THEN the system SHALL reject the request with 400 Bad Request status

### Requirement 5

**User Story:** As a microservice, I want to make authenticated calls to other microservices, so that I can retrieve data and coordinate operations across the platform.

#### Acceptance Criteria

1. WHEN a service needs to call another service THEN the system SHALL obtain an OAuth2 token using client credentials flow
2. WHEN obtaining a token THEN the system SHALL include the calling service's client_id and client_secret
3. WHEN a token is obtained THEN the system SHALL include it in the Authorization header of inter-service requests
4. WHEN making inter-service calls THEN the system SHALL propagate the X-TENANT-ID header to maintain tenant context
5. WHEN inter-service communication fails THEN the system SHALL implement retry logic with exponential backoff

### Requirement 6

**User Story:** As a developer, I want a reusable pattern for OAuth2 resource server configuration, so that I can quickly add OAuth2 support to new microservices without duplicating code.

#### Acceptance Criteria

1. WHEN a new microservice is created THEN the system SHALL provide a standard Spring Security OAuth2 resource server configuration template
2. WHEN the template is applied THEN the system SHALL automatically validate tokens from Keycloak
3. WHEN the template is applied THEN the system SHALL automatically extract and propagate tenant context via X-TENANT-ID header
4. WHEN the template is applied THEN the system SHALL provide consistent error handling for authentication failures across all services

### Requirement 7

**User Story:** As a platform operator, I want to manage service accounts for inter-service communication, so that I can control which services can communicate with each other.

#### Acceptance Criteria

1. WHEN a service account is created in Keycloak THEN the system SHALL assign it a unique client_id and client_secret
2. WHEN a service account is created THEN the system SHALL configure it with appropriate OAuth2 scopes and permissions
3. WHEN a service account is created THEN the system SHALL include the service name in token claims for audit and tracing purposes
4. WHEN service credentials are compromised THEN the system SHALL allow regeneration of client_secret without service downtime

### Requirement 8

**User Story:** As a React frontend user, I want to log in securely using Keycloak, so that I can access the Risk Valuation Platform with proper authentication.

#### Acceptance Criteria

1. WHEN a user visits the React frontend THEN the system SHALL redirect unauthenticated users to Keycloak login page
2. WHEN a user enters credentials in Keycloak THEN the system SHALL validate credentials and issue an authorization code
3. WHEN an authorization code is received THEN the React frontend SHALL exchange it for access and refresh tokens
4. WHEN tokens are obtained THEN the system SHALL store them securely in browser storage (httpOnly cookies or secure storage)
5. WHEN login is successful THEN the system SHALL redirect the user back to the application dashboard

### Requirement 9

**User Story:** As a React frontend, I want to include authentication tokens in API requests, so that backend services can validate my requests and enforce authorization.

#### Acceptance Criteria

1. WHEN the React frontend makes an API request THEN the system SHALL include the access token in the Authorization header with Bearer scheme
2. WHEN the React frontend makes an API request THEN the system SHALL include the X-TENANT-ID header extracted from token claims
3. WHEN an API request is made THEN the system SHALL automatically attach both headers to all authenticated requests
4. WHEN a request fails with 401 Unauthorized THEN the system SHALL attempt to refresh the access token using the refresh token
5. WHEN token refresh succeeds THEN the system SHALL retry the original request with the new access token

### Requirement 10

**User Story:** As a React frontend, I want to handle token expiration gracefully, so that users are not interrupted during their work.

#### Acceptance Criteria

1. WHEN an access token is about to expire THEN the system SHALL proactively refresh it before expiration
2. WHEN a refresh token is expired THEN the system SHALL redirect the user to login
3. WHEN a user is idle for a configured duration THEN the system SHALL clear tokens and require re-authentication
4. WHEN token refresh fails THEN the system SHALL display an appropriate error message and redirect to login
5. WHEN a user logs out THEN the system SHALL clear all tokens and redirect to Keycloak logout endpoint

### Requirement 11

**User Story:** As a React frontend, I want to extract and use tenant context from authentication tokens, so that I can display tenant-specific information and enforce proper data isolation.

#### Acceptance Criteria

1. WHEN a user is authenticated THEN the system SHALL decode the access token and extract the tenant ID claim
2. WHEN tenant ID is extracted THEN the system SHALL store it in application state for use in API requests
3. WHEN tenant ID is available THEN the system SHALL include it in the X-TENANT-ID header for all API calls
4. WHEN a user switches tenants THEN the system SHALL update the tenant context and refresh all data
5. WHEN tenant context is missing THEN the system SHALL prevent API calls and display an error message

### Requirement 12

**User Story:** As a React frontend developer, I want a reusable authentication service, so that I can easily integrate OAuth2 authentication across all components.

#### Acceptance Criteria

1. WHEN the React frontend initializes THEN the system SHALL provide an authentication service that handles token management
2. WHEN components need authentication THEN the system SHALL provide hooks or utilities to access current user and tenant context
3. WHEN components make API calls THEN the system SHALL provide an HTTP client that automatically includes authentication headers
4. WHEN authentication state changes THEN the system SHALL notify all subscribed components to update their UI
5. WHEN the authentication service is used THEN the system SHALL handle all token refresh and expiration logic transparently

### Requirement 13

**User Story:** As a platform administrator, I want to manage user accounts and assign them to tenants, so that only authorized users can access the system.

#### Acceptance Criteria

1. WHEN a new user is registered THEN the system SHALL create a user account in Keycloak with email and initial password
2. WHEN a user is created THEN the system SHALL assign the user to a specific tenant
3. WHEN a user is assigned to a tenant THEN the system SHALL include the tenant ID in the user's token claims
4. WHEN a user account is created THEN the system SHALL require the user to change their password on first login
5. WHEN a user is deactivated THEN the system SHALL prevent them from logging in and invalidate existing tokens

### Requirement 14

**User Story:** As a platform administrator, I want to define roles and assign them to users, so that I can control what actions each user can perform.

#### Acceptance Criteria

1. WHEN roles are defined in Keycloak THEN the system SHALL support at least three roles: admin, analyst, and viewer
2. WHEN a role is assigned to a user THEN the system SHALL include the role in the user's token claims
3. WHEN a user has multiple roles THEN the system SHALL include all roles in the token for comprehensive authorization
4. WHEN a role is modified THEN the system SHALL apply changes to all users with that role on their next token refresh
5. WHEN a user's role is changed THEN the system SHALL update their permissions immediately on next API request

### Requirement 15

**User Story:** As a microservice, I want to enforce role-based access control on protected endpoints, so that only users with appropriate roles can perform sensitive operations.

#### Acceptance Criteria

1. WHEN a request arrives at a protected endpoint THEN the system SHALL extract roles from the OAuth2 token claims
2. WHEN roles are extracted THEN the system SHALL verify the user has the required role for that endpoint
3. WHEN a user lacks required role THEN the system SHALL reject the request with 403 Forbidden status
4. WHEN role validation fails THEN the system SHALL log the authorization failure for audit purposes
5. WHEN an endpoint requires multiple roles THEN the system SHALL verify the user has at least one of the required roles

### Requirement 16

**User Story:** As a React frontend, I want to display UI elements based on user roles, so that users only see actions they are authorized to perform.

#### Acceptance Criteria

1. WHEN the React frontend loads THEN the system SHALL extract user roles from the access token
2. WHEN roles are available THEN the system SHALL provide a utility to check if user has a specific role
3. WHEN rendering components THEN the system SHALL conditionally show or hide features based on user roles
4. WHEN a user lacks permission for an action THEN the system SHALL disable the UI element or show an appropriate message
5. WHEN user roles change THEN the system SHALL update the UI to reflect new permissions without requiring page reload

### Requirement 17

**User Story:** As a platform operator, I want to audit user access and role assignments, so that I can track who accessed what and when.

#### Acceptance Criteria

1. WHEN a user logs in THEN the system SHALL log the login event with timestamp and tenant ID
2. WHEN a user performs an action THEN the system SHALL include user ID and role information in audit logs
3. WHEN a role is assigned or changed THEN the system SHALL create an audit record with the change details
4. WHEN audit logs are queried THEN the system SHALL provide filtering by user, tenant, role, and date range
5. WHEN sensitive operations occur THEN the system SHALL log them with full context for compliance and debugging

