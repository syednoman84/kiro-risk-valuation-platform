# Role Permissions and Scopes Configuration Guide

## Overview

This guide explains how to configure role permissions and scopes in Keycloak for the Risk Valuation Platform. The system uses a hierarchical approach:

1. **Permissions** (Client Roles): Fine-grained actions tied to features
2. **Scopes** (OAuth2 Scopes): Define what data a client can access
3. **Roles** (Realm Roles): Collections of permissions assigned to users

## Default Roles

### Admin Role

**Description**: Full platform access, user management, system configuration

**Permissions**:
- All permissions across all services
- Wildcard: `*:*`

**Scopes**:
- `openid` - OpenID Connect
- `profile` - User profile
- `email` - User email
- `roles` - User roles
- `tenant_id` - Tenant identifier

**Use Cases**:
- System administrators
- Platform operators
- Support staff

### Analyst Role

**Description**: Can create and run models, manage positions and assumptions

**Permissions**:
```
Position Service:
- position:create
- position:read
- position:update
- position:upload
- position:export

Model Management Service:
- model:create
- model:read
- model:update
- model:execute
- model:manage_versions

Assumption Service:
- assumption:create
- assumption:read
- assumption:update
- assumption:manage

Execution Service:
- execution:create
- execution:read
- execution:view_results

Audit:
- audit:view
```

**Scopes**:
- `openid` - OpenID Connect
- `profile` - User profile
- `email` - User email
- `roles` - User roles
- `tenant_id` - Tenant identifier

**Use Cases**:
- Business analysts
- Model developers
- Data scientists
- Risk managers

### Viewer Role

**Description**: Read-only access to results and reports

**Permissions**:
```
Position Service:
- position:read

Model Management Service:
- model:read

Assumption Service:
- assumption:read

Execution Service:
- execution:read
- execution:view_results

Audit:
- audit:view
```

**Scopes**:
- `openid` - OpenID Connect
- `profile` - User profile
- `email` - User email
- `roles` - User roles
- `tenant_id` - Tenant identifier

**Use Cases**:
- Stakeholders
- Report viewers
- Executives
- Auditors

## Permission Naming Convention

All permissions follow the `resource:action` pattern:

```
resource:action

Examples:
- position:create      # Create positions
- position:read        # View positions
- position:update      # Edit positions
- position:delete      # Delete positions
- position:upload      # Upload files
- position:export      # Export data
- model:create         # Create models
- model:read           # View models
- model:execute        # Run models
- user:manage_roles    # Manage user roles
- audit:view           # View audit logs
```

## Service Permissions

### Position Service Permissions

```
position:create        # Create new positions
position:read          # View positions
position:update        # Edit positions
position:delete        # Delete positions
position:upload        # Upload position files
position:export        # Export position data
position:archive       # Archive positions
```

### Model Management Service Permissions

```
model:create           # Create new models
model:read             # View models
model:update           # Edit models
model:delete           # Delete models
model:execute          # Run/execute models
model:manage_versions  # Manage model versions
model:publish          # Publish models
```

### Assumption Service Permissions

```
assumption:create      # Create new assumptions
assumption:read        # View assumptions
assumption:update      # Edit assumptions
assumption:delete      # Delete assumptions
assumption:manage      # Manage assumption sets
```

### Execution Service Permissions

```
execution:create       # Create new executions
execution:read         # View executions
execution:update       # Edit executions
execution:delete       # Delete executions
execution:view_results # View execution results
execution:export       # Export execution results
```

### User Management Permissions

```
user:create            # Create new users
user:read              # View users
user:update            # Edit users
user:delete            # Delete users
user:manage_roles      # Assign/revoke roles
user:manage_tenants    # Manage user-tenant assignments
```

### Audit Permissions

```
audit:view             # View audit logs
audit:export           # Export audit logs
audit:manage           # Manage audit settings
```

### System Permissions

```
system:configure       # Configure system settings
system:manage_roles    # Create/edit/delete roles
system:manage_permissions # Create/edit/delete permissions
system:view_metrics    # View system metrics
```

## OAuth2 Scopes

### Standard Scopes

```
openid                 # OpenID Connect (required)
profile                # User profile (name, picture, etc.)
email                  # User email address
phone                  # User phone number
address                # User address
```

### Custom Scopes

```
tenant_id              # Tenant identifier
roles                  # User roles
permissions            # User permissions
service_name           # Service name (for service accounts)
```

## Configuring Permissions in Keycloak

### Step 1: Create Client Roles (Permissions)

