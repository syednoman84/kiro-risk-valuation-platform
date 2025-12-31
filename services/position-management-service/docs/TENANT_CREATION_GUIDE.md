# Tenant Creation and Management Guide

## Overview

This guide explains how tenant creation works in the Position Management Service, including:
- How tenants are created
- When schemas are created
- Naming conventions
- How to create new tenants
- Best practices

## How Tenant Creation Works

### Current Architecture

The Position Management Service uses **schema-per-tenant** multi-tenancy with 3-letter tenant IDs. Here's how it works:

```
1. Application Startup
   ├─ No automatic tenant creation
   ├─ Only public schema exists
   └─ Tenants must be created via API or manually

2. Create Tenant
   ├─ POST /api/auth/tenants with tenantId (3-letter string)
   ├─ TenantSchemaService creates database schema
   ├─ Schema name: tenant_<lowercase_tenant_id>
   └─ Tenant is now ready for use

3. User Requests Token
   ├─ POST /api/auth/token with userId, username, tenantId
   ├─ Validates tenant exists
   ├─ JwtTokenProvider generates JWT token
   ├─ Token includes tenantId claim
   └─ Token is returned to user

4. User Makes API Request
   ├─ Includes JWT token in Authorization header
   ├─ JwtAuthenticationFilter validates token
   ├─ Extracts tenantId from token
   ├─ Sets TenantContext with tenantId
   ├─ Hibernate resolves schema name from TenantContext
   ├─ Connection routed to tenant schema
   └─ Query executes in tenant schema
```

### Key Point: Tenants Must Be Created First

**Important:** Tenants must be created via the `/api/auth/tenants` endpoint before users can request tokens. The application does NOT automatically create tenant schemas.

## Tenant Naming Convention

### Schema Naming Format

Tenant schemas follow this naming convention:

```
tenant_<LOWERCASE_TENANT_ID>

Examples:
- Tenant ID: ABC
  Schema Name: tenant_abc

- Tenant ID: XYZ
  Schema Name: tenant_xyz

- Tenant ID: Acme (mixed case)
  Schema Name: tenant_acme (converted to lowercase)
```

### Naming Rules

1. **Tenant ID Format**: Must be exactly 3 letters (uppercase or lowercase)
   - Valid: `ABC`, `XYZ`, `acme`, `Acme`
   - Invalid: `AB` (too short)
   - Invalid: `ABCD` (too long)
   - Invalid: `A1C` (contains number)
   - Invalid: `A-C` (contains special character)

2. **Schema Name Format**: Automatically generated from tenant ID
   - Tenant ID is converted to lowercase
   - Schema name is `tenant_` + lowercase tenant ID
   - PostgreSQL identifier rules apply

3. **Tenant ID Uniqueness**: Each tenant ID must be unique
   - Cannot create two tenants with same ID
   - Case-insensitive (ABC and abc are treated as same)

## How to Create a New Tenant

### Method 1: REST API (Recommended)

Use the tenant creation endpoint:

```bash
# Create a new tenant with ID "ABC"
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

### Method 2: Manual SQL (For Development/Debugging)

Connect to PostgreSQL and create the schema:

```bash
# Connect to PostgreSQL
psql -U postgres -d position_db

# Create schema for a new tenant
CREATE SCHEMA tenant_abc;

# Verify schema was created
\dn

