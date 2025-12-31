# Role-Based Access Control (RBAC) and Permissions Guide

## Overview

This guide explains how to implement a flexible, permission-based authorization system using Keycloak. Instead of hardcoding permissions into roles, we use a hierarchical system where:

1. **Permissions** are fine-grained actions tied to features (e.g., `model:create`, `position:read`)
2. **Roles** are collections of permissions (e.g., `analyst` role includes `model:create`, `model:read`, etc.)
3. **Users** are assigned roles and inherit all permissions from those roles

This approach allows you to:
- Add new permissions without code changes
- Assign permissions to roles dynamically
- Change role permissions without redeploying services
- Support complex authorization scenarios (multiple roles, conditional permissions)

## Permission Hierarchy

### System Permissions

Permissions follow a `resource:action` naming convention:

```
Model Management
├── model:create          # Create new models
├── model:read            # View models
├── model:update          # Edit models
├── model:delete          # Delete models
├── model:execute         # Run/execute models
└── model:manage_versions # Manage model versions

Position Management
├── position:create       # Create new positions
├── position:read         # View positions
├── position:update       # Edit positions
├── position:delete       # Delete positions
├── position:upload       # Upload position files
└── position:export       # Export position data

Assumption Management
├── assumption:create     # Create new assumptions
├── assumption:read       # View assumptions
├── assumption:update     # Edit assumptions
├── assumption:delete     # Delete assumptions
└── assumption:manage     # Manage assumption sets

Execution Management
├── execution:create      # Create new executions
├── execution:read        # View executions
├── execution:update      # Edit executions
├── execution:delete      # Delete executions
└── execution:view_results # View execution results

User Management
├── user:create           # Create new users
├── user:read             # View users
├── user:update           # Edit users
├── user:delete           # Delete users
├── user:manage_roles     # Assign/revoke roles
└── user:manage_tenants   # Manage user-tenant assignments

Audit & Compliance
├── audit:view            # View audit logs
├── audit:export          # Export audit logs
└── audit:manage          # Manage audit settings

System Administration
├── system:configure      # Configure system settings
├── system:manage_roles   # Create/edit/delete roles
├── system:manage_permissions # Create/edit/delete permissions
└── system:view_metrics   # View system metrics
```

## Default Roles and Permissions

### Admin Role

**Description**: Full platform access, user management, system configuration

**Permissions**:
```
model:*                    # All model permissions
position:*                 # All position permissions
assumption:*               # All assumption permissions
execution:*                # All execution permissions
user:*                     # All user management permissions
audit:*                    # All audit permissions
system:*                   # All system permissions
```

### Analyst Role

**Description**: Can create and run models, manage positions and assumptions

**Permissions**:
```
model:create
model:read
model:update
model:execute
model:manage_versions

position:create
position:read
position:update
position:upload
position:export

assumption:create
assumption:read
assumption:update
assumption:manage

execution:create
execution:read
execution:view_results

audit:view
```

### Viewer Role

**Description**: Read-only access to results and reports

**Permissions**:
```
model:read
position:read
assumption:read
execution:read
execution:view_results
audit:view
```

## Implementing Permissions in Keycloak

### Step 1: Create Client Roles (Permissions)

In Keycloak, permissions are implemented as **client roles**. Each service has its own set of permissions.

#### Via Admin Console

1. Go to **Clients** → Select your service client (e.g., `position-service`)
2. Go to **Roles** tab
3. Click **Create Role**
4. Enter role name: `position:create`
5. Enter description: "Create new positions"
6. Click **Save**

Repeat for all permissions.

#### Via Script

