# User Provisioning Enhancement

## Current State

When creating a user in Keycloak, manual steps are required:
1. Create user in Keycloak
2. Set password
3. Manually add `tenant_id` attribute
4. Manually configure token mapper to include `tenant_id` in JWT
5. Assign roles (ANALYST, ADMIN, VIEWER)

This is error-prone and doesn't scale.

## Desired State

When a user is created (either via Keycloak admin console or API), the system should automatically:
1. Assign the user to a tenant
2. Add `tenant_id` attribute to the user
3. Ensure token mapper includes `tenant_id` in JWT
4. Assign appropriate roles based on tenant membership
5. Return clear confirmation of what was configured

## Implementation Approach

### Option 1: Keycloak Event Listener (Recommended)

Create a custom Keycloak event listener that triggers on user creation:

```java
// Custom Keycloak Event Listener
public class UserProvisioningEventListener implements EventListenerProvider {
    
    @Override
    public void onEvent(Event event) {
        if (event.getType() == EventType.REGISTER || 
            event.getType() == EventType.ADMIN_CREATE_USER) {
            
            // Get user
            UserModel user = session.users().getUserById(realm, event.getUserId());
            
            // Add tenant_id attribute from request or default
            String tenantId = getTenantIdFromRequest(event);
            user.setAttribute("tenant_id", Arrays.asList(tenantId));
            
            // Assign default role based on tenant
            assignDefaultRole(user, tenantId);
        }
    }
}
```

**Pros:**
- Automatic on every user creation
- Works with both admin console and API
- Centralized logic

**Cons:**
- Requires Keycloak plugin development
- Deployment complexity

### Option 2: Tenant Management Service Enhancement (Simpler)

Extend the tenant management service to handle user provisioning:

```java
// New endpoint in Tenant Management Service
@PostMapping("/tenants/{tenantId}/users")
public ResponseEntity<UserProvisioningResponse> provisionUser(
    @PathVariable UUID tenantId,
    @RequestBody UserProvisioningRequest request) {
    
    // 1. Create user in Keycloak
    String userId = keycloakService.createUser(request.getUsername(), request.getEmail());
    
    // 2. Add tenant_id attribute
    keycloakService.addUserAttribute(userId, "tenant_id", tenantId.toString());
    
    // 3. Assign role
    keycloakService.assignRole(userId, request.getRole()); // ANALYST, ADMIN, VIEWER
    
    // 4. Set password
    keycloakService.setUserPassword(userId, request.getPassword());
    
    // 5. Return confirmation
    return ResponseEntity.ok(new UserProvisioningResponse(userId, tenantId, request.getRole()));
}
```

**Pros:**
- No Keycloak plugin needed
- Easier to implement and maintain
- Can be done in existing service
- Provides audit trail

**Cons:**
- Requires API call instead of admin console
- Doesn't handle manual user creation in admin console

### Option 3: Hybrid Approach (Best)

Combine both approaches:

1. **Tenant Management Service** - Provides API for user provisioning
2. **Keycloak Event Listener** - Handles manual admin console creation
3. **Initialization Script** - Sets up token mapper on first deployment

## Recommended Implementation Plan

### Phase 1: Tenant Management Service Enhancement (Immediate)

Add user provisioning endpoint to tenant management service:

```
POST /api/tenants/{tenantId}/users
{
  "username": "analyst@example.com",
  "email": "analyst@example.com",
  "password": "secure-password",
  "role": "ANALYST"  // ANALYST, ADMIN, VIEWER
}

Response:
{
  "userId": "user-123",
  "tenantId": "550e8400-e29b-41d4-a716-446655440000",
  "username": "analyst@example.com",
  "role": "ANALYST",
  "tenantIdInToken": true,
  "message": "User provisioned successfully"
}
```

**Benefits:**
- Can be implemented immediately
- No Keycloak plugin needed
- Provides clear API for user creation
- Audit trail in tenant service

### Phase 2: Keycloak Event Listener (Future)

Develop custom Keycloak event listener for:
- Automatic tenant_id attribute on user creation
- Automatic role assignment
- Automatic token mapper configuration

### Phase 3: Admin Console Enhancement (Future)

Create custom Keycloak theme/extension for:
- Tenant selection dropdown when creating user
- Automatic role assignment UI
- Verification that tenant_id is in token

## Database Schema Changes

Add to tenant management service:

