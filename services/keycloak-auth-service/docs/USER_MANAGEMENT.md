# User Management Guide

## Overview

This guide explains how to manage users in Keycloak for the Risk Valuation Platform. User management includes:

- Creating new users
- Assigning users to tenants
- Assigning roles to users
- Managing user credentials
- Deactivating users
- Querying user information

## User Management Endpoints

### Admin API Base URL

```
http://localhost:8180/admin/realms/risk-valuation
```

### Authentication

All admin API calls require an admin token. Get a token:

```bash
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=admin-cli" \
  -d "username=admin" \
  -d "password=admin_password" \
  -d "grant_type=password"
```

Store the token:

```bash
export ADMIN_TOKEN="<token_from_response>"
```

## User Operations

### 1. Create User

**Endpoint**: `POST /users`

**Request**:
```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/users \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john.doe",
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "enabled": true,
    "emailVerified": false,
    "attributes": {
      "tenant_id": "ABC"
    }
  }'
```

**Response**: 
- Status: 201 Created
- Header: `Location: http://localhost:8180/admin/realms/risk-valuation/users/{user_id}`

**Notes**:
- `username` must be unique
- `email` must be unique
- `tenant_id` attribute is required for tenant assignment
- `emailVerified` should be false initially (user must verify email)

### 2. Set User Password

**Endpoint**: `PUT /users/{user_id}/reset-password`

**Request**:
```bash
curl -X PUT http://localhost:8180/admin/realms/risk-valuation/users/{user_id}/reset-password \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "type": "password",
    "value": "temporary_password",
    "temporary": true
  }'
```

**Response**: Status 204 No Content

**Notes**:
- Set `temporary: true` to force password change on first login
- Set `temporary: false` for permanent passwords
- Use temporary passwords for initial user setup

### 3. Get User by ID

**Endpoint**: `GET /users/{user_id}`

**Request**:
```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/users/{user_id} \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

**Response**:
```json
{
  "id": "user-uuid",
  "username": "john.doe",
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "enabled": true,
  "emailVerified": false,
  "createdTimestamp": 1234567890000,
  "attributes": {
    "tenant_id": ["ABC"]
  }
}
```

### 4. Get User by Username

**Endpoint**: `GET /users?username={username}`

**Request**:
```bash
curl -X GET "http://localhost:8180/admin/realms/risk-valuation/users?username=john.doe" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

**Response**:
```json
[
  {
    "id": "user-uuid",
    "username": "john.doe",
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "enabled": true,
    "emailVerified": false,
    "createdTimestamp": 1234567890000,
    "attributes": {
      "tenant_id": ["ABC"]
    }
  }
]
```

### 5. List All Users

**Endpoint**: `GET /users`

**Request**:
```bash
curl -X GET "http://localhost:8180/admin/realms/risk-valuation/users?first=0&max=100" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

**Query Parameters**:
- `first`: Pagination offset (default: 0)
- `max`: Maximum results (default: 100)
- `search`: Search by username, email, or name
- `email`: Filter by email
- `username`: Filter by username

**Response**: Array of user objects

### 6. Update User

**Endpoint**: `PUT /users/{user_id}`

**Request**:
```bash
curl -X PUT http://localhost:8180/admin/realms/risk-valuation/users/{user_id} \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "John",
    "lastName": "Doe",
    "email": "john.doe@example.com",
    "enabled": true,
    "attributes": {
      "tenant_id": "XYZ"
    }
  }'
```

**Response**: Status 204 No Content

### 7. Delete User

**Endpoint**: `DELETE /users/{user_id}`

**Request**:
```bash
curl -X DELETE http://localhost:8180/admin/realms/risk-valuation/users/{user_id} \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

**Response**: Status 204 No Content

**Notes**:
- Deletion is permanent
- Consider disabling instead of deleting for audit trail

### 8. Disable User

**Endpoint**: `PUT /users/{user_id}`

**Request**:
```bash
curl -X PUT http://localhost:8180/admin/realms/risk-valuation/users/{user_id} \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "enabled": false
  }'
```

**Response**: Status 204 No Content

**Notes**:
- Disabled users cannot log in
- Existing tokens remain valid until expiration
- Consider logging the reason for disabling

### 9. Enable User

**Endpoint**: `PUT /users/{user_id}`

**Request**:
```bash
curl -X PUT http://localhost:8180/admin/realms/risk-valuation/users/{user_id} \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "enabled": true
  }'
```

**Response**: Status 204 No Content

## Role Management

### 1. Assign Role to User

**Endpoint**: `POST /users/{user_id}/role-mappings/realm`

**Request**:
```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/users/{user_id}/role-mappings/realm \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[
    {
      "id": "role-id",
      "name": "analyst",
      "composite": false,
      "clientRole": false
    }
  ]'
```

**Response**: Status 204 No Content

**Notes**:
- Get role ID from `/roles/{role_name}`
- Can assign multiple roles in one request

