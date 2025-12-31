# JWT Security and Multi-Tenancy Implementation

## Overview

This document describes the JWT (JSON Web Token) security and **schema-per-tenant** multi-tenancy implementation for the Position Management Service. The service now supports:

1. **JWT-based Authentication** - All endpoints (except public ones) require a valid JWT token
2. **Schema-Per-Tenant Multi-Tenancy** - Complete data isolation with separate database schemas per tenant
3. **Tenant Context Management** - Thread-local tenant context for request processing
4. **Automatic Schema Management** - Programmatic schema creation and management
5. **Comprehensive Testing** - 14 new tests for JWT and multi-tenancy features

## Architecture

### JWT Authentication Flow

```
1. Create Tenant (Admin)
   ├─ POST /api/auth/tenants with tenantId (3-letter string)
   ├─ TenantSchemaService creates database schema
   └─ Tenant is ready for use

2. Client requests token via POST /api/auth/token
   ├─ Provides: userId, username, tenantId (3-letter string)
   ├─ Validates tenant exists
   └─ Receives: JWT token

3. Client includes token in Authorization header
   └─ Format: "Authorization: Bearer <token>"

4. JwtAuthenticationFilter intercepts request
   ├─ Extracts token from header
   ├─ Validates token signature
   ├─ Extracts claims (userId, username, tenantId)
   ├─ Sets TenantContext with tenantId
   └─ Creates Spring Security authentication

5. Request proceeds with tenant context set
   ├─ Hibernate resolves tenant schema from TenantContext
   ├─ Connection routed to tenant-specific schema
   └─ All queries execute in tenant schema

6. After response, TenantContext is cleared
   └─ Prevents memory leaks and context pollution
```

### Schema-Per-Tenant Multi-Tenancy Architecture

```
Database Structure:
├─ public schema (shared)
│  └─ Contains only shared configuration tables
│
├─ tenant_abc (Tenant ABC)
│  ├─ position_metadata
│  ├─ loan
│  ├─ payment_schedule
│  ├─ custom_field
│  ├─ rate_schedule
│  ├─ validation_error
│  ├─ position_execution_mapping
│  ├─ position_audit_log
│  └─ upload_queue
│
└─ tenant_xyz (Tenant XYZ)
   ├─ position_metadata
   ├─ loan
   ├─ payment_schedule
   ├─ custom_field
   ├─ rate_schedule
   ├─ validation_error
   ├─ position_execution_mapping
   ├─ position_audit_log
   └─ upload_queue

Key Benefits:
- Complete data isolation at database level
- No tenant_id column needed in tables
- Automatic schema routing via Hibernate
- Easy tenant provisioning/deprovisioning
- Better performance (smaller indexes per schema)
- Compliance with data residency requirements
- Simple 3-letter tenant IDs (e.g., ABC, XYZ)
```

## Components

### 1. JwtTokenProvider

**Location:** `security/JwtTokenProvider.java`

Handles JWT token generation and validation using JJWT library.

**Key Methods:**
- `generateToken(userId, username, tenantId)` - Creates JWT token with claims
- `validateToken(token)` - Validates token signature and expiration
- `extractUserId(token)` - Extracts user ID from token
- `extractUsername(token)` - Extracts username from token
- `extractTenantId(token)` - Extracts tenant ID from token

**Token Structure:**
```json
{
  "sub": "user-123",
  "username": "john.doe",
  "tenantId": "550e8400-e29b-41d4-a716-446655440000",
  "iat": 1702250000,
  "exp": 1702336400
}
```

### 2. TenantContext

**Location:** `security/TenantContext.java`

Thread-local context for storing current tenant ID throughout request lifecycle.

**Key Methods:**
- `setTenantId(tenantId)` - Sets tenant ID for current thread
- `getTenantId()` - Gets tenant ID for current thread
- `isSet()` - Checks if tenant context is set
- `clear()` - Clears tenant context (called after request processing)

**Usage:**
```java
// Tenant context is automatically set by JwtAuthenticationFilter
// Hibernate automatically routes queries to tenant schema
List<PositionMetadata> positions = positionRepository.findAll();
// Queries execute in tenant-specific schema
```

### 3. JwtAuthenticationFilter

**Location:** `security/JwtAuthenticationFilter.java`

Spring Security filter that intercepts requests and validates JWT tokens.

**Flow:**
1. Extracts JWT token from Authorization header
2. Validates token signature
3. Extracts claims (userId, username, tenantId)
4. Sets TenantContext with tenantId
5. Creates Spring Security authentication
6. Clears context after request processing

### 4. SecurityConfiguration

**Location:** `config/SecurityConfiguration.java`

Spring Security configuration for JWT-based authentication.

**Configuration:**
- Disables CSRF (stateless API)
- Sets session management to STATELESS
- Configures authorization rules
- Registers JwtAuthenticationFilter
- Provides BCryptPasswordEncoder bean

**Public Endpoints:**
- `/api/auth/**` - Authentication endpoints
- `/health` - Health check
- `/info` - Application info

**Protected Endpoints:**
- All other endpoints require valid JWT token

### 5. AuthenticationController

