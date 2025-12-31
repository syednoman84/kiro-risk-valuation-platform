# OAuth2 Resource Server Configuration Template - Usage Guide

## Overview

This template provides a reusable pattern for setting up OAuth2 resource server authentication with Keycloak in Spring Boot microservices. It includes:

- JWT token validation against Keycloak's public key
- Tenant context extraction and propagation via X-TENANT-ID header
- Role-based access control (RBAC) enforcement
- Consistent error handling for authentication failures

## Requirements Addressed

- **Requirement 6.1**: Provides standard Spring Security OAuth2 resource server configuration template
- **Requirement 6.2**: Automatically validates tokens from Keycloak
- **Requirement 6.3**: Automatically extracts and propagates tenant context via X-TENANT-ID header
- **Requirement 6.4**: Provides consistent error handling for authentication failures across all services

## Components

### 1. OAuth2ResourceServerConfiguration.java

Main Spring Security configuration class that:
- Enables OAuth2 resource server with JWT validation
- Sets up stateless session management
- Configures tenant context extraction
- Enforces role-based access control
- Provides consistent error handling

### 2. JwtAuthenticationConverter.java

Converts JWT tokens to Spring Security authentication tokens:
- Extracts roles from token claims
- Converts roles to GrantedAuthority objects
- Preserves tenant ID and service name claims
- Handles both user and service account tokens

### 3. TenantContextFilter.java

Handles X-TENANT-ID header processing:
- Extracts tenant ID from OAuth2 token claims
- Validates tenant ID format (3-letter string)
- Adds X-TENANT-ID header to request
- Validates tenant ID consistency
- Stores tenant context in thread-local storage

### 4. TenantContextProvider.java

Interface for managing tenant context:
- Set/get tenant ID
- Check if tenant context is set
- Clear tenant context

### 5. RoleBasedAccessControlFilter.java

Enforces role-based access control:
- Extracts roles from authentication token
- Provides role checking utilities
- Logs authorization failures
- Supports single and multiple role requirements

## Step-by-Step Integration Guide

### Step 1: Add Dependencies to pom.xml

Add the following dependencies to your microservice's `pom.xml`:

```xml
<!-- Spring Security OAuth2 Resource Server -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>

<!-- Spring Security -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<!-- JWT Support -->
<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-oauth2-jose</artifactId>
</dependency>
```

### Step 2: Copy Template Files

Copy the following files to your microservice:

```
src/main/java/com/yourcompany/yourservice/config/
  └── OAuth2ResourceServerConfiguration.java

src/main/java/com/yourcompany/yourservice/security/
  ├── JwtAuthenticationConverter.java
  ├── TenantContextFilter.java
  ├── TenantContextProvider.java
  └── RoleBasedAccessControlFilter.java
```

### Step 3: Update Package Names

Update the package declarations in all copied files to match your service:

```java
// Change from:
package com.riskvaluation.oauth2template.config;

// To:
package com.yourcompany.yourservice.config;
```

### Step 4: Implement TenantContextProvider

Create an implementation of `TenantContextProvider` in your service:

```java
package com.yourcompany.yourservice.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TenantContext implements TenantContextProvider {

    private static final ThreadLocal<String> tenantIdHolder = new ThreadLocal<>();

    @Override
    public void setTenantId(String tenantId) {
        if (tenantId == null) {
            log.warn("Attempting to set null tenant ID");
            tenantIdHolder.remove();
        } else {
            tenantIdHolder.set(tenantId);
            log.debug("Tenant context set to: {}", tenantId);
        }
    }

    @Override
    public String getTenantId() {
        String tenantId = tenantIdHolder.get();
        if (tenantId == null) {
            log.warn("Tenant context is not set");
        }
        return tenantId;
    }

    @Override
    public boolean isSet() {
        return tenantIdHolder.get() != null;
    }

    @Override
    public void clearTenantId() {
        tenantIdHolder.remove();
        log.debug("Tenant context cleared");
    }
}
```

### Step 5: Configure application.yml

Add the following configuration to your `application.yml`:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/risk-valuation
          jwk-set-uri: http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs
```

For production, update the issuer URI to your Keycloak instance:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://keycloak.yourdomain.com/realms/risk-valuation
          jwk-set-uri: https://keycloak.yourdomain.com/realms/risk-valuation/protocol/openid-connect/certs
```

### Step 6: Enable Security Configuration

Ensure your main application class or a configuration class has the necessary annotations:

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

### Step 7: Use Role-Based Authorization

Use Spring Security annotations to protect endpoints:

```java
@RestController
@RequestMapping("/api/models")
public class ModelController {

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST', 'VIEWER')")
    public List<Model> getAllModels() {
        // Implementation
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public Model createModel(@RequestBody ModelRequest request) {
        // Implementation
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteModel(@PathVariable String id) {
        // Implementation
    }
}
```

### Step 8: Access Tenant Context in Services

Inject `TenantContextProvider` to access tenant context:

