# Adding Permissions to Existing Services

This guide shows how to add permission-based authorization to an existing Spring Boot microservice.

## Overview

This is a step-by-step guide to migrate from simple role-based access control to fine-grained permission-based access control.

## Prerequisites

- Existing Spring Boot microservice
- Spring Security configured for OAuth2 resource server
- Keycloak realm with clients and roles set up

## Step 1: Add Dependencies

Update `pom.xml`:

```xml
<dependencies>
    <!-- Spring Security OAuth2 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
    </dependency>
    
    <!-- Spring AOP (for @Aspect) -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-aop</artifactId>
    </dependency>
    
    <!-- Lombok (optional, for @Slf4j) -->
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
</dependencies>
```

## Step 2: Create Permission Classes

### 2.1 Create PermissionExtractor

Create `src/main/java/com/yourcompany/service/security/PermissionExtractor.java`:

```java
package com.yourcompany.service.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class PermissionExtractor {
    
    public Set<String> extractPermissions(Jwt jwt, String serviceName) {
        try {
            Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
            
            if (resourceAccess == null) {
                return Collections.emptySet();
            }
            
            Map<String, Object> serviceAccess = 
                (Map<String, Object>) resourceAccess.get(serviceName);
            
            if (serviceAccess == null) {
                return Collections.emptySet();
            }
            
            List<String> roles = (List<String>) serviceAccess.get("roles");
            return new HashSet<>(roles != null ? roles : Collections.emptyList());
        } catch (Exception e) {
            log.error("Error extracting permissions", e);
            return Collections.emptySet();
        }
    }
    
    public Set<String> extractRealmRoles(Jwt jwt) {
        try {
            List<String> roles = jwt.getClaimAsList("roles");
            return new HashSet<>(roles != null ? roles : Collections.emptyList());
        } catch (Exception e) {
            log.error("Error extracting realm roles", e);
            return Collections.emptySet();
        }
    }
}
```

### 2.2 Create PermissionChecker

Create `src/main/java/com/yourcompany/service/security/PermissionChecker.java`:

```java
package com.yourcompany.service.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionChecker {
    
    private final PermissionExtractor permissionExtractor;
    
    public boolean hasPermission(String serviceName, String permission) {
        Jwt jwt = getCurrentJwt();
        if (jwt == null) return false;
        return hasPermission(jwt, serviceName, permission);
    }
    
    public boolean hasPermission(Jwt jwt, String serviceName, String permission) {
        Set<String> permissions = permissionExtractor.extractPermissions(jwt, serviceName);
        
        if (permissions.contains(permission)) {
            return true;
        }
        
        String resource = permission.split(":")[0];
        return permissions.contains(resource + ":*");
    }
    
    public boolean hasAnyPermission(String serviceName, String... permissions) {
        Jwt jwt = getCurrentJwt();
        if (jwt == null) return false;
        
        return Arrays.stream(permissions)
            .anyMatch(p -> hasPermission(jwt, serviceName, p));
    }
    
    public boolean hasAllPermissions(String serviceName, String... permissions) {
        Jwt jwt = getCurrentJwt();
        if (jwt == null) return false;
        
        return Arrays.stream(permissions)
            .allMatch(p -> hasPermission(jwt, serviceName, p));
    }
    
    public boolean hasRole(String role) {
        Jwt jwt = getCurrentJwt();
        if (jwt == null) return false;
        
        Set<String> roles = permissionExtractor.extractRealmRoles(jwt);
        return roles.contains(role);
    }
    
    private Jwt getCurrentJwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        if (!(auth.getPrincipal() instanceof Jwt)) return null;
        return (Jwt) auth.getPrincipal();
    }
}
```

### 2.3 Create RequirePermission Annotation

Create `src/main/java/com/yourcompany/service/security/RequirePermission.java`:

```java
package com.yourcompany.service.security;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {
    String value() default "";
    String[] anyOf() default {};
    String[] allOf() default {};
    String serviceName() default "your-service";
}
```

### 2.4 Create PermissionAspect

Create `src/main/java/com/yourcompany/service/aspect/PermissionAspect.java`:

