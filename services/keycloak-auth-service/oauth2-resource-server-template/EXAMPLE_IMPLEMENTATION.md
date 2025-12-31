# OAuth2 Resource Server Template - Example Implementation

This document shows a complete example of implementing the OAuth2 Resource Server template in a new microservice.

## Example: Assumption Management Service

Let's assume we're adding OAuth2 authentication to a new "Assumption Management Service".

### Step 1: Project Structure

```
assumption-management-service/
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/com/riskvaluation/assumptionservice/
│   │   │   ├── AssumptionManagementServiceApplication.java
│   │   │   ├── config/
│   │   │   │   └── OAuth2ResourceServerConfiguration.java
│   │   │   ├── controller/
│   │   │   │   └── AssumptionController.java
│   │   │   ├── service/
│   │   │   │   └── AssumptionService.java
│   │   │   └── security/
│   │   │       ├── JwtAuthenticationConverter.java
│   │   │       ├── TenantContext.java
│   │   │       ├── TenantContextFilter.java
│   │   │       ├── TenantContextProvider.java
│   │   │       └── RoleBasedAccessControlFilter.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/
│       └── java/com/riskvaluation/assumptionservice/
│           └── OAuth2ResourceServerConfigurationTest.java
```

### Step 2: Update pom.xml

Add the following dependencies:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.riskvaluation</groupId>
    <artifactId>assumption-management-service</artifactId>
    <version>1.0.0</version>
    <packaging>jar</packaging>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.0</version>
        <relativePath/>
    </parent>

    <properties>
        <java.version>17</java.version>
    </properties>

    <dependencies>
        <!-- Spring Boot Starters -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>

        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>

        <!-- Spring Security OAuth2 Resource Server -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
        </dependency>

        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-oauth2-jose</artifactId>
        </dependency>

        <!-- Database -->
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <version>42.7.1</version>
            <scope>runtime</scope>
        </dependency>

        <!-- Lombok -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>

        <!-- Testing -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>

        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### Step 3: Copy Template Files

Copy the following files from the template directory:

1. `OAuth2ResourceServerConfiguration.java` → `src/main/java/com/riskvaluation/assumptionservice/config/`
2. `JwtAuthenticationConverter.java` → `src/main/java/com/riskvaluation/assumptionservice/security/`
3. `TenantContextFilter.java` → `src/main/java/com/riskvaluation/assumptionservice/security/`
4. `TenantContextProvider.java` → `src/main/java/com/riskvaluation/assumptionservice/security/`
5. `RoleBasedAccessControlFilter.java` → `src/main/java/com/riskvaluation/assumptionservice/security/`

### Step 4: Update Package Names

In each copied file, update the package declaration:

```java
// OAuth2ResourceServerConfiguration.java
package com.riskvaluation.assumptionservice.config;

// JwtAuthenticationConverter.java
package com.riskvaluation.assumptionservice.security;

// TenantContextFilter.java
package com.riskvaluation.assumptionservice.security;

// TenantContextProvider.java
package com.riskvaluation.assumptionservice.security;

// RoleBasedAccessControlFilter.java
package com.riskvaluation.assumptionservice.security;
```

### Step 5: Implement TenantContextProvider

Create `src/main/java/com/riskvaluation/assumptionservice/security/TenantContext.java`:

```java
package com.riskvaluation.assumptionservice.security;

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

### Step 6: Configure application.yml

Create `src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: assumption-management-service
  
  datasource:
    url: jdbc:postgresql://localhost:5432/assumption_db
    username: postgres
    password: postgres
    driver-class-name: org.postgresql.Driver
  
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
  
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/risk-valuation
          jwk-set-uri: http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs

server:
  port: 8081
  servlet:
    context-path: /
```

### Step 7: Create Main Application Class

Create `src/main/java/com/riskvaluation/assumptionservice/AssumptionManagementServiceApplication.java`:

```java
package com.riskvaluation.assumptionservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

