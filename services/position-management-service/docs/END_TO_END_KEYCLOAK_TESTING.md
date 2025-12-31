# End-to-End Testing Guide: Position Management Service with Keycloak

This guide walks you through testing the Position Management Service fully integrated with Keycloak OAuth2 authentication, role-based access control (RBAC), multi-tenancy, and audit logging.

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                     React Frontend                              │
│                  (http://localhost:3000)                        │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ↓ OAuth2 Login
┌─────────────────────────────────────────────────────────────────┐
│                    Keycloak Server                              │
│              (http://localhost:8180)                            │
│  - Realm: risk-valuation                                        │
│  - Roles: admin, analyst, viewer                                │
│  - Clients: position-service, react-frontend                    │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ↓ JWT Token + X-TENANT-ID
┌─────────────────────────────────────────────────────────────────┐
│          Position Management Service                            │
│              (http://localhost:8080)                            │
│  - OAuth2 Resource Server                                       │
│  - RBAC Enforcement                                             │
│  - Multi-Tenant Schema Routing                                  │
│  - Audit Logging                                                │
└────────────────────────┬────────────────────────────────────────┘
                         │
        ┌────────────────┼────────────────┐
        ↓                ↓                ↓
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│ PostgreSQL   │  │ Audit Log    │  │ Inter-Service│
│ (Tenants)    │  │ Service      │  │ Calls        │
└──────────────┘  └──────────────┘  └──────────────┘
```

## Prerequisites

- Java 17+
- Maven 3.8.0+
- Docker & Docker Compose
- curl or Postman
- PostgreSQL client (optional)

## Phase 1: Infrastructure Setup

### Step 1.1: Start Keycloak

```bash
cd services/keycloak-auth-service

# Start Keycloak with PostgreSQL backend
docker-compose up -d

# Wait for Keycloak to be ready (30-60 seconds)
docker-compose logs keycloak | grep "Keycloak.*started"

# Verify Keycloak is accessible
curl http://localhost:8180/realms/risk-valuation
```

Expected output: JSON with realm configuration

### Step 1.2: Verify Keycloak Realm Configuration

```bash
# Check realm exists
curl http://localhost:8180/realms/risk-valuation | jq '.realm'

# Expected output: "risk-valuation"

# Get public keys for token validation
curl http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs | jq '.keys | length'

# Expected output: 1 (or more)
```

### Step 1.3: Start Position Management Service Database

```bash
cd services/position-management-service

# Start PostgreSQL
docker-compose up -d postgres

# Wait for PostgreSQL to be ready
docker-compose logs postgres | grep "database system is ready"

# Verify database is accessible
docker-compose exec postgres psql -U postgres -d position_db -c "SELECT 1"
```

Expected output: `1`

### Step 1.4: Build Position Management Service

```bash
cd services/position-management-service

# Clean build (runs all 42 tests)
mvn clean install

# Expected output: BUILD SUCCESS
```

### Step 1.5: Start Position Management Service

```bash
cd services/position-management-service

# Run the application
mvn spring-boot:run

# Wait for startup (30-60 seconds)
# Expected output: "Started PositionManagementServiceApplication"
```

### Step 1.6: Verify Service Health

In a new terminal:

```bash
# Check application health
curl http://localhost:8080/api/actuator/health

# Expected response:
# {"status":"UP"}

# Check OAuth2 configuration
curl http://localhost:8080/api/actuator/health/livenessState

# Expected response:
# {"status":"UP"}
```

## Phase 2: Keycloak User and Role Setup

### Step 2.1: Create Test Users in Keycloak

Access Keycloak Admin Console:
- URL: http://localhost:8180/admin
- Username: admin
- Password: admin

Or use the initialization script:

```bash
cd services/keycloak-auth-service/scripts

# Run the initialization script
./init-roles-permissions.sh

# This creates:
# - Roles: admin, analyst, viewer
# - Users: alice (admin), bob (analyst), charlie (viewer)
```

### Step 2.2: Verify Users and Roles

```bash
# Get admin token
ADMIN_TOKEN=$(curl -s -X POST http://localhost:8180/realms/master/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=admin-cli&username=admin&password=admin" | jq -r '.access_token')

# List users in risk-valuation realm
curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/users \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | {username, email}'

# Expected output:
# {
#   "username": "alice",
#   "email": "alice@example.com"
# }
# {
#   "username": "bob",
#   "email": "bob@example.com"
# }
# {
#   "username": "charlie",
#   "email": "charlie@example.com"
# }
```

## Phase 3: Tenant Setup

### Step 3.1: Create Tenants

Create two tenants for testing:

```bash
# Create tenant ABC
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Acme Corporation"
  }'

# Expected response (201 Created):
# {
#   "message": "Tenant created successfully",
#   "tenantId": "ABC",
#   "name": "Acme Corporation",
#   "schemaName": "tenant_abc",
#   "isActive": true
# }

# Create tenant XYZ
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "XYZ",
    "name": "XYZ Bank"
  }'

# Expected response (201 Created):
# {
#   "message": "Tenant created successfully",
#   "tenantId": "XYZ",
#   "name": "XYZ Bank",
#   "schemaName": "tenant_xyz",
#   "isActive": true
# }
```

### Step 3.2: Verify Tenant Schemas Created

```bash
# Connect to PostgreSQL
docker-compose exec postgres psql -U postgres -d position_db

# Inside psql:

# List all schemas
\dn

# Expected output:
#   public | postgres
#   tenant_abc | postgres
#   tenant_xyz | postgres

# List tenants
SELECT tenant_id, name, is_active FROM public.tenant;

# Expected output:
#  tenant_id |       name       | is_active
# -----------+------------------+-----------
#  ABC       | Acme Corporation | t
#  XYZ       | XYZ Bank         | t

# Exit psql
\q
```

## Phase 4: OAuth2 Token Generation

### Step 4.1: Get Token for Admin User (Alice)

```bash
# Get access token for alice (admin role)
ALICE_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<your-secret>&username=alice&password=alice123&scope=openid profile email" | jq -r '.access_token')

echo "Alice Token: $ALICE_TOKEN"

# Decode token to verify claims
echo $ALICE_TOKEN | cut -d'.' -f2 | base64 -d | jq '.'

# Expected claims:
# {
#   "sub": "alice-uuid",
#   "preferred_username": "alice",
#   "email": "alice@example.com",
#   "tenant_id": "ABC",
#   "roles": ["admin"],
#   "iat": 1234567890,
#   "exp": 1234571490
# }
```

### Step 4.2: Get Token for Analyst User (Bob)

```bash
# Get access token for bob (analyst role)
BOB_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<your-secret>&username=bob&password=bob123&scope=openid profile email" | jq -r '.access_token')

echo "Bob Token: $BOB_TOKEN"

# Decode token to verify claims
echo $BOB_TOKEN | cut -d'.' -f2 | base64 -d | jq '.'

# Expected claims:
# {
#   "sub": "bob-uuid",
#   "preferred_username": "bob",
#   "email": "bob@example.com",
#   "tenant_id": "ABC",
#   "roles": ["analyst"],
#   "iat": 1234567890,
#   "exp": 1234571490
# }
```

### Step 4.3: Get Token for Viewer User (Charlie)

```bash
# Get access token for charlie (viewer role)
CHARLIE_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<your-secret>&username=charlie&password=charlie123&scope=openid profile email" | jq -r '.access_token')

echo "Charlie Token: $CHARLIE_TOKEN"

# Decode token to verify claims
echo $CHARLIE_TOKEN | cut -d'.' -f2 | base64 -d | jq '.'

# Expected claims:
# {
#   "sub": "charlie-uuid",
#   "preferred_username": "charlie",
#   "email": "charlie@example.com",
#   "tenant_id": "ABC",
#   "roles": ["viewer"],
#   "iat": 1234567890,
#   "exp": 1234571490
# }
```

## Phase 5: RBAC Testing

### Step 5.1: Test Upload Permission (Analyst Role)

```bash
# Bob (analyst) should be able to upload
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $BOB_TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -F "file=@sample-positions.csv"

# Expected response (200 OK):
# {
#   "message": "Position file uploaded successfully",
#   "uploadId": "upload-123",
#   "status": "PROCESSING"
# }
```

### Step 5.2: Test Upload Permission Denied (Viewer Role)

```bash
# Charlie (viewer) should NOT be able to upload
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $CHARLIE_TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -F "file=@sample-positions.csv"

# Expected response (403 Forbidden):
# {
#   "error": "Forbidden",
#   "message": "Insufficient permissions for this operation",
#   "timestamp": "2024-01-15T10:30:00Z"
# }
```

### Step 5.3: Test Retrieval Permission (All Roles)

```bash
# All roles should be able to retrieve positions

# Alice (admin)
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC"

# Bob (analyst)
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $BOB_TOKEN" \
  -H "X-TENANT-ID: ABC"

# Charlie (viewer)
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $CHARLIE_TOKEN" \
  -H "X-TENANT-ID: ABC"

# Expected response (200 OK) for all:
# {
#   "positions": [...]
# }
```

### Step 5.4: Test Delete Permission (Admin Only)

```bash
# Alice (admin) should be able to delete
curl -X DELETE http://localhost:8080/api/positions/position-123 \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC"

# Expected response (200 OK):
# {
#   "message": "Position deleted successfully"
# }

# Bob (analyst) should NOT be able to delete
curl -X DELETE http://localhost:8080/api/positions/position-456 \
  -H "Authorization: Bearer $BOB_TOKEN" \
  -H "X-TENANT-ID: ABC"

# Expected response (403 Forbidden):
# {
#   "error": "Forbidden",
#   "message": "Insufficient permissions for this operation"
# }
```

## Phase 6: Multi-Tenancy Testing

### Step 6.1: Create Positions in Tenant ABC

```bash
# Alice creates position in ABC
curl -X POST http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Position ABC-001",
    "description": "Test position in ABC"
  }'

# Expected response (201 Created):
# {
#   "id": "pos-abc-001",
#   "name": "Position ABC-001",
#   "tenantId": "ABC"
# }
```

### Step 6.2: Create Positions in Tenant XYZ

```bash
# Get token for XYZ tenant
XYZ_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<your-secret>&username=alice&password=alice123&scope=openid profile email" | jq -r '.access_token')

# Alice creates position in XYZ
curl -X POST http://localhost:8080/api/positions \
  -H "Authorization: Bearer $XYZ_TOKEN" \
  -H "X-TENANT-ID: XYZ" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Position XYZ-001",
    "description": "Test position in XYZ"
  }'

