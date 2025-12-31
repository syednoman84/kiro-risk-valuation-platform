# Tenant Management Service - Troubleshooting Guide

## Common Issues and Solutions

### 1. Service Won't Start

#### Symptom
```
Error: Failed to start application
```

#### Causes and Solutions

**Cause 1: Port Already in Use**

```bash
# Check if port 8081 is in use
lsof -i :8081

# Kill the process using the port
kill -9 <PID>

# Or change the port in application.yml
server:
  port: 8082
```

**Cause 2: Database Connection Failed**

```bash
# Verify PostgreSQL is running
docker ps | grep postgres

# Check database credentials
psql -U postgres -h localhost -d tenant_service

# Verify connection string in application.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/tenant_service
    username: postgres
    password: postgres
```

**Cause 3: Keycloak Not Accessible**

```bash
# Verify Keycloak is running
docker ps | grep keycloak

# Test Keycloak connectivity
curl -X GET http://localhost:8080/realms/risk-valuation

# Update Keycloak URL in application.yml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8080/realms/risk-valuation
```

**Cause 4: Missing Dependencies**

```bash
# Rebuild with dependencies
mvn clean install -U

# Check for compilation errors
mvn compile
```

---

### 2. Authentication Failures

#### Symptom
```
401 Unauthorized: Invalid token
```

#### Causes and Solutions

**Cause 1: Missing Authorization Header**

```bash
# Correct: Include Authorization header
curl -X GET http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>"

# Incorrect: No Authorization header
curl -X GET http://localhost:8081/api/tenants
```

**Cause 2: Expired Token**

```bash
# Get a new token from Keycloak
curl -X POST http://localhost:8080/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=tenant-management-service" \
  -d "client_secret=<client-secret>" \
  -d "grant_type=client_credentials"

# Use the new token in requests
curl -X GET http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <new-token>"
```

**Cause 3: Invalid Token Signature**

```bash
# Verify token is from correct Keycloak instance
# Check token issuer claim matches configured issuer-uri

# Verify Keycloak public key is accessible
curl -X GET http://localhost:8080/realms/risk-valuation/protocol/openid-connect/certs

# Update jwk-set-uri in application.yml if needed
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          jwk-set-uri: http://localhost:8080/realms/risk-valuation/protocol/openid-connect/certs
```

**Cause 4: Keycloak Configuration Incorrect**

```bash
# Verify client is configured in Keycloak
# 1. Access Keycloak admin console
# 2. Go to Clients
# 3. Find tenant-management-service client
# 4. Verify client credentials grant type is enabled
# 5. Verify client secret matches configuration

# Or use the initialization script
bash services/keycloak-auth-service/scripts/init-tenant-management-service.sh
```

---

### 3. Authorization Failures

#### Symptom
```
403 Forbidden: Insufficient permissions
```

#### Causes and Solutions

**Cause 1: Missing Role**

```bash
# Verify user has required role
# For create/update/delete: TENANT_ADMIN role required
# For list: ADMIN role required
# For get: ADMIN, ANALYST, or VIEWER role required

# Add role to user in Keycloak:
# 1. Access Keycloak admin console
# 2. Go to Users
# 3. Select user
# 4. Go to Role Mappings
# 5. Add TENANT_ADMIN role
```

**Cause 2: Role Not Assigned to Client**

```bash
# Verify role is assigned to service account
# 1. Access Keycloak admin console
# 2. Go to Clients
# 3. Select tenant-management-service
# 4. Go to Service Account Roles
# 5. Add TENANT_ADMIN role
```

**Cause 3: Token Doesn't Include Role**

```bash
# Verify token includes role claim
# Decode token at jwt.io
# Check for "roles" claim in token

# If missing, verify:
# 1. Role is assigned to user/service account
# 2. Client is configured to include roles in token
# 3. Scope includes "roles"
```

---

### 4. Tenant Creation Failures

#### Symptom
```
400 Bad Request: Tenant ID must be exactly 3 letters
```

#### Causes and Solutions

**Cause 1: Invalid Tenant ID Format**

```bash
# Tenant ID must be exactly 3 letters (uppercase)
# Valid: ABC, XYZ, TEST (first 3 letters)
# Invalid: AB (too short), ABCD (too long), 123 (not letters), abc (lowercase)

# Correct request
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Test Tenant"
  }'
```

**Cause 2: Duplicate Tenant ID**