@SpringBootApplication
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class AssumptionManagementServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AssumptionManagementServiceApplication.class, args);
    }
}
```

### Step 8: Create Service with Tenant Context

Create `src/main/java/com/riskvaluation/assumptionservice/service/AssumptionService.java`:

```java
package com.riskvaluation.assumptionservice.service;

import com.riskvaluation.assumptionservice.security.TenantContextProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssumptionService {

    private final TenantContextProvider tenantContextProvider;

    public void createAssumption(String name, String description) {
        String tenantId = tenantContextProvider.getTenantId();
        
        if (tenantId == null) {
            throw new IllegalStateException("Tenant context not set");
        }
        
        log.info("Creating assumption '{}' for tenant '{}'", name, tenantId);
        
        // Implementation: Save assumption to database with tenant_id
    }

    public void getAssumptions() {
        String tenantId = tenantContextProvider.getTenantId();
        
        if (tenantId == null) {
            throw new IllegalStateException("Tenant context not set");
        }
        
        log.info("Fetching assumptions for tenant '{}'", tenantId);
        
        // Implementation: Query assumptions for tenant_id
    }
}
```

### Step 9: Create Protected Controller

Create `src/main/java/com/riskvaluation/assumptionservice/controller/AssumptionController.java`:

```java
package com.riskvaluation.assumptionservice.controller;

import com.riskvaluation.assumptionservice.service.AssumptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assumptions")
@RequiredArgsConstructor
public class AssumptionController {

    private final AssumptionService assumptionService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST', 'VIEWER')")
    public ResponseEntity<?> getAssumptions() {
        assumptionService.getAssumptions();
        return ResponseEntity.ok().build();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public ResponseEntity<?> createAssumption(
            @RequestParam String name,
            @RequestParam String description) {
        assumptionService.createAssumption(name, description);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteAssumption(@PathVariable String id) {
        // Implementation
        return ResponseEntity.ok().build();
    }
}
```

### Step 10: Create Tests

Create `src/test/java/com/riskvaluation/assumptionservice/OAuth2ResourceServerConfigurationTest.java`:

```java
package com.riskvaluation.assumptionservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
        mockMvc.perform(get("/api/assumptions"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    public void testProtectedEndpointWithViewerRole() throws Exception {
        mockMvc.perform(get("/api/assumptions"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    public void testAdminEndpointWithViewerRole() throws Exception {
        mockMvc.perform(delete("/api/assumptions/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    public void testAdminEndpointWithAdminRole() throws Exception {
        mockMvc.perform(delete("/api/assumptions/1"))
                .andExpect(status().isOk());
    }
}
```

### Step 11: Run the Service

```bash
cd assumption-management-service
mvn clean install
mvn spring-boot:run
```

### Step 12: Test with Keycloak Token

```bash
# Get a token from Keycloak
TOKEN=$(curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=assumption-service" \
  -d "client_secret=your-client-secret" \
  -d "grant_type=client_credentials" | jq -r '.access_token')

# Call protected endpoint
curl -H "Authorization: Bearer $TOKEN" \
  http://localhost:8081/api/assumptions
```

## Summary

By following these steps, you've successfully:

1. ✅ Set up OAuth2 resource server authentication
2. ✅ Configured JWT token validation with Keycloak
3. ✅ Implemented tenant context extraction and propagation
4. ✅ Enabled role-based access control
5. ✅ Created protected endpoints
6. ✅ Added comprehensive tests

The service is now ready to:
- Validate OAuth2 tokens from Keycloak
- Extract and propagate tenant context
- Enforce role-based access control
- Handle authentication and authorization errors consistently

## Next Steps

1. Deploy the service to your environment
2. Register the service as a client in Keycloak
3. Create users and assign roles in Keycloak
4. Test inter-service communication with service accounts
5. Monitor logs for authentication and authorization events