```java
package com.yourcompany.service.aspect;

import com.yourcompany.service.security.PermissionChecker;
import com.yourcompany.service.security.RequirePermission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class PermissionAspect {
    
    private final PermissionChecker permissionChecker;
    
    @Around("@annotation(requirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, 
                                  RequirePermission requirePermission) throws Throwable {
        
        String serviceName = requirePermission.serviceName();
        
        if (!requirePermission.value().isEmpty()) {
            if (!permissionChecker.hasPermission(serviceName, requirePermission.value())) {
                throw new AccessDeniedException("Insufficient permissions");
            }
        }
        
        if (requirePermission.anyOf().length > 0) {
            if (!permissionChecker.hasAnyPermission(serviceName, requirePermission.anyOf())) {
                throw new AccessDeniedException("Insufficient permissions");
            }
        }
        
        if (requirePermission.allOf().length > 0) {
            if (!permissionChecker.hasAllPermissions(serviceName, requirePermission.allOf())) {
                throw new AccessDeniedException("Insufficient permissions");
            }
        }
        
        return joinPoint.proceed();
    }
}
```

## Step 3: Update Security Configuration

Update your `SecurityConfiguration.java`:

```java
package com.yourcompany.service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfiguration {
    
    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withJwkSetUri(
            "http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs"
        ).build();
    }
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeRequests()
                .antMatchers("/actuator/health").permitAll()
                .anyRequest().authenticated()
            .and()
                .oauth2ResourceServer()
                .jwt();
        
        http.sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS);
        
        return http.build();
    }
}
```

## Step 4: Update application.yml

Add OAuth2 configuration:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/risk-valuation
          jwk-set-uri: http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs

logging:
  level:
    com.yourcompany.service.security: DEBUG
    com.yourcompany.service.aspect: DEBUG
```

## Step 5: Add Permissions to Keycloak

### 5.1 Create Client Roles (Permissions)

In Keycloak admin console:

1. Go to **Clients** → Select your service client
2. Go to **Roles** tab
3. Click **Create Role** for each permission:
   - `resource:create`
   - `resource:read`
   - `resource:update`
   - `resource:delete`
   - etc.

### 5.2 Assign Permissions to Roles

1. Go to **Roles** → Select realm role (e.g., `analyst`)
2. Go to **Associated Roles** tab
3. Click **Add Associated Roles**
4. Select the permissions to add
5. Click **Add**

## Step 6: Update Controllers

### Before (Simple Role Check)

```java
@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    
    @PostMapping
    @PreAuthorize("hasRole('analyst')")
    public ResponseEntity<Resource> create(@RequestBody ResourceRequest request) {
        return ResponseEntity.ok(service.create(request));
    }
}
```

### After (Permission Check)

```java
@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    
    @PostMapping
    @RequirePermission("resource:create")
    public ResponseEntity<Resource> create(@RequestBody ResourceRequest request) {
        return ResponseEntity.ok(service.create(request));
    }
    
    @GetMapping("/{id}")
    @RequirePermission("resource:read")
    public ResponseEntity<Resource> get(@PathVariable String id) {
        return ResponseEntity.ok(service.getById(id));
    }
    
    @PutMapping("/{id}")
    @RequirePermission("resource:update")
    public ResponseEntity<Resource> update(@PathVariable String id,
                                          @RequestBody ResourceRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }
    
    @DeleteMapping("/{id}")
    @RequirePermission("resource:delete")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
```

## Step 7: Update Frontend (React)

### 7.1 Create usePermissions Hook

Create `src/hooks/usePermissions.ts`:

```typescript
import { useAuth } from './useAuth';

export const usePermissions = () => {
  const { token } = useAuth();
  
  const hasPermission = (serviceName: string, permission: string): boolean => {
    if (!token) return false;
    
    const resourceAccess = token.resource_access?.[serviceName];
    if (!resourceAccess) return false;
    
    const roles = resourceAccess.roles || [];
    
    if (roles.includes(permission)) return true;
    
    const resource = permission.split(':')[0];
    return roles.includes(`${resource}:*`);
  };
  
  const hasAnyPermission = (serviceName: string, ...permissions: string[]): boolean => {
    return permissions.some(p => hasPermission(serviceName, p));
  };
  
  const hasAllPermissions = (serviceName: string, ...permissions: string[]): boolean => {
    return permissions.every(p => hasPermission(serviceName, p));
  };
  
  return { hasPermission, hasAnyPermission, hasAllPermissions };
};
```

### 7.2 Update Components

```typescript
import { usePermissions } from './hooks/usePermissions';

