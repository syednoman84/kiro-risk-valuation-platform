# End-to-End Integration Testing Guide

## Overview

This guide provides comprehensive instructions for performing end-to-end integration testing of the Tenant Management Service and Position Management Service. The tests verify the complete workflow including tenant creation, position creation, tenant isolation, RBAC enforcement, and audit logging.

## Architecture Overview

The platform uses a microservices architecture with the following components:

```
┌─────────────────────────────────────────────────────────────────┐
│                    Keycloak Server                              │
│              (OAuth2 Identity Provider)                         │
└────────────────────────┬────────────────────────────────────────┘
                         │
        ┌────────────────┼────────────────┐
        ↓                ↓                ↓
┌──────────────────┐ ┌──────────────────┐ ┌──────────────────┐
│ Tenant Service   │ │ Position Service │ │ Audit Service    │
│ (Port 8081)      │ │ (Port 8080)      │ │ (Port 8082)      │
│                  │ │                  │ │                  │
│ Manages tenants  │ │ Manages positions│ │ Logs operations  │
│ and schemas      │ │ and files        │ │                  │
└────────┬─────────┘ └────────┬─────────┘ └────────┬─────────┘
         │                    │                    │
         ↓                    ↓                    ↓
┌──────────────────┐ ┌──────────────────┐ ┌──────────────────┐
│ Tenant DB        │ │ Position DB      │ │ Audit DB         │
│ (Port 5435)      │ │ (Port 5432)      │ │ (Port 5434)      │
│                  │ │                  │ │                  │
│ public schema    │ │ public schema    │ │ public schema    │
│ tenant_abc       │ │ position data    │ │ audit_logs       │
│ tenant_xyz       │ │                  │ │                  │
└──────────────────┘ └──────────────────┘ └──────────────────┘
```

**Key Integration Points:**
- Position Service calls Tenant Service to validate tenant context
- Position Service uses tenant schema name for data routing
- All services authenticate via Keycloak OAuth2
- Audit Service logs operations from all services

## Test Scenarios

### Scenario 1: Create Multiple Tenants and Verify Isolation

**Objective:** Verify that multiple tenants can be created and are properly isolated from each other.

**Steps:**
1. Start Keycloak, PostgreSQL, Tenant Service, and Position Service
2. Create tenant ABC via Tenant Service API
3. Create tenant XYZ via Tenant Service API
4. Verify both tenants exist in the database
5. Verify each tenant has its own PostgreSQL schema (tenant_abc, tenant_xyz)
6. Verify audit logs are created for both tenants

**Expected Results:**
- Both tenants are created successfully
- Each tenant has a unique schema
- Audit logs show CREATE operations for both tenants
- Tenants are isolated from each other

### Scenario 2: RBAC Enforcement

**Objective:** Verify that role-based access control is properly enforced.

**Steps:**
1. Attempt to create a tenant with ANALYST role (should fail)
2. Attempt to update a tenant with ANALYST role (should fail)
3. Attempt to delete a tenant with ANALYST role (should fail)
4. Create a tenant with TENANT_ADMIN role (should succeed)
5. List tenants with ADMIN role (should succeed)

**Expected Results:**
- Non-admin users receive 403 Forbidden errors
- Admin users can perform all operations
- Authorization is properly enforced at the controller level

### Scenario 3: Audit Logging

**Objective:** Verify that all operations are properly logged.

**Steps:**
1. Create a tenant
2. Update the tenant
3. Deactivate the tenant
4. Activate the tenant
5. Query audit logs for the tenant

**Expected Results:**
- Audit logs contain entries for CREATE, UPDATE, DEACTIVATE, and ACTIVATE
- Each log entry includes user ID, username, action, resource, status, and timestamp
- All operations show SUCCESS status

### Scenario 4: Tenant Activation/Deactivation Workflow

**Objective:** Verify that tenants can be activated and deactivated.

**Steps:**
1. Create a tenant (should be active by default)
2. Deactivate the tenant
3. Verify tenant is marked as inactive
4. Activate the tenant
5. Verify tenant is marked as active

**Expected Results:**
- Tenant is created in active state
- Deactivation sets isActive to false
- Activation sets isActive to true
- Audit logs show DEACTIVATE and ACTIVATE operations

