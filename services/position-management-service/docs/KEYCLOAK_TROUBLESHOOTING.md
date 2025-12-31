# Keycloak Integration Troubleshooting Guide

Solutions to common issues when testing Position Management Service with Keycloak.

## Keycloak Issues

### Keycloak Won't Start

**Symptom:** `docker-compose up` hangs or fails

**Solutions:**

```bash
# Check logs
docker-compose logs keycloak

# Restart Keycloak
docker-compose restart keycloak

# If still failing, remove and recreate
docker-compose down -v
docker-compose up -d

# Wait 60 seconds for startup
sleep 60

# Verify
curl http://localhost:8180/realms/risk-valuation
```

### Keycloak Port Already in Use

**Symptom:** `Error: bind: address already in use`

**Solutions:**

```bash
# Find process using port 8180
lsof -i :8180

# Kill process
kill -9 <PID>

# Or change port in docker-compose.yml
# ports:
#   - "8181:8080"  # Changed from 8180:8080
```

### Keycloak Admin Console Not Accessible

**Symptom:** Cannot access http://localhost:8180/admin

**Solutions:**

```bash
# Verify Keycloak is running
docker-compose ps

# Check logs for errors
docker-compose logs keycloak | tail -50

# Verify network connectivity
docker-compose exec keycloak curl http://localhost:8080/admin

# Restart Keycloak
docker-compose restart keycloak
```

### Realm Not Found

**Symptom:** `curl http://localhost:8180/realms/risk-valuation` returns 404

**Solutions:**

```bash
# Check if realm exists
curl http://localhost:8180/realms

# List all realms
curl -s http://localhost:8180/admin/realms \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | .realm'

# If missing, run initialization script
cd services/keycloak-auth-service/scripts
./init-realm.sh

# Or manually create realm in admin console
# http://localhost:8180/admin/realms
```

## OAuth2 Token Issues

### Cannot Get Token

**Symptom:** Token endpoint returns 401 or 400

**Solutions:**

```bash
# Verify client exists
curl -s http://localhost:8180/admin/realms/risk-valuation/clients \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | .clientId'

# Check client credentials
curl -s http://localhost:8180/admin/realms/risk-valuation/clients \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | select(.clientId=="position-service")'

# Verify user exists
curl -s http://localhost:8180/admin/realms/risk-valuation/users \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | .username'

# Test token endpoint directly
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=alice&password=alice123" \
  -v
```

### Token Validation Fails

**Symptom:** Service returns 401 "Invalid token signature"

**Solutions:**

```bash
# Verify token is valid
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.'

# Check token expiration
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.exp'

# Check current time
date +%s

# If expired, get new token
ALICE_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=alice&password=alice123" | jq -r '.access_token')

# Verify Keycloak public keys are accessible
curl http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs | jq '.keys | length'

# Check service logs for token validation errors
tail -f logs/position-service.log | grep -i "token\|jwt\|signature"
```

### Token Missing Required Claims

**Symptom:** Token doesn't contain `tenant_id` or `roles`

**Solutions:**

```bash
# Decode token and check claims
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.'

# Expected claims:
# {
#   "sub": "user-uuid",
#   "preferred_username": "alice",
#   "tenant_id": "ABC",
#   "roles": ["admin"],
#   "iat": 1234567890,
#   "exp": 1234571490
# }

# If missing, check user attributes in Keycloak admin console
# Users → alice → Attributes → tenant_id

# Or update user attributes via API
curl -X PUT http://localhost:8180/admin/realms/risk-valuation/users/<user-id> \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "attributes": {
      "tenant_id": ["ABC"]
    }
  }'
```

## Position Service Connection Issues

### Service Cannot Connect to Keycloak

**Symptom:** Service logs show "Unable to connect to Keycloak" or "Connection refused"

**Solutions:**

