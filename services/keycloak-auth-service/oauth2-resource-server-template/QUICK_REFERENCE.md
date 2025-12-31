# OAuth2 Resource Server Template - Quick Reference

## 5-Minute Setup

### 1. Add Dependencies
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-oauth2-jose</artifactId>
</dependency>
```

### 2. Configure application.yml
```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/risk-valuation
```

### 3. Copy Template Files
- `OAuth2ResourceServerConfiguration.java` → `config/`
- `JwtAuthenticationConverter.java` → `security/`
- `TenantContextFilter.java` → `security/`
- `TenantContextProvider.java` → `security/`
- `RoleBasedAccessControlFilter.java` → `security/`

### 4. Implement TenantContextProvider
```java
@Component
public class TenantContext implements TenantContextProvider {
    private static final ThreadLocal<String> tenantIdHolder = new ThreadLocal<>();
    
    @Override
    public void setTenantId(String tenantId) {
        tenantIdHolder.set(tenantId);
    }
    
    @Override
    public String getTenantId() {
        return tenantIdHolder.get();
    }
    
    @Override
    public void clearTenantId() {
        tenantIdHolder.remove();
    }
    
    @Override
    public boolean isSet() {
        return tenantIdHolder.get() != null;
    }
}
```

### 5. Update Package Names
Replace `com.riskvaluation.oauth2template` with your package name in all files.

### 6. Enable Security
```java
@SpringBootApplication
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class YourServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(YourServiceApplication.class, args);
    }
}
```

## Common Patterns

### Protect Endpoint with Role
```java
@GetMapping
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<?> getAdminData() {
    // Only admins can access
}
```

### Allow Multiple Roles
```java
@PostMapping
@PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
public ResponseEntity<?> createModel() {
    // Admins and analysts can access
}
```

### Access Tenant Context
```java
@Service
@RequiredArgsConstructor
public class MyService {
    private final TenantContextProvider tenantContextProvider;
    
    public void doSomething() {
        String tenantId = tenantContextProvider.getTenantId();
        // Use tenantId for tenant-specific operations
    }
}
```

### Check Role Programmatically
```java
@Service
@RequiredArgsConstructor
public class MyService {
    private final RoleBasedAccessControlFilter rbacFilter;
    
    public void doSomething() {
        if (rbacFilter.hasRole("ADMIN")) {
            // Admin-specific logic
        }
    }
}
```

## Token Claims

Expected claims in Keycloak token:

```json
{
  "sub": "user-id",
  "preferred_username": "john.doe",
  "email": "john@example.com",
  "tenant_id": "ABC",
  "roles": ["analyst", "viewer"],
  "iat": 1234567890,
  "exp": 1234571490,
  "iss": "http://localhost:8180/realms/risk-valuation"
}
```

## Supported Roles

- `admin` - Full platform access
- `analyst` - Can create and run models
- `viewer` - Read-only access

## Error Responses

| Status | Error | Message |
|--------|-------|---------|
| 401 | Unauthorized | Invalid or missing OAuth2 token |
| 403 | Forbidden | Insufficient permissions |
| 400 | Bad Request | Tenant context required |

## Public Endpoints (No Auth Required)

- `/api/health/**`
- `/api/actuator/**`
- `/health`
- `/info`

## Tenant ID Format

- Exactly 3 uppercase letters
- Examples: `ABC`, `XYZ`, `DEF`
- Invalid: `ab`, `ABCD`, `123`

## Testing

### With Mock User
```java
@Test
@WithMockUser(roles = "ANALYST")
public void testWithAnalystRole() throws Exception {
    mockMvc.perform(get("/api/models"))
            .andExpect(status().isOk());
}
```

### Without Authentication
```java
@Test
public void testWithoutAuth() throws Exception {
    mockMvc.perform(get("/api/models"))
            .andExpect(status().isUnauthorized());
}
```

## Troubleshooting

### "Invalid issuer-uri"
Check Keycloak is running:
```bash
curl http://localhost:8180/realms/risk-valuation/.well-known/openid-configuration
```

### "Token validation failed"
Verify token claims:
```bash
# Decode token at jwt.io
# Check "iss" matches issuer-uri
# Check "exp" is in the future
```

### "Tenant context not set"
Ensure token includes "tenant_id" claim:
```bash
# Decode token and verify:
{
  "tenant_id": "ABC",
  ...
}
```

### "403 Forbidden"
Check user has required role:
```bash
# Decode token and verify "roles" array
# Ensure role matches @PreAuthorize requirement
```

## Files

| File | Purpose |
|------|---------|
| `OAuth2ResourceServerConfiguration.java` | Main security configuration |
| `JwtAuthenticationConverter.java` | JWT to authentication conversion |
| `TenantContextFilter.java` | Tenant context extraction |
| `TenantContextProvider.java` | Tenant context interface |
| `RoleBasedAccessControlFilter.java` | RBAC enforcement |
| `README.md` | Quick start guide |
| `TEMPLATE_USAGE_GUIDE.md` | Comprehensive guide |
| `EXAMPLE_IMPLEMENTATION.md` | Complete example |
| `QUICK_REFERENCE.md` | This file |

## Next Steps

1. ✅ Copy template files
2. ✅ Update package names
3. ✅ Implement TenantContextProvider
4. ✅ Configure application.yml
5. ✅ Add dependencies
6. ✅ Enable security
7. ✅ Protect endpoints with @PreAuthorize
8. ✅ Test with Keycloak tokens
9. ✅ Deploy to production

## Support

- See `TEMPLATE_USAGE_GUIDE.md` for detailed instructions
- See `EXAMPLE_IMPLEMENTATION.md` for complete example
- See `README.md` for overview

## Key Points

✅ Automatic token validation
✅ Tenant context extraction
✅ Role-based access control
✅ Consistent error handling
✅ Thread-safe operations
✅ Production-ready
✅ Well-documented
✅ Easy to integrate