### Scenario 5: Tenant Deletion and Cleanup

**Objective:** Verify that tenant deletion properly cleans up all associated resources.

**Steps:**
1. Create a tenant
2. Verify tenant exists in database
3. Verify tenant schema exists
4. Delete the tenant
5. Verify tenant is removed from database
6. Verify tenant schema is dropped
7. Verify audit logs are cleaned up

**Expected Results:**
- Tenant is removed from the public schema
- Tenant schema is dropped from PostgreSQL
- Audit logs for the tenant are removed
- No orphaned data remains

### Scenario 6: Tenant Validation for Inter-Service Communication

**Objective:** Verify that the Tenant Service can validate tenants for other services.

**Steps:**
1. Create a tenant via Tenant Service
2. Call GET /api/tenants/{id} to retrieve tenant information
3. Verify response includes all required fields (tenantId, name, schemaName, isActive, createdAt, updatedAt)
4. Use the schema name to route Position Service requests to the correct schema

**Expected Results:**
- Tenant information is complete and accurate
- Schema name is correctly formatted (tenant_<id>)
- Position Service can use the schema name for routing

### Scenario 7: Error Handling and Validation

**Objective:** Verify that error handling and validation work correctly.

**Steps:**
1. Attempt to create a tenant with invalid ID format (e.g., "ABCD" - 4 letters)
2. Attempt to create a duplicate tenant
3. Attempt to retrieve a non-existent tenant
4. Verify appropriate HTTP status codes and error messages

**Expected Results:**
- Invalid tenant ID returns 400 Bad Request
- Duplicate tenant ID returns 409 Conflict
- Non-existent tenant returns 404 Not Found
- Error responses include descriptive messages

### Scenario 8: Complete Workflow

**Objective:** Verify the complete workflow from tenant creation to deletion.

**Steps:**
1. Create tenant ABC
2. Create tenant XYZ
3. Update tenant ABC
4. List all tenants
5. Deactivate tenant ABC
6. Activate tenant ABC
7. Delete tenant ABC
8. Verify tenant ABC is deleted
9. Verify tenant XYZ still exists
10. Verify audit logs for all operations

**Expected Results:**
- All operations complete successfully
- Audit logs show all operations
- Tenant isolation is maintained
- Cleanup is complete

## Running the Tests

### Prerequisites

1. Docker and Docker Compose installed
2. Maven 3.9+ installed
3. Java 17+ installed
4. PostgreSQL 15+ (or use Docker Compose)
5. Keycloak (or use Docker Compose)

### Using Docker Compose

```bash
# Start all services
docker-compose up -d

# Wait for services to be healthy
docker-compose ps

# Run the tests
mvn test -Dtest=EndToEndIntegrationTest -f services/tenant-management-service/pom.xml

# Stop all services
docker-compose down
```

### Manual Testing with cURL

#### 1. Get Keycloak Token

```bash
# Get admin token
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=admin-cli" \
  -d "username=admin" \
  -d "password=admin_password" \
  -d "grant_type=password"
```

#### 2. Create Tenant

```bash
curl -X POST http://localhost:8081/api/tenants \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
    "tenantId": "ABC",
    "name": "Test Tenant",
    "description": "Test Description"
  }'
```

#### 3. Get Tenant

```bash
curl -X GET http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <token>"
```

#### 4. Update Tenant

```bash
curl -X PUT http://localhost:8081/api/tenants/ABC \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
    "tenantId": "ABC",
    "name": "Updated Tenant",
    "description": "Updated Description"
  }'
```

#### 5. List Tenants

```bash
curl -X GET "http://localhost:8081/api/tenants?page=0&size=20" \
  -H "Authorization: Bearer <token>"
```

#### 6. Deactivate Tenant

```bash
curl -X POST http://localhost:8081/api/tenants/ABC/deactivate \
  -H "Authorization: Bearer <token>"
```

#### 7. Activate Tenant

```bash
curl -X POST http://localhost:8081/api/tenants/ABC/activate \
  -H "Authorization: Bearer <token>"
```

#### 8. Delete Tenant

```bash
curl -X DELETE http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <token>"
```

## Verification Checklist

