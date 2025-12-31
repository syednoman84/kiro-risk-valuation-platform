# Permission Implementation Example

This document provides a complete, working example of how to implement permission-based authorization in a Spring Boot microservice.

## Project Structure

```
position-service/
├── src/main/java/com/riskvaluation/positionservice/
│   ├── security/
│   │   ├── PermissionExtractor.java
│   │   ├── PermissionChecker.java
│   │   └── RequirePermission.java
│   ├── aspect/
│   │   └── PermissionAspect.java
│   ├── config/
│   │   └── SecurityConfiguration.java
│   └── controller/
│       └── PositionController.java
└── src/test/java/
    └── PermissionTests.java
```

## Step 1: Create Permission Extractor

**File**: `security/PermissionExtractor.java`

```java
package com.riskvaluation.positionservice.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Extracts permissions from JWT token claims.
 * 
 * Permissions are stored in the resource_access claim:
 * {
 *   "resource_access": {
 *     "position-service": {
 *       "roles": ["position:create", "position:read", ...]
 *     }
 *   }
 * }
 */
@Slf4j
@Component
public class PermissionExtractor {
    
    /**
     * Extract all permissions for a specific service from the token.
     * 
     * @param jwt JWT token
     * @param serviceName Service name (e.g., "position-service")
     * @return Set of permissions (e.g., {"position:create", "position:read"})
     */
    public Set<String> extractPermissions(Jwt jwt, String serviceName) {
        try {
            Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
            
            if (resourceAccess == null) {
                log.debug("No resource_access claim found in token");
                return Collections.emptySet();
            }
            
            Map<String, Object> serviceAccess = 
                (Map<String, Object>) resourceAccess.get(serviceName);
            
            if (serviceAccess == null) {
                log.debug("No access for service {} in token", serviceName);
                return Collections.emptySet();
            }
            
            List<String> roles = (List<String>) serviceAccess.get("roles");
            
            if (roles == null) {
                return Collections.emptySet();
            }
            
            Set<String> permissions = new HashSet<>(roles);
            log.debug("Extracted {} permissions for service {}: {}", 
                permissions.size(), serviceName, permissions);
            
            return permissions;
        } catch (Exception e) {
            log.error("Error extracting permissions from token", e);
            return Collections.emptySet();
        }
    }
    
    /**
     * Extract all realm roles from the token.
     * 
     * @param jwt JWT token
     * @return Set of realm roles (e.g., {"admin", "analyst"})
     */
    public Set<String> extractRealmRoles(Jwt jwt) {
        try {
            List<String> roles = jwt.getClaimAsList("roles");
            return new HashSet<>(roles != null ? roles : Collections.emptyList());
        } catch (Exception e) {
            log.error("Error extracting realm roles from token", e);
            return Collections.emptySet();
        }
    }
    
    /**
     * Extract tenant ID from the token.
     * 
     * @param jwt JWT token
     * @return Tenant ID (e.g., "ABC")
     */
    public String extractTenantId(Jwt jwt) {
        try {
            String tenantId = jwt.getClaimAsString("tenant_id");
            if (tenantId == null) {
                log.warn("No tenant_id claim found in token");
            }
            return tenantId;
        } catch (Exception e) {
            log.error("Error extracting tenant_id from token", e);
            return null;
        }
    }
}
```

## Step 2: Create Permission Checker

**File**: `security/PermissionChecker.java`