```bash
# Verify Keycloak is running
curl http://localhost:8180/realms/risk-valuation

# Check service configuration
cat services/position-management-service/src/main/resources/application.yml | grep -A5 oauth2

# Verify issuer URI is correct
# Should be: http://localhost:8180/realms/risk-valuation

# Check if service can reach Keycloak from container
docker-compose exec position-service curl http://keycloak:8080/realms/risk-valuation

# If using Docker network, use service name instead of localhost
# Update application.yml:
# spring:
#   security:
#     oauth2:
#       resourceserver:
#         jwt:
#           issuer-uri: http://keycloak:8080/realms/risk-valuation

# Restart service
# Press Ctrl+C and run: mvn spring-boot:run
```

### Service Port Already in Use

**Symptom:** `Address already in use: bind`

**Solutions:**

```bash
# Find process using port 8080
lsof -i :8080

# Kill process
kill -9 <PID>

# Or change port in application.yml
# server:
#   port: 8081

# Restart service
mvn spring-boot:run
```

### Service Won't Start

**Symptom:** Application fails to start with errors

**Solutions:**

```bash
# Check logs for errors
tail -f logs/position-service.log

# Common errors:
# - "Failed to configure a DataSource"
#   → PostgreSQL not running: docker-compose up -d postgres

# - "Unable to connect to Keycloak"
#   → Keycloak not running: docker-compose up -d keycloak

# - "Port 8080 already in use"
#   → Kill process: lsof -ti:8080 | xargs kill -9

# Clean rebuild
mvn clean install

# Run with debug logging
mvn spring-boot:run -Dlogging.level.root=DEBUG
```

## RBAC Issues

### All Requests Return 403 Forbidden

**Symptom:** Even admin users cannot access endpoints

**Solutions:**

```bash
# Verify token contains roles
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.roles'

# Check RBAC annotations in controller
grep -r "@PreAuthorize" services/position-management-service/src/main/java/com/riskvaluation/positionservice/controller/

# Verify roles in Keycloak
curl -s http://localhost:8180/admin/realms/risk-valuation/roles \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | .name'

# Verify user has role assigned
curl -s http://localhost:8180/admin/realms/risk-valuation/users/<user-id>/role-mappings/realm \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | .name'

# If missing, assign role to user
curl -X POST http://localhost:8180/admin/realms/risk-valuation/users/<user-id>/role-mappings/realm \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[{"id":"<role-id>","name":"admin"}]'

# Check service logs for RBAC errors
tail -f logs/position-service.log | grep -i "access denied\|forbidden\|rbac"
```

### Viewer Can Upload (Should Be Denied)

**Symptom:** Viewer role can perform analyst-only operations

**Solutions:**

```bash
# Verify RBAC annotation on endpoint
grep -A2 "uploadPosition" services/position-management-service/src/main/java/com/riskvaluation/positionservice/controller/PositionController.java

# Should have: @PreAuthorize("hasRole('ANALYST') or hasRole('ADMIN')")

# Verify token contains correct role
echo $VIEWER_TOKEN | cut -d'.' -f2 | base64 -d | jq '.roles'

# Should NOT contain "analyst" or "admin"

# If RBAC annotation is missing, add it:
// @PreAuthorize("hasRole('ANALYST') or hasRole('ADMIN')")
// public ResponseEntity<?> uploadPosition(...) { ... }

# Rebuild and restart service
mvn clean install
mvn spring-boot:run
```

## Multi-Tenancy Issues

### Cross-Tenant Access Not Blocked

**Symptom:** User can access positions from different tenant

**Solutions:**

```bash
# Verify X-TENANT-ID header is being checked
grep -r "X-TENANT-ID" services/position-management-service/src/main/java

# Verify tenant context validation is enabled
grep -r "TenantContextValidator" services/position-management-service/src/main/java

# Check if tenant ID matches token claim
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.tenant_id'

# Should match X-TENANT-ID header

# Test with mismatched tenant ID
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ABC_TOKEN" \
  -H "X-TENANT-ID: XYZ"

# Should return 403 Forbidden

# If not blocked, check service logs
tail -f logs/position-service.log | grep -i "tenant\|context"
```

