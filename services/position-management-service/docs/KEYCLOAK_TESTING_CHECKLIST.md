# Keycloak Integration Testing Checklist

Quick reference for testing Position Management Service with Keycloak.

## Pre-Flight Checks

- [ ] Java 17+ installed: `java -version`
- [ ] Maven 3.8.0+ installed: `mvn -version`
- [ ] Docker & Docker Compose installed: `docker --version && docker-compose --version`
- [ ] Ports available: 8080 (service), 8180 (Keycloak), 5432 (PostgreSQL)
- [ ] All source code committed

## Infrastructure Setup (10 minutes)

### Terminal 1: Keycloak

```bash
cd services/keycloak-auth-service
docker-compose up -d
# Wait for: "Keycloak X.X.X started"
```

- [ ] Keycloak running: `curl http://localhost:8180/realms/risk-valuation`
- [ ] Admin console accessible: http://localhost:8180/admin (admin/admin)

### Terminal 2: PostgreSQL

```bash
cd services/position-management-service
docker-compose up -d postgres
# Wait for: "database system is ready"
```

- [ ] PostgreSQL running: `docker-compose ps`
- [ ] Database accessible: `docker-compose exec postgres psql -U postgres -d position_db -c "SELECT 1"`

### Terminal 3: Position Service

```bash
cd services/position-management-service
mvn clean install
mvn spring-boot:run
# Wait for: "Started PositionManagementServiceApplication"
```

- [ ] Service running: `curl http://localhost:8080/api/actuator/health`
- [ ] OAuth2 configured: Check logs for "Configuring Spring Security OAuth2"

## User & Role Setup (5 minutes)

### Create Users in Keycloak

```bash
cd services/keycloak-auth-service/scripts
./init-roles-permissions.sh
```

- [ ] Roles created: admin, analyst, viewer
- [ ] Users created: alice (admin), bob (analyst), charlie (viewer)
- [ ] Verify in admin console: http://localhost:8180/admin/realms/risk-valuation/users

## Tenant Setup (2 minutes)

### Create Tenants

```bash
# Tenant ABC
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId":"ABC","name":"Acme Corporation"}'

# Tenant XYZ
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId":"XYZ","name":"XYZ Bank"}'
```

- [ ] ABC tenant created (201 response)
- [ ] XYZ tenant created (201 response)
- [ ] Schemas created: `docker-compose exec postgres psql -U postgres -d position_db -c "\dn"`

## Token Generation (3 minutes)

### Get Tokens

```bash
# Alice (admin)
ALICE_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=alice&password=alice123" | jq -r '.access_token')

# Bob (analyst)
BOB_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=bob&password=bob123" | jq -r '.access_token')

# Charlie (viewer)
CHARLIE_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=charlie&password=charlie123" | jq -r '.access_token')
```

- [ ] Alice token obtained
- [ ] Bob token obtained
- [ ] Charlie token obtained
- [ ] Tokens contain correct roles: `echo $ALICE_TOKEN | cut -d'.' -f2 | base64 -d | jq '.roles'`

## RBAC Testing (5 minutes)

### Upload Permission (Analyst/Admin Only)

```bash
# Bob (analyst) - should succeed
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $BOB_TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -F "file=@sample.csv"

# Charlie (viewer) - should fail with 403
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $CHARLIE_TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -F "file=@sample.csv"
```

- [ ] Analyst can upload (200 OK)
- [ ] Viewer cannot upload (403 Forbidden)

### Retrieval Permission (All Roles)

```bash
# All roles should be able to retrieve
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC"

curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $BOB_TOKEN" \
  -H "X-TENANT-ID: ABC"

curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $CHARLIE_TOKEN" \
  -H "X-TENANT-ID: ABC"
```

- [ ] Admin can retrieve (200 OK)
- [ ] Analyst can retrieve (200 OK)
- [ ] Viewer can retrieve (200 OK)

### Delete Permission (Admin Only)

```bash
# Alice (admin) - should succeed
curl -X DELETE http://localhost:8080/api/positions/pos-123 \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC"

# Bob (analyst) - should fail with 403
curl -X DELETE http://localhost:8080/api/positions/pos-456 \
  -H "Authorization: Bearer $BOB_TOKEN" \
  -H "X-TENANT-ID: ABC"
```

- [ ] Admin can delete (200 OK)
- [ ] Analyst cannot delete (403 Forbidden)