# Expected response (201 Created):
# {
#   "id": "pos-xyz-001",
#   "name": "Position XYZ-001",
#   "tenantId": "XYZ"
# }
```

### Step 6.3: Test Cross-Tenant Access Rejection

```bash
# Try to access ABC position with XYZ token
curl -X GET http://localhost:8080/api/positions/pos-abc-001 \
  -H "Authorization: Bearer $XYZ_TOKEN" \
  -H "X-TENANT-ID: XYZ"

# Expected response (403 Forbidden or 404 Not Found):
# {
#   "error": "Forbidden",
#   "message": "Access denied to position in different tenant"
# }
```

### Step 6.4: Verify Tenant Isolation in Database

```bash
# Connect to PostgreSQL
docker-compose exec postgres psql -U postgres -d position_db

# Inside psql:

# Check ABC tenant schema
\c position_db
SET search_path TO tenant_abc;
SELECT * FROM position_metadata;

# Expected output: Only ABC positions

# Check XYZ tenant schema
SET search_path TO tenant_xyz;
SELECT * FROM position_metadata;

# Expected output: Only XYZ positions

# Exit psql
\q
```

## Phase 7: Audit Logging Testing

### Step 7.1: Verify Audit Logs Created

```bash
# Get audit logs for ABC tenant
curl -X GET "http://localhost:8080/api/audit-logs?tenantId=ABC&action=UPLOAD" \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC"