### Tenant Schemas Not Created

**Symptom:** Tenant created but schema not in database

**Solutions:**

```bash
# Verify tenant was created
curl http://localhost:8080/api/auth/tenants/ABC

# Check database for tenant
docker-compose exec postgres psql -U postgres -d position_db -c "SELECT * FROM public.tenant WHERE tenant_id='ABC';"

# Check if schema exists
docker-compose exec postgres psql -U postgres -d position_db -c "\dn"

# If schema missing, check service logs for schema creation errors
tail -f logs/position-service.log | grep -i "schema\|create"

# Manually create schema if needed
docker-compose exec postgres psql -U postgres -d position_db -c "CREATE SCHEMA tenant_abc;"

# Verify schema created
docker-compose exec postgres psql -U postgres -d position_db -c "\dn"
```

### Tenant Isolation Not Working

**Symptom:** Positions from different tenants are visible together

**Solutions:**

```bash
# Verify repository queries filter by tenant
grep -r "tenantId" services/position-management-service/src/main/java/com/riskvaluation/positionservice/repository/

# Check if TenantContext is being used
grep -r "TenantContext" services/position-management-service/src/main/java

# Verify database schema routing
grep -r "search_path\|schema" services/position-management-service/src/main/resources/application.yml

# Test with different tenants
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $ABC_TOKEN" \
  -H "X-TENANT-ID: ABC" | jq '.positions | length'

curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $XYZ_TOKEN" \
  -H "X-TENANT-ID: XYZ" | jq '.positions | length'

# Should return different results

# Check database directly
docker-compose exec postgres psql -U postgres -d position_db

# Inside psql:
SET search_path TO tenant_abc;
SELECT COUNT(*) FROM position_metadata;

SET search_path TO tenant_xyz;
SELECT COUNT(*) FROM position_metadata;

# Should show different counts
```

## Audit Logging Issues

### Audit Logs Not Created

**Symptom:** No audit logs appear after operations

**Solutions:**

```bash
# Verify audit logging is enabled
grep -r "AuditLogging" services/position-management-service/src/main/java

# Check if audit logging service is running
curl http://localhost:8081/api/actuator/health

# If not running, start it
cd services/keycloak-auth-service/audit-logging
mvn spring-boot:run

# Verify audit log endpoint
curl -X GET "http://localhost:8080/api/audit-logs?tenantId=ABC" \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC"

# Check service logs for audit logging errors
tail -f logs/position-service.log | grep -i "audit"

# Verify database has audit logs table
docker-compose exec postgres psql -U postgres -d position_db -c "SELECT * FROM public.audit_log LIMIT 5;"
```

### Audit Logs Not Isolated by Tenant

**Symptom:** Audit logs from different tenants are mixed

**Solutions:**

```bash
# Verify audit log queries filter by tenant
grep -r "tenantId" services/keycloak-auth-service/audit-logging/src/main/java

# Check if audit logs are stored with tenant ID
curl -X GET "http://localhost:8080/api/audit-logs?tenantId=ABC" \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" | jq '.logs[0]'

# Should contain: "tenantId": "ABC"

# Verify database
docker-compose exec postgres psql -U postgres -d position_db

# Inside psql:
SELECT DISTINCT tenant_id FROM public.audit_log;

# Should show different tenant IDs
```

## Testing Issues

### Tests Fail with "Connection Refused"

**Symptom:** Tests fail with connection errors

**Solutions:**

```bash
# Ensure PostgreSQL is running
docker-compose up -d postgres

# Ensure Keycloak is running
cd services/keycloak-auth-service
docker-compose up -d

# Run tests with verbose output
mvn test -X

# Run specific test with debug
mvn test -Dtest=AuthenticationAuthorizationIntegrationTest -X

# Check test configuration
cat services/position-management-service/src/test/resources/application-test.yml
```