### 2. Get User Roles

**Endpoint**: `GET /users/{user_id}/role-mappings/realm`

**Request**:
```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/users/{user_id}/role-mappings/realm \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

**Response**:
```json
[
  {
    "id": "role-id",
    "name": "analyst",
    "composite": false,
    "clientRole": false
  }
]
```

### 3. Remove Role from User

**Endpoint**: `DELETE /users/{user_id}/role-mappings/realm`

**Request**:
```bash
curl -X DELETE http://localhost:8180/admin/realms/risk-valuation/users/{user_id}/role-mappings/realm \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[
    {
      "id": "role-id",
      "name": "analyst",
      "composite": false,
      "clientRole": false
    }
  ]'
```

**Response**: Status 204 No Content

### 4. Get Available Roles

**Endpoint**: `GET /roles`

**Request**:
```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/roles \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

**Response**:
```json
[
  {
    "id": "admin-role-id",
    "name": "admin",
    "description": "Full platform access, user management",
    "composite": false,
    "clientRole": false
  },
  {
    "id": "analyst-role-id",
    "name": "analyst",
    "description": "Can create and run models",
    "composite": false,
    "clientRole": false
  },
  {
    "id": "viewer-role-id",
    "name": "viewer",
    "description": "Read-only access to results",
    "composite": false,
    "clientRole": false
  }
]
```

## Tenant Assignment

### Understanding Tenant Assignment

Users are assigned to tenants via the `tenant_id` attribute. This attribute:
- Is extracted from the user's profile
- Is included in the JWT token as a claim
- Is used to route database queries to the correct schema
- Must be a 3-letter string (e.g., "ABC", "XYZ")

### Assign User to Tenant

**Endpoint**: `PUT /users/{user_id}`

**Request**:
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

**Response**: Status 204 No Content

### Get User's Tenant

**Endpoint**: `GET /users/{user_id}`

**Request**:
```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/users/{user_id} \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

**Response**:
```json
{
  "id": "user-uuid",
  "username": "john.doe",
  "attributes": {
    "tenant_id": ["ABC"]
  }
}
```

### Change User's Tenant

**Endpoint**: `PUT /users/{user_id}`

**Request**:
```bash
curl -X PUT http://localhost:8180/admin/realms/risk-valuation/users/{user_id} \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "attributes": {
      "tenant_id": "XYZ"
    }
  }'
```

**Response**: Status 204 No Content

**Notes**:
- User must log out and log back in to get new tenant in token
- Or use token refresh endpoint

## Complete User Creation Workflow

### Step 1: Create User

```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/users \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john.doe",
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "enabled": true,
    "emailVerified": false,
    "attributes": {
      "tenant_id": "ABC"
    }
  }'
```

Extract `user_id` from Location header.

### Step 2: Set Temporary Password

```bash
curl -X PUT http://localhost:8180/admin/realms/risk-valuation/users/{user_id}/reset-password \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "type": "password",
    "value": "TempPassword123!",
    "temporary": true
  }'
```

### Step 3: Assign Role

First, get the role ID:

```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/roles/analyst \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

Then assign the role:

```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/users/{user_id}/role-mappings/realm \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '[
    {
      "id": "analyst-role-id",
      "name": "analyst",
      "composite": false,
      "clientRole": false
    }
  ]'
```

### Step 4: Verify User

```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/users/{user_id} \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

## User Queries

### Find Users by Tenant

```bash
curl -X GET "http://localhost:8180/admin/realms/risk-valuation/users?first=0&max=100" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | select(.attributes.tenant_id[] == "ABC")'
```

### Find Users by Role

```bash
curl -X GET "http://localhost:8180/admin/realms/risk-valuation/users?first=0&max=100" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | select(.realmRoles[] == "analyst")'
```

### Find Users by Email Domain

```bash
curl -X GET "http://localhost:8180/admin/realms/risk-valuation/users?search=@example.com" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

## User Lifecycle

### New User

1. Create user with `enabled: true`, `emailVerified: false`
2. Set temporary password
3. Assign role
4. Assign tenant
5. Send email with login link
6. User logs in and changes password

### Active User

- User can log in
- User has assigned role and tenant
- User's token includes role and tenant claims

### Inactive User

- User is disabled (`enabled: false`)
- User cannot log in
- Existing tokens remain valid until expiration

### Deleted User

- User is permanently removed
- User cannot log in
- Existing tokens remain valid until expiration

## Error Handling

### Common Errors

| Error | Cause | Solution |
|-------|-------|----------|
| 401 Unauthorized | Invalid admin token | Get new admin token |
| 403 Forbidden | Admin user lacks permissions | Use admin account |
| 404 Not Found | User/role doesn't exist | Verify ID/name |
| 409 Conflict | Username/email already exists | Use unique username/email |
| 400 Bad Request | Invalid request body | Check JSON format |

### Example Error Response