```bash
#!/bin/bash

KEYCLOAK_URL="http://localhost:8180"
REALM="risk-valuation"
CLIENT_ID="position-service"
ADMIN_TOKEN="<admin_token>"

# Array of permissions
PERMISSIONS=(
  "position:create:Create new positions"
  "position:read:View positions"
  "position:update:Edit positions"
  "position:delete:Delete positions"
  "position:upload:Upload position files"
  "position:export:Export position data"
)

# Get client UUID
CLIENT_UUID=$(curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM/clients?clientId=$CLIENT_ID" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.[0].id')

# Create each permission
for PERM in "${PERMISSIONS[@]}"; do
  IFS=':' read -r NAME DESC <<< "$PERM"
  
  curl -s -X POST "$KEYCLOAK_URL/admin/realms/$REALM/clients/$CLIENT_UUID/roles" \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    -H "Content-Type: application/json" \
    -d '{
      "name": "'$NAME'",
      "description": "'$DESC'"
    }'
done
```

### Step 2: Create Realm Roles (Roles)

Realm roles are the actual roles users are assigned to.

#### Via Admin Console

1. Go to **Roles** in the left sidebar
2. Click **Create Role**
3. Enter role name: `analyst`
4. Enter description: "Can create and run models"
5. Click **Save**

#### Via Script

```bash
#!/bin/bash

KEYCLOAK_URL="http://localhost:8180"
REALM="risk-valuation"
ADMIN_TOKEN="<admin_token>"

# Array of roles
ROLES=(
  "admin:Full platform access"
  "analyst:Can create and run models"
  "viewer:Read-only access"
)

for ROLE in "${ROLES[@]}"; do
  IFS=':' read -r NAME DESC <<< "$ROLE"
  
  curl -s -X POST "$KEYCLOAK_URL/admin/realms/$REALM/roles" \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    -H "Content-Type: application/json" \
    -d '{
      "name": "'$NAME'",
      "description": "'$DESC'"
    }'
done
```

### Step 3: Map Client Roles to Realm Roles

Link client permissions to realm roles.

#### Via Admin Console

1. Go to **Roles** → Select realm role (e.g., `analyst`)
2. Go to **Associated Roles** tab
3. Click **Add Associated Roles**
4. Select client roles (permissions) to add
5. Click **Add**

#### Via Script

```bash
#!/bin/bash

KEYCLOAK_URL="http://localhost:8180"
REALM="risk-valuation"
ADMIN_TOKEN="<admin_token>"

# Map analyst role to permissions
ANALYST_PERMISSIONS=(
  "position-service:position:create"
  "position-service:position:read"
  "position-service:position:update"
  "model-management-service:model:create"
  "model-management-service:model:read"
  "model-management-service:model:execute"
)

# Get analyst role ID
ROLE_ID=$(curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM/roles/analyst" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Add each permission
for PERM in "${ANALYST_PERMISSIONS[@]}"; do
  IFS=':' read -r CLIENT_ID RESOURCE ACTION <<< "$PERM"
  
  # Get client UUID
  CLIENT_UUID=$(curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM/clients?clientId=$CLIENT_ID" \
    -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.[0].id')
  
  # Get permission role ID
  PERM_ROLE_ID=$(curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM/clients/$CLIENT_UUID/roles/$RESOURCE:$ACTION" \
    -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')
  
  # Add role mapping
  curl -s -X POST "$KEYCLOAK_URL/admin/realms/$REALM/roles-by-id/$ROLE_ID/composites" \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    -H "Content-Type: application/json" \
    -d '[{
      "id": "'$PERM_ROLE_ID'",
      "name": "'$RESOURCE:$ACTION'",
      "clientRole": true,
      "containerId": "'$CLIENT_UUID'"
    }]'
done
```

## Token Claims with Permissions

### User Token with Permissions

When a user logs in, their token includes all permissions from their assigned roles:

```json
{
  "sub": "user-uuid",
  "preferred_username": "analyst_user",
  "email": "analyst@example.com",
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
        "model:execute",
        "model:manage_versions"
      ]
    },
    "assumption-service": {
      "roles": [
        "assumption:create",
        "assumption:read",
        "assumption:update",
        "assumption:manage"
      ]
    }
  },
  "iat": 1234567890,
  "exp": 1234571490
}
```

### Extracting Permissions in Backend

