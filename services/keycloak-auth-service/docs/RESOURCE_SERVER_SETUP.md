# OAuth2 Resource Server Setup Guide

## Overview

This guide explains how to configure a Spring Boot microservice as an OAuth2 Resource Server that validates tokens from Keycloak and enforces role-based access control (RBAC).

A Resource Server is a service that:
1. Validates OAuth2 tokens from Keycloak
2. Extracts claims (user ID, tenant ID, roles) from tokens
3. Enforces RBAC on protected endpoints
4. Propagates tenant context via X-TENANT-ID header

## Prerequisites

- Spring Boot 2.7+ or 3.0+
- Spring Security 5.7+ or 6.0+
- Spring Cloud 2021.0+ (for OAuth2 support)
- Keycloak running and accessible
- Realm and clients configured in Keycloak

## Step 1: Add Dependencies

Add the following dependencies to your `pom.xml`:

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

<!-- JWT support -->
<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-oauth2-jose</artifactId>
</dependency>

<!-- For JWT decoding -->
<dependency>
    <groupId>com.nimbusds</groupId>
    <artifactId>nimbus-jose-jwt</artifactId>
</dependency>
```

## Step 2: Configure Application Properties

Add the following to `application.yml`:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/risk-valuation
          jwk-set-uri: http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs

# Custom configuration
keycloak:
  realm: risk-valuation
  auth-server-url: http://localhost:8180
  resource: position-service  # Your service name
  tenant-header: X-TENANT-ID
```

For production, use environment variables:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${KEYCLOAK_ISSUER_URI:http://localhost:8180/realms/risk-valuation}
          jwk-set-uri: ${KEYCLOAK_JWK_SET_URI:http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs}

keycloak:
  realm: ${KEYCLOAK_REALM:risk-valuation}
  auth-server-url: ${KEYCLOAK_AUTH_SERVER_URL:http://localhost:8180}
  resource: ${KEYCLOAK_RESOURCE:position-service}
  tenant-header: ${TENANT_HEADER:X-TENANT-ID}
```

## Step 3: Create Security Configuration

Create `OAuth2ResourceServerConfiguration.java`:

```java
package com.riskvaluation.positionservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class OAuth2ResourceServerConfiguration {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .sessionManagement()
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            .and()
            .authorizeRequests()
                .antMatchers("/actuator/health").permitAll()
                .antMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .anyRequest().authenticated()
            .and()
            .oauth2ResourceServer()
                .jwt()
                    .jwtAuthenticationConverter(jwtAuthenticationConverter());
        
        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        return new JwtAuthenticationConverter();
    }
}
```

## Step 4: Create JWT Authentication Converter

Create `JwtAuthenticationConverter.java`:

```java
package com.riskvaluation.positionservice.config;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import java.util.*;
import java.util.stream.Collectors;

public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter = 
        new JwtGrantedAuthoritiesConverter();

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        return new JwtAuthenticationToken(jwt, authorities, jwt.getClaimAsString("preferred_username"));
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        Collection<GrantedAuthority> authorities = new ArrayList<>();

        // Extract realm roles
        List<String> realmRoles = jwt.getClaimAsStringList("roles");
        if (realmRoles != null) {
            authorities.addAll(
                realmRoles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                    .collect(Collectors.toList())
            );
        }

        // Extract client roles (permissions)
        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
        if (resourceAccess != null) {
            String clientId = jwt.getClaimAsString("aud");
            if (clientId != null) {
                Map<String, Object> clientRoles = (Map<String, Object>) resourceAccess.get(clientId);
                if (clientRoles != null) {
                    List<String> roles = (List<String>) clientRoles.get("roles");
                    if (roles != null) {
                        authorities.addAll(
                            roles.stream()
                                .map(SimpleGrantedAuthority::new)
                                .collect(Collectors.toList())
                        );
                    }
                }
            }
        }

        return authorities;
    }
}
```

## Step 5: Create Tenant Context Filter

Create `TenantContextFilter.java`:

```java
package com.riskvaluation.positionservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class TenantContextFilter extends OncePerRequestFilter {

    @Value("${keycloak.tenant-header:X-TENANT-ID}")
    private String tenantHeader;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                   FilterChain filterChain) throws ServletException, IOException {
        try {
            // Extract tenant ID from token
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof Jwt) {
                Jwt jwt = (Jwt) authentication.getPrincipal();
                String tenantId = jwt.getClaimAsString("tenant_id");
                
                if (tenantId != null) {
                    // Validate tenant ID format (3 letters)
                    if (!tenantId.matches("^[A-Z]{3}$")) {
                        response.sendError(HttpServletResponse.SC_BAD_REQUEST, 
                            "Invalid tenant ID format");
                        return;
                    }
                    
                    // Set tenant context
                    TenantContext.setTenantId(tenantId);
                    
                    // Add header for downstream services
                    request.setAttribute(tenantHeader, tenantId);
                }
            }
            
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}
```

## Step 6: Create Tenant Context Holder

Create `TenantContext.java`:

```java
package com.riskvaluation.positionservice.config;

public class TenantContext {
    private static final ThreadLocal<String> tenantId = new ThreadLocal<>();

    public static void setTenantId(String id) {
        tenantId.set(id);
    }

    public static String getTenantId() {
        return tenantId.get();
    }

    public static void clear() {
        tenantId.remove();
    }
}
```

## Step 7: Create RBAC Filter

Create `RoleBasedAccessControlFilter.java`:

```java
package com.riskvaluation.positionservice.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collection;

@Component
public class RoleBasedAccessControlFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                   FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication != null) {
            Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
            
            // Log authorization info for audit
            String username = authentication.getName();
            String path = request.getRequestURI();
            String method = request.getMethod();
            