**Location:** `controller/AuthenticationController.java`

REST endpoints for JWT token generation and tenant management.

**Create Tenant Endpoint:**
```
POST /api/auth/tenants
Content-Type: application/json

{
  "tenantId": "ABC"
}

Response:
{
  "message": "Tenant created successfully",
  "tenantId": "ABC",
  "schemaName": "tenant_abc"
}
```

**Generate Token Endpoint:**
```
POST /api/auth/token
Content-Type: application/json

{
  "userId": "user-123",
  "username": "john.doe",
  "tenantId": "ABC"
}

Response:
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "userId": "user-123",
  "username": "john.doe",
  "tenantId": "ABC"
}
```

**Delete Tenant Endpoint:**
```
DELETE /api/auth/tenants/{tenantId}

Response:
{
  "message": "Tenant deleted successfully",
  "tenantId": "ABC"
}
```

### 6. MultiTenancyConfiguration

**Location:** `config/MultiTenancyConfiguration.java`

Hibernate configuration for schema-per-tenant multi-tenancy.

**Configuration:**
- Enables Hibernate multi-tenancy with SCHEMA strategy
- Registers SchemaPerTenantIdentifierResolver
- Registers SchemaPerTenantConnectionProvider
- Routes connections to tenant-specific schemas

### 7. SchemaPerTenantIdentifierResolver

**Location:** `config/SchemaPerTenantIdentifierResolver.java`

Hibernate resolver for determining current tenant identifier.

**Behavior:**
- Extracts tenant ID from TenantContext
- Converts UUID to schema name: `tenant_<uuid_without_dashes>`
- Falls back to `public` schema if tenant context not set

### 8. SchemaPerTenantConnectionProvider

**Location:** `config/SchemaPerTenantConnectionProvider.java`

Hibernate connection provider for schema-per-tenant routing.

**Behavior:**
- Gets connection from DataSource
- Sets PostgreSQL `search_path` to tenant schema
- Routes all queries to tenant-specific schema
- Resets schema before returning connection to pool

### 9. TenantSchemaService

**Location:** `service/TenantSchemaService.java`

Service for managing tenant schemas programmatically.

**Key Methods:**
- `createTenantSchema(tenantId)` - Creates new schema for tenant
- `deleteTenantSchema(tenantId)` - Deletes tenant schema
- `tenantSchemaExists(tenantId)` - Checks if schema exists
- `initializeTenantSchema(tenantId)` - Initializes schema with tables

## Database Changes

### Schema-Per-Tenant Approach

With schema-per-tenant multi-tenancy:
- Each tenant gets their own database schema
- No `tenant_id` column needed in tables
- Complete data isolation at database level
- Automatic schema routing via Hibernate

### Schema Naming Convention

Tenant schemas are named using the pattern:
```
tenant_<tenant_id_without_dashes>

Example:
- Tenant ID: 550e8400-e29b-41d4-a716-446655440000
- Schema Name: tenant_550e8400e29b41d4a716446655440000
```

### Schema Creation

Schemas are created programmatically when needed:

```java
// In TenantSchemaService
tenantSchemaService.createTenantSchema(tenantId);
```

Or manually via SQL:
```sql
CREATE SCHEMA tenant_550e8400e29b41d4a716446655440000;
```

### Entity Updates

Entities no longer include `tenant_id` field:

```java
@Entity
@Table(name = "position_metadata")
public class PositionMetadata {
    @Id
    @Column(name = "position_id")
    private UUID positionId;
    
    @Column(name = "name", nullable = false)
    private String name;
    
    // ... other fields (no tenant_id)
}
```

### Migration Script

**Location:** `src/main/resources/db/migration/V2__add_multi_tenancy.sql`

This migration is kept for reference but not used with schema-per-tenant approach. Schemas are created programmatically as needed.

## Configuration

### JWT Configuration

**File:** `src/main/resources/application.yml`

```yaml
jwt:
  secret: ${JWT_SECRET:your-secret-key-change-this-in-production-with-at-least-256-bits}
  expiration: ${JWT_EXPIRATION:86400000}  # 24 hours in milliseconds
```

**Environment Variables:**
- `JWT_SECRET` - Secret key for signing tokens (minimum 256 bits recommended)
- `JWT_EXPIRATION` - Token expiration time in milliseconds

### Production Recommendations

1. **Change JWT Secret:**
   ```bash
   export JWT_SECRET="your-very-long-secret-key-with-at-least-256-bits-of-entropy"
   ```

2. **Set Token Expiration:**
   ```bash
   export JWT_EXPIRATION=3600000  # 1 hour
   ```

3. **Use HTTPS:**
   - Always use HTTPS in production
   - Tokens should only be transmitted over encrypted connections

4. **Secure Token Storage:**
   - Store tokens in secure, httpOnly cookies
   - Never store tokens in localStorage (vulnerable to XSS)

## Usage Examples

### 1. Create Tenant

```bash
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC"
  }'
```

Response:
```json
{
  "message": "Tenant created successfully",
  "tenantId": "ABC",
  "schemaName": "tenant_abc"
}
```

### 2. Get JWT Token

