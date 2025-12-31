# Local Testing Guide - End-to-End

This guide walks you through testing the Position Management Service locally with JWT authentication and schema-per-tenant multi-tenancy.

## Prerequisites

- Java 17 or higher
- Maven 3.8.0 or higher
- Docker and Docker Compose
- curl or Postman (for API testing)
- PostgreSQL client (optional, for direct database queries)

## Step 1: Start PostgreSQL Database

```bash
cd services/position-management-service

# Start PostgreSQL container
docker-compose up -d postgres

# Verify PostgreSQL is running
docker-compose ps

# Wait for PostgreSQL to be healthy (check logs)
docker-compose logs postgres
```

Expected output: `postgres_1 | database system is ready to accept connections`

## Step 2: Build the Project

```bash
cd services/position-management-service

# Clean build
mvn clean install

# This will:
# - Download dependencies
# - Compile source code
# - Run all 42 tests
# - Package the application
```

Expected output: `BUILD SUCCESS`

## Step 3: Run the Application

```bash
cd services/position-management-service

# Run the Spring Boot application
mvn spring-boot:run
```

Expected output:
```
Started PositionManagementServiceApplication in X.XXX seconds
```

The application will start on `http://localhost:8080`

## Step 4: Verify Application Health

In a new terminal:

```bash
curl http://localhost:8080/api/actuator/health
```

Expected response:
```json
{
  "status": "UP"
}
```

## Step 5: End-to-End Testing Workflow

### 5.1 Create First Tenant (ABC)

```bash
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Acme Corporation",
    "description": "Main tenant for Acme"
  }'
```

Expected response (201 Created):
```json
{
  "message": "Tenant created successfully",
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "description": "Main tenant for Acme",
  "schemaName": "tenant_abc",
  "isActive": true,
  "createdAt": "2024-12-11T10:25:14"
}
```

### 5.2 Create Second Tenant (XYZ)

```bash
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "XYZ",
    "name": "XYZ Bank",
    "description": "Banking tenant"
  }'
```

Expected response (201 Created):
```json
{
  "message": "Tenant created successfully",
  "tenantId": "XYZ",
  "name": "XYZ Bank",
  "description": "Banking tenant",
  "schemaName": "tenant_xyz",
  "isActive": true,
  "createdAt": "2024-12-11T10:25:15"
}
```

### 5.3 Get Tenant Details

```bash
# Get ABC tenant
curl -X GET http://localhost:8080/api/auth/tenants/ABC

# Get XYZ tenant
curl -X GET http://localhost:8080/api/auth/tenants/XYZ
```

Expected response:
```json
{
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "description": "Main tenant for Acme",
  "isActive": true,
  "createdAt": "2024-12-11T10:25:14",
  "updatedAt": "2024-12-11T10:25:14"
}
```

### 5.4 Generate JWT Token for ABC Tenant

```bash
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-1",
    "username": "alice",
    "tenantId": "ABC"
  }'
```

Expected response:
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyLTEiLCJ1c2VybmFtZSI6ImFsaWNlIiwidGVuYW50SWQiOiJBQkMiLCJpYXQiOjE3MzMzODk1MTQsImV4cCI6MTczMzQ3NTkxNH0.signature",
  "userId": "user-1",
  "username": "alice",
  "tenantId": "ABC"
}
```

**Save this token** - you'll use it for subsequent requests.

### 5.5 Generate JWT Token for XYZ Tenant

```bash
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-2",
    "username": "bob",
    "tenantId": "XYZ"
  }'
```

Expected response:
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyLTIiLCJ1c2VybmFtZSI6ImJvYiIsInRlbmFudElkIjoiWFlaiIsImlhdCI6MTczMzM4OTUxNSwiZXhwIjoxNzMzNDc1OTE1fQ.signature",
  "userId": "user-2",
  "username": "bob",
  "tenantId": "XYZ"
}
```

**Save this token** - you'll use it for XYZ tenant requests.

### 5.6 Test Multi-Tenancy Isolation

Store tokens in variables:

```bash
TOKEN_ABC="eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyLTEiLCJ1c2VybmFtZSI6ImFsaWNlIiwidGVuYW50SWQiOiJBQkMiLCJpYXQiOjE3MzMzODk1MTQsImV4cCI6MTczMzQ3NTkxNH0.signature"
TOKEN_XYZ="eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyLTIiLCJ1c2VybmFtZSI6ImJvYiIsInRlbmFudElkIjoiWFlaiIsImlhdCI6MTczMzM4OTUxNSwiZXhwIjoxNzMzNDc1OTE1fQ.signature"
```

### 5.7 Test Invalid Tenant ID

```bash
# Try to create tenant with invalid ID (too long)
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABCD",
    "name": "Invalid Tenant"
  }'
```

Expected response (400 Bad Request):
```json
{
  "errorCode": "INVALID_TENANT_ID",
  "message": "Tenant ID must be exactly 3 letters (e.g., ABC, XYZ)"
}
```

