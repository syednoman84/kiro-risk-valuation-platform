# Getting Started with JWT and Schema-Per-Tenant Multi-Tenancy

## Quick Start Guide

This guide will help you get started with JWT security and schema-per-tenant multi-tenancy for the Position Management Service.

## Prerequisites

- Java 17+
- Maven 3.8+
- PostgreSQL 12+
- Docker (optional, for running PostgreSQL)

## Step 1: Start PostgreSQL

### Using Docker

```bash
docker-compose up -d
```

This starts PostgreSQL on localhost:5432 with:
- Username: postgres
- Password: postgres
- Database: position_db

### Or use existing PostgreSQL

```bash
# Create database
createdb position_db

# Set environment variables
export DB_USER=postgres
export DB_PASSWORD=your_password
```

## Step 2: Build the Application

```bash
cd services/position-management-service
mvn clean install
```

## Step 3: Run the Application

```bash
mvn spring-boot:run
```

The application starts on http://localhost:8080

## Step 4: Create Tenants

Create tenants using the REST API with tenant ID and name:

```bash
# Create Tenant 1
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Acme Corporation",
    "description": "Main tenant for Acme"
  }'

# Response:
# {
#   "message": "Tenant created successfully",
#   "tenantId": "ABC",
#   "name": "Acme Corporation",
#   "description": "Main tenant for Acme",
#   "schemaName": "tenant_abc",
#   "isActive": true,
#   "createdAt": "2024-12-11T10:25:14"
# }

# Create Tenant 2
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "XYZ",
    "name": "XYZ Industries",
    "description": "Secondary tenant"
  }'
```

## Step 5: Get JWT Token

Open a terminal and run:

```bash
# Generate a token for Tenant 1
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-1",
    "username": "alice",
    "tenantId": "ABC"
  }'
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyLTEiLCJ1c2VybmFtZSI6ImFsaWNlIiwidGVuYW50SWQiOiJBQkMiLCJpYXQiOjE3MDIyNTAwMDAsImV4cCI6MTcwMjMzNjQwMH0.signature",
  "userId": "user-1",
  "username": "alice",
  "tenantId": "ABC"
}
```

Save the token:
```bash
TOKEN1="eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyLTEiLCJ1c2VybmFtZSI6ImFsaWNlIiwidGVuYW50SWQiOiJBQkMiLCJpYXQiOjE3MDIyNTAwMDAsImV4cCI6MTcwMjMzNjQwMH0.signature"
```

## Step 6: Test Protected Endpoints

### List Positions (Tenant 1)

```bash
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN1"
```

Response:
```json
{
  "content": [],
  "pageable": {...},
  "totalPages": 0,
  "totalElements": 0,
  "empty": true
}
```

### Try Without Token

```bash
curl -X GET http://localhost:8080/api/positions
```

Response:
```
HTTP/1.1 401 Unauthorized
```

## Step 7: Test Multi-Tenancy

### Create Token for Tenant 2

```bash
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-2",
    "username": "bob",
    "tenantId": "XYZ"
    "tenantId": "22222222-2222-2222-2222-222222222222"
  }'
```

Save the token:
```bash
TOKEN2="eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyLTIiLCJ1c2VybmFtZSI6ImJvYiIsInRlbmFudElkIjoiMjIyMjIyMjItMjIyMi0yMjIyLTIyMjItMjIyMjIyMjIyMjIyIiwiaWF0IjoxNzAyMjUwMDAwLCJleHAiOjE3MDIzMzY0MDB9.signature"
```

### Verify Data Isolation

Both tenants see empty lists (no data uploaded yet):

```bash
# Tenant 1 positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN1"

# Tenant 2 positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN2"
```

Both return empty lists because no data has been uploaded yet.

## Step 8: Upload Position Files

### Create Sample Position File

Create a ZIP file with CSV files:

```bash
# Create sample CSV files
mkdir -p /tmp/position_data

# loans.csv
cat > /tmp/position_data/loans.csv << 'EOF'
LOANID,POSITIONDATE,CURRENTLOANBALANCE,ORIGINALLOANBALANCE,TERM,MATURITYDATE,INTERESTRATE
LOAN001,2024-01-15,100000,150000,360,2054-01-15,3.5
LOAN002,2024-01-15,200000,250000,240,2044-01-15,4.0
EOF

# paymentschedule.csv
cat > /tmp/position_data/paymentschedule.csv << 'EOF'
LOANID,POSITIONDATE,STARTDATE,ENDDATE,INTERESTRATE,FREQUENCY,PAYMENTTYPE,NUMPAYMENTS,AMOUNT
LOAN001,2024-01-15,2024-02-15,2024-03-15,3.5,MONTHLY,PRINCIPAL_AND_INTEREST,360,500
LOAN002,2024-01-15,2024-02-15,2024-03-15,4.0,MONTHLY,PRINCIPAL_AND_INTEREST,240,1000
EOF

# customfields.csv
cat > /tmp/position_data/customfields.csv << 'EOF'
LOANID,POSITIONDATE,FIELD1,FIELD2
LOAN001,2024-01-15,VALUE1,VALUE2
LOAN002,2024-01-15,VALUE3,VALUE4
EOF

# rateschedule.csv
cat > /tmp/position_data/rateschedule.csv << 'EOF'
LOANID,POSITIONDATE,TERM,INITIALFIXEDRATEPERIOD,INITIALINTERESTRATE,INDEX,MARGIN,RATECAP,ADJUSTMENTFREQUENCY
LOAN001,2024-01-15,360,60,3.5,LIBOR,2.0,5.0,ANNUAL
LOAN002,2024-01-15,240,60,4.0,LIBOR,2.5,6.0,ANNUAL
EOF

# Create ZIP file
cd /tmp/position_data
zip position_tenant1.zip loans.csv paymentschedule.csv customfields.csv rateschedule.csv
```