### Tenant Creation
- [ ] Tenant is created with correct ID, name, and description
- [ ] Tenant is marked as active by default
- [ ] PostgreSQL schema is created (tenant_<id>)
- [ ] Audit log entry is created with CREATE action
- [ ] Response includes all required fields

### Tenant Isolation
- [ ] Multiple tenants can be created
- [ ] Each tenant has its own schema
- [ ] Data in one schema is not visible in another
- [ ] Audit logs are separate for each tenant

### RBAC Enforcement
- [ ] Non-admin users cannot create tenants (403 Forbidden)
- [ ] Non-admin users cannot update tenants (403 Forbidden)
- [ ] Non-admin users cannot delete tenants (403 Forbidden)
- [ ] Admin users can perform all operations
- [ ] Authorization is checked at the controller level

### Audit Logging
- [ ] CREATE operations are logged
- [ ] UPDATE operations are logged
- [ ] DELETE operations are logged
- [ ] ACTIVATE operations are logged
- [ ] DEACTIVATE operations are logged
- [ ] Each log entry includes user ID, username, action, resource, status, and timestamp
- [ ] All operations show SUCCESS status

### Error Handling
- [ ] Invalid tenant ID format returns 400 Bad Request
- [ ] Duplicate tenant ID returns 409 Conflict
- [ ] Non-existent tenant returns 404 Not Found
- [ ] Missing authorization returns 401 Unauthorized
- [ ] Insufficient permissions return 403 Forbidden

### Inter-Service Communication
- [ ] Position Service can retrieve tenant information
- [ ] Position Service can validate tenant existence
- [ ] Position Service can use schema name for routing
- [ ] Tenant context is properly propagated

## Troubleshooting

### Services Won't Start

**Issue:** Docker containers fail to start

**Solution:**
1. Check Docker is running: `docker ps`
2. Check logs: `docker-compose logs <service>`
3. Ensure ports are not in use: `lsof -i :8080`
4. Clean up and restart: `docker-compose down -v && docker-compose up -d`

### Database Connection Errors

**Issue:** "Connection refused" errors

**Solution:**
1. Wait for PostgreSQL to be healthy: `docker-compose ps`
2. Check database credentials in application.yml
3. Verify database is running: `docker exec <db-container> psql -U postgres -c "SELECT 1"`

### Authentication Errors

**Issue:** "Invalid token" or "Unauthorized" errors

**Solution:**
1. Verify Keycloak is running: `curl http://localhost:8180/health`
2. Get a fresh token
3. Verify token is included in Authorization header
4. Check token expiration

### Schema Not Created

**Issue:** Tenant schema is not created

**Solution:**
1. Check PostgreSQL logs: `docker-compose logs tenant-db`
2. Verify schema creation SQL is correct
3. Check database permissions
4. Manually create schema: `docker exec <db-container> psql -U postgres -d tenant_management -c "CREATE SCHEMA tenant_abc"`

## Performance Considerations

- Tenant creation typically takes < 100ms
- Tenant retrieval typically takes < 50ms
- Schema creation typically takes < 500ms
- Audit logging is asynchronous and should not impact performance

## Security Considerations

- All endpoints require OAuth2 authentication
- RBAC is enforced at the controller level
- Tenant isolation is enforced at the database schema level
- Audit logs capture all operations for compliance
- Sensitive data (passwords, tokens) are not logged

## Next Steps

1. Run the automated tests: `mvn test -Dtest=EndToEndIntegrationTest`
2. Perform manual testing using cURL commands
3. Verify all scenarios pass
4. Check audit logs for completeness
5. Verify tenant isolation
6. Test inter-service communication with Position Service
7. Document any issues or improvements

## References

- [Tenant Management Service API Documentation](services/tenant-management-service/docs/API.md)
- [Tenant Management Service Architecture](services/tenant-management-service/docs/ARCHITECTURE.md)
- [Tenant Management Service Setup](services/tenant-management-service/docs/SETUP.md)
- [Position Management Service Integration](services/position-management-service/README.md)
- [Keycloak Setup Guide](services/keycloak-auth-service/docs/SETUP.md)
- [Docker Compose Configuration](docker-compose.yml)
- [Quick Start Guide](QUICK_START.md)
- [Docker Compose Setup](DOCKER_COMPOSE_SETUP.md)