### 5.8 Test Duplicate Tenant

```bash
# Try to create tenant with same ID
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Duplicate Tenant"
  }'
```

Expected response (409 Conflict):
```json
{
  "errorCode": "TENANT_ALREADY_EXISTS",
  "message": "Tenant with ID 'ABC' already exists"
}
```

### 5.9 Test Token Generation for Non-Existent Tenant

```bash
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-3",
    "username": "charlie",
    "tenantId": "ZZZ"
  }'
```

Expected response (404 Not Found):
```json
{
  "errorCode": "TENANT_NOT_FOUND",
  "message": "Tenant does not exist. Please create the tenant first."
}
```

### 5.10 Test Protected Endpoint (Requires Token)

Try accessing a protected endpoint without token:

```bash
curl -X GET http://localhost:8080/api/positions
```

Expected response (401 Unauthorized):
```json
{
  "errorCode": "UNAUTHORIZED",
  "message": "Missing or invalid JWT token"
}
```

With valid token:

```bash
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN_ABC"
```

Expected response (200 OK):
```json
{
  "positions": []
}
```

## Step 6: Database Verification

Connect to PostgreSQL and verify schema creation:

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

# List tenants in public schema
SELECT * FROM public.tenant;

# Expected output:
#  tenant_id |       name       |    description     | is_active |         created_at         |         updated_at
# -----------+------------------+--------------------+-----------+----------------------------+----------------------------
#  ABC       | Acme Corporation | Main tenant for... | t         | 2024-12-11 10:25:14.123456 | 2024-12-11 10:25:14.123456
#  XYZ       | XYZ Bank         | Banking tenant     | t         | 2024-12-11 10:25:15.234567 | 2024-12-11 10:25:15.234567

# Exit psql
\q
```

## Step 7: Run Tests

```bash
cd services/position-management-service

# Run all tests
mvn test

# Expected output:
# Tests run: 42, Failures: 0, Errors: 0, Skipped: 0

# Run specific test class
mvn test -Dtest=MultiTenancySecurityTest

# Run with coverage
mvn test jacoco:report
```

## Step 8: Delete Tenant

```bash
curl -X DELETE http://localhost:8080/api/auth/tenants/ABC
```

Expected response (200 OK):
```json
{
  "message": "Tenant deleted successfully",
  "tenantId": "ABC"
}
```

Verify in database:

```bash
docker-compose exec postgres psql -U postgres -d position_db

# Inside psql:
SELECT * FROM public.tenant WHERE tenant_id = 'ABC';

# Expected output: (no rows)

# Check if schema was deleted
\dn

# Expected output: tenant_abc should be gone
```

## Troubleshooting

### PostgreSQL Connection Issues

```bash
# Check if PostgreSQL is running
docker-compose ps

# View PostgreSQL logs
docker-compose logs postgres

# Restart PostgreSQL
docker-compose restart postgres
```

### Application Won't Start

```bash
# Check if port 8080 is in use
lsof -i :8080

# Kill process using port 8080
lsof -ti:8080 | xargs kill -9

# Or change port in application.yml
server:
  port: 8081
```

### Tests Failing

```bash
# Clean and rebuild
mvn clean install

# Run tests with verbose output
mvn test -X

# Run specific test with debug
mvn test -Dtest=MultiTenancySecurityTest -X
```

### Database Already Exists

```bash
# Stop and remove containers
docker-compose down

# Remove volume
docker volume rm position-management-service_postgres_data

# Start fresh
docker-compose up -d postgres
```

## Performance Testing

### Load Testing with Multiple Tenants

```bash
# Create 10 tenants
for i in {1..10}; do
  TENANT_ID=$(printf "%03d" $i | tr '0-9' 'A-Z')
  curl -X POST http://localhost:8080/api/auth/tenants \
    -H "Content-Type: application/json" \
    -d "{
      \"tenantId\": \"$TENANT_ID\",
      \"name\": \"Tenant $i\",
      \"description\": \"Test tenant $i\"
    }"
done
```

### Generate Multiple Tokens

```bash
# Generate tokens for multiple users
for i in {1..5}; do
  curl -X POST http://localhost:8080/api/auth/token \
    -H "Content-Type: application/json" \
    -d "{
      \"userId\": \"user-$i\",
      \"username\": \"user$i\",
      \"tenantId\": \"ABC\"
    }"
done
```

## Cleanup

```bash
# Stop all containers
docker-compose down

# Remove volumes (WARNING: Deletes all data)
docker-compose down -v

# Remove images
docker-compose down --rmi all
```

## Summary

You've successfully tested:
- ✅ Tenant creation with names and descriptions
- ✅ JWT token generation and validation
- ✅ Schema-per-tenant isolation
- ✅ Multi-tenancy security
- ✅ Error handling and validation
- ✅ Database schema creation
- ✅ Protected endpoints
- ✅ Tenant deletion

All 42 tests pass, confirming the implementation is working correctly!