```java
// Extract permissions for a specific service
@Component
public class PermissionExtractor {
    
    public Set<String> extractPermissions(JwtClaimsSet claims, String serviceName) {
        Map<String, Object> resourceAccess = 
            (Map<String, Object>) claims.getClaim("resource_access");
        
        if (resourceAccess == null) {
            return Collections.emptySet();
        }
        
        Map<String, Object> serviceAccess = 
            (Map<String, Object>) resourceAccess.get(serviceName);
        
        if (serviceAccess == null) {
            return Collections.emptySet();
        }
        
        List<String> roles = (List<String>) serviceAccess.get("roles");
        return new HashSet<>(roles != null ? roles : Collections.emptyList());
    }
}
```

### Checking Permissions in Backend

```java
@Component
public class PermissionChecker {
    
    public boolean hasPermission(JwtClaimsSet claims, String serviceName, String permission) {
        Set<String> permissions = extractPermissions(claims, serviceName);
        
        // Check exact permission
        if (permissions.contains(permission)) {
            return true;
        }
        
        // Check wildcard permissions (e.g., "position:*" grants all position permissions)
        String resource = permission.split(":")[0];
        return permissions.contains(resource + ":*");
    }
    
    public boolean hasAnyPermission(JwtClaimsSet claims, String serviceName, 
                                    String... permissions) {
        return Arrays.stream(permissions)
            .anyMatch(p -> hasPermission(claims, serviceName, p));
    }
    
    public boolean hasAllPermissions(JwtClaimsSet claims, String serviceName, 
                                     String... permissions) {
        return Arrays.stream(permissions)
            .allMatch(p -> hasPermission(claims, serviceName, p));
    }
}
```

## Enforcing Permissions in Spring Boot

### Method-Level Authorization

```java
@RestController
@RequestMapping("/api/positions")
public class PositionController {
    
    @PostMapping
    @PreAuthorize("hasAuthority('position:create')")
    public ResponseEntity<Position> createPosition(@RequestBody PositionRequest request) {
        // Only users with position:create permission can access
        return ResponseEntity.ok(positionService.create(request));
    }
    
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('position:read')")
    public ResponseEntity<Position> getPosition(@PathVariable String id) {
        // Only users with position:read permission can access
        return ResponseEntity.ok(positionService.getById(id));
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('position:update')")
    public ResponseEntity<Position> updatePosition(@PathVariable String id, 
                                                   @RequestBody PositionRequest request) {
        return ResponseEntity.ok(positionService.update(id, request));
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('position:delete')")
    public ResponseEntity<Void> deletePosition(@PathVariable String id) {
        positionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
```

### Custom Permission Annotation

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {
    String value();
    String[] anyOf() default {};
}

@Aspect
@Component
public class PermissionAspect {
    
    @Around("@annotation(requirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, 
                                  RequirePermission requirePermission) throws Throwable {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        
        if (requirePermission.anyOf().length > 0) {
            // Check if user has ANY of the specified permissions
            boolean hasPermission = Arrays.stream(requirePermission.anyOf())
                .anyMatch(p -> auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals(p)));
            
            if (!hasPermission) {
                throw new AccessDeniedException("Insufficient permissions");
            }
        } else {
            // Check if user has the specific permission
            boolean hasPermission = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(requirePermission.value()));
            
            if (!hasPermission) {
                throw new AccessDeniedException("Insufficient permissions");
            }
        }
        
        return joinPoint.proceed();
    }
}

// Usage
@RestController
@RequestMapping("/api/positions")
public class PositionController {
    
    @PostMapping
    @RequirePermission("position:create")
    public ResponseEntity<Position> createPosition(@RequestBody PositionRequest request) {
        return ResponseEntity.ok(positionService.create(request));
    }
    
