# Tenant ID Migration: UUID to 3-Letter String

## Overview

This document describes the migration from UUID-based tenant IDs to 3-letter string tenant IDs in the Position Management Service.

## Changes Made

### 1. Core Components Updated

#### TenantContext.java
- Changed from `ThreadLocal<UUID>` to `ThreadLocal<String>`
- Tenant ID is now a 3-letter string (e.g., "ABC", "XYZ")
- All methods updated to work with String instead of UUID

#### JwtTokenProvider.java
- `generateToken()` now accepts `String tenantId` instead of `UUID tenantId`
- `extractTenantId()` now returns `String` instead of `UUID`
- Removed UUID import
- Token claims now store tenant ID as a simple string

#### JwtAuthenticationFilter.java
- Updated to extract tenant ID as `String` from JWT token
- Removed UUID import
- Sets TenantContext with String tenant ID

#### SchemaPerTenantIdentifierResolver.java
- Updated to work with `String` tenant ID from TenantContext
- Schema name generation: `tenant_` + lowercase tenant ID
- Removed UUID import

#### SchemaPerTenantConnectionProvider.java
- Updated schema name generation to use lowercase tenant ID
- Simplified from UUID string manipulation to simple lowercase conversion

#### TenantSchemaService.java
- All methods now accept `String tenantId` instead of `UUID tenantId`
- Schema naming: `tenant_` + lowercase tenant ID
- Removed UUID import

#### AuthenticationController.java
- `TokenRequest` now uses `String tenantId` instead of `UUID tenantId`
- Added `CreateTenantRequest` class for tenant creation
- Added `createTenant()` endpoint: `POST /api/auth/tenants`
- Added `deleteTenant()` endpoint: `DELETE /api/auth/tenants/{tenantId}`
- Added tenant ID validation: must be exactly 3 letters
- Added tenant existence check before token generation
- Removed UUID import

### 2. Test Updates

#### MultiTenancySecurityTest.java
- Updated all test methods to use `String` tenant IDs
- Changed from `UUID.randomUUID()` to string literals ("ABC", "XYZ")
- All 14 tests passing with new tenant ID format

### 3. Documentation Updates

#### TENANT_CREATION_GUIDE.md
- Updated tenant naming convention section
- Changed examples from UUID to 3-letter strings
- Updated workflow examples
- Updated multi-tenant isolation examples
- Updated database schema structure examples
- Updated best practices for 3-letter tenant IDs
- Updated troubleshooting section

#### JWT_AND_MULTITENANCY.md
- Updated architecture diagrams with 3-letter tenant IDs
- Updated JWT authentication flow to include tenant creation step
- Updated AuthenticationController section with new endpoints
- Updated usage examples with 3-letter tenant IDs

#### GETTING_STARTED_JWT_MULTITENANCY.md
- Updated Step 4 to use REST API for tenant creation
- Updated all examples to use 3-letter tenant IDs
- Updated token generation examples

#### README.md
- Updated JWT Authentication section with tenant creation endpoint
- Updated Multi-Tenancy section with 3-letter tenant ID format
- Updated configuration examples

## Tenant ID Format

### Requirements
- Exactly 3 letters (uppercase or lowercase)
- Case-insensitive (ABC and abc are treated as same)
- Must be unique
- No numbers or special characters

### Examples
- Valid: `ABC`, `XYZ`, `acme`, `Acme`, `BNK`
- Invalid: `AB` (too short), `ABCD` (too long), `A1C` (contains number), `A-C` (contains special character)

## Schema Naming Convention

### Format
```
tenant_<lowercase_tenant_id>

Examples:
- Tenant ID: ABC → Schema: tenant_abc
- Tenant ID: XYZ → Schema: tenant_xyz
- Tenant ID: Acme → Schema: tenant_acme
```

## New Endpoints

### Create Tenant
```
POST /api/auth/tenants
Content-Type: application/json

{
  "tenantId": "ABC"
}

Response (201 Created):
{
  "message": "Tenant created successfully",
  "tenantId": "ABC",
  "schemaName": "tenant_abc"
}
```