            logger.debug("User: " + username + ", Method: " + method + ", Path: " + path + 
                        ", Authorities: " + authorities);
        }
        
        filterChain.doFilter(request, response);
    }
}
```

## Step 8: Protect Endpoints with @PreAuthorize

Use Spring Security annotations to protect endpoints:

```java
package com.riskvaluation.positionservice.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/positions")
public class PositionController {

    @GetMapping
    @PreAuthorize("hasAuthority('position:read')")
    public ResponseEntity<List<Position>> getAllPositions() {
        // Only users with position:read permission
        return ResponseEntity.ok(positionService.getAll());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('position:create')")
    public ResponseEntity<Position> createPosition(@RequestBody PositionRequest request) {
        // Only users with position:create permission
        return ResponseEntity.ok(positionService.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('position:read')")
    public ResponseEntity<Position> getPosition(@PathVariable String id) {
        return ResponseEntity.ok(positionService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('position:update')")
    public ResponseEntity<Position> updatePosition(@PathVariable String id, 
                                                   @RequestBody PositionRequest request) {
        return ResponseEntity.ok(positionService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('position:delete')")
    public ResponseEntity<Void> deletePosition(@PathVariable String id) {
        positionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
```

## Step 9: Handle Authorization Errors

Create `GlobalExceptionHandler.java`:

```java
package com.riskvaluation.positionservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        ErrorResponse error = new ErrorResponse(
            "FORBIDDEN",
            "You do not have permission to access this resource",
            HttpStatus.FORBIDDEN.value()
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(AuthenticationException ex) {
        ErrorResponse error = new ErrorResponse(
            "UNAUTHORIZED",
            "Authentication failed: " + ex.getMessage(),
            HttpStatus.UNAUTHORIZED.value()
        );
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        ErrorResponse error = new ErrorResponse(
            "INTERNAL_SERVER_ERROR",
            "An unexpected error occurred",
            HttpStatus.INTERNAL_SERVER_ERROR.value()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
```

Create `ErrorResponse.java`:

```java
package com.riskvaluation.positionservice.exception;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ErrorResponse {
    @JsonProperty("error")
    private String error;
    
    @JsonProperty("message")
    private String message;
    
    @JsonProperty("status")
    private int status;
}
```

## Step 10: Register Filters

Update `OAuth2ResourceServerConfiguration.java` to register filters:

```java
@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class OAuth2ResourceServerConfiguration {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, 
                                          TenantContextFilter tenantContextFilter,
                                          RoleBasedAccessControlFilter rbacFilter) throws Exception {
        http
            .sessionManagement()
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            .and()
            .authorizeRequests()
                .antMatchers("/actuator/health").permitAll()
                .antMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .anyRequest().authenticated()
            .and()
            .oauth2ResourceServer()
                .jwt()
                    .jwtAuthenticationConverter(jwtAuthenticationConverter())
            .and()
            .and()
            .addFilterBefore(tenantContextFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(rbacFilter, UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        return new JwtAuthenticationConverter();
    }
}
```

## Step 11: Test the Configuration

### Test with curl

**Get a token:**
```bash
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials"
```

**Call protected endpoint:**
```bash
TOKEN="<access_token>"
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC"
```

### Test with Unit Tests

```java
@SpringBootTest
@AutoConfigureMockMvc
public class PositionControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    public void testUnauthorizedAccess() throws Exception {
        mockMvc.perform(get("/api/positions"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "position:read")
    public void testAuthorizedAccess() throws Exception {
        mockMvc.perform(get("/api/positions"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "viewer")
    public void testInsufficientPermissions() throws Exception {
        mockMvc.perform(post("/api/positions")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
            .andExpect(status().isForbidden());
    }
}
```

## Step 12: Verify Configuration

Check that:
1. ✅ Keycloak is running and accessible
2. ✅ Realm and clients are configured
3. ✅ Service client has correct credentials
4. ✅ Dependencies are added to pom.xml
5. ✅ application.yml has correct Keycloak URLs
6. ✅ Security configuration is in place
7. ✅ Endpoints are protected with @PreAuthorize
8. ✅ Tenant context is extracted and set
9. ✅ Error handling is configured
10. ✅ Tests pass

## Troubleshooting

### Token validation fails

**Check:**
- Keycloak issuer URI is correct
- JWK set URI is correct
- Token is not expired
- Token signature is valid

**Solution:**
```bash
# Verify Keycloak is accessible
curl http://localhost:8180/realms/risk-valuation/.well-known/openid-configuration

# Check token claims
TOKEN="<access_token>"
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .
```

### Tenant context not set

**Check:**
- X-TENANT-ID header is present
- tenant_id claim is in token
- TenantContextFilter is registered

**Solution:**
```bash
# Verify token has tenant_id claim
TOKEN="<access_token>"
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .tenant_id
```

### Permission denied errors

**Check:**
- User has required role
- Role has required permission
- Permission name matches exactly
- Token includes permission

**Solution:**
```bash
# Verify token has permissions
TOKEN="<access_token>"
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .resource_access
```

## Next Steps

1. Add inter-service communication (see `inter-service-client` library)
2. Configure audit logging (see `AUDIT_LOGGING.md`)
3. Set up React frontend (see `REACT_INTEGRATION.md`)
4. Review RBAC implementation (see `RBAC_AND_PERMISSIONS.md`)

## References

- [Spring Security OAuth2 Resource Server](https://spring.io/projects/spring-security-oauth2-resource-server)
- [Keycloak Documentation](https://www.keycloak.org/documentation)
- [OAuth2 Specification](https://tools.ietf.org/html/rfc6749)
- [JWT Specification](https://tools.ietf.org/html/rfc7519)

</content>