# Exit psql
\q
```

### Method 3: Programmatically

Use the `TenantSchemaService` in your application:

```java
import com.riskvaluation.positionservice.service.TenantSchemaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class TenantProvisioning {
    
    @Autowired
    private TenantSchemaService tenantSchemaService;
    
    public void createNewTenant(String tenantId) {
        // Create schema for tenant
        boolean created = tenantSchemaService.createTenantSchema(tenantId);
        
        if (created) {
            System.out.println("Tenant schema created: " + tenantId);
        } else {
            System.out.println("Failed to create tenant schema: " + tenantId);
        }
    }
    
    public void deleteTenant(String tenantId) {
        // Delete schema for tenant (WARNING: Deletes all data!)
        boolean deleted = tenantSchemaService.deleteTenantSchema(tenantId);
        
        if (deleted) {
            System.out.println("Tenant schema deleted: " + tenantId);
        } else {
            System.out.println("Failed to delete tenant schema: " + tenantId);
        }
    }
    
    public boolean checkTenantExists(String tenantId) {
        return tenantSchemaService.tenantSchemaExists(tenantId);
    }
}
```

## Complete Workflow Example

### Step 1: Create Tenant

```bash
# Create a new tenant with ID "ABC"
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC"
  }'

# Response:
# {
#   "message": "Tenant created successfully",
#   "tenantId": "ABC",
#   "schemaName": "tenant_abc"
# }
```

### Step 2: Get JWT Token

```bash
# Request token for the tenant
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-123",
    "username": "john.doe",
    "tenantId": "ABC"
  }'

# Response:
# {
#   "token": "eyJhbGciOiJIUzUxMiJ9...",
#   "userId": "user-123",
#   "username": "john.doe",
#   "tenantId": "ABC"
# }

# Save token
TOKEN="eyJhbGciOiJIUzUxMiJ9..."
```

### Step 3: Use Token to Access API

```bash
# Upload a position file
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $TOKEN" \
  -F "file=@position.zip" \
  -F "name=Q1 2024 Position" \
  -F "positionDate=2024-03-31"

# List positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN"
```

## Multi-Tenant Isolation Example

### Tenant 1 Setup

```bash
# Create Tenant 1
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId": "ABC"}'

# Get token for Tenant 1
TOKEN1=$(curl -s -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-1",
    "username": "alice",
    "tenantId": "ABC"
  }' | jq -r '.token')

# Upload position for Tenant 1
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $TOKEN1" \
  -F "file=@tenant1_position.zip" \
  -F "name=Tenant 1 Position" \
  -F "positionDate=2024-03-31"
```

### Tenant 2 Setup

```bash
# Create Tenant 2
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId": "XYZ"}'

# Get token for Tenant 2
TOKEN2=$(curl -s -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-2",
    "username": "bob",
    "tenantId": "XYZ"
  }' | jq -r '.token')

# Upload position for Tenant 2
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer $TOKEN2" \
  -F "file=@tenant2_position.zip" \
  -F "name=Tenant 2 Position" \
  -F "positionDate=2024-03-31"
```

### Data Isolation Verification

```bash
# Tenant 1 can only see their own positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN1"
# Returns only Tenant 1's positions

# Tenant 2 can only see their own positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN2"
# Returns only Tenant 2's positions

# No cross-tenant data access is possible
```

## Database Schema Structure

### After Creating Two Tenants

```sql
-- List all schemas
\dn

-- Output:
--   Name      | Owner
-- -----------+---------
--  public    | postgres
--  tenant_abc | postgres
--  tenant_xyz | postgres

-- Each tenant schema contains identical table structure:
-- - position_metadata
-- - loan
-- - payment_schedule
-- - custom_field
-- - rate_schedule
-- - validation_error
-- - position_execution_mapping
-- - position_audit_log
-- - upload_queue

-- But data is completely isolated per schema
```

## Best Practices

### 1. Tenant ID Selection

```bash
# Choose meaningful 3-letter codes for tenants
# Examples:
# - ABC for Acme Corporation
# - XYZ for XYZ Industries
# - ACM for Acme
# - BNK for Bank of America
# - INS for Insurance Company

