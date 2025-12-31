# Keycloak Authentication Service - Documentation Index

## Quick Navigation

### Getting Started
- **[SETUP.md](SETUP.md)** - Quick start guide, installation, and basic configuration
- **[OAUTH2_FLOWS.md](OAUTH2_FLOWS.md)** - Detailed OAuth2 authentication flows

### Permissions & Authorization
- **[PERMISSIONS_QUICK_REFERENCE.md](PERMISSIONS_QUICK_REFERENCE.md)** - Quick reference for permissions (START HERE)
- **[RBAC_AND_PERMISSIONS.md](RBAC_AND_PERMISSIONS.md)** - Complete guide to role-based access control and permissions
- **[ROLE_PERMISSIONS_SCOPES.md](ROLE_PERMISSIONS_SCOPES.md)** - Role permissions and scopes configuration guide
- **[PERMISSION_ARCHITECTURE.md](PERMISSION_ARCHITECTURE.md)** - High-level architecture overview
- **[PERMISSION_IMPLEMENTATION_EXAMPLE.md](PERMISSION_IMPLEMENTATION_EXAMPLE.md)** - Complete working example with code
- **[ADDING_PERMISSIONS_TO_SERVICES.md](ADDING_PERMISSIONS_TO_SERVICES.md)** - Step-by-step guide to add permissions to existing services

### User Management
- **[USER_MANAGEMENT.md](USER_MANAGEMENT.md)** - User management endpoints and operations
- **[ROLES_USER_MANAGEMENT_SETUP.md](ROLES_USER_MANAGEMENT_SETUP.md)** - Complete setup guide for roles and user management

### Configuration & Administration
- **[CONFIGURATION.md](CONFIGURATION.md)** - Advanced Keycloak configuration options
- **[TROUBLESHOOTING.md](TROUBLESHOOTING.md)** - Common issues and solutions

---

## Documentation Overview

### 1. SETUP.md
**Purpose**: Get Keycloak up and running

**Contains**:
- Prerequisites
- Quick start with Docker Compose
- Accessing admin console
- Realm configuration
- Clients and roles
- Test users
- Obtaining tokens
- Stopping Keycloak
- Troubleshooting basics

**When to use**: First time setup, deployment

---

### 2. OAUTH2_FLOWS.md
**Purpose**: Understand OAuth2 authentication flows

**Contains**:
- Authorization Code Flow (user login)
- Client Credentials Flow (service-to-service)
- Token Refresh Flow
- Logout Flow
- Security considerations
- Step-by-step process diagrams

**When to use**: Understanding authentication, implementing OAuth2 flows

---

### 3. PERMISSIONS_QUICK_REFERENCE.md
**Purpose**: Quick lookup for permissions

**Contains**:
- Permission naming convention
- Default permissions by service
- Default roles
- Adding new permissions (quick steps)
- Backend permission checks
- Frontend permission checks
- Common patterns
- Troubleshooting quick fixes

**When to use**: Quick lookup, adding new permissions, checking syntax

---

### 4. RBAC_AND_PERMISSIONS.md
**Purpose**: Complete guide to permission-based authorization

**Contains**:
- Permission hierarchy
- Default roles and permissions
- Creating permissions in Keycloak
- Creating roles
- Mapping permissions to roles
- Token claims with permissions
- Backend implementation (Java)
- Frontend implementation (React)
- Adding new permissions
- Best practices
- Permission registry template

**When to use**: Designing permission system, implementing authorization

---

### 5. PERMISSION_ARCHITECTURE.md
**Purpose**: High-level overview of permission system

**Contains**:
- Architecture diagram
- Permission flow
- Permission hierarchy
- Permission scopes (by service, by action)
- Role definitions
- Token structure
- Implementation layers
- Security considerations
- Scaling permissions
- Monitoring and auditing

**When to use**: Understanding overall design, planning new features

---

### 6. PERMISSION_IMPLEMENTATION_EXAMPLE.md
**Purpose**: Complete working example with code

**Contains**:
- Project structure
- PermissionExtractor class
- PermissionChecker class
- RequirePermission annotation
- PermissionAspect class
- Security configuration
- Controller usage
- Tests
- Configuration in application.yml
- Usage summary

**When to use**: Implementing permissions in a service, copy-paste code

---

### 7. ADDING_PERMISSIONS_TO_SERVICES.md
**Purpose**: Step-by-step guide to add permissions to existing services

