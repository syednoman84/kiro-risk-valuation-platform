# Tenant Management Guide

## Overview

This guide explains how tenant management works in the Position Management Service, including:
- Tenant metadata storage
- Tenant creation with names
- Tenant information retrieval
- Tenant deactivation and deletion

## Architecture

### Tenant Storage

Tenant information is stored in two places:

1. **Public Schema (PostgreSQL)**
   - Table: `public.tenant`
   - Stores tenant metadata: ID, name, description, status, timestamps
   - Accessible to all operations
   - Used for tenant management and lookups

2. **Tenant-Specific Schemas**
   - Schema: `tenant_<tenant_id>` (e.g., `tenant_abc`)
   - Stores all tenant data (positions, loans, etc.)
   - Complete data isolation
   - Created when tenant is created

### Tenant Entity

The `Tenant` entity stores metadata in the public schema:

```java
@Entity
@Table(name = "tenant", schema = "public")
public class Tenant {
    @Id
    private String tenantId;           // 3-letter unique ID
    private String name;               // Human-readable name
    private String description;        // Optional description
    private Boolean isActive;          // Active/inactive status
    private LocalDateTime createdAt;   // Creation timestamp
    private LocalDateTime updatedAt;   // Last update timestamp
}
```

### Database Schema

```sql
CREATE TABLE public.tenant (
    tenant_id VARCHAR(3) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

## Tenant Lifecycle

### 1. Create Tenant

**Endpoint:**
```
POST /api/auth/tenants
Content-Type: application/json

{
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "description": "Main tenant for Acme Corp"
}
```

**Response (201 Created):**
```json
{
  "message": "Tenant created successfully",
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "description": "Main tenant for Acme Corp",
  "schemaName": "tenant_abc",
  "isActive": true,
  "createdAt": "2024-12-11T10:25:14"
}
```

**What happens:**
1. Validates tenant ID (3 letters only)
2. Validates tenant name (not empty)
3. Creates tenant metadata record in `public.tenant`
4. Creates tenant schema `tenant_abc`
5. Returns tenant details

### 2. Get Tenant Details

**Endpoint:**
```
GET /api/auth/tenants/{tenantId}
```

**Response (200 OK):**
```json
{
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "description": "Main tenant for Acme Corp",
  "isActive": true,
  "createdAt": "2024-12-11T10:25:14",
  "updatedAt": "2024-12-11T10:25:14"
}
```

### 3. Generate Token

**Endpoint:**
```
POST /api/auth/token
Content-Type: application/json

{
  "userId": "user-123",
  "username": "john.doe",
  "tenantId": "ABC"
}
```

**Response (200 OK):**
```json
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "userId": "user-123",
  "username": "john.doe",
  "tenantId": "ABC"
}
```

**What happens:**
1. Validates tenant ID format
2. Checks if tenant exists in `public.tenant`
3. Generates JWT token with tenant ID
4. Returns token to user

### 4. Delete Tenant

**Endpoint:**
```
DELETE /api/auth/tenants/{tenantId}
```

**Response (200 OK):**
```json
{
  "message": "Tenant deleted successfully",
  "tenantId": "ABC"
}
```

**What happens:**
1. Validates tenant ID format
2. Deletes tenant metadata from `public.tenant`
3. Deletes tenant schema `tenant_abc` (CASCADE - deletes all data)
4. Returns confirmation

**WARNING:** This operation is irreversible and deletes all tenant data!

## Services

### TenantManagementService

Handles all tenant-related operations:

```java
// Create tenant
Tenant tenant = tenantManagementService.createTenant(
    "ABC",
    "Acme Corporation",
    "Main tenant"
);

// Get tenant
Optional<Tenant> tenant = tenantManagementService.getTenant("ABC");

// Update tenant
Tenant updated = tenantManagementService.updateTenant(
    "ABC",
    "Acme Corp",
    "Updated description"
);

// Deactivate tenant
Tenant deactivated = tenantManagementService.deactivateTenant("ABC");

// Delete tenant
tenantManagementService.deleteTenant("ABC");

// Check if tenant exists
boolean exists = tenantManagementService.tenantExists("ABC");
```

### TenantRepository

Database access for tenant metadata:

```java
// Find by ID
Optional<Tenant> tenant = tenantRepository.findByTenantId("ABC");

// Find all active tenants
Page<Tenant> active = tenantRepository.findByIsActive(true, pageable);

