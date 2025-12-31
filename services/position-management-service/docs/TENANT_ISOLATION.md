# Multi-Tenant Isolation Guide

## Overview

The Position Management Service enforces strict tenant isolation at multiple levels:
- **Token Level**: Tenant ID in OAuth2 token claims
- **Header Level**: X-TENANT-ID header validation
- **Database Level**: Schema-per-tenant architecture
- **Query Level**: Automatic tenant filtering

This guide explains how tenant isolation works and how to set it up.

## Tenant Concepts

### Tenant ID

A unique 3-letter identifier for each tenant:
- Format: `[A-Z]{3}` (exactly 3 uppercase letters)
- Examples: `ABC`, `XYZ`, `DEF`
- Assigned during tenant creation
- Immutable

### Tenant Schema

Each tenant has a dedicated PostgreSQL schema:
- Schema name: `tenant_<lowercase_id>` (e.g., `tenant_abc`)
- Contains all tenant-specific tables
- Isolated from other tenants
- Separate audit logs per tenant

### Tenant Context

Runtime context containing tenant information:
- Extracted from OAuth2 token
- Validated against X-TENANT-ID header
- Used for database routing
- Propagated to inter-service calls

## Architecture

### Database Schema Layout

```
PostgreSQL Database
├── public schema (shared)
│   ├── audit_logs (all tenants)
│   ├── tenant (tenant metadata)
│   └── users (user information)
│
├── tenant_abc schema (tenant ABC)
│   ├── position_metadata
│   ├── loans
│   ├── payment_schedules
│   ├── rate_schedules
│   └── custom_fields
│
├── tenant_xyz schema (tenant XYZ)
│   ├── position_metadata
│   ├── loans
│   ├── payment_schedules
│   ├── rate_schedules
│   └── custom_fields
│
└── tenant_def schema (tenant DEF)
    ├── position_metadata
    ├── loans
    ├── payment_schedules
    ├── rate_schedules
    └── custom_fields
```

### Request Flow with Tenant Isolation

```
1. User Request
   ├─ Authorization: Bearer <token>
   ├─ X-TENANT-ID: ABC
   │
2. Token Validation
   ├─ Extract tenant_id from token: ABC
   │
3. Tenant Context Validation
   ├─ Validate X-TENANT-ID matches token: ABC == ABC ✓
   ├─ Validate format: ABC matches [A-Z]{3} ✓
   ├─ Set TenantContext.tenantId = ABC
   │
4. Database Routing
   ├─ All queries use tenant_abc schema
   ├─ Queries to other schemas are blocked
   │
5. Process Request
   ├─ Query tenant_abc.position_metadata
   ├─ Query tenant_abc.loans
   ├─ Return results
   │
6. Response
   ├─ Include X-TENANT-ID: ABC header
```

## Setup

### 1. Create Tenant in Keycloak

Add tenant ID to user's token claims:

```
Realm: risk-valuation
  → Users
    → Select user
      → Attributes
        → Add attribute
          Key: tenant_id
          Value: ABC
```

### 2. Configure Token Mapper

Ensure tenant_id is included in access token:

```
Realm: risk-valuation
  → Clients
    → position-service
      → Mappers
        → Create Mapper
          Name: tenant_id
          Mapper Type: User Attribute
          User Attribute: tenant_id
          Token Claim Name: tenant_id
          Add to access token: ON
```

### 3. Create Tenant Schema

```sql
-- Create tenant schema
CREATE SCHEMA tenant_abc;

-- Create tables in tenant schema
CREATE TABLE tenant_abc.position_metadata (
  id UUID PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  position_date DATE NOT NULL,
  upload_status VARCHAR(50) NOT NULL,
  uploaded_by VARCHAR(255) NOT NULL,
  uploaded_at TIMESTAMP NOT NULL,
  total_loans INT NOT NULL,
  successful_loans INT NOT NULL,
  failed_loans INT NOT NULL,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL
);

CREATE TABLE tenant_abc.loans (
  id UUID PRIMARY KEY,
  position_id UUID NOT NULL REFERENCES tenant_abc.position_metadata(id),
  loan_number VARCHAR(255) NOT NULL,
  principal_amount DECIMAL(15, 2) NOT NULL,
  interest_rate DECIMAL(5, 2) NOT NULL,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL
);

-- Similar tables for payment_schedules, rate_schedules, custom_fields
```

### 4. Configure Application

Update `application.yml`:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        multi_tenant: SCHEMA
        multi_tenant_connection_provider: com.riskvaluation.positionservice.config.SchemaPerTenantConnectionProvider
        multi_tenant_identifier_resolver: com.riskvaluation.positionservice.config.SchemaPerTenantIdentifierResolver

tenant:
  default-schema: public
  schema-prefix: tenant_
```

## Tenant Context Management

### Extract Tenant Context

```java
// TenantContextProvider.java
@Component
public class TenantContextProvider {
  
  public String getTenantId() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null) return null;
    
    Map<String, Object> claims = (Map<String, Object>) auth.getPrincipal();
    return (String) claims.get("tenant_id");
  }
}
```

### Set Tenant Context

```java
// TenantContextFilter.java
@Component
public class TenantContextFilter extends OncePerRequestFilter {
  
  @Override
  protected void doFilterInternal(HttpServletRequest request, 
                                  HttpServletResponse response, 
                                  FilterChain filterChain) 
      throws ServletException, IOException {
    
    String tenantId = request.getHeader("X-TENANT-ID");
    TenantContext.setTenantId(tenantId);
    
    try {
      filterChain.doFilter(request, response);
    } finally {
      TenantContext.clear();
    }
  }
}
```

### Validate Tenant Context

```java
// TenantContextValidator.java
@Component
public class TenantContextValidator {
  