    @DeleteMapping("/{id}")
    @RequirePermission(anyOf = {"position:delete", "admin"})
    public ResponseEntity<Void> deletePosition(@PathVariable String id) {
        positionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
```

## Frontend Permission Checking

### React Hook for Permissions

```typescript
// usePermissions.ts
import { useAuth } from './useAuth';

export const usePermissions = () => {
  const { token } = useAuth();
  
  const hasPermission = (serviceName: string, permission: string): boolean => {
    if (!token) return false;
    
    const resourceAccess = token.resource_access?.[serviceName];
    if (!resourceAccess) return false;
    
    const roles = resourceAccess.roles || [];
    
    // Check exact permission
    if (roles.includes(permission)) return true;
    
    // Check wildcard permissions
    const resource = permission.split(':')[0];
    return roles.includes(`${resource}:*`);
  };
  
  const hasAnyPermission = (serviceName: string, ...permissions: string[]): boolean => {
    return permissions.some(p => hasPermission(serviceName, p));
  };
  
  const hasAllPermissions = (serviceName: string, ...permissions: string[]): boolean => {
    return permissions.every(p => hasPermission(serviceName, p));
  };
  
  return { hasPermission, hasAnyPermission, hasAllPermissions };
};
```

### Using Permissions in Components

```typescript
// PositionList.tsx
import { usePermissions } from './hooks/usePermissions';

export const PositionList: React.FC = () => {
  const { hasPermission } = usePermissions();
  
  return (
    <div>
      <h1>Positions</h1>
      
      {hasPermission('position-service', 'position:create') && (
        <button onClick={() => navigate('/positions/new')}>
          Create Position
        </button>
      )}
      
      <table>
        <tbody>
          {positions.map(position => (
            <tr key={position.id}>
              <td>{position.name}</td>
              <td>
                {hasPermission('position-service', 'position:update') && (
                  <button onClick={() => editPosition(position.id)}>Edit</button>
                )}
                {hasPermission('position-service', 'position:delete') && (
                  <button onClick={() => deletePosition(position.id)}>Delete</button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
};
```

## Adding New Permissions

### Process

1. **Define the permission** in Keycloak as a client role
2. **Assign to roles** that should have it
3. **Update backend** to check for the permission
4. **Update frontend** to show/hide UI based on permission

### Example: Adding "position:archive" Permission

**Step 1: Create in Keycloak**
```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/clients/{CLIENT_ID}/roles \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "position:archive",
    "description": "Archive positions"
  }'
```

**Step 2: Assign to analyst role**
```bash
# Via admin console: Roles → analyst → Associated Roles → Add position:archive
```

**Step 3: Update backend**
```java
@PostMapping("/{id}/archive")
@PreAuthorize("hasAuthority('position:archive')")
public ResponseEntity<Position> archivePosition(@PathVariable String id) {
    return ResponseEntity.ok(positionService.archive(id));
}
```

**Step 4: Update frontend**
```typescript
{hasPermission('position-service', 'position:archive') && (
  <button onClick={() => archivePosition(position.id)}>Archive</button>
)}
```

## Best Practices

1. **Use consistent naming**: `resource:action` format
2. **Group related permissions**: All position permissions start with `position:`
3. **Use wildcards sparingly**: Only for admin-like roles
4. **Document permissions**: Keep a registry of all permissions
5. **Review regularly**: Audit role-permission mappings
6. **Test authorization**: Write tests for permission checks
7. **Log permission denials**: Track unauthorized access attempts
8. **Use principle of least privilege**: Assign minimum required permissions

## Permission Registry

Create a document listing all permissions:

```markdown
# Permission Registry

## Position Service
- position:create - Create new positions
- position:read - View positions
- position:update - Edit positions
- position:delete - Delete positions
- position:upload - Upload position files
- position:export - Export position data

## Model Management Service
- model:create - Create new models
- model:read - View models
- model:update - Edit models
- model:delete - Delete models
- model:execute - Run/execute models
- model:manage_versions - Manage model versions

... (continue for all services)
```

## Troubleshooting

### Permissions not appearing in token

1. Verify client roles are created
2. Check role-permission mappings
3. Verify user is assigned the role
4. Check token includes `resource_access` claim

### Permission check always fails

1. Verify permission name matches exactly
2. Check token includes the permission
3. Verify backend is reading from correct claim
4. Check for case sensitivity

### Adding new permission doesn't work

1. Create permission in Keycloak
2. Assign to role
3. User must log out and log back in to get new token
4. Or use token refresh endpoint
