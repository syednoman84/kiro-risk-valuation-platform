# Roles and User Management Setup Guide

## Overview

This guide walks through the complete setup of roles, permissions, and user management for the Risk Valuation Platform using Keycloak.

## Quick Start (5 Minutes)

### 1. Start Keycloak

```bash
cd services/keycloak-auth-service
docker-compose up -d
```

Wait for Keycloak to start (30 seconds).

### 2. Initialize Roles and Permissions

```bash
cd services/keycloak-auth-service
./scripts/init-roles-permissions.sh
```

This script:
- Creates all permissions for each service
- Assigns permissions to roles
- Configures role hierarchies

### 3. Verify Setup

Access admin console: http://localhost:8180/admin

Login:
- Username: `admin`
- Password: `admin_password`

Navigate to:
- **Roles** → See admin, analyst, viewer roles
- **Clients** → Select service → **Roles** → See permissions

### 4. Test User Login

```bash
# Get token for analyst user
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=risk-valuation-frontend" \
  -d "username=analyst" \
  -d "password=analyst_password" \
  -d "grant_type=password"
```

Decode the token at https://jwt.io to verify permissions are included.

## Detailed Setup

### Step 1: Keycloak Infrastructure

Keycloak is already configured with:
- Realm: `risk-valuation`
- Clients: position-service, assumption-service, model-management-service, model-execution-service, risk-valuation-frontend
- Users: admin, analyst, viewer
- Roles: admin, analyst, viewer

### Step 2: Create Permissions

Permissions are created as **client roles** in Keycloak. Each service has its own set of permissions.

#### Position Service Permissions

```
position:create        # Create new positions
position:read          # View positions
position:update        # Edit positions
position:delete        # Delete positions
position:upload        # Upload position files
position:export        # Export position data
position:archive       # Archive positions
```

#### Assumption Service Permissions

```
assumption:create      # Create new assumptions
assumption:read        # View assumptions
assumption:update      # Edit assumptions
assumption:delete      # Delete assumptions
assumption:manage      # Manage assumption sets
```

#### Model Management Service Permissions

```
model:create           # Create new models
model:read             # View models
model:update           # Edit models
model:delete           # Delete models
model:execute          # Run/execute models
model:manage_versions  # Manage model versions
model:publish          # Publish models
```

#### Model Execution Service Permissions

```
execution:create       # Create new executions
execution:read         # View executions
execution:update       # Edit executions
execution:delete       # Delete executions
execution:view_results # View execution results
execution:export       # Export execution results
```

**Create via Admin Console:**

1. Go to **Clients** → Select service (e.g., `position-service`)
2. Go to **Roles** tab
3. Click **Create Role**
4. Enter name and description
5. Click **Save**

**Or use the initialization script:**

```bash
./scripts/init-roles-permissions.sh
```

### Step 3: Configure Roles

Three default roles are configured:

#### Admin Role

- **Permissions**: All permissions across all services
- **Use case**: System administrators
- **Token includes**: All permissions

#### Analyst Role

- **Permissions**: Create, read, update, execute (no delete, no user management)
- **Use case**: Business analysts, model developers
- **Token includes**: Analyst permissions

#### Viewer Role

- **Permissions**: Read-only access
- **Use case**: Stakeholders, report viewers
- **Token includes**: Read permissions only

**Configure via Admin Console:**

1. Go to **Roles** in left sidebar
2. Select role (e.g., `analyst`)
3. Go to **Associated Roles** tab
4. Click **Add Associated Roles**
5. Select permissions to add
6. Click **Add**

**Or use the initialization script:**

```bash
./scripts/init-roles-permissions.sh
```

### Step 4: Set Up User Attributes

Users need a `tenant_id` attribute for tenant assignment.

#### Add Tenant Attribute to User

**Via Admin Console:**

1. Go to **Users** → Select user
2. Go to **Attributes** tab
3. Click **Add attribute**
4. Key: `tenant_id`
5. Value: `ABC` (3-letter tenant code)
6. Click **Save**

**Via API:**

```bash
curl -X PUT http://localhost:8180/admin/realms/risk-valuation/users/{user_id} \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "attributes": {
      "tenant_id": "ABC"
    }
  }'
```

#### Configure Protocol Mapper

The frontend client needs a protocol mapper to include `tenant_id` in tokens.

**Via Admin Console:**

1. Go to **Clients** → Select `risk-valuation-frontend`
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

This is already configured in the realm export.

### Step 5: Create Users

#### Create User via Admin Console

1. Go to **Users** → Click **Create**
2. Enter:
   - Username: `john.doe`
   - Email: `john.doe@example.com`
   - First Name: `John`
   - Last Name: `Doe`
   - Enabled: ON
3. Click **Create**
4. Go to **Credentials** tab
5. Click **Set Password**
6. Enter password and click **Set Password**
7. Go to **Attributes** tab
8. Add `tenant_id`: `ABC`
9. Go to **Role Mappings** tab
10. Click **Assign Role**
11. Select `analyst` role
12. Click **Assign**