```java
package com.riskvaluation.positionservice.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;

/**
 * Checks if a user has specific permissions.
 * 
 * Supports:
 * - Exact permission matching: "position:create"
 * - Wildcard matching: "position:*" grants all position permissions
 * - Multiple permission checks: hasAnyPermission, hasAllPermissions
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionChecker {
    
    private final PermissionExtractor permissionExtractor;
    
    /**
     * Check if current user has a specific permission.
     * 
     * @param serviceName Service name (e.g., "position-service")
     * @param permission Permission to check (e.g., "position:create")
     * @return true if user has permission, false otherwise
     */
    public boolean hasPermission(String serviceName, String permission) {
        Jwt jwt = getCurrentJwt();
        if (jwt == null) {
            return false;
        }
        
        return hasPermission(jwt, serviceName, permission);
    }
    
    /**
     * Check if a JWT token has a specific permission.
     * 
     * @param jwt JWT token
     * @param serviceName Service name
     * @param permission Permission to check
     * @return true if token has permission, false otherwise
     */
    public boolean hasPermission(Jwt jwt, String serviceName, String permission) {
        Set<String> permissions = permissionExtractor.extractPermissions(jwt, serviceName);
        
        // Check exact permission
        if (permissions.contains(permission)) {
            log.debug("User has permission: {}", permission);
            return true;
        }
        
        // Check wildcard permissions
        String resource = permission.split(":")[0];
        boolean hasWildcard = permissions.contains(resource + ":*");
        
        if (hasWildcard) {
            log.debug("User has wildcard permission: {}:*", resource);
        }
        
        return hasWildcard;
    }
    
    /**
     * Check if current user has ANY of the specified permissions.
     * 
     * @param serviceName Service name
     * @param permissions Permissions to check
     * @return true if user has at least one permission
     */
    public boolean hasAnyPermission(String serviceName, String... permissions) {
        Jwt jwt = getCurrentJwt();
        if (jwt == null) {
            return false;
        }
        
        return Arrays.stream(permissions)
            .anyMatch(p -> hasPermission(jwt, serviceName, p));
    }
    
    /**
     * Check if current user has ALL of the specified permissions.
     * 
     * @param serviceName Service name
     * @param permissions Permissions to check
     * @return true if user has all permissions
     */
    public boolean hasAllPermissions(String serviceName, String... permissions) {
        Jwt jwt = getCurrentJwt();
        if (jwt == null) {
            return false;
        }
        
        return Arrays.stream(permissions)
            .allMatch(p -> hasPermission(jwt, serviceName, p));
    }
    
    /**
     * Check if current user has a specific realm role.
     * 
     * @param role Role to check (e.g., "admin", "analyst")
     * @return true if user has role
     */
    public boolean hasRole(String role) {
        Jwt jwt = getCurrentJwt();
        if (jwt == null) {
            return false;
        }
        
        Set<String> roles = permissionExtractor.extractRealmRoles(jwt);
        return roles.contains(role);
    }
    
    /**
     * Check if current user has ANY of the specified roles.
     * 
     * @param roles Roles to check
     * @return true if user has at least one role
     */
    public boolean hasAnyRole(String... roles) {
        return Arrays.stream(roles).anyMatch(this::hasRole);
    }
    
    /**
     * Get current JWT from security context.
     * 
     * @return JWT token or null if not authenticated
     */
    private Jwt getCurrentJwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        
        if (auth == null || !auth.isAuthenticated()) {
            log.debug("User is not authenticated");
            return null;
        }
        
        if (!(auth.getPrincipal() instanceof Jwt)) {
            log.debug("Principal is not a JWT token");
            return null;
        }
        
        return (Jwt) auth.getPrincipal();
    }
}
```

## Step 3: Create Permission Annotation

**File**: `security/RequirePermission.java`

```java
package com.riskvaluation.positionservice.security;

import java.lang.annotation.*;

/**
 * Annotation to require specific permissions on a method.
 * 
 * Usage:
 * @RequirePermission("position:create")
 * public ResponseEntity<Position> createPosition(...) { }
 * 
 * @RequirePermission(anyOf = {"position:delete", "admin"})
 * public ResponseEntity<Void> deletePosition(...) { }
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {
    
    /**
     * Single permission required.
     * If specified, user must have this exact permission.
     */
    String value() default "";
    
    /**
     * Any of these permissions required.
     * If specified, user must have at least one of these permissions.
     */
    String[] anyOf() default {};
    
    /**
     * All of these permissions required.
     * If specified, user must have all of these permissions.
     */
    String[] allOf() default {};
    
    /**
     * Service name for permission check.
     * Defaults to "position-service".
     */
    String serviceName() default "position-service";
}
```

## Step 4: Create Permission Aspect

**File**: `aspect/PermissionAspect.java`