  public void validate(String headerTenantId, String tokenTenantId) {
    if (!headerTenantId.equals(tokenTenantId)) {
      throw new TenantContextException("Tenant ID mismatch");
    }
    
    if (!headerTenantId.matches("[A-Z]{3}")) {
      throw new TenantContextException("Invalid tenant ID format");
    }
  }
}
```

## Database Routing

### Automatic Schema Routing

```java
// SchemaPerTenantIdentifierResolver.java
@Component
public class SchemaPerTenantIdentifierResolver 
    implements CurrentTenantIdentifierResolver {
  
  @Override
  public String resolveCurrentTenantIdentifier() {
    String tenantId = TenantContext.getTenantId();
    if (tenantId == null) {
      throw new TenantContextException("Tenant context not set");
    }
    return "tenant_" + tenantId.toLowerCase();
  }
}
```

### Query Example

```java
// PositionMetadataRepository.java
@Repository
public interface PositionMetadataRepository 
    extends JpaRepository<PositionMetadata, UUID> {
  
  // Automatically queries tenant_abc.position_metadata
  // when TenantContext.tenantId = "ABC"
  List<PositionMetadata> findAll();
  
  Optional<PositionMetadata> findById(UUID id);
}
```

## Tenant Isolation Enforcement

### 1. Token-Level Isolation

```java
// JwtAuthenticationConverter.java
@Override
public AbstractAuthenticationToken convert(Jwt jwt) {
  String tenantId = jwt.getClaimAsString("tenant_id");
  
  if (tenantId == null || tenantId.isEmpty()) {
    throw new InvalidBearerTokenException("Missing tenant_id claim");
  }
  
  // Store tenant_id in authentication
  return new JwtAuthenticationToken(jwt, authorities, tenantId);
}
```

### 2. Header-Level Isolation

```java
// TenantContextValidationFilter.java
@Component
public class TenantContextValidationFilter extends OncePerRequestFilter {
  
  @Override
  protected void doFilterInternal(HttpServletRequest request, 
                                  HttpServletResponse response, 
                                  FilterChain filterChain) 
      throws ServletException, IOException {
    
    String headerTenantId = request.getHeader("X-TENANT-ID");
    String tokenTenantId = extractTenantFromToken();
    
    if (!headerTenantId.equals(tokenTenantId)) {
      response.setStatus(HttpServletResponse.SC_FORBIDDEN);
      response.getWriter().write("Tenant ID mismatch");
      return;
    }
    
    filterChain.doFilter(request, response);
  }
}
```

### 3. Database-Level Isolation

```java
// SchemaPerTenantConnectionProvider.java
@Override
public Connection getConnection(String tenantIdentifier) 
    throws SQLException {
  
  // Validate tenant identifier format
  if (!tenantIdentifier.matches("tenant_[a-z]{3}")) {
    throw new SQLException("Invalid tenant identifier");
  }
  
  Connection connection = dataSource.getConnection();
  connection.createStatement()
    .execute("SET search_path TO " + tenantIdentifier);
  
  return connection;
}
```

## Testing Tenant Isolation

### Test Same-Tenant Access

```bash
# User from tenant ABC accessing their own data
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <abc_token>" \
  -H "X-TENANT-ID: ABC"
# Response: 200 OK with ABC positions
```

### Test Cross-Tenant Access Rejection

```bash
# User from tenant ABC trying to access XYZ data
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <abc_token>" \
  -H "X-TENANT-ID: XYZ"
# Response: 403 Forbidden
```

### Test Tenant Mismatch Rejection

```bash
# Token says ABC but header says XYZ
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <abc_token>" \
  -H "X-TENANT-ID: XYZ"
# Response: 403 Forbidden
```

### Test Invalid Tenant Format

```bash
# Invalid tenant ID format
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <abc_token>" \
  -H "X-TENANT-ID: ABCD"
# Response: 400 Bad Request
```

## Inter-Service Tenant Propagation

When Position Management Service calls other services, tenant context must be propagated:

```java
// InterServicePositionClient.java
public void callOtherService(String tenantId) {
  String token = getServiceToken();
  
  HttpHeaders headers = new HttpHeaders();
  headers.set("Authorization", "Bearer " + token);
  headers.set("X-TENANT-ID", tenantId);  // Propagate tenant
  
  restTemplate.exchange(
    "http://other-service/api/endpoint",
    HttpMethod.GET,
    new HttpEntity<>(headers),
    String.class
  );
}
```

## Troubleshooting

### Queries Returning Empty Results

1. Check tenant ID in token matches X-TENANT-ID header
2. Verify tenant schema exists in database
3. Verify data exists in tenant schema
4. Check TenantContext is set correctly

### 403 Forbidden on Valid Request

1. Verify X-TENANT-ID header matches token claim
2. Check tenant ID format (must be 3 uppercase letters)
3. Verify user has required role
4. Check token hasn't expired

### Cross-Tenant Data Leakage

1. Verify SchemaPerTenantIdentifierResolver is configured
2. Check all repositories use JpaRepository (automatic routing)
3. Verify no hardcoded schema names in queries
4. Review audit logs for unauthorized access

## Best Practices

1. **Always Include X-TENANT-ID**: Every request must include the header
2. **Validate on Every Request**: Don't trust cached tenant context
3. **Use Schema-Per-Tenant**: Physical separation is more secure than logical
4. **Monitor Tenant Switches**: Log when users switch tenants
5. **Regular Audits**: Review tenant access patterns
6. **Test Isolation**: Include cross-tenant tests in test suite

## See Also

- [Keycloak Integration](KEYCLOAK_INTEGRATION.md)
- [RBAC Guide](RBAC_GUIDE.md)
- [Audit Logging](AUDIT_LOGGING_GUIDE.md)