export const ResourceList: React.FC = () => {
  const { hasPermission } = usePermissions();
  
  return (
    <div>
      {hasPermission('your-service', 'resource:create') && (
        <button onClick={createResource}>Create</button>
      )}
      
      {hasPermission('your-service', 'resource:update') && (
        <button onClick={editResource}>Edit</button>
      )}
      
      {hasPermission('your-service', 'resource:delete') && (
        <button onClick={deleteResource}>Delete</button>
      )}
    </div>
  );
};
```

## Step 8: Write Tests

Create `src/test/java/PermissionTests.java`:

```java
package com.yourcompany.service;

import com.yourcompany.service.security.PermissionChecker;
import com.yourcompany.service.security.PermissionExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class PermissionTests {
    
    @Autowired
    private PermissionExtractor permissionExtractor;
    
    @Autowired
    private PermissionChecker permissionChecker;
    
    @Test
    public void testExtractPermissions() {
        Jwt jwt = createMockJwt("resource:create", "resource:read");
        Set<String> permissions = permissionExtractor.extractPermissions(jwt, "your-service");
        
        assertEquals(2, permissions.size());
        assertTrue(permissions.contains("resource:create"));
    }
    
    @Test
    public void testHasPermission() {
        Jwt jwt = createMockJwt("resource:create");
        
        assertTrue(permissionChecker.hasPermission(jwt, "your-service", "resource:create"));
        assertFalse(permissionChecker.hasPermission(jwt, "your-service", "resource:delete"));
    }
    
    private Jwt createMockJwt(String... permissions) {
        Map<String, Object> resourceAccess = new HashMap<>();
        Map<String, Object> serviceAccess = new HashMap<>();
        serviceAccess.put("roles", Arrays.asList(permissions));
        resourceAccess.put("your-service", serviceAccess);
        
        Map<String, Object> claims = new HashMap<>();
        claims.put("resource_access", resourceAccess);
        
        return new Jwt("token", Instant.now(), Instant.now().plusSeconds(3600),
            Map.of("alg", "RS256"), claims);
    }
}
```

## Step 9: Verify Everything Works

### 9.1 Test with curl

```bash
# Get token
TOKEN=$(curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=your-service" \
  -d "client_secret=your-service-secret" \
  -d "grant_type=client_credentials" | jq -r '.access_token')

# Call endpoint with permission
curl -X POST http://localhost:8080/api/resources \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "test"}'
```

### 9.2 Test Permission Denial

```bash
# Create user without permission
# Call endpoint - should get 403 Forbidden
```

## Step 10: Document Permissions

Create a `PERMISSIONS.md` file in your service:

```markdown
# Your Service Permissions

## Available Permissions

- `resource:create` - Create new resources
- `resource:read` - View resources
- `resource:update` - Edit resources
- `resource:delete` - Delete resources

## Role Mappings

### Admin
- All permissions

### Analyst
- resource:create
- resource:read
- resource:update

### Viewer
- resource:read
```

## Checklist

- [ ] Add dependencies to pom.xml
- [ ] Create PermissionExtractor
- [ ] Create PermissionChecker
- [ ] Create RequirePermission annotation
- [ ] Create PermissionAspect
- [ ] Update SecurityConfiguration
- [ ] Update application.yml
- [ ] Create permissions in Keycloak
- [ ] Assign permissions to roles
- [ ] Update controllers with @RequirePermission
- [ ] Update frontend with usePermissions hook
- [ ] Write tests
- [ ] Test with curl
- [ ] Document permissions
- [ ] Deploy and verify

## Troubleshooting

### Permissions not appearing in token

1. Verify permissions are created in Keycloak
2. Verify permissions are assigned to role
3. Verify user is assigned the role
4. User must log out and log back in

### Permission check always fails

1. Verify permission name matches exactly
2. Check token includes `resource_access` claim
3. Verify service name is correct
4. Check logs for errors

## Next Steps

- Review `RBAC_AND_PERMISSIONS.md` for advanced patterns
- Review `PERMISSION_IMPLEMENTATION_EXAMPLE.md` for complete example
- Set up monitoring and auditing
- Document all permissions in permission registry
