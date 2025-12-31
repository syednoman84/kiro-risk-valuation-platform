# Tenant Management Service - Implementation Plan

## Phase 1: Keycloak Configuration

- [x] 1. Update Keycloak Configuration
  - Add `tenant-management-service` OAuth2 client to Keycloak realm
  - Configure client credentials grant type for service account
  - Add `tenant-admin` role to Keycloak realm
  - Assign `tenant-admin` role to admin users
  - Create initialization script for Keycloak configuration
  - _Requirements: 6.1, 6.2, 6.3, 7.1_

## Phase 2: Tenant Management Service Creation

- [x] 2. Set up Tenant Management Service Project Structure
  - Create `services/tenant-management-service/` directory
  - Create Maven pom.xml with Spring Boot dependencies
  - Add Spring Security OAuth2 Resource Server starter
  - Add Spring Data JPA and PostgreSQL driver
  - Add Lombok, Jackson, and other utilities
  - Create application.yml configuration file
  - _Requirements: 1.1, 6.1_

- [x] 3. Implement OAuth2 Resource Server Configuration
  - Copy OAuth2ResourceServerConfiguration.java from template
  - Copy JwtAuthenticationConverter.java from template
  - Configure Keycloak token validation endpoint
  - Configure CORS and security headers
  - Create GlobalExceptionHandler for OAuth2 errors
  - _Requirements: 6.1, 6.2, 6.3, 10.1, 10.2, 10.3, 10.4, 10.5_

- [x] 4. Create Data Models and Entities
  - Create Tenant entity with JPA annotations
  - Create AuditLog entity with JPA annotations
  - Create TenantRequest and TenantResponse DTOs
  - Create AuditLogFilter DTO
  - Add validation annotations to entities
  - _Requirements: 1.1, 9.1_

- [x] 5. Implement Repository Layer
  - Create TenantRepository extending JpaRepository
  - Create AuditLogRepository extending JpaRepository
  - Add custom query methods for filtering
  - Add pagination support
  - _Requirements: 1.1, 2.1, 2.2, 9.1_

- [x] 6. Implement Service Layer
  - Create TenantService with CRUD operations
  - Implement createTenant with validation
  - Implement getTenant with error handling
  - Implement updateTenant with audit logging
  - Implement deleteTenant with schema cleanup
  - Implement listTenants with pagination
  - Implement activateTenant and deactivateTenant
  - Implement validateTenant for inter-service calls
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 2.1, 2.2, 2.3, 2.4, 2.5, 3.1, 3.2, 3.3, 3.4, 3.5, 4.1, 4.2, 4.3, 4.4, 4.5, 5.1, 5.2, 5.3, 5.4, 5.5_

- [x] 7. Implement Schema Management Service
  - Create SchemaService for PostgreSQL schema operations
  - Implement createSchema method
  - Implement dropSchema method
  - Implement schemaExists method
  - Implement getSchemaName method
  - Add error handling for schema operations
  - _Requirements: 8.1, 8.2, 8.3, 8.4, 8.5_

- [x] 8. Implement Audit Logging Service
  - Create AuditService for audit log operations
  - Implement logOperation method
  - Implement queryLogs method with filtering
  - Implement getLogsByTenant method
  - Implement getLogsByUser method
  - Add timestamp and user information capture
  - _Requirements: 9.1, 9.2, 9.3, 9.4, 9.5_

- [x] 9. Implement REST Controller
  - Create TenantController with all endpoints
  - Implement POST /api/tenants (create tenant)
  - Implement GET /api/tenants/{id} (get tenant)
  - Implement PUT /api/tenants/{id} (update tenant)
  - Implement DELETE /api/tenants/{id} (delete tenant)
  - Implement GET /api/tenants (list tenants)
  - Implement POST /api/tenants/{id}/activate (activate tenant)
  - Implement POST /api/tenants/{id}/deactivate (deactivate tenant)
  - Add @PreAuthorize annotations for RBAC
  - _Requirements: 1.1, 2.1, 2.2, 2.3, 2.4, 2.5, 3.1, 3.2, 3.3, 3.4, 3.5, 4.1, 4.2, 4.3, 4.4, 4.5, 6.1, 6.2, 6.3, 10.1, 10.2, 10.3, 10.4, 10.5_