# Avoid:
# - Generic codes like AAA, BBB (hard to remember)
# - Codes that might conflict with abbreviations
```

### 2. Tenant Provisioning

```java
// Create tenant via REST API (recommended)
public void provisionNewTenant(String tenantId, String tenantName) {
    // 1. Call REST API to create tenant
    // POST /api/auth/tenants with {"tenantId": "ABC"}
    
    // 2. Store tenant metadata (in public schema)
    // tenantRepository.save(new Tenant(tenantId, tenantName));
    
    // 3. Log provisioning
    // auditLog.info("Tenant provisioned: " + tenantId);
}
```

### 3. Tenant Deprovisioning

```java
// Delete tenant schema (WARNING: Deletes all data!)
public void deprovisionTenant(String tenantId) {
    // 1. Verify no active operations
    // if (hasActiveOperations(tenantId)) {
    //     throw new RuntimeException("Cannot delete tenant with active operations");
    // }
    
    // 2. Delete schema via REST API
    // DELETE /api/auth/tenants/{tenantId}
    
    // 3. Remove tenant metadata
    // tenantRepository.delete(tenantId);
    
    // 4. Log deprovisioning
    // auditLog.info("Tenant deprovisioned: " + tenantId);
}
```

### 4. Error Handling

```java
// Handle invalid tenant ID format
if (!tenantId.matches("^[a-zA-Z]{3}$")) {
    return ResponseEntity.badRequest().body(Map.of(
        "errorCode", "INVALID_TENANT_ID",
        "message", "Tenant ID must be exactly 3 letters"
    ));
}

// Handle missing tenant
if (!tenantSchemaService.tenantSchemaExists(tenantId)) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
        "errorCode", "TENANT_NOT_FOUND",
        "message", "Tenant does not exist"
    ));
}
```

## Troubleshooting

### Issue: "Invalid tenant ID" Error

**Cause:** Tenant ID is not exactly 3 letters

**Solution:**
```bash
# Tenant ID must be exactly 3 letters
# Valid: ABC, XYZ, acme
# Invalid: AB (too short), ABCD (too long), A1C (contains number)

# Create tenant with valid ID
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId": "ABC"}'
```

### Issue: "Tenant already exists" Error

**Cause:** Tenant with that ID already exists

**Solution:**
```bash
# Use a different tenant ID
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId": "XYZ"}'

# Or delete existing tenant first (WARNING: Deletes all data!)
curl -X DELETE http://localhost:8080/api/auth/tenants/ABC
```

### Issue: "Tenant not found" Error When Requesting Token

**Cause:** Tenant schema was not created before requesting token

**Solution:**
```bash
# Create the tenant first
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId": "ABC"}'

# Then request token
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-1",
    "username": "alice",
    "tenantId": "ABC"
  }'
```

### Issue: Multiple Tenants Seeing Same Data

**Cause:** Likely using wrong schema or tenant context not set correctly

**Solution:**
1. Verify JWT token contains correct tenantId
2. Check TenantContext is being set by JwtAuthenticationFilter
3. Verify PostgreSQL search_path is set correctly
4. Check Hibernate multi-tenancy configuration

### Issue: Cannot Delete Tenant

**Cause:** Tenant schema has active connections or operations

**Solution:**
```bash
# Wait for active operations to complete
# Then try deleting again
curl -X DELETE http://localhost:8080/api/auth/tenants/ABC

# Or manually drop schema (WARNING: Deletes all data!)
psql -U postgres -d position_db -c "DROP SCHEMA tenant_abc CASCADE;"
```

## Summary

| Aspect | Details |
|--------|---------|
| **Automatic Creation** | NO - Must be created via REST API or manually |
| **When Created** | Before users request tokens or access API |
| **Naming Convention** | `tenant_<LOWERCASE_TENANT_ID>` |
| **Tenant ID Format** | Exactly 3 letters (uppercase or lowercase) |
| **Tenant ID Uniqueness** | Must be unique (case-insensitive) |
| **Creation Methods** | REST API, TenantSchemaService, or SQL |
| **Data Isolation** | Complete - Each tenant has separate schema |
| **Cross-Tenant Access** | Impossible - Database-level isolation |

