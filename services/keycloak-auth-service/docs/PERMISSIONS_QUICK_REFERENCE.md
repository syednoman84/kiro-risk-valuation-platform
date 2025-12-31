# Permissions Quick Reference

## Quick Overview

```
Permission = Fine-grained action (e.g., "position:create")
Role = Collection of permissions (e.g., "analyst" has position:create, position:read, etc.)
User = Assigned to role(s) and inherits all permissions
```

## Permission Naming Convention

```
resource:action

Examples:
- position:create
- position:read
- position:update
- position:delete
- model:execute
- user:manage
- audit:view
```

## Default Permissions by Service

### Position Service
```
position:create      # Create positions
position:read        # View positions
position:update      # Edit positions
position:delete      # Delete positions
position:upload      # Upload files
position:export      # Export data
```

### Model Management Service
```
model:create         # Create models
model:read           # View models
model:update         # Edit models
model:delete         # Delete models
model:execute        # Run models
model:manage_versions # Manage versions
```

### Assumption Service
```
assumption:create    # Create assumptions
assumption:read      # View assumptions
assumption:update    # Edit assumptions
assumption:delete    # Delete assumptions
assumption:manage    # Manage sets
```

### Execution Service
```
execution:create     # Create executions
execution:read       # View executions
execution:update     # Edit executions
execution:delete     # Delete executions
execution:view_results # View results
```

### User Management
```
user:create          # Create users
user:read            # View users
user:update          # Edit users
user:delete          # Delete users
user:manage_roles    # Assign roles
```

### Audit
```
audit:view           # View audit logs
audit:export         # Export logs
audit:manage         # Manage settings
```

## Default Roles

### Admin
- All permissions (`*:*`)

### Analyst
- model:create, model:read, model:update, model:execute
- position:create, position:read, position:update, position:upload, position:export
- assumption:create, assumption:read, assumption:update, assumption:manage
- execution:create, execution:read, execution:view_results
- audit:view

### Viewer
- model:read
- position:read
- assumption:read
- execution:read, execution:view_results
- audit:view

## Adding a New Permission

### 1. Create in Keycloak (Admin Console)

Go to **Clients** → Select service → **Roles** → **Create Role**

```
Name: position:archive
Description: Archive positions
```

### 2. Assign to Role

Go to **Roles** → Select role (e.g., analyst) → **Associated Roles** → Add the new permission

### 3. Update Backend

```java
@PostMapping("/{id}/archive")
@RequirePermission("position:archive")
public ResponseEntity<Position> archivePosition(@PathVariable String id) {
    return ResponseEntity.ok(positionService.archive(id));
}
```

### 4. Update Frontend

```typescript
{hasPermission('position-service', 'position:archive') && (
  <button onClick={() => archivePosition(id)}>Archive</button>
)}
```

## Backend Permission Checks

### Using @RequirePermission Annotation

```java
// Single permission
@RequirePermission("position:create")
public ResponseEntity<Position> createPosition(...) { }

// Any of permissions
@RequirePermission(anyOf = {"position:delete", "admin"})
public ResponseEntity<Void> deletePosition(...) { }

// All of permissions
@RequirePermission(allOf = {"position:export", "position:read"})
public ResponseEntity<byte[]> exportPositions() { }
```

### Using PermissionChecker Service

```java
@Autowired
private PermissionChecker permissionChecker;

// Check single permission
if (permissionChecker.hasPermission("position-service", "position:create")) {
    // User can create positions
}

// Check any permission
if (permissionChecker.hasAnyPermission("position-service", 
    "position:delete", "admin")) {
    // User can delete or is admin
}

// Check all permissions
if (permissionChecker.hasAllPermissions("position-service",
    "position:export", "position:read")) {
    // User can export and read
}

// Check role
if (permissionChecker.hasRole("admin")) {
    // User is admin
}
```

## Frontend Permission Checks

### Using usePermissions Hook

