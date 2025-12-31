# Position Management Service - Keycloak Integration Implementation Plan

- [x] 1. Add OAuth2 and inter-service client dependencies to pom.xml
  - Add Spring Security OAuth2 Resource Server starter
  - Add inter-service-client library dependency
  - Add audit-logging library dependency
  - _Requirements: 1.1, 6.1_

- [x] 2. Apply OAuth2 Resource Server configuration template
  - Copy OAuth2ResourceServerConfiguration.java to position service
  - Copy JwtAuthenticationConverter.java to position service
  - Copy TenantContextFilter.java to position service
  - Copy RoleBasedAccessControlFilter.java to position service
  - Configure Keycloak token validation endpoint in application.yml
  - _Requirements: 6.1, 6.2, 6.3, 6.4_

- [x] 3. Create tenant-aware repository methods
  - Add tenant filtering to PositionMetadataRepository queries
  - Add tenant filtering to LoanRepository queries
  - Add tenant filtering to PaymentScheduleRepository queries
  - Add tenant filtering to RateScheduleRepository queries
  - Add tenant filtering to CustomFieldRepository queries
  - _Requirements: 3.1, 3.4, 8.2, 8.3, 8.4_

- [ ]* 3.1 Write property test for tenant isolation
  - **Feature: position-management-keycloak-integration, Property 10: Tenant Isolation - Same Tenant Access**
  - **Validates: Requirements 3.1**

- [x] 4. Add RBAC annotations to PositionController endpoints
  - Add @PreAuthorize("hasRole('ANALYST') or hasRole('ADMIN')") to uploadPosition endpoint
  - Add @PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')") to retrieval endpoints
  - Add @PreAuthorize("hasRole('ADMIN')") to deletePosition endpoint
  - Add @PreAuthorize("hasRole('ANALYST') or hasRole('ADMIN')") to updatePosition endpoint
  - _Requirements: 2.1, 2.2, 2.3, 2.4, 2.5_

- [ ]* 4.1 Write property test for RBAC enforcement
  - **Feature: position-management-keycloak-integration, Property 5: Viewer Role Upload Rejection**
  - **Validates: Requirements 2.1**

- [ ]* 4.2 Write property test for role-based retrieval
  - **Feature: position-management-keycloak-integration, Property 8: Viewer Role Retrieval Permission**
  - **Validates: Requirements 2.4**

- [x] 5. Implement tenant context validation
  - Create TenantContextValidator class to validate X-TENANT-ID header
  - Validate tenant ID format (3 letters)
  - Validate X-TENANT-ID matches token claim
  - Reject requests with mismatched or invalid tenant IDs
  - _Requirements: 9.1, 9.2, 9.3, 9.4_

- [ ]* 5.1 Write property test for tenant context validation
  - **Feature: position-management-keycloak-integration, Property 35: Tenant Context Validation**
  - **Validates: Requirements 9.1**

- [x] 6. Integrate audit logging into position operations
  - Add audit logging to uploadPosition operation
  - Add audit logging to updatePosition operation
  - Add audit logging to deletePosition operation
  - Add audit logging to position retrieval operations
  - Create AuditLoggingInterceptor to capture operation details
  - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5_

- [ ]* 6.1 Write property test for audit log creation
  - **Feature: position-management-keycloak-integration, Property 14: Audit Log Creation on Upload**
  - **Validates: Requirements 4.1**

- [x] 7. Implement inter-service communication with tenant context
  - Create InterServicePositionClient using inter-service-client library
  - Implement service token acquisition using client credentials flow
  - Implement X-TENANT-ID header propagation in inter-service calls
  - Implement retry logic with exponential backoff
  - _Requirements: 5.1, 5.2, 5.3, 5.4, 11.1, 11.2, 11.3, 11.4_

- [ ]* 7.1 Write property test for inter-service communication
  - **Feature: position-management-keycloak-integration, Property 19: Inter-Service X-TENANT-ID Header Propagation**
  - **Validates: Requirements 5.1**

- [x] 8. Update application.yml with OAuth2 and tenant configuration
  - Configure Keycloak token validation endpoint
  - Configure inter-service client credentials
  - Configure tenant schema routing
  - Configure audit logging endpoint
  - _Requirements: 1.1, 6.1, 8.1_

- [x] 9. Create error handling for authentication and authorization
  - Create GlobalExceptionHandler for OAuth2 errors
  - Handle 401 Unauthorized errors with appropriate messages
  - Handle 403 Forbidden errors with appropriate messages
  - Handle 400 Bad Request errors for invalid tenant context
  - _Requirements: 7.1, 7.2, 7.3, 7.4_

- [ ]* 9.1 Write property test for error handling
  - **Feature: position-management-keycloak-integration, Property 27: Token Validation Error Handling**
  - **Validates: Requirements 7.1**