```sql
-- Track user-tenant relationships
CREATE TABLE user_tenant_mapping (
    id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    tenant_id UUID NOT NULL,
    role VARCHAR(50) NOT NULL,  -- ANALYST, ADMIN, VIEWER
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    FOREIGN KEY (tenant_id) REFERENCES tenant(id) ON DELETE CASCADE,
    UNIQUE(user_id, tenant_id)
);

-- Track user provisioning events
CREATE TABLE user_provisioning_audit (
    id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    tenant_id UUID NOT NULL,
    action VARCHAR(50),  -- CREATED, UPDATED, DELETED
    role VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    details TEXT
);
```

## API Specification

### Create User for Tenant

```http
POST /api/tenants/{tenantId}/users
Authorization: Bearer <token>
Content-Type: application/json

{
  "username": "analyst@example.com",
  "email": "analyst@example.com",
  "password": "secure-password",
  "firstName": "John",
  "lastName": "Doe",
  "role": "ANALYST"
}
```

**Response (201 Created):**
```json
{
  "userId": "user-123",
  "tenantId": "550e8400-e29b-41d4-a716-446655440000",
  "username": "analyst@example.com",
  "email": "analyst@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "role": "ANALYST",
  "tenantIdInToken": true,
  "createdAt": "2024-12-23T12:30:00",
  "message": "User provisioned successfully with tenant context"
}
```

### List Tenant Users

```http
GET /api/tenants/{tenantId}/users
Authorization: Bearer <token>
```

**Response:**
```json
{
  "content": [
    {
      "userId": "user-123",
      "username": "analyst@example.com",
      "email": "analyst@example.com",
      "role": "ANALYST",
      "createdAt": "2024-12-23T12:30:00"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "totalElements": 5,
    "totalPages": 1
  }
}
```

### Update User Role

```http
PUT /api/tenants/{tenantId}/users/{userId}
Authorization: Bearer <token>
Content-Type: application/json

{
  "role": "ADMIN"
}
```

### Remove User from Tenant

```http
DELETE /api/tenants/{tenantId}/users/{userId}
Authorization: Bearer <token>
```

## Implementation Checklist

- [ ] Add user provisioning endpoint to tenant management service
- [ ] Implement Keycloak service client for user management
- [ ] Add user-tenant mapping table
- [ ] Add user provisioning audit table
- [ ] Create user provisioning service
- [ ] Add role assignment logic
- [ ] Add tenant_id attribute assignment
- [ ] Add API documentation
- [ ] Add integration tests
- [ ] Create initialization script for token mapper
- [ ] Update user documentation
- [ ] Create admin guide for user provisioning

## Testing Strategy

### Unit Tests
- User creation with tenant assignment
- Role assignment validation
- Tenant_id attribute setting

### Integration Tests
- End-to-end user provisioning
- Token contains tenant_id
- User can access tenant resources
- User cannot access other tenant resources

### Manual Testing
- Create user via API
- Verify token contains tenant_id
- Verify user can list positions
- Verify user cannot access other tenant's data

## Migration Path

For existing users without tenant_id:

```sql
-- Add tenant_id to existing users
UPDATE keycloak_user_attribute
SET value = '<tenant-id>'
WHERE name = 'tenant_id'
AND user_id IN (SELECT id FROM keycloak_user WHERE ...);

-- Or create script to batch update via Keycloak API
```

## Success Criteria

✅ New users automatically get tenant_id in token  
✅ New users automatically get assigned role  
✅ New users can immediately access tenant resources  
✅ No manual Keycloak configuration needed  
✅ Audit trail of user provisioning  
✅ Clear error messages if provisioning fails  
✅ API documentation complete  
✅ Integration tests passing  

## Timeline

- **Week 1**: Implement Phase 1 (Tenant Management Service enhancement)
- **Week 2**: Testing and documentation
- **Week 3**: Deploy to staging
- **Week 4**: User feedback and refinement
- **Future**: Phase 2 & 3 (Keycloak enhancements)

## Related Issues

- User creation is manual and error-prone
- Tenant context not automatically included in token
- No audit trail of user provisioning
- Scaling issues with manual configuration

## References

- Keycloak User Management API: https://www.keycloak.org/docs/latest/server_admin/
- Keycloak Event Listeners: https://www.keycloak.org/docs/latest/server_development/
- Tenant Management Service: `services/tenant-management-service/`