### Property-Based Tests Fail

**Symptom:** Property tests fail with "Falsified after X iterations"

**Solutions:**

```bash
# Run property tests with verbose output
mvn test -Dtest=*PropertyTest -X

# Check test implementation
grep -r "@Property" services/position-management-service/src/test/java

# Verify test generators are correct
grep -r "@ForAll" services/position-management-service/src/test/java

# Run single property test
mvn test -Dtest=TenantIsolationPropertyTest -X

# Check test logs for failing example
tail -f logs/position-service.log | grep -i "property\|falsified"
```

## Performance Issues

### Slow Token Validation

**Symptom:** Requests take 5+ seconds to validate token

**Solutions:**

```bash
# Enable caching for public keys
# In application.yml:
# spring:
#   security:
#     oauth2:
#       resourceserver:
#         jwt:
#           issuer-uri: http://localhost:8180/realms/risk-valuation
#           jwk-set-uri: http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs

# Add caching configuration
# cache:
#   type: caffeine
#   caffeine:
#     spec: maximumSize=1000,expireAfterWrite=10m

# Restart service
mvn spring-boot:run
```

### Slow Database Queries

**Symptom:** Position retrieval takes 5+ seconds

**Solutions:**

```bash
# Enable query logging
# In application.yml:
# spring:
#   jpa:
#     properties:
#       hibernate:
#         format_sql: true
#         use_sql_comments: true
#   logging:
#     level:
#       org.hibernate.SQL: DEBUG
#       org.hibernate.type.descriptor.sql.BasicBinder: TRACE

# Check for missing indexes
docker-compose exec postgres psql -U postgres -d position_db

# Inside psql:
SET search_path TO tenant_abc;
\d position_metadata

# Add indexes if needed
CREATE INDEX idx_position_tenant ON position_metadata(tenant_id);

# Restart service
mvn spring-boot:run
```

## Getting Help

### Enable Debug Logging

```bash
# Add to application.yml
logging:
  level:
    root: INFO
    org.springframework.security: DEBUG
    org.springframework.security.oauth2: DEBUG
    com.riskvaluation.positionservice: DEBUG
    org.hibernate.SQL: DEBUG

# Restart service
mvn spring-boot:run
```

### Collect Diagnostic Information

```bash
# Service logs
tail -f logs/position-service.log > service-logs.txt

# Keycloak logs
docker-compose logs keycloak > keycloak-logs.txt

# PostgreSQL logs
docker-compose logs postgres > postgres-logs.txt

# System info
java -version > system-info.txt
mvn -version >> system-info.txt
docker --version >> system-info.txt
docker-compose --version >> system-info.txt

# Token info
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.' > token-claims.json

# Service health
curl http://localhost:8080/api/actuator/health > service-health.json

# Keycloak health
curl http://localhost:8180/realms/risk-valuation > keycloak-health.json
```

### Common Error Messages

| Error | Cause | Solution |
|-------|-------|----------|
| `Connection refused` | Service not running | Start service: `mvn spring-boot:run` |
| `Invalid token signature` | Token expired or invalid | Get new token |
| `Insufficient permissions` | User lacks required role | Assign role in Keycloak |
| `Missing X-TENANT-ID header` | Header not provided | Add header to request |
| `Invalid tenant ID format` | Tenant ID not 3 letters | Use valid tenant ID (e.g., ABC) |
| `Tenant not found` | Tenant doesn't exist | Create tenant first |
| `Cross-tenant access denied` | Accessing different tenant | Use correct tenant ID |
| `Database connection failed` | PostgreSQL not running | Start PostgreSQL: `docker-compose up -d postgres` |
| `Keycloak unreachable` | Keycloak not running | Start Keycloak: `docker-compose up -d` |

---

**Last Updated:** December 15, 2024
**Status:** Troubleshooting guide ready ✅
