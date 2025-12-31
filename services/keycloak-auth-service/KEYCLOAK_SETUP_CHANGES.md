# Keycloak Setup Changes

## Summary

Updated Keycloak setup to:
1. Import realm configuration from `realm-export.json`
2. Automatically assign realm roles to service accounts via `assign-service-account-roles.sh`
3. Include fine-grained permissions for all services

## Key Changes

### 1. Added Service Account Role Assignment Script

Created `scripts/assign-service-account-roles.sh` that:
- Waits for Keycloak to be ready
- Authenticates as admin
- Gets the service account user for `tenant-management-service`
- Assigns the `tenant-admin` realm role to the service account

This script runs automatically after Keycloak starts (via docker-compose).

### 2. Updated Docker Compose

Added a new `keycloak-setup` service that:
- Waits for Keycloak to be healthy
- Runs the `assign-service-account-roles.sh` script
- Ensures all service accounts have proper roles before services start

### 3. Added Fine-Grained Permissions

Each service client now has specific permissions:

**Position Service** (`position-service`):
- `position:create`, `position:read`, `position:update`, `position:delete`, `position:upload`, `position:export`, `position:archive`

**Assumption Service** (`assumption-service`):
- `assumption:create`, `assumption:read`, `assumption:update`, `assumption:delete`, `assumption:manage`

**Model Management Service** (`model-management-service`):
- `model:create`, `model:read`, `model:update`, `model:delete`, `model:execute`, `model:manage_versions`, `model:publish`

**Model Execution Service** (`model-execution-service`):
- `execution:create`, `execution:read`, `execution:update`, `execution:delete`, `execution:view_results`, `execution:export`

### 4. User Role-to-Permission Mappings

**Admin User**:
- Realm roles: `admin`, `tenant-admin`
- Client roles: All permissions for all services

**Analyst User**:
- Realm roles: `analyst`
- Client roles: Create, read, update, upload, export for positions; manage assumptions; create and execute models

**Viewer User**:
- Realm roles: `viewer`
- Client roles: Read-only access to positions, assumptions, models, and execution results

## What to Do Now

### Option 1: Fresh Start (Recommended)
```bash
cd services/keycloak-auth-service

# Stop and remove old Keycloak
docker-compose down -v

# Start fresh with updated configuration
docker-compose up -d

# Wait 30 seconds for Keycloak to initialize
sleep 30

# Verify Keycloak is running
curl http://localhost:8180/admin
```

### Option 2: Keep Existing Data
If you want to keep your existing Keycloak data, you can manually assign the role in the admin console:
1. Go to `http://localhost:8180/admin`
2. Login with `admin` / `admin_password`
3. Navigate to **Clients** → **tenant-management-service**
4. Go to **Service Account Roles** tab
5. Click **Assign Role**
6. Select `tenant-admin`
7. Click **Assign**

## Verification

After restarting Keycloak, verify the setup:

```bash
# Get a token for tenant-management-service
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=tenant-management-service" \
  -d "client_secret=tenant-management-service-secret" \
  -d "grant_type=client_credentials" | jq -r '.access_token')

# Decode and check the token
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .

# You should see:
# "realm_access": {
#   "roles": ["tenant-admin"]
# }
```

## Testing the Tenant Creation Endpoint

Once verified, test the endpoint:

```bash
curl -X POST http://localhost:8080/api/tenants \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Test Tenant",
    "description": "Test tenant for verification"
  }'
```

You should get a 201 Created response instead of 403 Forbidden.

## Files Modified

- `services/keycloak-auth-service/scripts/realm-export.json` - Updated with service account role mappings and simplified configuration

## Notes

- The `realm-export.json` is automatically imported when Keycloak starts
- If you use Option 1 (fresh start), all data will be reset
- If you use Option 2 (manual assignment), your existing data is preserved
- The role name `tenant-admin` is automatically converted to `ROLE_TENANT-ADMIN` by Spring Security, which matches the `@PreAuthorize("hasRole('TENANT_ADMIN')")` check after the JwtAuthenticationConverter processes it


## Using Fine-Grained Permissions in Controllers

### Example: Position Service Controller

```java
@RestController
@RequestMapping("/api/positions")
@RequiredArgsConstructor
public class PositionController {

    @PostMapping
    @PreAuthorize("hasAuthority('position-service:position:create')")
    public ResponseEntity<PositionResponse> createPosition(@RequestBody PositionRequest request) {
        // Create position logic
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('position-service:position:read')")
    public ResponseEntity<PositionResponse> getPosition(@PathVariable String id) {
        // Get position logic
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('position-service:position:update')")
    public ResponseEntity<PositionResponse> updatePosition(@PathVariable String id, @RequestBody PositionRequest request) {
        // Update position logic
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('position-service:position:delete')")
    public ResponseEntity<Void> deletePosition(@PathVariable String id) {
        // Delete position logic
    }

    @PostMapping("/{id}/upload")
    @PreAuthorize("hasAuthority('position-service:position:upload')")
    public ResponseEntity<PositionResponse> uploadPositionFile(@PathVariable String id, @RequestParam MultipartFile file) {
        // Upload logic
    }

    @GetMapping("/{id}/export")
    @PreAuthorize("hasAuthority('position-service:position:export')")
    public ResponseEntity<byte[]> exportPosition(@PathVariable String id) {
        // Export logic
    }
}
```

### Permission Format

The permission format in tokens is: `{client-id}:{permission-name}`

For example:
- `position-service:position:create`
- `position-service:position:read`
- `assumption-service:assumption:manage`
- `model-management-service:model:execute`

### How Spring Security Processes Permissions

When a user logs in, their token includes client roles like:
```json
"resource_access": {
  "position-service": {
    "roles": ["position:create", "position:read", "position:update"]
  }
}
```

Spring Security converts these to authorities: `position-service:position:create`, etc.

Then `@PreAuthorize("hasAuthority('position-service:position:create')")` checks if the user has that authority.

## User Permissions Summary

### Admin User
- **Realm Roles**: admin, tenant-admin
- **Position Service**: All permissions (create, read, update, delete, upload, export, archive)
- **Assumption Service**: All permissions
- **Model Management**: All permissions
- **Model Execution**: All permissions

### Analyst User
- **Realm Roles**: analyst
- **Position Service**: create, read, update, upload, export
- **Assumption Service**: create, read, update, manage
- **Model Management**: create, read, update, execute, manage_versions
- **Model Execution**: create, read, view_results

### Viewer User
- **Realm Roles**: viewer
- **Position Service**: read, export
- **Assumption Service**: read
- **Model Management**: read
- **Model Execution**: read, view_results
