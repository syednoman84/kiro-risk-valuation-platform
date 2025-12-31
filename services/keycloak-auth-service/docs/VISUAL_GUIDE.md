# Permission System - Visual Guide

## System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         Keycloak                                │
│                    (Identity Provider)                          │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Permissions (Client Roles)                               │  │
│  │                                                          │  │
│  │ position-service:                                        │  │
│  │  ├─ position:create                                      │  │
│  │  ├─ position:read                                        │  │
│  │  ├─ position:update                                      │  │
│  │  ├─ position:delete                                      │  │
│  │  ├─ position:upload                                      │  │
│  │  └─ position:export                                      │  │
│  │                                                          │  │
│  │ model-management-service:                                │  │
│  │  ├─ model:create                                         │  │
│  │  ├─ model:read                                           │  │
│  │  ├─ model:update                                         │  │
│  │  ├─ model:delete                                         │  │
│  │  ├─ model:execute                                        │  │
│  │  └─ model:manage_versions                                │  │
│  │                                                          │  │
│  │ ... (other services)                                     │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Roles (Realm Roles)                                      │  │
│  │                                                          │  │
│  │ admin ──────────────────────────────────────────────┐   │  │
│  │  └─ All permissions (*)                            │   │  │
│  │                                                    │   │  │
│  │ analyst ────────────────────────────────────────┐  │   │  │
│  │  ├─ position:create, read, update, upload, export   │   │  │
│  │  ├─ model:create, read, update, execute, manage_v   │   │  │
│  │  ├─ assumption:create, read, update, manage         │   │  │
│  │  ├─ execution:create, read, view_results            │   │  │
│  │  └─ audit:view                                       │   │  │
│  │                                                    │   │  │
│  │ viewer ─────────────────────────────────────────┐  │   │  │
│  │  ├─ position:read                               │   │   │  │
│  │  ├─ model:read                                  │   │   │  │
│  │  ├─ assumption:read                             │   │   │  │
│  │  ├─ execution:read, view_results                │   │   │  │
│  │  └─ audit:view                                  │   │   │  │
│  └──────────────────────────────────────────────────────┘  │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Users                                                    │  │
│  │                                                          │  │
│  │ john.doe ────────────────────────────────────────────┐  │  │
│  │  └─ analyst role ──────────────────────────────────┐ │  │  │
│  │     └─ inherits all analyst permissions           │ │  │  │
│  │                                                    │ │  │  │
│  │ jane.smith ───────────────────────────────────────┤ │  │  │
│  │  └─ admin role ────────────────────────────────┐  │ │  │  │
│  │     └─ inherits all permissions               │  │ │  │  │
│  │                                                │  │ │  │  │
│  │ bob.viewer ────────────────────────────────────┤ │  │  │
│  │  └─ viewer role ────────────────────────────┐  │  │ │  │  │
│  │     └─ inherits viewer permissions         │  │  │ │  │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

## Permission Flow

```
┌─────────────────────────────────────────────────────────────────┐
│ 1. User Logs In                                                 │
│                                                                 │
│    john.doe enters credentials                                  │
│    ↓                                                             │
│    Keycloak validates credentials                               │
│    ↓                                                             │
│    Keycloak looks up user's roles: [analyst]                    │
│    ↓                                                             │
│    Keycloak looks up permissions for analyst role:              │
│    [position:create, position:read, model:create, ...]          │
│    ↓                                                             │
│    Keycloak creates JWT with permissions                        │
│    ↓                                                             │
│    JWT returned to frontend                                     │
└─────────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────────┐
│ 2. Frontend Stores JWT                                          │
│                                                                 │
│    Frontend stores JWT in httpOnly cookie                       │
│    ↓                                                             │
│    Frontend can check permissions:                              │
│    hasPermission('position-service', 'position:create') → true  │
│    hasPermission('position-service', 'position:delete') → false │
│    ↓                                                             │
│    Frontend shows/hides UI based on permissions                 │
└─────────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────────┐
│ 3. API Request with Permission Check                            │
│                                                                 │
│    Frontend sends: POST /api/positions                          │
│    With: Authorization: Bearer <JWT>                            │
│    ↓                                                             │
│    Backend receives request                                     │
│    ↓                                                             │
│    Backend validates JWT signature                              │
│    ↓                                                             │
│    Backend extracts permissions from JWT                        │
│    ↓                                                             │
│    @RequirePermission("position:create") checks:                │
│    Does JWT have "position:create"? YES                         │
│    ↓                                                             │
│    Request allowed → Execute endpoint                           │
│    ↓                                                             │
│    Response returned to frontend                                │
└─────────────────────────────────────────────────────────────────┘
```

## Adding New Permission