**Contains**:
- Prerequisites
- Adding dependencies
- Creating permission classes
- Updating security configuration
- Updating application.yml
- Adding permissions to Keycloak
- Updating controllers
- Updating frontend
- Writing tests
- Verification steps
- Checklist

**When to use**: Adding permissions to an existing service

---

### 8. CONFIGURATION.md
**Purpose**: Advanced Keycloak configuration

**Contains**:
- Realm settings
- Client configuration
- Role management
- User management
- Token claims configuration
- Scope configuration
- Protocol mappers
- Authentication flows
- Identity providers
- User federation
- Monitoring and troubleshooting
- Best practices

**When to use**: Advanced configuration, customization

---

### 9. ROLE_PERMISSIONS_SCOPES.md
**Purpose**: Configure role permissions and scopes

**Contains**:
- Default roles (admin, analyst, viewer)
- Permission naming convention
- Service permissions
- OAuth2 scopes
- Creating permissions in Keycloak
- Creating realm roles
- Mapping permissions to roles
- Protocol mappers
- Token claims structure
- Adding new permissions
- Modifying role permissions
- Querying permissions
- Best practices

**When to use**: Configuring roles and permissions, understanding scopes

---

### 10. USER_MANAGEMENT.md
**Purpose**: User management endpoints and operations

**Contains**:
- Admin API endpoints
- Create user
- Set user password
- Get user by ID/username
- List users
- Update user
- Delete/disable user
- Role management
- Tenant assignment
- Complete user creation workflow
- User queries
- User lifecycle
- Error handling
- Scripting examples
- Troubleshooting

**When to use**: Managing users, creating users, assigning roles

---

### 11. ROLES_USER_MANAGEMENT_SETUP.md
**Purpose**: Complete setup guide for roles and user management

**Contains**:
- Quick start (5 minutes)
- Detailed setup steps
- Permission creation
- Role configuration
- User attributes setup
- User creation
- Token structure
- Verification checklist
- Testing procedures
- Common tasks
- Troubleshooting
- Next steps

**When to use**: Initial setup, complete walkthrough

---

### 12. TROUBLESHOOTING.md
**Purpose**: Common issues and solutions

**Contains**:
- Keycloak won't start
- Admin console not accessible
- Database connection errors
- Realm import failed
- Login fails
- Token validation fails
- Service-to-service communication fails
- CORS errors
- Token refresh fails
- User deactivation not working
- Debugging tips
- Performance issues
- Getting help

**When to use**: Debugging issues, troubleshooting

---

## Learning Paths

### Path 1: First Time Setup
1. Read: SETUP.md
2. Run: Docker Compose
3. Access: Admin console
4. Verify: Test users can log in

### Path 2: Complete Roles and User Management Setup
1. Read: ROLES_USER_MANAGEMENT_SETUP.md (complete walkthrough)
2. Run: init-roles-permissions.sh script
3. Create: Test users via admin console
4. Verify: Users can log in with correct permissions

### Path 3: Understanding Permissions
1. Read: PERMISSIONS_QUICK_REFERENCE.md
2. Read: PERMISSION_ARCHITECTURE.md
3. Read: RBAC_AND_PERMISSIONS.md
4. Read: ROLE_PERMISSIONS_SCOPES.md
5. Review: PERMISSION_IMPLEMENTATION_EXAMPLE.md

### Path 4: Managing Users
1. Read: USER_MANAGEMENT.md
2. Create: Users via admin console or API
3. Assign: Roles and tenants
4. Test: User login and permissions

### Path 5: Implementing Permissions in Service
1. Read: ADDING_PERMISSIONS_TO_SERVICES.md
2. Copy: Code from PERMISSION_IMPLEMENTATION_EXAMPLE.md
3. Create: Permissions in Keycloak
4. Test: With curl and unit tests

### Path 6: Understanding OAuth2
1. Read: OAUTH2_FLOWS.md
2. Review: Token structure in PERMISSION_ARCHITECTURE.md
3. Test: Token endpoints with curl

### Path 7: Troubleshooting
1. Check: TROUBLESHOOTING.md
2. Review: Relevant section
3. Follow: Solutions
4. Check: Logs

---

## Key Concepts

### Permission
A fine-grained action tied to a feature (e.g., `position:create`)