```bash
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-123",
    "username": "john.doe",
    "tenantId": "ABC"
  }'
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyLTEyMyIsInVzZXJuYW1lIjoiam9obi5kb2UiLCJ0ZW5hbnRJZCI6IkFCQyIsImlhdCI6MTcwMjI1MDAwMCwiZXhwIjoxNzAyMzM2NDAwfQ.signature",
  "userId": "user-123",
  "username": "john.doe",
  "tenantId": "ABC"
}
```

### 3. Use Token to Access Protected Endpoint

```bash
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJ1c2VyLTEyMyIsInVzZXJuYW1lIjoiam9obi5kb2UiLCJ0ZW5hbnRJZCI6IkFCQyIsImlhdCI6MTcwMjI1MDAwMCwiZXhwIjoxNzAyMzM2NDAwfQ.signature"
```

### 4. Multi-Tenancy Example

**Tenant 1 (ABC):**
```bash
# Create tenant
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId": "ABC"}'

# Get token for tenant 1
TOKEN1=$(curl -s -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-1",
    "username": "alice",
    "tenantId": "ABC"
  }' | jq -r '.token')

# Upload position file for tenant 1
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $TOKEN1" \
  -F "file=@position_tenant1.zip" \
  -F "name=Tenant 1 Position" \
  -F "positionDate=2024-01-15"
```

**Tenant 2 (XYZ):**
```bash
# Create tenant
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId": "XYZ"}'

# Get token for tenant 2
TOKEN2=$(curl -s -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-2",
    "username": "bob",
    "tenantId": "XYZ"
  }' | jq -r '.token')

# Upload position file for tenant 2
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $TOKEN2" \
  -F "file=@position_tenant2.zip" \
  -F "name=Tenant 2 Position" \
  -F "positionDate=2024-01-15"
```

**Data Isolation:**
```bash
# Tenant 1 can only see their own positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN1"
# Returns only positions uploaded by tenant 1

# Tenant 2 can only see their own positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN2"
# Returns only positions uploaded by tenant 2
```

## Testing

### Test Suite

**Location:** `src/test/java/com/riskvaluation/positionservice/security/MultiTenancySecurityTest.java`

**Test Coverage:**
- JWT token generation
- JWT token validation
- Token claim extraction (userId, username, tenantId)
- Tenant context management
- Multi-tenancy data isolation
- Different users with different tokens
- Tenant context isolation

**Running Tests:**
```bash
mvn test -Dtest=MultiTenancySecurityTest
```

**Test Results:**
```
Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
```

## Security Considerations

### 1. Token Expiration

Tokens expire after 24 hours (configurable). Clients must refresh tokens before expiration.

### 2. Token Signature

Tokens are signed with HMAC-SHA512 algorithm. The secret key must be:
- At least 256 bits long
- Kept secure and never exposed
- Rotated periodically

### 3. Tenant Isolation

- All queries are automatically filtered by tenant_id
- Tenant context is thread-local and cleared after each request
- Database indexes ensure efficient tenant-scoped queries

### 4. HTTPS

- Always use HTTPS in production
- Tokens should only be transmitted over encrypted connections
- Never log tokens in plain text

### 5. CORS

Configure CORS appropriately for your frontend:
```yaml
spring:
  web:
    cors:
      allowed-origins: "https://yourdomain.com"
      allowed-methods: "GET,POST,PUT,DELETE"
      allowed-headers: "Authorization,Content-Type"
      allow-credentials: true
```

## Troubleshooting

### 1. "Invalid JWT token" Error

**Cause:** Token signature is invalid or secret key doesn't match

**Solution:**
- Verify JWT_SECRET environment variable is set correctly
- Ensure same secret is used for token generation and validation

### 2. "Tenant context is not set" Warning

**Cause:** Request processed without valid JWT token

**Solution:**
- Include valid JWT token in Authorization header
- Check token expiration

### 3. "Unauthorized" Response

**Cause:** Missing or invalid JWT token

**Solution:**
- Get new token from `/api/auth/token` endpoint
- Include token in Authorization header: `Bearer <token>`

## Future Enhancements

1. **Token Refresh:** Implement refresh token mechanism for long-lived sessions
2. **Role-Based Access Control (RBAC):** Add roles and permissions to JWT claims
3. **Token Revocation:** Implement token blacklist for logout functionality
4. **Multi-Factor Authentication (MFA):** Add MFA support for enhanced security
5. **OAuth2/OpenID Connect:** Integrate with external identity providers
6. **API Key Authentication:** Support API keys for service-to-service communication

## Dependencies

- **jjwt-api** (0.12.3) - JWT API
- **jjwt-impl** (0.12.3) - JWT implementation
- **jjwt-jackson** (0.12.3) - JWT Jackson integration
- **spring-boot-starter-security** - Spring Security
- **spring-boot-starter-web** - Spring Web

## References

- [JJWT Documentation](https://github.com/jwtk/jjwt)
- [Spring Security Documentation](https://spring.io/projects/spring-security)
- [JWT.io](https://jwt.io/)
- [OWASP JWT Best Practices](https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_for_Java_Cheat_Sheet.html)
