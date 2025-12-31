# OAuth2 Resource Server Configuration Template

This directory contains a reusable template for setting up OAuth2 resource server authentication with Keycloak in Spring Boot microservices.

## Quick Start

1. **Copy template files** to your microservice's `src/main/java` directory
2. **Update package names** to match your service
3. **Implement TenantContextProvider** interface
4. **Configure application.yml** with Keycloak issuer URI
5. **Add Spring Security OAuth2 dependencies** to pom.xml
6. **Use @PreAuthorize annotations** to protect endpoints

See [TEMPLATE_USAGE_GUIDE.md](TEMPLATE_USAGE_GUIDE.md) for detailed instructions.

## Files

- **OAuth2ResourceServerConfiguration.java**: Main Spring Security configuration
- **JwtAuthenticationConverter.java**: JWT token to authentication conversion
- **TenantContextFilter.java**: X-TENANT-ID header handling
- **TenantContextProvider.java**: Tenant context interface
- **RoleBasedAccessControlFilter.java**: RBAC enforcement
- **TEMPLATE_USAGE_GUIDE.md**: Comprehensive usage guide
- **README.md**: This file

## Features

✅ JWT token validation against Keycloak's public key
✅ Tenant context extraction and propagation
✅ Role-based access control (RBAC)
✅ Consistent error handling
✅ Support for both user and service account tokens
✅ Thread-safe tenant context management
✅ Comprehensive logging and debugging

## Requirements Addressed

- Requirement 6.1: Standard Spring Security OAuth2 resource server configuration template
- Requirement 6.2: Automatic token validation from Keycloak
- Requirement 6.3: Automatic tenant context extraction and propagation
- Requirement 6.4: Consistent error handling for authentication failures

## Example Usage

### Protect an Endpoint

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
}
```

### Access Tenant Context

```java
@Service
@RequiredArgsConstructor
public class ModelService {

    private final TenantContextProvider tenantContextProvider;

    public List<Model> getAllModels() {
        String tenantId = tenantContextProvider.getTenantId();
        // Use tenantId to query tenant-specific data
    }
}
```

## Configuration

### application.yml

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/risk-valuation
          jwk-set-uri: http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs
```

### pom.xml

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

## Token Claims

Expected token claims from Keycloak:

```json
{
  "sub": "user-uuid",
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

- **admin**: Full platform access, user management
- **analyst**: Can create and run models
- **viewer**: Read-only access to results

## Error Responses

### 401 Unauthorized
```json
{
  "error": "Unauthorized",
  "message": "Invalid or missing OAuth2 token"
}
```

### 403 Forbidden
```json
{
  "error": "Forbidden",
  "message": "Insufficient permissions"
}
```

### 400 Bad Request
```json
{
  "error": "Bad Request",
  "message": "Tenant context required"
}
```

## Tenant ID Format

Tenant IDs must be exactly 3 uppercase letters (e.g., "ABC", "XYZ").

## Support

For detailed instructions, see [TEMPLATE_USAGE_GUIDE.md](TEMPLATE_USAGE_GUIDE.md).

For issues or questions, refer to:
- [Keycloak Documentation](https://www.keycloak.org/documentation)
- [Spring Security OAuth2 Resource Server](https://spring.io/projects/spring-security-oauth2-resource-server)