```bash
# Tenant ID must be unique
# Check if tenant already exists
curl -X GET http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <token>"

# If it exists, use a different ID
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "XYZ",
    "name": "Test Tenant"
  }'
```

**Cause 3: Missing Required Fields**

```bash
# Both tenantId and name are required
# Correct request
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Test Tenant"
  }'

# Incorrect: Missing name
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC"
  }'
```

---

### 5. Schema Creation Failures

#### Symptom
```
500 Internal Server Error: Failed to create schema for tenant
```

#### Causes and Solutions

**Cause 1: Database Connection Failed**

```bash
# Verify PostgreSQL is running
docker ps | grep postgres

# Test database connection
psql -U postgres -h localhost -d tenant_service

# Check database credentials in application.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/tenant_service
    username: postgres
    password: postgres
```

**Cause 2: Schema Already Exists**

```bash
# Check if schema already exists
psql -U postgres -d tenant_service -c "\dn" | grep tenant_abc

# If it exists, delete it first
psql -U postgres -d tenant_service -c "DROP SCHEMA IF EXISTS tenant_abc CASCADE;"

# Then try creating tenant again
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Test Tenant"
  }'
```

**Cause 3: Insufficient Database Permissions**

```bash
# Verify PostgreSQL user has CREATE SCHEMA permission
psql -U postgres -d tenant_service -c "GRANT CREATE ON DATABASE tenant_service TO postgres;"

# Or use superuser account
psql -U postgres -d tenant_service
```

**Cause 4: Disk Space Full**

```bash
# Check disk space
df -h

# If full, free up space or expand disk
```

---

### 6. Tenant Not Found

#### Symptom
```
404 Not Found: Tenant 'ABC' not found
```

#### Causes and Solutions

**Cause 1: Tenant Doesn't Exist**

```bash
# Verify tenant exists
curl -X GET http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <token>"

# List all tenants to find correct ID
curl -X GET http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>"

# Create tenant if it doesn't exist
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Test Tenant"
  }'
```

**Cause 2: Tenant ID Case Sensitivity**

```bash
# Tenant IDs are case-sensitive (uppercase)
# Correct: ABC
# Incorrect: abc, Abc

curl -X GET http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <token>"
```

**Cause 3: Database Query Failed**

```bash
# Check database connectivity
psql -U postgres -d tenant_service -c "SELECT * FROM tenant WHERE tenant_id = 'ABC';"

# Check application logs for errors
docker logs tenant-management-service | grep -i error
```

---

### 7. Tenant Inactive

#### Symptom
```
403 Forbidden: Tenant 'ABC' is inactive
```

#### Causes and Solutions

**Cause 1: Tenant is Deactivated**

```bash
# Activate the tenant
curl -X POST http://localhost:8081/api/tenants/ABC/activate \
  -H "Authorization: Bearer <token>"

# Verify tenant is active
curl -X GET http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <token>"
```

**Cause 2: Tenant Status Not Updated**

```bash
# Check tenant status in database
psql -U postgres -d tenant_service -c "SELECT tenant_id, is_active FROM tenant WHERE tenant_id = 'ABC';"

# If is_active is false, update it
psql -U postgres -d tenant_service -c "UPDATE tenant SET is_active = true WHERE tenant_id = 'ABC';"
```

---

### 8. Database Connection Issues

#### Symptom
```
Connection refused: localhost:5432
```

#### Causes and Solutions

**Cause 1: PostgreSQL Not Running**

```bash
# Start PostgreSQL
docker-compose up -d postgres

# Or start with docker-compose
cd services/tenant-management-service
docker-compose up -d

# Verify it's running
docker ps | grep postgres
```

**Cause 2: Wrong Connection String**

```bash
# Verify connection string in application.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/tenant_service
    username: postgres
    password: postgres

# Test connection manually
psql -U postgres -h localhost -d tenant_service
```

**Cause 3: Firewall Blocking Connection**

```bash
# Check firewall rules
sudo ufw status

# Allow PostgreSQL port
sudo ufw allow 5432

# Or disable firewall for testing
sudo ufw disable
```

**Cause 4: Database Doesn't Exist**

```bash
# Create database
psql -U postgres -c "CREATE DATABASE tenant_service;"

# Verify it exists
psql -U postgres -l | grep tenant_service
```

---

### 9. Audit Logs Not Recording

#### Symptom
```
No audit logs appear after operations
```

#### Causes and Solutions

**Cause 1: Audit Log Table Doesn't Exist**