```
┌─────────────────────────────────────────────────────────────────┐
│ Step 1: Create Permission in Keycloak                           │
│                                                                 │
│ Admin Console → Clients → position-service → Roles              │
│ ↓                                                                │
│ Create Role:                                                    │
│  Name: position:archive                                         │
│  Description: Archive positions                                 │
│ ↓                                                                │
│ Permission created ✓                                            │
└─────────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────────┐
│ Step 2: Assign Permission to Role                               │
│                                                                 │
│ Admin Console → Roles → analyst                                 │
│ ↓                                                                │
│ Associated Roles → Add Associated Roles                         │
│ ↓                                                                │
│ Select: position:archive                                        │
│ ↓                                                                │
│ Permission assigned to analyst role ✓                           │
└─────────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────────┐
│ Step 3: Update Backend                                          │
│                                                                 │
│ @PostMapping("/{id}/archive")                                   │
│ @RequirePermission("position:archive")                          │
│ public ResponseEntity<Position> archivePosition(...) { }        │
│ ↓                                                                │
│ Backend updated ✓                                               │
└─────────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────────┐
│ Step 4: Update Frontend                                         │
│                                                                 │
│ {hasPermission('position-service', 'position:archive') && (     │
│   <button onClick={archivePosition}>Archive</button>            │
│ )}                                                              │
│ ↓                                                                │
│ Frontend updated ✓                                              │
└─────────────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────────────┐
│ Step 5: Test                                                    │
│                                                                 │
│ User logs out and logs back in                                  │
│ ↓                                                                │
│ New JWT includes position:archive permission                    │
│ ↓                                                                │
│ User can now archive positions                                  │
│ ↓                                                                │
│ Permission working ✓                                            │
└─────────────────────────────────────────────────────────────────┘
```

## Permission Hierarchy

```
System
│
├─ Permissions (Fine-grained)
│  │
│  ├─ position:create
│  ├─ position:read
│  ├─ position:update
│  ├─ position:delete
│  ├─ position:upload
│  ├─ position:export
│  │
│  ├─ model:create
│  ├─ model:read
│  ├─ model:update
│  ├─ model:delete
│  ├─ model:execute
│  ├─ model:manage_versions
│  │
│  ├─ assumption:create
│  ├─ assumption:read
│  ├─ assumption:update
│  ├─ assumption:delete
│  ├─ assumption:manage
│  │
│  ├─ execution:create
│  ├─ execution:read
│  ├─ execution:update
│  ├─ execution:delete
│  ├─ execution:view_results
│  │
│  ├─ user:create
│  ├─ user:read
│  ├─ user:update
│  ├─ user:delete
│  ├─ user:manage_roles
│  │
│  ├─ audit:view
│  ├─ audit:export
│  ├─ audit:manage
│  │
│  └─ system:configure
│     system:manage_roles
│     system:manage_permissions
│
├─ Roles (Collections of permissions)
│  │
│  ├─ admin
│  │  └─ All permissions (*)
│  │
│  ├─ analyst
│  │  ├─ position:create, read, update, upload, export
│  │  ├─ model:create, read, update, execute, manage_versions
│  │  ├─ assumption:create, read, update, manage
│  │  ├─ execution:create, read, view_results
│  │  └─ audit:view
│  │
│  └─ viewer
│     ├─ position:read
│     ├─ model:read
│     ├─ assumption:read
│     ├─ execution:read, view_results
│     └─ audit:view
│
└─ Users (Assigned to roles)
   │
   ├─ john.doe
   │  └─ analyst role
   │     └─ inherits all analyst permissions
   │
   ├─ jane.smith
   │  └─ admin role
   │     └─ inherits all permissions
   │
   └─ bob.viewer
      └─ viewer role
         └─ inherits viewer permissions
```

## Token Structure

```
JWT Token
│
├─ Header
│  ├─ alg: RS256
│  ├─ typ: JWT
│  └─ kid: key-id
│
├─ Payload (Claims)
│  ├─ sub: user-uuid
│  ├─ iss: http://localhost:8180/realms/risk-valuation
│  ├─ aud: position-service
│  ├─ exp: 1234571490
│  ├─ iat: 1234567890
│  ├─ preferred_username: john.doe
│  ├─ email: john@example.com
│  ├─ tenant_id: ABC
│  ├─ roles: [analyst]
│  │
│  └─ resource_access
│     │
│     ├─ position-service
│     │  └─ roles: [
│     │      position:create,
│     │      position:read,
│     │      position:update,
│     │      position:upload,
│     │      position:export
│     │    ]
│     │
│     ├─ model-management-service
│     │  └─ roles: [
│     │      model:create,
│     │      model:read,
│     │      model:update,
│     │      model:execute,
│     │      model:manage_versions
│     │    ]
│     │
│     ├─ assumption-service
│     │  └─ roles: [
│     │      assumption:create,
│     │      assumption:read,
│     │      assumption:update,
│     │      assumption:manage
│     │    ]
│     │
│     └─ execution-service
│        └─ roles: [
│           execution:create,
│           execution:read,
│           execution:view_results
│        ]
│
└─ Signature
   └─ HMACSHA256(base64UrlEncode(header) + "." + base64UrlEncode(payload), secret)
```