- [ ]* 9.1 Write property test for tenant creation idempotency
  - **Feature: tenant-management-service, Property 1: Tenant Creation Idempotency**
  - **Validates: Requirements 1.3, 1.4**

- [ ]* 9.2 Write property test for schema creation consistency
  - **Feature: tenant-management-service, Property 2: Schema Creation Consistency**
  - **Validates: Requirements 1.2, 8.1, 8.2**

- [ ]* 9.3 Write property test for tenant retrieval completeness
  - **Feature: tenant-management-service, Property 3: Tenant Retrieval Completeness**
  - **Validates: Requirements 2.1, 2.5**

- [ ]* 9.4 Write property test for tenant isolation
  - **Feature: tenant-management-service, Property 4: Tenant Isolation**
  - **Validates: Requirements 8.3, 8.5**

- [ ]* 9.5 Write property test for deletion cleanup
  - **Feature: tenant-management-service, Property 5: Deletion Cleanup**
  - **Validates: Requirements 4.1, 4.2, 4.5**

- [x] 10. Create Integration Tests for Tenant Service
  - Create test for tenant creation
  - Create test for tenant retrieval
  - Create test for tenant update
  - Create test for tenant deletion
  - Create test for tenant listing
  - Create test for tenant activation/deactivation
  - Create test for schema creation/deletion
  - Create test for audit logging
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 2.1, 2.2, 2.3, 2.4, 2.5, 3.1, 3.2, 3.3, 3.4, 3.5, 4.1, 4.2, 4.3, 4.4, 4.5, 8.1, 8.2, 8.3, 8.4, 8.5, 9.1, 9.2, 9.3, 9.4, 9.5_

- [ ]* 10.1 Write property test for status consistency
  - **Feature: tenant-management-service, Property 6: Status Consistency**
  - **Validates: Requirements 3.3, 11.3**

- [ ]* 10.2 Write property test for audit log completeness
  - **Feature: tenant-management-service, Property 7: Audit Log Completeness**
  - **Validates: Requirements 9.1, 9.2, 9.3, 9.4, 9.5**

- [ ]* 10.3 Write property test for authorization enforcement
  - **Feature: tenant-management-service, Property 8: Authorization Enforcement**
  - **Validates: Requirements 6.3**

- [ ]* 10.4 Write property test for token validation
  - **Feature: tenant-management-service, Property 9: Token Validation**
  - **Validates: Requirements 6.1, 6.2**

- [ ]* 10.5 Write property test for inter-service validation
  - **Feature: tenant-management-service, Property 10: Inter-Service Validation**
  - **Validates: Requirements 7.1, 7.2**

- [x] 11. Create Unit Tests for Service Layer
  - Create tests for TenantService methods
  - Create tests for SchemaService methods
  - Create tests for AuditService methods
  - Create tests for validation logic
  - Create tests for error handling
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 2.1, 2.2, 2.3, 2.4, 2.5, 3.1, 3.2, 3.3, 3.4, 3.5, 4.1, 4.2, 4.3, 4.4, 4.5, 8.1, 8.2, 8.3, 8.4, 8.5, 9.1, 9.2, 9.3, 9.4, 9.5_

- [x] 12. Create Docker Compose Configuration
  - Create docker-compose.yml for Tenant Service
  - Configure PostgreSQL service
  - Configure Tenant Service container
  - Add environment variables
  - Add health checks
  - _Requirements: 1.1, 6.1_