# Expected response (200 OK):
# {
#   "logs": [
#     {
#       "id": "audit-123",
#       "tenantId": "ABC",
#       "userId": "alice-uuid",
#       "username": "alice",
#       "action": "UPLOAD",
#       "resource": "position-123",
#       "status": "SUCCESS",
#       "timestamp": "2024-01-15T10:30:00Z"
#     }
#   ]
# }
```

### Step 7.2: Verify Audit Log Completeness

```bash
# Get all audit logs for ABC tenant
curl -X GET "http://localhost:8080/api/audit-logs?tenantId=ABC" \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC"

# Expected response includes logs for:
# - UPLOAD operations
# - RETRIEVE operations
# - UPDATE operations
# - DELETE operations
# - FAILED operations (if any)
```

### Step 7.3: Verify Audit Log Isolation

```bash
# Get audit logs for ABC tenant
curl -X GET "http://localhost:8080/api/audit-logs?tenantId=ABC" \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC" | jq '.logs | length'

# Get audit logs for XYZ tenant
curl -X GET "http://localhost:8080/api/audit-logs?tenantId=XYZ" \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: XYZ" | jq '.logs | length'

# Expected: Different counts, no cross-tenant logs
```

## Phase 8: Error Handling Testing

### Step 8.1: Test Missing Token

```bash
# Request without Authorization header
curl -X GET http://localhost:8080/api/positions \
  -H "X-TENANT-ID: ABC"

# Expected response (401 Unauthorized):
# {
#   "error": "Unauthorized",
#   "message": "Missing or invalid authentication token"
# }
```

### Step 8.2: Test Invalid Token

```bash
# Request with invalid token
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer invalid-token-xyz" \
  -H "X-TENANT-ID: ABC"

# Expected response (401 Unauthorized):
# {
#   "error": "Unauthorized",
#   "message": "Invalid token signature"
# }
```

### Step 8.3: Test Missing Tenant Context

```bash
# Request without X-TENANT-ID header
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN"

