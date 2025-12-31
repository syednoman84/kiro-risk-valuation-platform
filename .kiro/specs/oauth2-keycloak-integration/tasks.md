# OAuth2 Keycloak Integration - Implementation Plan

- [x] 1. Set up Keycloak service infrastructure
  - Create `services/keycloak-auth-service/` directory structure
  - Create Docker Compose configuration for Keycloak with PostgreSQL backend
  - Create initialization scripts for realm, clients, and roles setup
  - Create documentation for Keycloak setup and configuration
  - _Requirements: 1.1, 1.2, 1.3, 1.4_

- [x] 2. Configure Keycloak realm and clients
  - Create realm "risk-valuation" in Keycloak
  - Create OAuth2 clients for each service (position-service, assumption-service, model-management-service, model-execution-service)
  - Create public client for React frontend (risk-valuation-frontend)
  - Configure client credentials grant type for service accounts
  - Configure authorization code grant type for frontend
  - _Requirements: 2.1, 2.2, 2.3, 2.4_

- [x] 3. Configure Keycloak roles and user management
  - Create three roles: admin, analyst, viewer
  - Configure role permissions and scopes
  - Create user management endpoints documentation
  - Set up user attributes for tenant assignment
  - _Requirements: 13.1, 13.2, 14.1, 14.2_

- [x] 4. Create Spring Security OAuth2 Resource Server configuration template
  - Create `services/keycloak-auth-service/oauth2-resource-server-template/` with reusable configuration
  - Create `OAuth2ResourceServerConfiguration.java` template
  - Create `JwtAuthenticationConverter.java` for claim extraction
  - Create `TenantContextFilter.java` for X-TENANT-ID header handling
  - Create `RoleBasedAccessControlFilter.java` for RBAC enforcement
  - Create documentation on how to apply template to new services
  - _Requirements: 6.1, 6.2, 6.3, 6.4_

- [x] 5. Create inter-service communication library
  - Create `services/keycloak-auth-service/inter-service-client/` library
  - Implement `ServiceAuthClient.java` for obtaining service tokens
  - Implement `ServiceHttpClient.java` for making authenticated inter-service calls
  - Implement `TenantContextPropagator.java` for propagating tenant context
  - Implement retry logic with exponential backoff
  - Create unit tests for inter-service communication
  - _Requirements: 5.1, 5.2, 5.3, 5.4, 5.5_

- [ ]* 5.1 Write property test for service token acquisition
  - **Feature: oauth2-keycloak-integration, Property 9: Service-to-Service Token Acquisition**
  - **Validates: Requirements 5.1, 5.2**

- [ ]* 5.2 Write property test for tenant context propagation
  - **Feature: oauth2-keycloak-integration, Property 3: X-TENANT-ID Header Propagation**
  - **Validates: Requirements 5.4**

- [x] 6. Create React authentication service library
  - Create `services/keycloak-auth-service/react-auth-service/` library
  - Implement `AuthService.ts` for OAuth2 flows (login, logout, token refresh)
  - Implement `TokenManager.ts` for secure token storage and management
  - Implement `AuthenticatedHttpClient.ts` for API calls with auth headers
  - Implement `useAuth.ts` hook for React components
  - Implement `useRole.ts` hook for role checking
  - Create documentation on how to use auth service in React components
  - _Requirements: 8.1, 8.2, 8.3, 8.4, 8.5, 9.1, 9.2, 9.3, 9.4, 9.5, 10.1, 10.2, 10.3, 10.4, 10.5, 11.1, 11.2, 11.3, 11.4, 11.5, 12.1, 12.2, 12.3, 12.4, 12.5_

- [ ]* 6.1 Write property test for token refresh
  - **Feature: oauth2-keycloak-integration, Property 10: Token Refresh Success**
  - **Validates: Requirements 9.4, 9.5, 10.1**

- [ ]* 6.2 Write property test for token expiration handling
  - **Feature: oauth2-keycloak-integration, Property 5: Token Expiration Handling**
  - **Validates: Requirements 10.1, 10.3**

- [ ]* 6.3 Write property test for frontend token storage security
  - **Feature: oauth2-keycloak-integration, Property 13: Frontend Token Storage Security**
  - **Validates: Requirements 8.4**

- [x] 7. Create audit logging service
  - Create `services/keycloak-auth-service/audit-logging/` module
  - Implement audit log storage in database
  - Implement audit log queries with filtering (user, tenant, role, date range)
  - Create audit event types (login, logout, role_assignment, role_change, user_deactivation)
  - Create documentation on audit logging
  - _Requirements: 17.1, 17.2, 17.3, 17.4, 17.5_

- [ ]* 7.1 Write property test for audit log completeness
  - **Feature: oauth2-keycloak-integration, Property 12: Audit Log Completeness**
  - **Validates: Requirements 17.1, 17.2, 17.3, 17.5**

- [x] 8. Create Keycloak initialization and configuration scripts
  - Create shell scripts to initialize Keycloak realm, clients, and roles
  - Create SQL scripts for audit logging database schema
  - Create configuration documentation
  - Create troubleshooting guide
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 2.1, 2.2, 2.3, 2.4, 14.1_

- [x] 9. Create comprehensive documentation
  - Create `services/keycloak-auth-service/docs/SETUP.md` for Keycloak setup
  - Create `services/keycloak-auth-service/docs/OAUTH2_FLOWS.md` for OAuth2 flows
  - Create `services/keycloak-auth-service/docs/RESOURCE_SERVER_SETUP.md` for resource server configuration
  - Create `services/keycloak-auth-service/docs/REACT_INTEGRATION.md` for React frontend integration
  - Create `services/keycloak-auth-service/docs/RBAC_GUIDE.md` for RBAC implementation
  - Create `services/keycloak-auth-service/docs/AUDIT_LOGGING.md` for audit logging
  - Create `services/keycloak-auth-service/docs/TROUBLESHOOTING.md` for common issues
  - _Requirements: All_

- [x] 10. Create integration tests
  - Create end-to-end test for user login flow
  - Create end-to-end test for service-to-service communication
  - Create test for token validation and expiration
  - Create test for RBAC enforcement
  - Create test for tenant isolation
  - Create test for audit logging
  - _Requirements: All_

- [x] 11. Checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.

- [x] 12. Create Docker Compose for local development
  - Update root `docker-compose.yml` to include Keycloak service
  - Ensure Keycloak starts with PostgreSQL backend
  - Ensure all services can communicate with Keycloak
  - Create `.env.example` with Keycloak configuration
  - _Requirements: 1.1, 1.4_

- [x] 13. Create Postman collection for OAuth2 testing
  - Create collection with OAuth2 flows (authorization code, client credentials)
  - Create collection with token validation examples
  - Create collection with service-to-service communication examples
  - Create collection with RBAC testing examples
  - _Requirements: All_

- [x] 14. Final Checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.