## Multi-Tenancy Testing (5 minutes)

### Tenant Isolation

```bash
# Create position in ABC
curl -X POST http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{"name":"ABC Position"}'

# Try to access with XYZ token
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: XYZ"
```

- [ ] Position created in ABC
- [ ] XYZ tenant cannot see ABC positions
- [ ] Database schemas isolated: `docker-compose exec postgres psql -U postgres -d position_db -c "SET search_path TO tenant_abc; SELECT * FROM position_metadata;"`

## Error Handling Testing (3 minutes)

### Missing Token

```bash
curl -X GET http://localhost:8080/api/positions \
  -H "X-TENANT-ID: ABC"
```

- [ ] Returns 401 Unauthorized

### Invalid Token

```bash
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer invalid-token" \
  -H "X-TENANT-ID: ABC"
```

- [ ] Returns 401 Unauthorized

### Missing Tenant Context

```bash
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN"
```

- [ ] Returns 400 Bad Request

### Invalid Tenant ID Format

```bash
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABCD"
```

- [ ] Returns 400 Bad Request

## Audit Logging Testing (3 minutes)

### Verify Audit Logs

```bash
# Get audit logs
curl -X GET "http://localhost:8080/api/audit-logs?tenantId=ABC" \
  -H "Authorization: Bearer $ALICE_TOKEN" \
  -H "X-TENANT-ID: ABC"
```

- [ ] Audit logs created for operations
- [ ] Logs contain: userId, username, action, resource, status, timestamp
- [ ] Logs are tenant-isolated

## Unit & Integration Tests (5 minutes)

### Run All Tests

```bash
cd services/position-management-service
mvn test
```

- [ ] All 42 tests pass
- [ ] No failures or errors
- [ ] Build successful

### Run Specific Test Suites

```bash
# Authentication tests
mvn test -Dtest=AuthenticationAuthorizationIntegrationTest

# Tenant isolation tests
mvn test -Dtest=TenantIsolationIntegrationTest

# Audit logging tests
mvn test -Dtest=AuditLoggingIntegrationTest

# Error handling tests
mvn test -Dtest=ErrorHandlingIntegrationTest
```

- [ ] Authentication tests pass
- [ ] Tenant isolation tests pass
- [ ] Audit logging tests pass
- [ ] Error handling tests pass

### Run Property-Based Tests

```bash
mvn test -Dtest=*PropertyTest
```

- [ ] All property tests pass
- [ ] Each test runs 100+ iterations

## Documentation Review (5 minutes)

- [ ] Read [KEYCLOAK_INTEGRATION.md](KEYCLOAK_INTEGRATION.md)
- [ ] Read [RBAC_GUIDE.md](RBAC_GUIDE.md)
- [ ] Read [TENANT_ISOLATION.md](TENANT_ISOLATION.md)
- [ ] Read [AUDIT_LOGGING_GUIDE.md](AUDIT_LOGGING_GUIDE.md)
- [ ] Read [TROUBLESHOOTING.md](TROUBLESHOOTING.md)

## Cleanup (2 minutes)

```bash
# Stop Position Service (Ctrl+C in terminal)

# Stop PostgreSQL
cd services/position-management-service
docker-compose down

# Stop Keycloak
cd services/keycloak-auth-service
docker-compose down
```

- [ ] All services stopped
- [ ] No containers running: `docker ps`

## Summary

**Total Time:** ~45 minutes

**Tests Completed:**
- [ ] Infrastructure setup
- [ ] User and role creation
- [ ] Tenant creation
- [ ] OAuth2 token generation
- [ ] RBAC enforcement (upload, delete, retrieval)
- [ ] Multi-tenancy isolation
- [ ] Error handling
- [ ] Audit logging
- [ ] Unit and integration tests
- [ ] Property-based tests

**Result:** ✅ Position Management Service fully integrated with Keycloak

## Quick Commands Reference

```bash
# Check service health
curl http://localhost:8080/api/actuator/health

# Check Keycloak
curl http://localhost:8180/realms/risk-valuation

# Get token
curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=alice&password=alice123" | jq -r '.access_token'

# Decode token
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.'

# List positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC"

# Check database
docker-compose exec postgres psql -U postgres -d position_db -c "SELECT * FROM public.tenant;"

# View logs
docker-compose logs -f position-service
docker-compose logs -f keycloak
```

---

**Last Updated:** December 15, 2024
**Status:** Ready for testing ✅