**Format**: `resource:action`

**Examples**:
- `position:create` - Create positions
- `model:execute` - Execute models
- `user:manage_roles` - Manage user roles

### Role
A collection of permissions (e.g., `analyst` role)

**Default roles**:
- `admin` - All permissions
- `analyst` - Create, read, update, execute
- `viewer` - Read only

### User
Assigned to role(s) and inherits all permissions

**Example**: User `john.doe` assigned to `analyst` role inherits all analyst permissions

### Token
JWT containing user info and permissions

**Structure**:
```json
{
  "sub": "user-id",
  "roles": ["analyst"],
  "resource_access": {
    "position-service": {
      "roles": ["position:create", "position:read", ...]
    }
  }
}
```

---

## Common Tasks

### Add New Permission
1. Create in Keycloak: Clients → Roles → Create Role
2. Assign to role: Roles → Associated Roles → Add
3. Update backend: Add @RequirePermission annotation
4. Update frontend: Add hasPermission check
5. Test: Log out and log back in

### Add New Role
1. Create in Keycloak: Roles → Create Role
2. Assign permissions: Associated Roles → Add permissions
3. Assign to user: Users → Role Mappings → Add role
4. Test: User logs in and has permissions

### Add New User
1. Create in Keycloak: Users → Add user
2. Set password: Credentials → Set Password
3. Assign role: Role Mappings → Add role
4. Assign tenant: Attributes → Add tenant_id
5. Test: User can log in

### Troubleshoot Permission Denied
1. Check: User has role
2. Check: Role has permission
3. Check: Permission is assigned to service
4. Check: Token includes permission
5. Check: Backend is checking correct permission name

---

## File Organization

```
services/keycloak-auth-service/
├── docker-compose.yml              # Docker setup
├── README.md                        # Service overview
├── .env.example                     # Environment template
├── scripts/
│   ├── realm-export.json           # Realm configuration
│   ├── init-realm.sh               # Manual initialization
│   └── init-roles-permissions.sh   # Initialize roles and permissions
└── docs/
    ├── INDEX.md                    # This file
    ├── SETUP.md                    # Quick start
    ├── OAUTH2_FLOWS.md             # OAuth2 flows
    ├── PERMISSIONS_QUICK_REFERENCE.md
    ├── RBAC_AND_PERMISSIONS.md
    ├── ROLE_PERMISSIONS_SCOPES.md  # Role permissions and scopes
    ├── PERMISSION_ARCHITECTURE.md
    ├── PERMISSION_IMPLEMENTATION_EXAMPLE.md
    ├── ADDING_PERMISSIONS_TO_SERVICES.md
    ├── USER_MANAGEMENT.md          # User management endpoints
    ├── ROLES_USER_MANAGEMENT_SETUP.md # Complete setup guide
    ├── CONFIGURATION.md
    └── TROUBLESHOOTING.md
```

---

## Quick Links

### Keycloak
- Admin Console: http://localhost:8180/admin
- Realm: http://localhost:8180/realms/risk-valuation
- Token Endpoint: http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token

### Documentation
- Keycloak Docs: https://www.keycloak.org/docs/latest/server_admin/
- OAuth2 Spec: https://tools.ietf.org/html/rfc6749
- OpenID Connect: https://openid.net/specs/openid-connect-core-1_0.html
- JWT Spec: https://tools.ietf.org/html/rfc7519

---

## Support

### For Setup Issues
→ See SETUP.md and TROUBLESHOOTING.md

### For Permission Questions
→ See PERMISSIONS_QUICK_REFERENCE.md and RBAC_AND_PERMISSIONS.md

### For Implementation Help
→ See PERMISSION_IMPLEMENTATION_EXAMPLE.md and ADDING_PERMISSIONS_TO_SERVICES.md

### For OAuth2 Questions
→ See OAUTH2_FLOWS.md

### For Advanced Configuration
→ See CONFIGURATION.md

### For Debugging
→ See TROUBLESHOOTING.md

---

## Version History

| Version | Date | Changes |
|---------|------|---------|
| 1.0 | 2024-01-15 | Initial documentation |

---

## Contributing

When adding new documentation:
1. Follow the existing format
2. Include examples
3. Link to related documents
4. Update this INDEX.md
5. Add to appropriate learning path

---

## Last Updated

2024-01-15

For the latest updates, check the Keycloak service repository.