### Upload for Tenant 1

```bash
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $TOKEN1" \
  -F "file=@/tmp/position_data/position_tenant1.zip" \
  -F "name=Tenant 1 Position" \
  -F "positionDate=2024-01-15"
```

Response:
```json
{
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "uploadStatus": "IN_PROGRESS",
  "uploadProgress": 0,
  "message": "Upload initiated successfully"
}
```

### Check Upload Status

```bash
curl -X GET http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000 \
  -H "Authorization: Bearer $TOKEN1"
```

Wait for uploadStatus to become "COMPLETED".

### Verify Data Isolation

Tenant 1 can see their position:
```bash
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN1"
```

Tenant 2 cannot see Tenant 1's position (different schema):
```bash
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN2"
```

## Step 9: Run Tests

```bash
# Run all tests
mvn test

# Run only security tests
mvn test -Dtest=MultiTenancySecurityTest

# Run with verbose output
mvn test -X
```

Expected output:
```
Tests run: 42, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## Understanding Schema-Per-Tenant

### How It Works

1. **Token Generation:**
   - User requests token with tenantId
   - JWT token includes tenantId claim

2. **Request Processing:**
   - JwtAuthenticationFilter extracts token
   - TenantContext set with tenantId
   - Hibernate resolves schema name from tenantId

3. **Database Access:**
   - Connection routed to tenant schema
   - All queries execute in tenant schema
   - Complete data isolation

4. **Response:**
   - Only tenant's data returned
   - Context cleared after response

### Schema Naming

```
Tenant ID: 11111111-1111-1111-1111-111111111111
Schema Name: tenant_11111111_1111_1111_1111_111111111111
```

### Database Structure

```
PostgreSQL Database (position_db)
├── public schema (shared)
├── tenant_11111111_1111_1111_1111_111111111111 (Tenant 1)
│   ├── position_metadata
│   ├── loan
│   ├── payment_schedule
│   └── ... (all tables)
└── tenant_22222222_2222_2222_2222_222222222222 (Tenant 2)
    ├── position_metadata
    ├── loan
    ├── payment_schedule
    └── ... (all tables)
```

## Common Tasks

### Generate Token for New User

```bash
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-new",
    "username": "newuser",
    "tenantId": "33333333-3333-3333-3333-333333333333"
  }'
```

### Create Schema for New Tenant

```bash
psql -U postgres -d position_db -c "CREATE SCHEMA tenant_33333333_3333_3333_3333_333333333333;"
```

### Decode JWT Token

Use https://jwt.io to decode and inspect token claims.

### Check Token Expiration

Tokens expire after 24 hours by default. To change:

```bash
export JWT_EXPIRATION=3600000  # 1 hour
mvn spring-boot:run
```

### Change JWT Secret

```bash
export JWT_SECRET="your-very-long-secret-key-with-at-least-256-bits"
mvn spring-boot:run
```

## Troubleshooting

### Issue: "401 Unauthorized"

**Cause:** Missing or invalid JWT token

**Solution:**
1. Get new token from /api/auth/token
2. Include token in Authorization header: `Bearer <token>`
3. Check token expiration

### Issue: "Invalid JWT token"

**Cause:** Token signature is invalid

**Solution:**
1. Verify JWT_SECRET environment variable
2. Generate new token
3. Check token hasn't been modified

### Issue: "Tenant context is not set"

**Cause:** Request processed without valid JWT token

**Solution:**
1. Include valid JWT token in Authorization header
2. Check token contains tenantId claim

### Issue: "Connection refused" to PostgreSQL

**Cause:** PostgreSQL not running

**Solution:**
```bash
# Start PostgreSQL with Docker
docker-compose up -d

# Or check if PostgreSQL is running
psql -U postgres -d position_db -c "SELECT 1"
```

### Issue: "Schema does not exist"

**Cause:** Tenant schema not created

**Solution:**
```bash
# Create schema for tenant
psql -U postgres -d position_db -c "CREATE SCHEMA tenant_<tenant_id_without_dashes>;"
```

## Next Steps

1. **Integrate with Frontend:** Update your frontend to get tokens and include them in requests
2. **Implement Token Refresh:** Add refresh token mechanism for long-lived sessions
3. **Add RBAC:** Implement role-based access control
4. **Setup Monitoring:** Monitor authentication failures and suspicious activity
5. **Production Deployment:** Deploy to production with proper secret management

## Documentation

- `JWT_AND_MULTITENANCY.md` - Comprehensive technical documentation
- `IMPLEMENTATION_SUMMARY.md` - Implementation details
- Code comments in all security classes

## Security Reminders

⚠️ **Important:**
- Never commit JWT_SECRET to version control
- Always use HTTPS in production
- Store tokens securely (httpOnly cookies)
- Rotate secrets periodically
- Monitor for suspicious activity
- Keep dependencies updated

## Success Checklist

- ✅ PostgreSQL running
- ✅ Tenant schemas created
- ✅ Application started on port 8080
- ✅ Can get JWT token from /api/auth/token
- ✅ Can access protected endpoints with token
- ✅ Multi-tenancy data isolation working (different schemas)
- ✅ All 42 tests passing
- ✅ Ready for development/testing

Congratulations! You're ready to use the Position Management Service with JWT security and schema-per-tenant multi-tenancy support.