#### Create User via API

```bash
# Get admin token
ADMIN_TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=admin-cli" \
  -d "username=admin" \
  -d "password=admin_password" \
  -d "grant_type=password" | jq -r '.access_token')

# Create user
USER_ID=$(curl -s -X POST http://localhost:8180/admin/realms/risk-valuation/users \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john.doe",
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "enabled": true,
    "attributes": {
      "tenant_id": "ABC"
    }
  }' | jq -r '.id')

# Set password
curl -X PUT http://localhost:8180/admin/realms/risk-valuation/users/$USER_ID/reset-password \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "type": "password",
    "value": "SecurePassword123!",
    "temporary": false
  }'

# Get analyst role ID
ROLE_ID=$(curl -s -X GET http://localhost:8180/admin/realms/risk-valuation/roles/analyst \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')

# Assign role
curl -X POST http://localhost:8180/admin/realms/risk-valuation/users/$USER_ID/role-mappings/realm \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[{
    "id": "'$ROLE_ID'",
    "name": "analyst",
    "composite": false,
    "clientRole": false
  }]'
```

## Token Structure

### User Token Example

When a user logs in, their token includes:

```json
{
  "sub": "user-uuid",
  "preferred_username": "analyst",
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
    },
    "model-execution-service": {
      "roles": [
        "execution:create",
        "execution:read",
        "execution:view_results"
      ]
    }
  },
  "iat": 1234567890,
  "exp": 1234571490
}
```

## Verification Checklist

- [ ] Keycloak is running
- [ ] Admin console is accessible
- [ ] Realm "risk-valuation" exists
- [ ] Three roles exist: admin, analyst, viewer
- [ ] Permissions are created for each service
- [ ] Permissions are assigned to roles
- [ ] Users have tenant_id attribute
- [ ] Protocol mapper includes tenant_id in token
- [ ] User can log in
- [ ] Token includes permissions
- [ ] Token includes tenant_id

## Testing

### Test User Login

```bash
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=risk-valuation-frontend" \
  -d "username=analyst" \
  -d "password=analyst_password" \
  -d "grant_type=password"
```

### Decode Token

Copy the `access_token` from the response and decode it at https://jwt.io

Verify:
- `tenant_id` claim is present
- `roles` array includes `analyst`
- `resource_access` includes permissions for each service

### Test Service-to-Service

```bash
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials"
```

Decode the token and verify it includes service permissions.

## Common Tasks

### Add New Permission

1. Create permission in Keycloak (client role)
2. Assign to appropriate roles
3. Update backend to check permission
4. Update frontend to show/hide UI
5. Test with user login

### Add New User

1. Create user in Keycloak
2. Set password
3. Assign role
4. Assign tenant
5. Test user login

### Change User's Role

1. Go to **Users** → Select user
2. Go to **Role Mappings** tab
3. Remove old role
4. Assign new role
5. User gets new permissions on next token refresh

### Change User's Tenant

1. Go to **Users** → Select user
2. Go to **Attributes** tab
3. Update `tenant_id` value
4. User gets new tenant on next login

## Troubleshooting

### Permissions not in token

1. Verify permission is created in Keycloak
2. Verify permission is assigned to role
3. Verify user is assigned the role
4. User must log out and log back in

### Can't log in

1. Verify user is enabled
2. Verify password is correct
3. Verify user has a role
4. Check Keycloak logs: `docker-compose logs keycloak`

### Tenant not in token

1. Verify user has `tenant_id` attribute
2. Verify protocol mapper is configured
3. User must log out and log back in
4. Check token at jwt.io

### Permission check fails in backend

1. Verify permission name matches exactly
2. Verify token includes permission
3. Verify backend is reading from correct claim
4. Check for case sensitivity

## Documentation

For more details, see:

- **USER_MANAGEMENT.md** - User management endpoints and operations
- **ROLE_PERMISSIONS_SCOPES.md** - Role permissions and scopes configuration
- **PERMISSIONS_QUICK_REFERENCE.md** - Quick reference for permissions
- **RBAC_AND_PERMISSIONS.md** - Complete RBAC guide
- **PERMISSION_IMPLEMENTATION_EXAMPLE.md** - Code examples

## Next Steps

1. ✅ Start Keycloak
2. ✅ Initialize roles and permissions
3. ✅ Create users
4. ✅ Test user login
5. ✅ Verify tokens include permissions
6. → Implement permission checks in backend
7. → Implement permission checks in frontend
8. → Set up audit logging

## Support

For issues or questions:

1. Check **TROUBLESHOOTING.md**
2. Review **USER_MANAGEMENT.md** for user operations
3. Review **ROLE_PERMISSIONS_SCOPES.md** for permission configuration
4. Check Keycloak logs: `docker-compose logs keycloak`
5. Check Keycloak admin console: http://localhost:8180/admin

</content>
</file>
</invoke>