// Check existence
boolean exists = tenantRepository.existsByTenantId("ABC");
```

## Tenant Information Storage

### Public Schema (Metadata)

Stored in `public.tenant` table:
- Tenant ID (3-letter string)
- Tenant name (any string)
- Description (optional)
- Active status
- Creation and update timestamps

**Query example:**
```sql
SELECT * FROM public.tenant WHERE tenant_id = 'ABC';
```

### Tenant Schema (Data)

Stored in `tenant_abc` schema:
- Position metadata
- Loans
- Payment schedules
- Custom fields
- Rate schedules
- Validation errors
- Execution mappings
- Audit logs
- Upload queue

**Query example:**
```sql
SELECT * FROM tenant_abc.position_metadata;
```

## Tenant Naming

### Tenant ID Requirements
- Exactly 3 letters (a-z, A-Z)
- Case-insensitive
- Must be unique
- Examples: `ABC`, `XYZ`, `acme`, `BNK`

### Tenant Name Requirements
- Any string (no restrictions)
- Can contain spaces, special characters, numbers
- Examples: `Acme Corporation`, `Bank of America`, `Insurance Co. Ltd.`

## Complete Workflow Example

### Step 1: Create Tenant

```bash
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Acme Corporation",
    "description": "Main tenant for Acme"
  }'
```

### Step 2: Verify Tenant Created

```bash
curl -X GET http://localhost:8080/api/auth/tenants/ABC
```

### Step 3: Get Token

```bash
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-1",
    "username": "alice",
    "tenantId": "ABC"
  }'
```

### Step 4: Use Token

```bash
TOKEN="eyJhbGciOiJIUzUxMiJ9..."

curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN"
```

### Step 5: Delete Tenant (if needed)

```bash
curl -X DELETE http://localhost:8080/api/auth/tenants/ABC
```

## Multi-Tenant Isolation

### Data Isolation

Each tenant's data is completely isolated:

```bash
# Tenant ABC can only see their data
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN_ABC"
# Returns only ABC's positions

# Tenant XYZ can only see their data
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN_XYZ"
# Returns only XYZ's positions
```

### Schema Isolation

```sql
-- Tenant ABC data
SELECT * FROM tenant_abc.position_metadata;

-- Tenant XYZ data
SELECT * FROM tenant_xyz.position_metadata;

-- Metadata (public schema)
SELECT * FROM public.tenant;
```

## Error Handling

### Invalid Tenant ID

```bash
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId": "ABCD", "name": "Test"}'
```

Response (400 Bad Request):
```json
{
  "errorCode": "INVALID_TENANT_ID",
  "message": "Tenant ID must be exactly 3 letters (e.g., ABC, XYZ)"
}
```

### Tenant Already Exists

```bash
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId": "ABC", "name": "Duplicate"}'
```

Response (409 Conflict):
```json
{
  "errorCode": "TENANT_ALREADY_EXISTS",
  "message": "Tenant with ID 'ABC' already exists"
}
```

### Tenant Not Found

```bash
curl -X GET http://localhost:8080/api/auth/tenants/XYZ
```

Response (404 Not Found):
```json
{
  "errorCode": "TENANT_NOT_FOUND",
  "message": "Tenant with ID 'XYZ' does not exist"
}
```

## Database Queries

### List All Tenants

```sql
SELECT * FROM public.tenant ORDER BY created_at DESC;
```

### List Active Tenants

```sql
SELECT * FROM public.tenant WHERE is_active = true;
```

### Get Tenant Details

```sql
SELECT * FROM public.tenant WHERE tenant_id = 'ABC';
```

### Count Tenants

```sql
SELECT COUNT(*) FROM public.tenant;
```

### Get Tenant Data Size

```sql
SELECT 
  tenant_id,
  pg_size_pretty(pg_total_relation_size('tenant_' || tenant_id)) as schema_size
FROM public.tenant;
```

## Best Practices

1. **Meaningful Tenant IDs**
   - Use first 3 letters of company name
   - Use industry-specific codes
   - Document your naming convention

2. **Descriptive Names**
   - Include company name
   - Include location if applicable
   - Include department if applicable

3. **Tenant Lifecycle**
   - Create tenant before users request tokens
   - Deactivate before deletion if needed
   - Backup data before deletion

4. **Monitoring**
   - Track tenant creation/deletion
   - Monitor tenant data growth
   - Audit tenant access

## Migration from Previous Version

If upgrading from a version without tenant names:

1. **Run migration script**
   ```bash
   # Flyway will automatically run V3__create_tenant_table.sql
   ```

2. **Populate existing tenants**
   ```sql
   INSERT INTO public.tenant (tenant_id, name, is_active)
   SELECT 'ABC', 'Tenant ABC', true;
   ```

3. **Verify migration**
   ```sql
   SELECT * FROM public.tenant;
   ```

## Summary

| Aspect | Details |
|--------|---------|
| **Storage** | Public schema (`public.tenant`) + Tenant schemas (`tenant_<id>`) |
| **Tenant ID** | 3-letter string, unique, case-insensitive |
| **Tenant Name** | Any string, no restrictions |
| **Metadata** | ID, name, description, status, timestamps |
| **Data Isolation** | Complete - separate schemas per tenant |
| **Endpoints** | POST/GET/DELETE /api/auth/tenants/{tenantId} |
| **Services** | TenantManagementService, TenantRepository |