Permissions are implemented as **client roles** in Keycloak.

#### Via Admin Console

1. Go to **Clients** → Select service client (e.g., `position-service`)
2. Go to **Roles** tab
3. Click **Create Role**
4. Enter:
   - Name: `position:create`
   - Description: `Create new positions`
5. Click **Save**

#### Via API

```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/clients/{CLIENT_ID}/roles \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "position:create",
    "description": "Create new positions"
  }'
```

### Step 2: Create Realm Roles

Realm roles are the actual roles users are assigned to.

#### Via Admin Console

1. Go to **Roles** in left sidebar
2. Click **Create Role**
3. Enter:
   - Name: `analyst`
   - Description: `Can create and run models`
4. Click **Save**

#### Via API

```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/roles \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "analyst",
    "description": "Can create and run models"
  }'
```

### Step 3: Map Client Roles to Realm Roles

Link client permissions to realm roles.

#### Via Admin Console

1. Go to **Roles** → Select realm role (e.g., `analyst`)
2. Go to **Associated Roles** tab
3. Click **Add Associated Roles**
4. Select client roles (permissions) to add
5. Click **Add**

#### Via API

```bash
# Get analyst role ID
ROLE_ID=$(curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/roles/analyst \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Get position-service client ID
CLIENT_ID=$(curl -s -X GET "http://localhost:8180/admin/realms/risk-valuation/clients?clientId=position-service" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.[0].id')

# Get position:create permission role ID
PERM_ID=$(curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/clients/$CLIENT_ID/roles/position:create \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Add role mapping
curl -X POST http://localhost:8180/admin/realms/risk-valuation/roles-by-id/$ROLE_ID/composites \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[{
    "id": "'$PERM_ID'",
    "name": "position:create",
    "clientRole": true,
    "containerId": "'$CLIENT_ID'"
  }]'
```

### Step 4: Configure Protocol Mappers

Protocol mappers add claims to tokens.

#### Via Admin Console

1. Go to **Clients** → Select client (e.g., `risk-valuation-frontend`)
2. Go to **Mappers** tab
3. Click **Create**
4. Configure:
   - Name: `tenant_id`
   - Mapper Type: `User Attribute`
   - User Attribute: `tenant_id`
   - Token Claim Name: `tenant_id`
   - Add to ID Token: ON
   - Add to Access Token: ON
   - Add to Userinfo: ON
5. Click **Save**

#### Via API

```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/clients/{CLIENT_ID}/protocol-mappers/models \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "tenant_id",
    "protocol": "openid-connect",
    "protocolMapper": "oidc-usermodel-attribute-mapper",
    "consentRequired": false,
    "config": {
      "userinfo.token.claim": "true",
      "user.attribute": "tenant_id",
      "id.token.claim": "true",
      "access.token.claim": "true",
      "claim.name": "tenant_id"
    }
  }'
```

## Token Claims Structure

### User Token with Permissions

```json
{
  "sub": "user-uuid",
  "preferred_username": "john.doe",
  "email": "john.doe@example.com",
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
    }
  },
  "scope": "openid profile email roles tenant_id",
  "iat": 1234567890,
  "exp": 1234571490
}
```

### Service Account Token

```json
{
  "sub": "service-account-position-service",
  "service_name": "position-service",
  "client_id": "position-service",
  "resource_access": {
    "position-service": {
      "roles": [
        "position:create",
        "position:read",
        "position:update",
        "position:delete",
        "position:upload",
        "position:export"
      ]
    }
  },
  "scope": "openid",
  "iat": 1234567890,
  "exp": 1234571490
}
```

## Configuring Scopes

### Add Custom Scope

#### Via Admin Console

1. Go to **Client Scopes** in left sidebar
2. Click **Create**
3. Enter:
   - Name: `tenant_id`
   - Description: `Tenant identifier`
4. Click **Save**

#### Via API

```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/client-scopes \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "tenant_id",
    "description": "Tenant identifier",
    "protocol": "openid-connect"
  }'
```

### Assign Scope to Client

#### Via Admin Console

1. Go to **Clients** → Select client
2. Go to **Client Scopes** tab
3. In **Setup** section, click **Add client scope**
4. Select scope and click **Add**

#### Via API