# Expected response (400 Bad Request):
# {
#   "error": "Bad Request",
#   "message": "Missing X-TENANT-ID header"
# }
```

### Step 8.4: Test Invalid Tenant ID Format

```bash
# Request with invalid tenant ID (not 3 letters)
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABCD"

# Expected response (400 Bad Request):
# {
#   "error": "Bad Request",
#   "message": "Invalid tenant ID format"
# }
```

## Phase 9: Integration Tests

### Step 9.1: Run All Tests

```bash
cd services/position-management-service

# Run all tests
mvn test

# Expected output:
# Tests run: 42, Failures: 0, Errors: 0, Skipped: 0
# BUILD SUCCESS
```

### Step 9.2: Run Specific Test Classes

```bash
# Run authentication tests
mvn test -Dtest=AuthenticationAuthorizationIntegrationTest

# Run tenant isolation tests
mvn test -Dtest=TenantIsolationIntegrationTest

# Run audit logging tests
mvn test -Dtest=AuditLoggingIntegrationTest

# Run error handling tests
mvn test -Dtest=ErrorHandlingIntegrationTest
```

### Step 9.3: Run Property-Based Tests

```bash
# Run property tests
mvn test -Dtest=*PropertyTest

# Expected output:
# All property tests pass with 100+ iterations each
```

## Phase 10: Cleanup

### Step 10.1: Stop Services

```bash
# Stop Position Management Service
# Press Ctrl+C in the terminal running mvn spring-boot:run

# Stop PostgreSQL
cd services/position-management-service
docker-compose down

# Stop Keycloak
cd services/keycloak-auth-service
docker-compose down
```

### Step 10.2: Clean Up Volumes (Optional)

```bash
# WARNING: This deletes all data

# Remove Position Management Service volumes
cd services/position-management-service
docker-compose down -v

# Remove Keycloak volumes
cd services/keycloak-auth-service
docker-compose down -v
```

## Troubleshooting

### Keycloak Won't Start

```bash
# Check logs
docker-compose logs keycloak

# Restart Keycloak
docker-compose restart keycloak

# If still failing, remove and recreate
docker-compose down -v
docker-compose up -d
```

### Position Service Won't Connect to Keycloak

```bash
# Verify Keycloak is accessible
curl http://localhost:8180/realms/risk-valuation

# Check service logs for OAuth2 errors
tail -f logs/position-service.log | grep -i oauth

# Verify application.yml has correct Keycloak URL
cat services/position-management-service/src/main/resources/application.yml | grep -A5 oauth2
```

### Token Validation Fails

```bash
# Verify token is valid
echo $ALICE_TOKEN | cut -d'.' -f2 | base64 -d | jq '.'

# Check token expiration
echo $ALICE_TOKEN | cut -d'.' -f2 | base64 -d | jq '.exp'

# Get new token if expired
ALICE_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<your-secret>&username=alice&password=alice123" | jq -r '.access_token')
```

### Cross-Tenant Access Not Blocked

```bash
# Verify tenant context validation is enabled
grep -r "TenantContextValidator" services/position-management-service/src/main/java

# Check application.yml for tenant validation configuration
cat services/position-management-service/src/main/resources/application.yml | grep -A5 tenant

# Verify X-TENANT-ID header is being checked
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: INVALID"
```

## Summary Checklist

- [ ] Keycloak running and accessible
- [ ] Position Management Service running and connected to Keycloak
- [ ] PostgreSQL running with tenant schemas created
- [ ] Test users created (alice, bob, charlie)
- [ ] Tenants created (ABC, XYZ)
- [ ] OAuth2 tokens generated successfully
- [ ] RBAC enforcement working (upload, delete permissions)
- [ ] Multi-tenancy isolation verified
- [ ] Audit logs created and isolated
- [ ] Error handling working correctly
- [ ] All 42 tests passing
- [ ] Property-based tests passing

## Next Steps

1. **Deploy to staging** - Use Docker Compose for multi-service deployment
2. **Load testing** - Test with multiple concurrent users
3. **Security audit** - Review token handling and RBAC implementation
4. **Performance tuning** - Optimize database queries and caching
5. **Documentation** - Update API documentation with OAuth2 flows

## References

- [Keycloak Integration Guide](KEYCLOAK_INTEGRATION.md)
- [RBAC Guide](RBAC_GUIDE.md)
- [Tenant Isolation Guide](TENANT_ISOLATION.md)
- [Audit Logging Guide](AUDIT_LOGGING_GUIDE.md)
- [Troubleshooting Guide](TROUBLESHOOTING.md)

---

**Last Updated:** December 15, 2024
**Status:** Ready for end-to-end testing ✅
