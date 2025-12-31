# Role-Based Access Control (RBAC) Guide

## Overview

The Position Management Service uses role-based access control to determine what actions users can perform. Roles are assigned in Keycloak and enforced at the service level.

## Roles

### Viewer Role

**Purpose**: Read-only access to position data

**Permissions**:
- ✅ List positions
- ✅ Retrieve position details
- ✅ View audit logs
- ❌ Upload positions
- ❌ Update positions
- ❌ Delete positions

**Use Cases**:
- Analysts reviewing historical data
- Managers monitoring position status
- Auditors reviewing operations

### Analyst Role

**Purpose**: Full position management capabilities

**Permissions**:
- ✅ List positions
- ✅ Retrieve position details
- ✅ Upload positions
- ✅ Update positions
- ✅ View audit logs
- ❌ Delete positions
- ❌ Manage users
- ❌ Manage roles

**Use Cases**:
- Data analysts uploading position files
- Risk managers updating position data
- Operations team managing daily positions

### Admin Role

**Purpose**: Full system administration

**Permissions**:
- ✅ All analyst permissions
- ✅ Delete positions
- ✅ Manage users
- ✅ Manage roles
- ✅ View system audit logs
- ✅ Configure system settings

**Use Cases**:
- System administrators
- Security team members
- Operations managers

## Role Assignment in Keycloak

### 1. Create Roles

In Keycloak Admin Console:

```
Realm: risk-valuation
  → Roles
    → Create role
      Name: viewer
      Description: Read-only access to positions
    → Create role
      Name: analyst
      Description: Full position management
    → Create role
      Name: admin
      Description: System administration
```

### 2. Assign Roles to Users

```
Realm: risk-valuation
  → Users
    → Select user
      → Role Mappings
        → Assign Roles
          → Select: viewer, analyst, or admin
```

### 3. Add Roles to Token

Configure Keycloak to include roles in access token:

```
Realm: risk-valuation
  → Clients
    → position-service
      → Mappers
        → Create Mapper
          Name: roles
          Mapper Type: User Client Role
          Token Claim Name: roles
          Add to access token: ON
```

## Endpoint Authorization

### Upload Position

```java
@PostMapping("/upload")
@PreAuthorize("hasRole('ANALYST') or hasRole('ADMIN')")
public ResponseEntity<UploadPositionResponse> uploadPosition(
    @RequestParam("file") MultipartFile file,
    @RequestHeader("X-TENANT-ID") String tenantId) {
  // Implementation
}
```

**Required Roles**: analyst, admin

**Behavior**:
- Viewer: 403 Forbidden
- Analyst: Allowed
- Admin: Allowed

### Retrieve Position

```java
@GetMapping("/{id}")
@PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
public ResponseEntity<PositionMetadataResponse> getPosition(
    @PathVariable UUID id,
    @RequestHeader("X-TENANT-ID") String tenantId) {
  // Implementation
}
```

**Required Roles**: viewer, analyst, admin

**Behavior**:
- Viewer: Allowed
- Analyst: Allowed
- Admin: Allowed

### Update Position

```java
@PutMapping("/{id}")
@PreAuthorize("hasRole('ANALYST') or hasRole('ADMIN')")
public ResponseEntity<PositionMetadataResponse> updatePosition(
    @PathVariable UUID id,
    @RequestBody UpdatePositionRequest request,
    @RequestHeader("X-TENANT-ID") String tenantId) {
  // Implementation
}
```

**Required Roles**: analyst, admin

**Behavior**:
- Viewer: 403 Forbidden
- Analyst: Allowed
- Admin: Allowed

### Delete Position

```java
@DeleteMapping("/{id}")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<Void> deletePosition(
    @PathVariable UUID id,
    @RequestHeader("X-TENANT-ID") String tenantId) {
  // Implementation
}
```

**Required Roles**: admin

**Behavior**:
- Viewer: 403 Forbidden
- Analyst: 403 Forbidden
- Admin: Allowed

### List Positions