- [x] 10. Update React frontend for role-based UI rendering
  - Import useAuth hook from react-auth-service
  - Extract user roles from authentication context
  - Conditionally render upload button based on analyst/admin role
  - Conditionally render edit button based on analyst/admin role
  - Conditionally render delete button based on admin role
  - Show permission denied message for unauthorized actions
  - _Requirements: 10.1, 10.2, 10.3, 10.4_

- [ ]* 10.1 Write property test for role-based UI rendering
  - **Feature: position-management-keycloak-integration, Property 40: Role-Based UI Rendering**
  - **Validates: Requirements 10.2**

- [x] 11. Create integration tests for authentication and authorization
  - Create test for unauthenticated request rejection
  - Create test for invalid token rejection
  - Create test for expired token rejection
  - Create test for valid token claim extraction
  - Create test for RBAC enforcement on all endpoints
  - Create test for tenant isolation across multiple tenants
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 2.1, 2.2, 2.3, 2.4, 2.5, 3.1, 3.2_

- [ ]* 11.1 Write property test for token validation
  - **Feature: position-management-keycloak-integration, Property 1: Unauthenticated Request Rejection**
  - **Validates: Requirements 1.1**

- [ ]* 11.2 Write property test for invalid token rejection
  - **Feature: position-management-keycloak-integration, Property 2: Invalid Token Rejection**
  - **Validates: Requirements 1.2**

- [ ]* 11.3 Write property test for expired token rejection
  - **Feature: position-management-keycloak-integration, Property 3: Expired Token Rejection**
  - **Validates: Requirements 1.3**

- [x] 12. Create integration tests for tenant isolation
  - Create test for same-tenant position access
  - Create test for cross-tenant position access rejection
  - Create test for position tenant association on upload
  - Create test for query tenant filtering
  - Create test for multi-tenant schema routing
  - _Requirements: 3.1, 3.2, 3.3, 3.4, 8.1, 8.2, 8.3, 8.4_

- [ ]* 12.1 Write property test for cross-tenant access rejection
  - **Feature: position-management-keycloak-integration, Property 11: Tenant Isolation - Cross-Tenant Access Rejection**
  - **Validates: Requirements 3.2**

- [x] 13. Create integration tests for audit logging
  - Create test for audit log creation on upload
  - Create test for audit log creation on update
  - Create test for audit log creation on delete
  - Create test for audit log completeness
  - Create test for audit log tenant filtering
  - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5_

- [ ]* 13.1 Write property test for audit log completeness
  - **Feature: position-management-keycloak-integration, Property 17: Audit Log Completeness**
  - **Validates: Requirements 4.4**

- [x] 14. Create integration tests for inter-service communication
  - Create test for inter-service X-TENANT-ID header propagation
  - Create test for inter-service Authorization header propagation
  - Create test for inter-service retry logic
  - Create test for inter-service response propagation
  - _Requirements: 5.1, 5.2, 5.3, 5.4_

- [ ]* 14.1 Write property test for inter-service header propagation
  - **Feature: position-management-keycloak-integration, Property 20: Inter-Service Authorization Header Propagation**
  - **Validates: Requirements 5.2**

- [x] 15. Create integration tests for error handling
  - Create test for token validation error handling
  - Create test for authorization error handling
  - Create test for missing tenant context error handling
  - Create test for internal error handling
  - _Requirements: 7.1, 7.2, 7.3, 7.4_

- [ ]* 15.1 Write property test for authorization error handling
  - **Feature: position-management-keycloak-integration, Property 28: Authorization Error Handling**
  - **Validates: Requirements 7.2**

- [x] 16. Create integration tests for React frontend
  - Create test for role extraction from token
  - Create test for role-based UI rendering
  - Create test for UI element disabling for unauthorized users
  - Create test for UI update on role change
  - _Requirements: 10.1, 10.2, 10.3, 10.4_

- [ ]* 16.1 Write property test for frontend role extraction
  - **Feature: position-management-keycloak-integration, Property 39: Frontend Role Extraction**
  - **Validates: Requirements 10.1**

- [x] 17. Update Docker Compose for local development
  - Ensure Keycloak service is running
  - Ensure Position Management Service can connect to Keycloak
  - Ensure Position Management Service can connect to PostgreSQL
  - Ensure Position Management Service can connect to audit logging service
  - _Requirements: 1.1, 6.1_

- [x] 18. Create documentation for Keycloak integration
  - Create KEYCLOAK_INTEGRATION.md with setup instructions
  - Create RBAC_GUIDE.md for role-based access control
  - Create TENANT_ISOLATION.md for multi-tenant setup
  - Create AUDIT_LOGGING_GUIDE.md for audit logging
  - Create TROUBLESHOOTING.md for common issues
  - _Requirements: All_

- [x] 19. Checkpoint - Ensure all tests pass
  - Ensure all unit tests pass, ask the user if questions arise.

- [x] 20. Final Checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.

</content>
</invoke>