```json
{
  "error": "invalid_request",
  "error_description": "User already exists"
}
```

## Best Practices

1. ✅ Always assign users to a tenant
2. ✅ Always assign users a role
3. ✅ Use temporary passwords for new users
4. ✅ Disable instead of deleting for audit trail
5. ✅ Verify tenant_id format (3 letters)
6. ✅ Log all user management operations
7. ✅ Review user access regularly
8. ✅ Use strong passwords

## Don't

1. ❌ Create users without tenant assignment
2. ❌ Create users without role assignment
3. ❌ Use permanent passwords for new users
4. ❌ Delete users without backup
5. ❌ Share admin credentials
6. ❌ Use weak passwords
7. ❌ Forget to verify email
8. ❌ Leave disabled users in the system

## Scripting Examples

### Bash Script: Create Multiple Users

```bash
#!/bin/bash

KEYCLOAK_URL="http://localhost:8180"
REALM="risk-valuation"
ADMIN_TOKEN="$1"

# Array of users: username:email:firstName:lastName:role:tenant
USERS=(
  "john.doe:john@example.com:John:Doe:analyst:ABC"
  "jane.smith:jane@example.com:Jane:Smith:analyst:ABC"
  "bob.viewer:bob@example.com:Bob:Viewer:viewer:ABC"
)

for USER in "${USERS[@]}"; do
  IFS=':' read -r USERNAME EMAIL FIRST LAST ROLE TENANT <<< "$USER"
  
  # Create user
  USER_ID=$(curl -s -X POST "$KEYCLOAK_URL/admin/realms/$REALM/users" \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    -H "Content-Type: application/json" \
    -d '{
      "username": "'$USERNAME'",
      "email": "'$EMAIL'",
      "firstName": "'$FIRST'",
      "lastName": "'$LAST'",
      "enabled": true,
      "emailVerified": false,
      "attributes": {
        "tenant_id": "'$TENANT'"
      }
    }' | jq -r '.id')
  
  # Set password
  curl -s -X PUT "$KEYCLOAK_URL/admin/realms/$REALM/users/$USER_ID/reset-password" \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    -H "Content-Type: application/json" \
    -d '{
      "type": "password",
      "value": "TempPassword123!",
      "temporary": true
    }'
  
  # Get role ID
  ROLE_ID=$(curl -s -X GET "$KEYCLOAK_URL/admin/realms/$REALM/roles/$ROLE" \
    -H "Authorization: Bearer $ADMIN_TOKEN" | jq -r '.id')
  
  # Assign role
  curl -s -X POST "$KEYCLOAK_URL/admin/realms/$REALM/users/$USER_ID/role-mappings/realm" \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    -H "Content-Type: application/json" \
    -d '[{
      "id": "'$ROLE_ID'",
      "name": "'$ROLE'",
      "composite": false,
      "clientRole": false
    }]'
  
  echo "Created user: $USERNAME"
done
```

### Python Script: List Users by Tenant

```python
#!/usr/bin/env python3

import requests
import json
import sys

KEYCLOAK_URL = "http://localhost:8180"
REALM = "risk-valuation"
ADMIN_TOKEN = sys.argv[1]
TENANT = sys.argv[2]

headers = {
    "Authorization": f"Bearer {ADMIN_TOKEN}",
    "Content-Type": "application/json"
}

# Get all users
response = requests.get(
    f"{KEYCLOAK_URL}/admin/realms/{REALM}/users",
    headers=headers
)

users = response.json()

# Filter by tenant
tenant_users = [
    u for u in users 
    if u.get('attributes', {}).get('tenant_id', [''])[0] == TENANT
]

print(f"Users in tenant {TENANT}:")
for user in tenant_users:
    print(f"  - {user['username']} ({user['email']})")
```

## Troubleshooting

### User Can't Log In

1. Check if user is enabled: `GET /users/{user_id}`
2. Check if user has role: `GET /users/{user_id}/role-mappings/realm`
3. Check if user has tenant: `GET /users/{user_id}` → attributes.tenant_id
4. Check if password is correct
5. Check Keycloak logs: `docker-compose logs keycloak`

### User Token Missing Tenant

1. Verify user has tenant_id attribute
2. Verify protocol mapper is configured for frontend client
3. User must log out and log back in
4. Check token claims: decode JWT at jwt.io

### Can't Create User

1. Check username is unique
2. Check email is unique
3. Check admin token is valid
4. Check JSON format is correct
5. Check Keycloak logs

### Can't Assign Role

1. Verify role exists: `GET /roles`
2. Verify role ID is correct
3. Verify user exists: `GET /users/{user_id}`
4. Check admin token is valid

## Next Steps

1. Create users for your team
2. Assign roles based on responsibilities
3. Assign tenants based on organization
4. Test user login flow
5. Verify tokens include correct claims
6. Set up audit logging for user management

</content>
</file>
</invoke>