```java
@GetMapping
@PreAuthorize("hasRole('VIEWER') or hasRole('ANALYST') or hasRole('ADMIN')")
public ResponseEntity<List<PositionMetadataResponse>> listPositions(
    @RequestHeader("X-TENANT-ID") String tenantId) {
  // Implementation
}
```

**Required Roles**: viewer, analyst, admin

**Behavior**:
- Viewer: Allowed
- Analyst: Allowed
- Admin: Allowed

## Frontend Role-Based UI

### Extract Roles from Token

```typescript
// AuthService.ts
extractRoles(): string[] {
  const token = this.getAccessToken();
  if (!token) return [];
  
  const decoded = jwt_decode(token);
  return decoded.roles || [];
}
```

### Conditional Rendering

```typescript
// PositionManagement.tsx
import { useAuth } from './hooks/useAuth';

export function PositionManagement() {
  const { roles } = useAuth();
  const isAnalyst = roles.includes('analyst') || roles.includes('admin');
  const isAdmin = roles.includes('admin');
  
  return (
    <div>
      {isAnalyst && (
        <button onClick={handleUpload}>Upload Position</button>
      )}
      
      {isAnalyst && (
        <button onClick={handleEdit}>Edit Position</button>
      )}
      
      {isAdmin && (
        <button onClick={handleDelete}>Delete Position</button>
      )}
      
      {!isAnalyst && (
        <p>You don't have permission to upload positions</p>
      )}
    </div>
  );
}
```

### Disable UI Elements

```typescript
<button 
  onClick={handleUpload}
  disabled={!isAnalyst}
  title={isAnalyst ? '' : 'Requires analyst role'}
>
  Upload Position
</button>
```

## Testing RBAC

### Test with Different Roles

```bash
# Get token for viewer user
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=viewer_user&password=<password>"

# Try to upload (should fail)
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer <viewer_token>" \
  -H "X-TENANT-ID: ABC" \
  -F "file=@position.zip"
# Response: 403 Forbidden
```

### Test with Analyst Role

```bash
# Get token for analyst user
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=analyst_user&password=<password>"

# Try to upload (should succeed)
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer <analyst_token>" \
  -H "X-TENANT-ID: ABC" \
  -F "file=@position.zip"
# Response: 200 OK
```

## Role Hierarchy

While not enforced at the service level, the following role hierarchy is recommended:

```
admin
  ├── analyst
  │   └── viewer
```

This means:
- Admins can do everything analysts can do
- Analysts can do everything viewers can do
- Viewers have the most restricted access

## Adding New Roles

To add a new role:

1. **Create role in Keycloak**:
   ```
   Realm: risk-valuation
     → Roles
       → Create role
         Name: new_role
         Description: Description of new role
   ```

2. **Update service authorization**:
   ```java
   @PreAuthorize("hasRole('NEW_ROLE') or hasRole('ADMIN')")
   public ResponseEntity<...> endpoint(...) {
     // Implementation
   }
   ```

3. **Update frontend**:
   ```typescript
   const hasNewRole = roles.includes('new_role');
   ```

4. **Assign to users**:
   ```
   Realm: risk-valuation
     → Users
       → Select user
         → Role Mappings
           → Assign new_role
   ```

## Troubleshooting

### Roles Not Appearing in Token

1. Check role mapper is configured in Keycloak
2. Verify "Add to access token" is enabled
3. Refresh token or log out and log back in

### 403 Forbidden on Allowed Endpoint

1. Check user has required role in Keycloak
2. Verify role name matches @PreAuthorize annotation
3. Check token hasn't expired

### UI Elements Not Showing

1. Verify roles are extracted correctly from token
2. Check role names match in frontend code
3. Inspect browser console for errors

## Best Practices

1. **Principle of Least Privilege**: Assign users the minimum role needed
2. **Regular Audits**: Review role assignments periodically
3. **Role Documentation**: Keep role descriptions up to date
4. **Testing**: Test each role with actual endpoints
5. **Monitoring**: Monitor failed authorization attempts in audit logs

## See Also

- [Keycloak Integration](KEYCLOAK_INTEGRATION.md)
- [Tenant Isolation](TENANT_ISOLATION.md)
- [Audit Logging](AUDIT_LOGGING_GUIDE.md)
