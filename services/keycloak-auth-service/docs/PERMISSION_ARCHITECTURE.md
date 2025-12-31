# Permission Architecture Overview

## System Design

This document provides a high-level overview of how permissions work in the Risk Valuation Platform.

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                         Keycloak                                │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Realm: risk-valuation                                    │  │
│  │                                                          │  │
│  │ Realm Roles:                                            │  │
│  │ ├── admin                                               │  │
│  │ ├── analyst                                             │  │
│  │ └── viewer                                              │  │
│  │                                                          │  │
│  │ Client Roles (Permissions):                             │  │
│  │ ├── position-service                                    │  │
│  │ │   ├── position:create                                 │  │
│  │ │   ├── position:read                                   │  │
│  │ │   ├── position:update                                 │  │
│  │ │   ├── position:delete                                 │  │
│  │ │   ├── position:upload                                 │  │
│  │ │   └── position:export                                 │  │
│  │ ├── model-management-service                            │  │
│  │ │   ├── model:create                                    │  │
│  │ │   ├── model:read                                      │  │
│  │ │   ├── model:update                                    │  │
│  │ │   ├── model:delete                                    │  │
│  │ │   ├── model:execute                                   │  │
│  │ │   └── model:manage_versions                           │  │
│  │ └── ... (other services)                                │  │
│  │                                                          │  │
│  │ Role Mappings:                                          │  │
│  │ ├── admin → all permissions                             │  │
│  │ ├── analyst → position:*, model:*, assumption:*, etc.   │  │
│  │ └── viewer → position:read, model:read, etc.            │  │
│  │                                                          │  │
│  │ Users:                                                  │  │
│  │ ├── john.doe → analyst role → inherits analyst perms    │  │
│  │ ├── jane.smith → admin role → inherits all perms        │  │
│  │ └── bob.viewer → viewer role → inherits viewer perms    │  │
│  └──────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ Issues JWT with permissions
                              │
        ┌─────────────────────┼─────────────────────┐
        │                     │                     │
        ▼                     ▼                     ▼
   ┌─────────────┐    ┌─────────────┐    ┌─────────────┐
   │   React     │    │  Position   │    │   Model     │
   │  Frontend   │    │  Service    │    │  Management │
   │             │    │             │    │  Service    │
   │ usePermissions   │ @RequirePermission  │ @RequirePermission
   │ hook        │    │ annotation  │    │ annotation  │
   │             │    │             │    │             │
   │ Checks:     │    │ Checks:     │    │ Checks:     │
   │ - position: │    │ - position: │    │ - model:    │
   │   create    │    │   create    │    │   create    │
   │ - model:    │    │ - position: │    │ - model:    │
   │   read      │    │   read      │    │   execute   │
   │ - etc.      │    │ - etc.      │    │ - etc.      │
   └─────────────┘    └─────────────┘    └─────────────┘
```

## Permission Flow

### 1. User Login

```
User enters credentials
        │
        ▼
Keycloak validates credentials
        │
        ▼
Keycloak looks up user's roles
        │
        ▼
Keycloak looks up all permissions for those roles
        │
        ▼
Keycloak creates JWT with:
- User info (sub, email, etc.)
- Realm roles (admin, analyst, viewer)
- Resource access (permissions per service)
        │
        ▼
JWT returned to frontend
        │
        ▼
Frontend stores JWT securely
        │
        ▼
Frontend includes JWT in API requests
```

### 2. API Request with Permission Check

```
Frontend sends request with JWT
        │
        ▼
Backend receives request
        │
        ▼
Backend validates JWT signature
        │
        ▼
Backend extracts permissions from JWT
        │
        ▼
@RequirePermission annotation checks permissions
        │
        ├─ Permission found? ──→ Allow request ──→ Execute endpoint
        │
        └─ Permission NOT found? ──→ Deny request ──→ Return 403 Forbidden
```

### 3. Adding New Permission

```
Admin creates new permission in Keycloak
        │
        ▼
Admin assigns permission to role(s)
        │
        ▼
Developer adds @RequirePermission to endpoint
        │
        ▼
Developer adds permission check in frontend
        │
        ▼
Users log out and log back in
        │
        ▼
New JWT includes new permission
        │
        ▼
Permission is now enforced
```

## Permission Hierarchy

```
System
├── Permissions (Fine-grained)
│   ├── position:create
│   ├── position:read
│   ├── position:update
│   ├── position:delete
│   ├── model:create
│   ├── model:read
│   ├── model:execute
│   └── ... (100+ permissions)
│
├── Roles (Collections of permissions)
│   ├── admin (all permissions)
│   ├── analyst (create, read, update, execute)
│   └── viewer (read only)
│
└── Users (Assigned to roles)
    ├── john.doe (analyst role)
    ├── jane.smith (admin role)
    └── bob.viewer (viewer role)
```

## Permission Scopes

### By Service

Each service has its own set of permissions:

```
position-service:
  - position:create
  - position:read
  - position:update
  - position:delete
  - position:upload
  - position:export

model-management-service:
  - model:create
  - model:read
  - model:update
  - model:delete
  - model:execute
  - model:manage_versions

assumption-service:
  - assumption:create
  - assumption:read
  - assumption:update
  - assumption:delete
  - assumption:manage

execution-service:
  - execution:create
  - execution:read
  - execution:update
  - execution:delete
  - execution:view_results

user-management:
  - user:create
  - user:read
  - user:update
  - user:delete
  - user:manage_roles

audit:
  - audit:view
  - audit:export
  - audit:manage