## Backend Permission Check

```
Request arrives at endpoint
│
├─ @RequirePermission("position:create")
│  │
│  ├─ PermissionAspect intercepts
│  │  │
│  │  ├─ Extract JWT from request
│  │  │
│  │  ├─ PermissionChecker.hasPermission("position-service", "position:create")
│  │  │  │
│  │  │  ├─ PermissionExtractor.extractPermissions(jwt, "position-service")
│  │  │  │  │
│  │  │  │  ├─ Get resource_access claim
│  │  │  │  │
│  │  │  │  ├─ Get position-service permissions
│  │  │  │  │
│  │  │  │  └─ Return: [position:create, position:read, ...]
│  │  │  │
│  │  │  ├─ Check if "position:create" in permissions
│  │  │  │
│  │  │  └─ Return: true
│  │  │
│  │  ├─ Permission check passed ✓
│  │  │
│  │  └─ Proceed to endpoint
│  │
│  └─ Endpoint executes
│     │
│     └─ Response returned
│
└─ Request complete
```

## Frontend Permission Check

```
Component renders
│
├─ usePermissions hook
│  │
│  ├─ useAuth hook gets JWT token
│  │
│  ├─ hasPermission('position-service', 'position:create')
│  │  │
│  │  ├─ Get resource_access from token
│  │  │
│  │  ├─ Get position-service permissions
│  │  │
│  │  ├─ Check if "position:create" in permissions
│  │  │
│  │  └─ Return: true
│  │
│  └─ Return: { hasPermission, hasAnyPermission, hasAllPermissions }
│
├─ Conditional rendering
│  │
│  ├─ {hasPermission('position-service', 'position:create') && (
│  │    <button>Create</button>
│  │  )}
│  │
│  ├─ Button is shown ✓
│  │
│  └─ User can click button
│
└─ Component rendered
```

## Permission Denied Flow

```
Request arrives at endpoint
│
├─ @RequirePermission("position:delete")
│  │
│  ├─ PermissionAspect intercepts
│  │  │
│  │  ├─ Extract JWT from request
│  │  │
│  │  ├─ PermissionChecker.hasPermission("position-service", "position:delete")
│  │  │  │
│  │  │  ├─ PermissionExtractor.extractPermissions(jwt, "position-service")
│  │  │  │  │
│  │  │  │  └─ Return: [position:create, position:read, position:update]
│  │  │  │
│  │  │  ├─ Check if "position:delete" in permissions
│  │  │  │
│  │  │  └─ Return: false
│  │  │
│  │  ├─ Permission check FAILED ✗
│  │  │
│  │  ├─ Throw AccessDeniedException
│  │  │
│  │  └─ GlobalExceptionHandler catches
│  │     │
│  │     └─ Return 403 Forbidden
│  │        {
│  │          "error": "Forbidden",
│  │          "message": "Insufficient permissions"
│  │        }
│
└─ Request rejected
```

## Multi-Service Permission Check

```
User: john.doe (analyst role)

JWT includes permissions for multiple services:

resource_access: {
  "position-service": {
    "roles": [
      "position:create",
      "position:read",
      "position:update"
    ]
  },
  "model-management-service": {
    "roles": [
      "model:create",
      "model:read",
      "model:execute"
    ]
  },
  "assumption-service": {
    "roles": [
      "assumption:create",
      "assumption:read"
    ]
  }
}

When calling position-service:
├─ Check: position:create? YES ✓
├─ Check: position:delete? NO ✗
└─ Check: position:read? YES ✓

When calling model-management-service:
├─ Check: model:create? YES ✓
├─ Check: model:delete? NO ✗
└─ Check: model:execute? YES ✓

When calling assumption-service:
├─ Check: assumption:create? YES ✓
├─ Check: assumption:delete? NO ✗
└─ Check: assumption:read? YES ✓
```

## Permission Wildcard

```
Admin user has wildcard permission: "*:*"

When checking any permission:
├─ Check: position:create? 
│  ├─ Exact match? NO
│  ├─ Wildcard match? position:* in permissions? NO
│  ├─ Super wildcard? *:* in permissions? YES ✓
│  └─ Result: ALLOWED
│
├─ Check: model:execute?
│  ├─ Exact match? NO
│  ├─ Wildcard match? model:* in permissions? NO
│  ├─ Super wildcard? *:* in permissions? YES ✓
│  └─ Result: ALLOWED
│
└─ Check: system:configure?
   ├─ Exact match? NO
   ├─ Wildcard match? system:* in permissions? NO
   ├─ Super wildcard? *:* in permissions? YES ✓
   └─ Result: ALLOWED

Admin can do EVERYTHING ✓
```

---

This visual guide helps understand how the permission system works at each layer!