```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/clients/{CLIENT_ID}/default-client-scopes/{SCOPE_ID} \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

## Role Hierarchy

### Admin Role Hierarchy

```
admin (Realm Role)
├── position:* (All position permissions)
├── model:* (All model permissions)
├── assumption:* (All assumption permissions)
├── execution:* (All execution permissions)
├── user:* (All user permissions)
├── audit:* (All audit permissions)
└── system:* (All system permissions)
```

### Analyst Role Hierarchy

```
analyst (Realm Role)
├── position:create
├── position:read
├── position:update
├── position:upload
├── position:export
├── model:create
├── model:read
├── model:update
├── model:execute
├── model:manage_versions
├── assumption:create
├── assumption:read
├── assumption:update
├── assumption:manage
├── execution:create
├── execution:read
├── execution:view_results
└── audit:view
```

### Viewer Role Hierarchy

```
viewer (Realm Role)
├── position:read
├── model:read
├── assumption:read
├── execution:read
├── execution:view_results
└── audit:view
```

## Adding New Permissions

### Complete Workflow

#### Step 1: Create Permission in Keycloak

```bash
# Get position-service client ID
CLIENT_ID=$(curl -s -X GET "http://localhost:8180/admin/realms/risk-valuation/clients?clientId=position-service" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.[0].id')

# Create permission
curl -X POST http://localhost:8180/admin/realms/risk-valuation/clients/$CLIENT_ID/roles \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "position:archive",
    "description": "Archive positions"
  }'
```

#### Step 2: Assign to Role

```bash
# Get analyst role ID
ROLE_ID=$(curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/roles/analyst \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Get permission ID
PERM_ID=$(curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/clients/$CLIENT_ID/roles/position:archive \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Add mapping
curl -X POST http://localhost:8180/admin/realms/risk-valuation/roles-by-id/$ROLE_ID/composites \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[{
    "id": "'$PERM_ID'",
    "name": "position:archive",
    "clientRole": true,
    "containerId": "'$CLIENT_ID'"
  }]'
```

#### Step 3: Update Backend

```java
@PostMapping("/{id}/archive")
@PreAuthorize("hasAuthority('position:archive')")
public ResponseEntity<Position> archivePosition(@PathVariable String id) {
    return ResponseEntity.ok(positionService.archive(id));
}
```

#### Step 4: Update Frontend

```typescript
{hasPermission('position-service', 'position:archive') && (
  <button onClick={() => archivePosition(id)}>Archive</button>
)}
```

#### Step 5: Test

- User logs out and logs back in
- New JWT includes new permission
- Permission is now enforced

## Modifying Role Permissions

### Add Permission to Role

```bash
# Get role ID
ROLE_ID=$(curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/roles/analyst \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Get permission ID
PERM_ID=$(curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/clients/$CLIENT_ID/roles/position:delete \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Add mapping
curl -X POST http://localhost:8180/admin/realms/risk-valuation/roles-by-id/$ROLE_ID/composites \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[{
    "id": "'$PERM_ID'",
    "name": "position:delete",
    "clientRole": true,
    "containerId": "'$CLIENT_ID'"
  }]'
```

### Remove Permission from Role

```bash
# Get role ID
ROLE_ID=$(curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/roles/analyst \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Get permission ID
PERM_ID=$(curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/clients/$CLIENT_ID/roles/position:delete \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Remove mapping
curl -X DELETE http://localhost:8180/admin/realms/risk-valuation/roles-by-id/$ROLE_ID/composites \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[{
    "id": "'$PERM_ID'",
    "name": "position:delete",
    "clientRole": true,
    "containerId": "'$CLIENT_ID'"
  }]'
```

## Querying Permissions

### Get All Permissions for a Service

```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/clients/{CLIENT_ID}/roles \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

### Get All Permissions for a Role

```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/roles/analyst/composites \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

### Get User's Effective Permissions

```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/users/{USER_ID}/role-mappings/realm/composite \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

## Best Practices

1. ✅ Use consistent naming: `resource:action`
2. ✅ Group related permissions by service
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

## Troubleshooting

### Permissions not appearing in token

1. Verify client roles are created
2. Check role-permission mappings
3. Verify user is assigned the role
4. User must log out and log back in

### Permission check always fails

1. Verify permission name matches exactly
2. Check token includes the permission
3. Verify backend is reading from correct claim
4. Check for case sensitivity

### Can't add permission to role

1. Verify permission exists
2. Verify role exists
3. Check admin token is valid
4. Check JSON format is correct

## Next Steps

1. Review default roles and permissions
2. Create additional permissions as needed
3. Assign permissions to roles
4. Test with user login
5. Verify tokens include correct permissions
6. Implement permission checks in backend
7. Implement permission checks in frontend

</content>
</file>
</invoke>