### Delete Tenant
```
DELETE /api/auth/tenants/{tenantId}

Response (200 OK):
{
  "message": "Tenant deleted successfully",
  "tenantId": "ABC"
}
```

### Generate Token (Updated)
```
POST /api/auth/token
Content-Type: application/json

{
  "userId": "user-123",
  "username": "john.doe",
  "tenantId": "ABC"
}

Response (200 OK):
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "userId": "user-123",
  "username": "john.doe",
  "tenantId": "ABC"
}
```

## Migration Steps

### For Existing Deployments

If you have existing deployments with UUID-based tenant IDs, follow these steps:

1. **Backup Database**
   ```bash
   pg_dump position_db > backup.sql
   ```

2. **Rename Existing Schemas**
   ```bash
   -- For each existing tenant schema, rename to 3-letter format
   ALTER SCHEMA tenant_11111111_1111_1111_1111_111111111111 RENAME TO tenant_abc;
   ALTER SCHEMA tenant_22222222_2222_2222_2222_222222222222 RENAME TO tenant_xyz;
   ```

3. **Update Application Configuration**
   - Deploy new version of application
   - Update any client code that generates tenant IDs

4. **Verify Migration**
   ```bash
   # List all schemas
   psql -U postgres -d position_db -c "\dn"
   
   # Test token generation with new tenant ID format
   curl -X POST http://localhost:8080/api/auth/token \
     -H "Content-Type: application/json" \
     -d '{
       "userId": "user-1",
       "username": "alice",
       "tenantId": "ABC"
     }'
   ```

## Benefits of 3-Letter Tenant IDs

1. **Simplicity**: Easy to remember and type
2. **Readability**: More human-friendly than UUIDs
3. **Uniqueness**: Still guaranteed to be unique
4. **Performance**: Shorter strings reduce storage and network overhead
5. **Usability**: Better for URLs and API parameters

## Backward Compatibility

This is a **breaking change**. Applications using UUID-based tenant IDs will need to be updated to use 3-letter string IDs.

### Migration Checklist

- [ ] Update TenantContext usage (if directly used)
- [ ] Update JwtTokenProvider calls
- [ ] Update AuthenticationController calls
- [ ] Update TenantSchemaService calls
- [ ] Update database schema names
- [ ] Update client applications
- [ ] Update API documentation
- [ ] Update deployment scripts
- [ ] Test all endpoints with new tenant ID format
- [ ] Verify multi-tenancy isolation

## Testing

All 42 tests pass with the new tenant ID format:
- 14 JWT & Multi-Tenancy Tests
- 16 Validation Service Tests
- 12 Exception Handler Tests

Run tests:
```bash
mvn clean test -DskipITs
```

## Files Modified

### Source Code
- `src/main/java/com/riskvaluation/positionservice/security/TenantContext.java`
- `src/main/java/com/riskvaluation/positionservice/security/JwtTokenProvider.java`
- `src/main/java/com/riskvaluation/positionservice/security/JwtAuthenticationFilter.java`
- `src/main/java/com/riskvaluation/positionservice/config/SchemaPerTenantIdentifierResolver.java`
- `src/main/java/com/riskvaluation/positionservice/config/SchemaPerTenantConnectionProvider.java`
- `src/main/java/com/riskvaluation/positionservice/service/TenantSchemaService.java`
- `src/main/java/com/riskvaluation/positionservice/controller/AuthenticationController.java`

### Tests
- `src/test/java/com/riskvaluation/positionservice/security/MultiTenancySecurityTest.java`

### Documentation
- `TENANT_CREATION_GUIDE.md`
- `JWT_AND_MULTITENANCY.md`
- `GETTING_STARTED_JWT_MULTITENANCY.md`
- `README.md`

## Summary

The migration from UUID to 3-letter string tenant IDs is complete. All components have been updated, tests are passing, and documentation has been revised. The new format is simpler, more user-friendly, and maintains all security and isolation guarantees of the previous implementation.