- [x] 13. Checkpoint - Ensure all Tenant Service tests pass
  - Ensure all unit tests pass
  - Ensure all integration tests pass
  - Ensure all property tests pass
  - Ask the user if questions arise

## Phase 3: Position Service Updates

- [x] 14. Add TenantServiceClient to Position Service
  - Add inter-service-client library dependency to Position Service pom.xml
  - Create TenantServiceClient class
  - Implement getTenant method
  - Implement validateTenant method
  - Add configuration for Tenant Service URL
  - Add error handling for Tenant Service calls
  - _Requirements: 5.1, 5.2, 5.3, 5.4, 5.5_

- [x] 15. Update Position Service Tenant Validation
  - Update TenantContextValidator to use TenantServiceClient
  - Update tenant validation logic to call Tenant Service
  - Update error handling for tenant validation failures
  - Add caching for tenant metadata (optional)
  - _Requirements: 5.1, 5.2, 5.3, 5.4, 5.5_

- [x] 16. Remove Tenant Creation Endpoints from Position Service
  - Remove POST /api/auth/tenants endpoint
  - Remove GET /api/auth/tenants/{id} endpoint
  - Remove DELETE /api/auth/tenants/{id} endpoint
  - Remove TenantController from Position Service
  - Remove tenant creation logic from Position Service
  - _Requirements: 1.1, 2.1, 2.2, 2.3, 2.4, 2.5_

- [x] 17. Update Position Service Tests
  - Update tests to mock TenantServiceClient
  - Update tests to use Tenant Service for tenant validation
  - Verify all 42 tests still pass
  - Add integration tests for Tenant Service calls
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 2.1, 2.2, 2.3, 2.4, 2.5, 3.1, 3.2, 3.3, 3.4, 3.5, 4.1, 4.2, 4.3, 4.4, 4.5_

- [x] 18. Update Position Service Configuration
  - Update application.yml with Tenant Service URL
  - Update application.yml with inter-service client credentials
  - Update Docker Compose to include Tenant Service
  - _Requirements: 1.1, 6.1_

- [x] 19. Checkpoint - Ensure all Position Service tests pass
  - Ensure all unit tests pass
  - Ensure all integration tests pass
  - Ensure Position Service can call Tenant Service
  - Ask the user if questions arise

## Phase 4: End-to-End Testing and Documentation

- [x] 20. End-to-End Integration Testing
  - Start Keycloak
  - Start PostgreSQL
  - Start Tenant Service
  - Start Position Service
  - Test complete workflow:
    - Create tenant via Tenant Service
    - Create position via Position Service
    - Verify tenant isolation
    - Verify RBAC enforcement
    - Verify audit logging
  - _Requirements: All_

- [x] 21. Create Tenant Management Service Documentation
  - Create SETUP.md for Tenant Service setup
  - Create API.md for API documentation
  - Create ARCHITECTURE.md for architecture overview
  - Create MIGRATION.md for migration guide
  - Create TROUBLESHOOTING.md for common issues
  - _Requirements: 12.1, 12.2, 12.3, 12.4, 12.5_

- [x] 22. Update Platform Architecture Documentation
  - Update architecture diagrams to show Tenant Service
  - Update API documentation to reference Tenant Service
  - Update Keycloak setup guide with new client and role
  - Update testing guides to include Tenant Service
  - Update deployment documentation
  - _Requirements: 12.1, 12.2, 12.3, 12.4, 12.5_

- [x] 23. Create Migration Guide
  - Document migration steps from Position Service to Tenant Service
  - Document breaking changes (if any)
  - Document rollback procedures
  - Document testing procedures
  - _Requirements: 12.1, 12.2, 12.3, 12.4, 12.5_

- [x] 24. Final Checkpoint - Ensure all tests pass
  - Ensure all Tenant Service tests pass
  - Ensure all Position Service tests pass
  - Ensure end-to-end testing passes
  - Verify documentation is complete
  - Ask the user if questions arise