```java
package com.riskvaluation.positionservice.aspect;

import com.riskvaluation.positionservice.security.PermissionChecker;
import com.riskvaluation.positionservice.security.RequirePermission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Aspect that enforces permission checks on methods annotated with @RequirePermission.
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class PermissionAspect {
    
    private final PermissionChecker permissionChecker;
    
    /**
     * Check permissions before method execution.
     * 
     * @param joinPoint Method join point
     * @param requirePermission Permission annotation
     * @return Method result
     * @throws Throwable If method execution fails
     */
    @Around("@annotation(requirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, 
                                  RequirePermission requirePermission) throws Throwable {
        
        String serviceName = requirePermission.serviceName();
        
        // Check single permission
        if (!requirePermission.value().isEmpty()) {
            if (!permissionChecker.hasPermission(serviceName, requirePermission.value())) {
                log.warn("Access denied: user lacks permission '{}'", requirePermission.value());
                throw new AccessDeniedException(
                    "Access denied: insufficient permissions for '" + requirePermission.value() + "'");
            }
        }
        
        // Check any of permissions
        if (requirePermission.anyOf().length > 0) {
            if (!permissionChecker.hasAnyPermission(serviceName, requirePermission.anyOf())) {
                log.warn("Access denied: user lacks any of permissions {}", 
                    Arrays.toString(requirePermission.anyOf()));
                throw new AccessDeniedException(
                    "Access denied: insufficient permissions");
            }
        }
        
        // Check all of permissions
        if (requirePermission.allOf().length > 0) {
            if (!permissionChecker.hasAllPermissions(serviceName, requirePermission.allOf())) {
                log.warn("Access denied: user lacks all of permissions {}", 
                    Arrays.toString(requirePermission.allOf()));
                throw new AccessDeniedException(
                    "Access denied: insufficient permissions");
            }
        }
        
        log.debug("Permission check passed for method: {}", joinPoint.getSignature());
        return joinPoint.proceed();
    }
}
```

## Step 5: Update Security Configuration

**File**: `config/SecurityConfiguration.java`

```java
package com.riskvaluation.positionservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security configuration for OAuth2 resource server with permission checking.
 */
@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfiguration {
    
    /**
     * Configure JWT decoder to validate tokens from Keycloak.
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withJwkSetUri(
            "http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs"
        ).build();
    }
    
    /**
     * Configure HTTP security for OAuth2 resource server.
     */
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

## Step 6: Use Permissions in Controller

**File**: `controller/PositionController.java`

```java
package com.riskvaluation.positionservice.controller;

import com.riskvaluation.positionservice.security.RequirePermission;
import com.riskvaluation.positionservice.service.PositionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Position controller with permission-based authorization.
 */
@Slf4j
@RestController
@RequestMapping("/api/positions")
@RequiredArgsConstructor
public class PositionController {
    
    private final PositionService positionService;
    
    /**
     * Create a new position.
     * Requires: position:create permission
     */
    @PostMapping
    @RequirePermission("position:create")
    public ResponseEntity<Position> createPosition(@RequestBody PositionRequest request) {
        log.info("Creating new position");
        Position position = positionService.create(request);
        return ResponseEntity.ok(position);
    }
    
    /**
     * Get a position by ID.
     * Requires: position:read permission
     */
    @GetMapping("/{id}")
    @RequirePermission("position:read")
    public ResponseEntity<Position> getPosition(@PathVariable String id) {
        log.info("Fetching position: {}", id);
        Position position = positionService.getById(id);
        return ResponseEntity.ok(position);
    }
    
    /**
     * Update a position.
     * Requires: position:update permission
     */
    @PutMapping("/{id}")
    @RequirePermission("position:update")
    public ResponseEntity<Position> updatePosition(@PathVariable String id,
                                                   @RequestBody PositionRequest request) {
        log.info("Updating position: {}", id);
        Position position = positionService.update(id, request);
        return ResponseEntity.ok(position);
    }
    
    /**
     * Delete a position.
     * Requires: position:delete permission
     */
    @DeleteMapping("/{id}")
    @RequirePermission("position:delete")
    public ResponseEntity<Void> deletePosition(@PathVariable String id) {
        log.info("Deleting position: {}", id);
        positionService.delete(id);
        return ResponseEntity.noContent().build();
    }
    
    /**
     * Archive a position.
     * Requires: position:archive permission OR admin role
     */
    @PostMapping("/{id}/archive")
    @RequirePermission(anyOf = {"position:archive", "admin"})
    public ResponseEntity<Position> archivePosition(@PathVariable String id) {
        log.info("Archiving position: {}", id);
        Position position = positionService.archive(id);
        return ResponseEntity.ok(position);
    }
    
    /**
     * Export positions.
     * Requires: position:export AND position:read permissions
     */
    @GetMapping("/export")
    @RequirePermission(allOf = {"position:export", "position:read"})
    public ResponseEntity<byte[]> exportPositions() {
        log.info("Exporting positions");
        byte[] data = positionService.export();
        return ResponseEntity.ok()
            .header("Content-Disposition", "attachment; filename=positions.csv")
            .body(data);
    }
}
```

## Step 7: Write Tests

**File**: `src/test/java/PermissionTests.java`

```java
package com.riskvaluation.positionservice;