```java
@Service
@RequiredArgsConstructor
public class ModelService {

    private final TenantContextProvider tenantContextProvider;
    private final ModelRepository modelRepository;

    public List<Model> getAllModels() {
        String tenantId = tenantContextProvider.getTenantId();
        if (tenantId == null) {
            throw new IllegalStateException("Tenant context not set");
        }
        
        // Query models for the current tenant
        return modelRepository.findByTenantId(tenantId);
    }
}
```

## Configuration Options

### Keycloak Issuer URI

The issuer URI tells Spring Security where to validate tokens:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/risk-valuation
```

### Public Endpoints

By default, the following endpoints are public (no authentication required):

- `/api/health/**`
- `/api/actuator/**`
- `/health`
- `/info`

To add more public endpoints, modify the `isPublicEndpoint()` method in:
- `TenantContextFilter.java`
- `RoleBasedAccessControlFilter.java`

### Tenant ID Format

Tenant IDs must be exactly 3 uppercase letters (e.g., "ABC", "XYZ").

To change the format, modify the `TENANT_ID_PATTERN` in `TenantContextFilter.java`:

```java
private static final Pattern TENANT_ID_PATTERN = Pattern.compile("^[A-Z]{3}$");
```

### Role Prefix

Roles are prefixed with "ROLE_" for Spring Security compatibility.

To change the prefix, modify the `ROLE_PREFIX` in:
- `JwtAuthenticationConverter.java`
- `RoleBasedAccessControlFilter.java`

## Error Handling

The template provides consistent error responses:

### 401 Unauthorized

Returned when:
- Authorization header is missing
- Token is invalid or expired
- Token signature validation fails

Response:
```json
{
  "error": "Unauthorized",
  "message": "Invalid or missing OAuth2 token"
}
```

### 403 Forbidden

Returned when:
- User lacks required role
- Tenant ID mismatch

Response:
```json
{
  "error": "Forbidden",
  "message": "Insufficient permissions"
}
```

### 400 Bad Request

Returned when:
- Tenant context is missing
- Tenant ID format is invalid

Response:
```json
{
  "error": "Bad Request",
  "message": "Tenant context required"
}
```

## Testing

### Unit Testing

Test the configuration with Spring Security test utilities:

```java
@SpringBootTest
@AutoConfigureMockMvc
public class OAuth2ResourceServerConfigurationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    public void testPublicEndpointNoAuth() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }

    @Test
    public void testProtectedEndpointNoAuth() throws Exception {
        mockMvc.perform(get("/api/models"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    public void testProtectedEndpointWithAuth() throws Exception {
        mockMvc.perform(get("/api/models"))
                .andExpect(status().isOk());
    }
}
```

### Integration Testing

Test with actual Keycloak tokens:

```java
@SpringBootTest
@AutoConfigureMockMvc
public class OAuth2IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    public void testWithValidToken() throws Exception {
        String token = obtainValidTokenFromKeycloak();
        
        mockMvc.perform(get("/api/models")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    public void testWithExpiredToken() throws Exception {
        String expiredToken = obtainExpiredTokenFromKeycloak();
        
        mockMvc.perform(get("/api/models")
                .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }
}
```

## Troubleshooting

### Issue: "Invalid issuer-uri"

**Solution**: Ensure Keycloak is running and the issuer URI is correct:

```bash
curl http://localhost:8180/realms/risk-valuation/.well-known/openid-configuration
```

### Issue: "Token validation failed"

**Solution**: Verify the token is issued by the correct Keycloak realm and hasn't expired:

```bash
# Decode the token (use jwt.io or similar)
# Check the "iss" claim matches your issuer-uri
# Check the "exp" claim is in the future
```

### Issue: "Tenant context not set"

**Solution**: Ensure the token includes the "tenant_id" claim:

```bash
# Decode the token and verify it contains:
{
  "tenant_id": "ABC",
  "roles": ["analyst"],
  ...
}
```

### Issue: "403 Forbidden - Insufficient permissions"

**Solution**: Verify the user has the required role:

```bash
# Decode the token and check the "roles" array
# Ensure the role matches the @PreAuthorize requirement
```

## Migration from Custom JWT Implementation

If you're migrating from a custom JWT implementation:

1. **Remove custom JWT filter**: Delete your custom `JwtAuthenticationFilter`
2. **Remove custom JWT provider**: Delete your custom `JwtTokenProvider`
3. **Update configuration**: Replace with `OAuth2ResourceServerConfiguration`
4. **Update dependencies**: Add Spring Security OAuth2 dependencies
5. **Update application.yml**: Add OAuth2 resource server configuration
6. **Test thoroughly**: Ensure all endpoints work with new configuration

## Support

For issues or questions:

1. Check the troubleshooting section above
2. Review the Keycloak documentation: https://www.keycloak.org/documentation
3. Review Spring Security OAuth2 documentation: https://spring.io/projects/spring-security-oauth2-resource-server
4. Check the requirements document for detailed specifications

## References

- [Keycloak Documentation](https://www.keycloak.org/documentation)
- [Spring Security OAuth2 Resource Server](https://spring.io/projects/spring-security-oauth2-resource-server)
- [Spring Security Method Security](https://spring.io/guides/topicals/spring-security-architecture)
- [JWT Best Practices](https://tools.ietf.org/html/rfc8725)