```bash
# Check if table exists
psql -U postgres -d tenant_service -c "\dt public.audit_log"

# If not, create it
psql -U postgres -d tenant_service -c "
CREATE TABLE public.audit_log (
  id UUID PRIMARY KEY,
  tenant_id VARCHAR(3) NOT NULL,
  user_id VARCHAR(255) NOT NULL,
  username VARCHAR(255) NOT NULL,
  action VARCHAR(50) NOT NULL,
  resource VARCHAR(255) NOT NULL,
  status VARCHAR(50) NOT NULL,
  details TEXT,
  timestamp TIMESTAMP NOT NULL
);"
```

**Cause 2: Audit Service Not Configured**

```bash
# Verify AuditService is autowired in TenantService
# Check application logs for errors
docker logs tenant-management-service | grep -i audit

# Verify AuditService bean is created
docker logs tenant-management-service | grep "Creating shared instance of singleton bean 'auditService'"
```

**Cause 3: User Information Not Extracted**

```bash
# Verify JWT token includes user information
# Decode token at jwt.io
# Check for "sub" (subject) and "preferred_username" claims

# If missing, verify Keycloak is configured to include these claims
```

---

### 10. Performance Issues

#### Symptom
```
Requests are slow or timing out
```

#### Causes and Solutions

**Cause 1: Database Query Slow**

```bash
# Check query performance
psql -U postgres -d tenant_service -c "EXPLAIN ANALYZE SELECT * FROM tenant WHERE tenant_id = 'ABC';"

# Add indexes if needed
psql -U postgres -d tenant_service -c "CREATE INDEX idx_tenant_id ON tenant(tenant_id);"
```

**Cause 2: Connection Pool Exhausted**

```bash
# Check connection pool configuration in application.yml
spring:
  datasource:
    hikari:
      maximum-pool-size: 10
      minimum-idle: 5

# Increase pool size if needed
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 10
```

**Cause 3: Network Latency**

```bash
# Test network connectivity
ping localhost

# Check service logs for slow requests
docker logs tenant-management-service | grep "took"

# Consider caching tenant metadata
```

**Cause 4: High Load**

```bash
# Scale service horizontally
# Deploy multiple instances behind load balancer

# Or optimize queries
# Add database indexes
# Cache frequently accessed data
```

---

### 11. Logs Not Appearing

#### Symptom
```
No logs in console or file
```

#### Causes and Solutions

**Cause 1: Logging Not Configured**

```bash
# Verify logging configuration in application.yml
logging:
  level:
    root: INFO
    com.riskvaluation: DEBUG
  file:
    name: logs/tenant-service.log

# Or check logback-spring.xml
```

**Cause 2: Log File Permissions**

```bash
# Check log directory permissions
ls -la logs/

# Create logs directory if it doesn't exist
mkdir -p logs

# Set permissions
chmod 755 logs
```

**Cause 3: Logging Level Too High**

```bash
# Lower logging level in application.yml
logging:
  level:
    root: DEBUG
    com.riskvaluation: DEBUG
```

---

### 12. Docker Issues

#### Symptom
```
Docker container exits immediately
```

#### Causes and Solutions

**Cause 1: Check Container Logs**

```bash
# View container logs
docker logs tenant-management-service

# View last 100 lines
docker logs --tail 100 tenant-management-service

# Follow logs in real-time
docker logs -f tenant-management-service
```

**Cause 2: Container Resource Limits**

```bash
# Check container resource usage
docker stats tenant-management-service

# Increase memory limit in docker-compose.yml
services:
  tenant-service:
    mem_limit: 1g
```

**Cause 3: Port Conflict**

```bash
# Check if port is already in use
lsof -i :8081

# Change port in docker-compose.yml
services:
  tenant-service:
    ports:
      - "8082:8081"
```

---

## Getting Help

If you encounter issues not covered here:

1. Check application logs: `docker logs tenant-management-service`
2. Check database logs: `docker logs postgres`
3. Check Keycloak logs: `docker logs keycloak`
4. Review [SETUP.md](SETUP.md) for configuration
5. Review [ARCHITECTURE.md](ARCHITECTURE.md) for design details
6. Contact the development team

## Next Steps

- Read [SETUP.md](SETUP.md) for setup instructions
- Read [API.md](API.md) for API documentation
- Read [ARCHITECTURE.md](ARCHITECTURE.md) for architecture overview
- Read [MIGRATION.md](MIGRATION.md) for migration guide