```typescript
const { hasPermission, hasAnyPermission, hasAllPermissions } = usePermissions();

// Check single permission
if (hasPermission('position-service', 'position:create')) {
    // Show create button
}

// Check any permission
if (hasAnyPermission('position-service', 'position:delete', 'admin')) {
    // Show delete button
}

// Check all permissions
if (hasAllPermissions('position-service', 'position:export', 'position:read')) {
    // Show export button
}
```

### In React Components

```typescript
export const PositionList: React.FC = () => {
  const { hasPermission } = usePermissions();
  
  return (
    <div>
      {hasPermission('position-service', 'position:create') && (
        <button onClick={createPosition}>Create</button>
      )}
      
      {hasPermission('position-service', 'position:update') && (
        <button onClick={editPosition}>Edit</button>
      )}
      
      {hasPermission('position-service', 'position:delete') && (
        <button onClick={deletePosition}>Delete</button>
      )}
    </div>
  );
};
```

## Token Claims Structure

```json
{
  "sub": "user-id",
  "preferred_username": "john.doe",
  "email": "john@example.com",
  "tenant_id": "ABC",
  "roles": ["analyst"],
  "resource_access": {
    "position-service": {
      "roles": [
        "position:create",
        "position:read",
        "position:update",
        "position:upload",
        "position:export"
      ]
    },
    "model-management-service": {
      "roles": [
        "model:create",
        "model:read",
        "model:update",
        "model:execute"
      ]
    }
  }
}
```

## Common Patterns

### Admin-Only Endpoint

```java
@RequirePermission(anyOf = {"admin", "system:configure"})
public ResponseEntity<SystemConfig> getSystemConfig() { }
```

### Multi-Service Permission Check

```java
@RequirePermission("position:create")
public ResponseEntity<Position> createPosition(...) {
    // This endpoint requires position:create from position-service
}
```

### Conditional Permission Check

```java
@PostMapping("/{id}")
public ResponseEntity<Position> updatePosition(@PathVariable String id,
                                               @RequestBody PositionRequest request) {
    if (permissionChecker.hasPermission("position-service", "position:update")) {
        return ResponseEntity.ok(positionService.update(id, request));
    } else if (permissionChecker.hasPermission("position-service", "position:read")) {
        throw new AccessDeniedException("You can only view positions");
    } else {
        throw new AccessDeniedException("You don't have access to positions");
    }
}
```

## Troubleshooting

### Permission not working

1. Verify permission is created in Keycloak
2. Verify permission is assigned to role
3. Verify user is assigned the role
4. User must log out and log back in to get new token
5. Check token includes `resource_access` claim

### Permission check always fails

1. Verify permission name matches exactly (case-sensitive)
2. Check token includes the permission
3. Verify backend is reading from correct claim
4. Check service name is correct

### Adding new permission doesn't work

1. Create permission in Keycloak
2. Assign to role
3. User must log out and log back in
4. Or use token refresh endpoint

## Best Practices

1. ✅ Use consistent naming: `resource:action`
2. ✅ Group related permissions: All position permissions start with `position:`
3. ✅ Document all permissions
4. ✅ Use principle of least privilege
5. ✅ Review role-permission mappings regularly
6. ✅ Test authorization in unit tests
7. ✅ Log permission denials
8. ✅ Use wildcards sparingly (only for admin)

## Don't

1. ❌ Hardcode permissions in code
2. ❌ Use overly broad permissions
3. ❌ Forget to check permissions in backend
4. ❌ Store sensitive data in token
5. ❌ Use same permission names across services
6. ❌ Forget to update frontend when adding permissions

## Resources

- Full guide: `RBAC_AND_PERMISSIONS.md`
- Implementation example: `PERMISSION_IMPLEMENTATION_EXAMPLE.md`
- Keycloak docs: https://www.keycloak.org/docs/latest/server_admin/
- OAuth2 scopes: https://tools.ietf.org/html/rfc6749#section-3.3