import com.riskvaluation.positionservice.security.PermissionChecker;
import com.riskvaluation.positionservice.security.PermissionExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class PermissionTests {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private PermissionExtractor permissionExtractor;
    
    @Autowired
    private PermissionChecker permissionChecker;
    
    /**
     * Test extracting permissions from JWT token.
     */
    @Test
    public void testExtractPermissions() {
        // Create a mock JWT token
        Jwt jwt = createMockJwt(
            "position:create",
            "position:read",
            "position:update"
        );
        
        // Extract permissions
        Set<String> permissions = permissionExtractor.extractPermissions(jwt, "position-service");
        
        // Verify
        assertEquals(3, permissions.size());
        assertTrue(permissions.contains("position:create"));
        assertTrue(permissions.contains("position:read"));
        assertTrue(permissions.contains("position:update"));
    }
    
    /**
     * Test permission checking with exact match.
     */
    @Test
    public void testHasPermissionExactMatch() {
        Jwt jwt = createMockJwt("position:create", "position:read");
        
        assertTrue(permissionChecker.hasPermission(jwt, "position-service", "position:create"));
        assertTrue(permissionChecker.hasPermission(jwt, "position-service", "position:read"));
        assertFalse(permissionChecker.hasPermission(jwt, "position-service", "position:delete"));
    }
    
    /**
     * Test permission checking with wildcard.
     */
    @Test
    public void testHasPermissionWildcard() {
        Jwt jwt = createMockJwt("position:*");
        
        assertTrue(permissionChecker.hasPermission(jwt, "position-service", "position:create"));
        assertTrue(permissionChecker.hasPermission(jwt, "position-service", "position:read"));
        assertTrue(permissionChecker.hasPermission(jwt, "position-service", "position:delete"));
    }
    
    /**
     * Test hasAnyPermission.
     */
    @Test
    public void testHasAnyPermission() {
        Jwt jwt = createMockJwt("position:create", "position:read");
        
        assertTrue(permissionChecker.hasAnyPermission(
            jwt, "position-service", 
            "position:create", "position:delete"
        ));
        
        assertFalse(permissionChecker.hasAnyPermission(
            jwt, "position-service",
            "position:delete", "position:archive"
        ));
    }
    
    /**
     * Test hasAllPermissions.
     */
    @Test
    public void testHasAllPermissions() {
        Jwt jwt = createMockJwt("position:create", "position:read", "position:update");
        
        assertTrue(permissionChecker.hasAllPermissions(
            jwt, "position-service",
            "position:create", "position:read"
        ));
        
        assertFalse(permissionChecker.hasAllPermissions(
            jwt, "position-service",
            "position:create", "position:delete"
        ));
    }
    
    /**
     * Helper method to create a mock JWT token.
     */
    private Jwt createMockJwt(String... permissions) {
        Map<String, Object> resourceAccess = new HashMap<>();
        Map<String, Object> serviceAccess = new HashMap<>();
        serviceAccess.put("roles", Arrays.asList(permissions));
        resourceAccess.put("position-service", serviceAccess);
        
        Map<String, Object> claims = new HashMap<>();
        claims.put("resource_access", resourceAccess);
        claims.put("tenant_id", "ABC");
        claims.put("roles", Arrays.asList("analyst"));
        
        return new Jwt(
            "token",
            Instant.now(),
            Instant.now().plusSeconds(3600),
            Map.of("alg", "RS256"),
            claims
        );
    }
}
```

## Configuration in application.yml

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
    com.riskvaluation.positionservice.security: DEBUG
    com.riskvaluation.positionservice.aspect: DEBUG
```

## Usage Summary

### In Controllers

```java
// Single permission
@RequirePermission("position:create")
public ResponseEntity<Position> createPosition(...) { }

// Any of permissions
@RequirePermission(anyOf = {"position:delete", "admin"})
public ResponseEntity<Void> deletePosition(...) { }

// All of permissions
@RequirePermission(allOf = {"position:export", "position:read"})
public ResponseEntity<byte[]> exportPositions() { }
```

### In Services

```java
@Service
public class PositionService {
    
    @Autowired
    private PermissionChecker permissionChecker;
    
    public void deletePosition(String id) {
        if (!permissionChecker.hasPermission("position-service", "position:delete")) {
            throw new AccessDeniedException("Cannot delete positions");
        }
        // ... delete logic
    }
}
```

### In Frontend (React)

```typescript
const { hasPermission } = usePermissions();

{hasPermission('position-service', 'position:create') && (
  <button onClick={createPosition}>Create Position</button>
)}
```

This implementation provides a flexible, scalable permission system that can be easily extended as your platform grows!