system:
  - system:configure
  - system:manage_roles
  - system:manage_permissions
  - system:view_metrics
```

### By Action

```
Create permissions:
  - position:create
  - model:create
  - assumption:create
  - execution:create
  - user:create

Read permissions:
  - position:read
  - model:read
  - assumption:read
  - execution:read
  - user:read
  - audit:view

Update permissions:
  - position:update
  - model:update
  - assumption:update
  - execution:update
  - user:update

Delete permissions:
  - position:delete
  - model:delete
  - assumption:delete
  - execution:delete
  - user:delete

Execute permissions:
  - model:execute
  - execution:create (implies execution)

Management permissions:
  - model:manage_versions
  - assumption:manage
  - user:manage_roles
  - system:manage_permissions
```

## Role Definitions

### Admin Role

**Permissions**: All (`*:*`)

**Use case**: System administrators, full platform access

**Includes**:
- All position permissions
- All model permissions
- All assumption permissions
- All execution permissions
- All user management permissions
- All audit permissions
- All system permissions

### Analyst Role

**Permissions**: Create, read, update, execute (no delete, no user management)

**Use case**: Business analysts, model developers

**Includes**:
- position:create, position:read, position:update, position:upload, position:export
- model:create, model:read, model:update, model:execute, model:manage_versions
- assumption:create, assumption:read, assumption:update, assumption:manage
- execution:create, execution:read, execution:view_results
- audit:view

**Excludes**:
- position:delete
- model:delete
- assumption:delete
- execution:delete
- user:* (user management)
- system:* (system configuration)

### Viewer Role

**Permissions**: Read only

**Use case**: Stakeholders, report viewers

**Includes**:
- position:read
- model:read
- assumption:read
- execution:read, execution:view_results
- audit:view

**Excludes**:
- All create, update, delete permissions
- All management permissions

## Token Structure

### JWT Header
```json
{
  "alg": "RS256",
  "typ": "JWT",
  "kid": "key-id"
}
```

### JWT Payload (Claims)
```json
{
  "sub": "user-uuid",
  "iss": "http://localhost:8180/realms/risk-valuation",
  "aud": "position-service",
  "exp": 1234571490,
  "iat": 1234567890,
  "preferred_username": "john.doe",
  "email": "john@example.com",
  "email_verified": true,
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
    },
    "execution-service": {
      "roles": [
        "execution:create",
        "execution:read",
        "execution:view_results"
      ]
    }
  }
}
```

## Implementation Layers

### Layer 1: Keycloak (Identity Provider)

- Stores users, roles, permissions
- Issues JWTs with permissions
- Manages role-permission mappings

### Layer 2: Backend Services

- Validates JWT signature
- Extracts permissions from JWT
- Enforces permissions on endpoints
- Logs permission denials

### Layer 3: Frontend

- Stores JWT securely
- Includes JWT in API requests
- Checks permissions before showing UI
- Disables/hides features based on permissions

## Security Considerations

### Token Security

1. **Signature Validation**: Always validate JWT signature
2. **Expiration**: Check token expiration time
3. **Issuer Verification**: Verify token issuer is Keycloak
4. **Audience Verification**: Verify token audience matches service

### Permission Security

1. **Principle of Least Privilege**: Assign minimum required permissions
2. **Regular Audits**: Review role-permission mappings
3. **Permission Logging**: Log all permission checks and denials
4. **Revocation**: Immediately revoke permissions when needed

### Token Storage

1. **Frontend**: Store in httpOnly cookies (not accessible to JavaScript)
2. **Backend**: Don't store tokens, validate on each request
3. **Refresh Tokens**: Store securely, use for token refresh only

## Scaling Permissions

### Adding New Services

1. Create new client in Keycloak
2. Define permissions for the service
3. Create roles and assign permissions
4. Implement permission checks in service
5. Update frontend to check permissions

### Adding New Permissions

1. Create permission in Keycloak
2. Assign to appropriate roles
3. Update backend to enforce
4. Update frontend to check
5. Document in permission registry

### Modifying Roles

1. Add/remove permissions from role in Keycloak
2. Users get new permissions on next token refresh
3. No code changes required
4. No service restart required

## Monitoring and Auditing

### Permission Checks

Log all permission checks:
```
[2024-01-15 10:30:45] Permission check: user=john.doe, permission=position:create, result=ALLOWED
[2024-01-15 10:30:46] Permission check: user=bob.viewer, permission=position:delete, result=DENIED
```

### Permission Changes

Log all permission changes:
```
[2024-01-15 10:35:00] Permission added: position:archive to analyst role
[2024-01-15 10:35:01] Permission removed: model:delete from analyst role
```

### Role Changes

Log all role changes:
```
[2024-01-15 10:40:00] User john.doe assigned to analyst role
[2024-01-15 10:40:01] User bob.viewer removed from viewer role
```

## Best Practices

1. ✅ Use consistent permission naming
2. ✅ Document all permissions
3. ✅ Review role-permission mappings regularly
4. ✅ Use principle of least privilege
5. ✅ Test authorization in unit tests
6. ✅ Log permission denials
7. ✅ Validate tokens on every request
8. ✅ Use HTTPS in production
9. ✅ Rotate secrets regularly
10. ✅ Monitor permission usage

## References

- Quick Reference: `PERMISSIONS_QUICK_REFERENCE.md`
- Full Guide: `RBAC_AND_PERMISSIONS.md`
- Implementation: `PERMISSION_IMPLEMENTATION_EXAMPLE.md`
- Keycloak Docs: https://www.keycloak.org/docs/latest/server_admin/
