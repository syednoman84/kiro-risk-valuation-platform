# Audit Logging Guide

## Overview

This guide explains how to implement and use audit logging in the Risk Valuation Platform. Audit logging tracks all authentication events, authorization decisions, and sensitive operations for compliance and debugging purposes.

## Architecture

### Audit Logging Components

```
┌─────────────────────────────────────────────────────────────┐
│                    Microservices                            │
│  - Position Service                                         │
│  - Assumption Service                                       │
│  - Model Management Service                                 │
│  - Model Execution Service                                  │
└────────────────────────┬────────────────────────────────────┘
                         │
                    Log Events
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│              Audit Logging Service                          │
│  - Receives audit events                                    │
│  - Stores in database                                       │
│  - Provides query API                                       │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│                  PostgreSQL Database                        │
│  - audit_logs table                                         │
│  - Indexed by user_id, tenant_id, timestamp                │
└─────────────────────────────────────────────────────────────┘
```

## Audit Event Types

### Authentication Events

| Event | Description | Triggered When |
|-------|-------------|-----------------|
| LOGIN | User logs in | User successfully authenticates |
| LOGOUT | User logs out | User initiates logout |
| LOGIN_FAILED | Login attempt failed | Invalid credentials |
| TOKEN_REFRESH | Token refreshed | Access token refreshed |
| TOKEN_EXPIRED | Token expired | Access token expires |

### Authorization Events

| Event | Description | Triggered When |
|-------|-------------|-----------------|
| PERMISSION_GRANTED | Permission granted | User has required permission |
| PERMISSION_DENIED | Permission denied | User lacks required permission |
| ROLE_ASSIGNED | Role assigned to user | Admin assigns role to user |
| ROLE_REVOKED | Role revoked from user | Admin revokes role from user |

### User Management Events

| Event | Description | Triggered When |
|-------|-------------|-----------------|
| USER_CREATED | User created | New user account created |
| USER_UPDATED | User updated | User account modified |
| USER_DELETED | User deleted | User account deleted |
| USER_ENABLED | User enabled | User account enabled |
| USER_DISABLED | User disabled | User account disabled |
| PASSWORD_CHANGED | Password changed | User changes password |

### Data Operation Events

| Event | Description | Triggered When |
|-------|-------------|-----------------|
| DATA_CREATED | Data created | New data record created |
| DATA_READ | Data read | Data record accessed |
| DATA_UPDATED | Data updated | Data record modified |
| DATA_DELETED | Data deleted | Data record deleted |
| DATA_EXPORTED | Data exported | Data exported to file |

## Audit Log Schema

### Database Table

```sql
CREATE TABLE audit_logs (
  id UUID PRIMARY KEY,
  tenant_id VARCHAR(3) NOT NULL,
  user_id UUID NOT NULL,
  username VARCHAR(255),
  email VARCHAR(255),
  event_type VARCHAR(50) NOT NULL,
  resource_type VARCHAR(50),
  resource_id VARCHAR(255),
  action VARCHAR(50),
  status VARCHAR(20),
  details JSONB,
  ip_address VARCHAR(45),
  user_agent TEXT,
  timestamp TIMESTAMP NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  
  CONSTRAINT fk_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id),
  INDEX idx_tenant_id (tenant_id),
  INDEX idx_user_id (user_id),
  INDEX idx_timestamp (timestamp),
  INDEX idx_event_type (event_type)
);
```

### Audit Log Fields

| Field | Type | Description |
|-------|------|-------------|
| id | UUID | Unique audit log ID |
| tenant_id | VARCHAR(3) | Tenant identifier |
| user_id | UUID | User who performed action |
| username | VARCHAR(255) | Username |
| email | VARCHAR(255) | User email |
| event_type | VARCHAR(50) | Type of event (LOGIN, LOGOUT, etc.) |
| resource_type | VARCHAR(50) | Type of resource (Position, Model, etc.) |
| resource_id | VARCHAR(255) | ID of resource affected |
| action | VARCHAR(50) | Action performed (CREATE, READ, UPDATE, DELETE) |
| status | VARCHAR(20) | Status (SUCCESS, FAILURE) |
| details | JSONB | Additional details as JSON |
| ip_address | VARCHAR(45) | Client IP address |
| user_agent | TEXT | Client user agent |
| timestamp | TIMESTAMP | When event occurred |
| created_at | TIMESTAMP | When log was created |

## Implementing Audit Logging

### Step 1: Create Audit Event Class

```java
package com.riskvaluation.auditlogging.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditEvent {
    private UUID id;
    private String tenantId;
    private UUID userId;
    private String username;
    private String email;
    private String eventType;
    private String resourceType;
    private String resourceId;
    private String action;
    private String status;
    private Map<String, Object> details;
    private String ipAddress;
    private String userAgent;
    private LocalDateTime timestamp;
}
```

### Step 2: Create Audit Logging Service

```java
package com.riskvaluation.auditlogging.service;

import com.riskvaluation.auditlogging.entity.AuditEvent;
import com.riskvaluation.auditlogging.entity.AuditLog;
import com.riskvaluation.auditlogging.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditLoggingService {
    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void logEvent(AuditEvent event) {
        AuditLog auditLog = AuditLog.builder()
            .id(UUID.randomUUID())
            .tenantId(event.getTenantId())
            .userId(event.getUserId())
            .username(event.getUsername())
            .email(event.getEmail())
            .eventType(event.getEventType())
            .resourceType(event.getResourceType())
            .resourceId(event.getResourceId())
            .action(event.getAction())
            .status(event.getStatus())
            .details(event.getDetails())
            .ipAddress(event.getIpAddress())
            .userAgent(event.getUserAgent())
            .timestamp(event.getTimestamp() != null ? event.getTimestamp() : LocalDateTime.now())
            .build();

        auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getAuditLogs(String tenantId, UUID userId, String eventType, 
                                       LocalDateTime startDate, LocalDateTime endDate) {
        return auditLogRepository.findByTenantIdAndUserIdAndEventTypeAndTimestampBetween(
            tenantId, userId, eventType, startDate, endDate
        );
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getAuditLogsByTenant(String tenantId, LocalDateTime startDate, 
                                               LocalDateTime endDate) {
        return auditLogRepository.findByTenantIdAndTimestampBetween(tenantId, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getAuditLogsByUser(UUID userId, LocalDateTime startDate, 
                                             LocalDateTime endDate) {
        return auditLogRepository.findByUserIdAndTimestampBetween(userId, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getAuditLogsByEventType(String eventType, LocalDateTime startDate, 
                                                  LocalDateTime endDate) {
        return auditLogRepository.findByEventTypeAndTimestampBetween(eventType, startDate, endDate);
    }
}
```

### Step 3: Create Audit Logging Aspect

```java
package com.riskvaluation.auditlogging.aspect;

import com.riskvaluation.auditlogging.entity.AuditEvent;
import com.riskvaluation.auditlogging.service.AuditLoggingService;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Aspect
@Component
@RequiredArgsConstructor
public class AuditLoggingAspect {
    private final AuditLoggingService auditLoggingService;

    @Around("@annotation(com.riskvaluation.auditlogging.annotation.Auditable)")
    public Object auditMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();

        // Extract user info from JWT
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UUID userId = null;
        String username = null;
        String email = null;
        String tenantId = null;

        if (authentication != null && authentication.getPrincipal() instanceof Jwt) {
            Jwt jwt = (Jwt) authentication.getPrincipal();
            userId = UUID.fromString(jwt.getClaimAsString("sub"));
            username = jwt.getClaimAsString("preferred_username");
            email = jwt.getClaimAsString("email");
            tenantId = jwt.getClaimAsString("tenant_id");
        }

        // Get request info
        String ipAddress = getClientIpAddress();
        String userAgent = getUserAgent();

        try {
            Object result = joinPoint.proceed();

            // Log successful operation
            AuditEvent event = AuditEvent.builder()
                .tenantId(tenantId)
                .userId(userId)
                .username(username)
                .email(email)
                .eventType("OPERATION")
                .resourceType(className)
                .action(methodName)
                .status("SUCCESS")
                .details(createDetails(joinPoint, result))
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .timestamp(LocalDateTime.now())
                .build();

            auditLoggingService.logEvent(event);
            return result;
        } catch (Exception ex) {
            // Log failed operation
            AuditEvent event = AuditEvent.builder()
                .tenantId(tenantId)
                .userId(userId)
                .username(username)
                .email(email)
                .eventType("OPERATION")
                .resourceType(className)
                .action(methodName)
                .status("FAILURE")
                .details(createErrorDetails(joinPoint, ex))
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .timestamp(LocalDateTime.now())
                .build();

            auditLoggingService.logEvent(event);
            throw ex;
        }
    }

    private Map<String, Object> createDetails(ProceedingJoinPoint joinPoint, Object result) {
        Map<String, Object> details = new HashMap<>();
        details.put("method", joinPoint.getSignature().getName());
        details.put("args", joinPoint.getArgs());
        details.put("result", result);
        return details;
    }

    private Map<String, Object> createErrorDetails(ProceedingJoinPoint joinPoint, Exception ex) {
        Map<String, Object> details = new HashMap<>();
        details.put("method", joinPoint.getSignature().getName());
        details.put("args", joinPoint.getArgs());
        details.put("error", ex.getMessage());
        details.put("errorType", ex.getClass().getSimpleName());
        return details;
    }

    private String getClientIpAddress() {
        ServletRequestAttributes attributes = 
            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }

        HttpServletRequest request = attributes.getRequest();
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0];
        }
        return request.getRemoteAddr();
    }

    private String getUserAgent() {
        ServletRequestAttributes attributes = 
            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }

        HttpServletRequest request = attributes.getRequest();
        return request.getHeader("User-Agent");
    }
}
```

### Step 4: Create Auditable Annotation

```java
package com.riskvaluation.auditlogging.annotation;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Auditable {
    String eventType() default "OPERATION";
    String resourceType() default "";
    String action() default "";
}
```

### Step 5: Create Audit Log Controller

```java
package com.riskvaluation.auditlogging.controller;

import com.riskvaluation.auditlogging.entity.AuditLog;
import com.riskvaluation.auditlogging.service.AuditLoggingService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {
    private final AuditLoggingService auditLoggingService;

    @GetMapping
    @PreAuthorize("hasAuthority('audit:view')")
    public ResponseEntity<List<AuditLog>> getAuditLogs(
        @RequestParam(required = false) UUID userId,
        @RequestParam(required = false) String eventType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate
    ) {
        if (startDate == null) {
            startDate = LocalDateTime.now().minusDays(30);
        }
        if (endDate == null) {
            endDate = LocalDateTime.now();
        }

        List<AuditLog> logs = auditLoggingService.getAuditLogs(
            null, userId, eventType, startDate, endDate
        );
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/by-tenant")
    @PreAuthorize("hasAuthority('audit:view')")
    public ResponseEntity<List<AuditLog>> getAuditLogsByTenant(
        @RequestParam String tenantId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate
    ) {
        if (startDate == null) {
            startDate = LocalDateTime.now().minusDays(30);
        }
        if (endDate == null) {
            endDate = LocalDateTime.now();
        }

        List<AuditLog> logs = auditLoggingService.getAuditLogsByTenant(tenantId, startDate, endDate);
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/by-user")
    @PreAuthorize("hasAuthority('audit:view')")
    public ResponseEntity<List<AuditLog>> getAuditLogsByUser(
        @RequestParam UUID userId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate
    ) {
        if (startDate == null) {
            startDate = LocalDateTime.now().minusDays(30);
        }
        if (endDate == null) {
            endDate = LocalDateTime.now();
        }

        List<AuditLog> logs = auditLoggingService.getAuditLogsByUser(userId, startDate, endDate);
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/by-event-type")
    @PreAuthorize("hasAuthority('audit:view')")
    public ResponseEntity<List<AuditLog>> getAuditLogsByEventType(
        @RequestParam String eventType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate
    ) {
        if (startDate == null) {
            startDate = LocalDateTime.now().minusDays(30);
        }
        if (endDate == null) {
            endDate = LocalDateTime.now();
        }

        List<AuditLog> logs = auditLoggingService.getAuditLogsByEventType(eventType, startDate, endDate);
        return ResponseEntity.ok(logs);
    }
}
```

## Using Audit Logging

### Log Authentication Events

```java
@Component
@RequiredArgsConstructor
public class AuthenticationEventListener {
    private final AuditLoggingService auditLoggingService;

    @EventListener
    public void onAuthenticationSuccess(AuthenticationSuccessEvent event) {
        Authentication auth = event.getAuthentication();
        Jwt jwt = (Jwt) auth.getPrincipal();

        AuditEvent auditEvent = AuditEvent.builder()
            .tenantId(jwt.getClaimAsString("tenant_id"))
            .userId(UUID.fromString(jwt.getClaimAsString("sub")))
            .username(jwt.getClaimAsString("preferred_username"))
            .email(jwt.getClaimAsString("email"))
            .eventType("LOGIN")
            .status("SUCCESS")
            .timestamp(LocalDateTime.now())
            .build();

        auditLoggingService.logEvent(auditEvent);
    }

    @EventListener
    public void onAuthenticationFailure(AuthenticationFailureBadCredentialsEvent event) {
        AuditEvent auditEvent = AuditEvent.builder()
            .eventType("LOGIN")
            .status("FAILURE")
            .details(Map.of("reason", "Invalid credentials"))
            .timestamp(LocalDateTime.now())
            .build();

        auditLoggingService.logEvent(auditEvent);
    }
}
```

### Log Data Operations

```java
@RestController
@RequestMapping("/api/positions")
@RequiredArgsConstructor
public class PositionController {
    private final PositionService positionService;
    private final AuditLoggingService auditLoggingService;

    @PostMapping
    @PreAuthorize("hasAuthority('position:create')")
    public ResponseEntity<Position> createPosition(@RequestBody PositionRequest request) {
        Position position = positionService.create(request);

        // Log the operation
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Jwt jwt = (Jwt) auth.getPrincipal();

        AuditEvent event = AuditEvent.builder()
            .tenantId(jwt.getClaimAsString("tenant_id"))
            .userId(UUID.fromString(jwt.getClaimAsString("sub")))
            .username(jwt.getClaimAsString("preferred_username"))
            .email(jwt.getClaimAsString("email"))
            .eventType("DATA_CREATED")
            .resourceType("Position")
            .resourceId(position.getId().toString())
            .action("CREATE")
            .status("SUCCESS")
            .details(Map.of("name", position.getName()))
            .timestamp(LocalDateTime.now())
            .build();

        auditLoggingService.logEvent(event);
        return ResponseEntity.ok(position);
    }
}
```

## Querying Audit Logs

### Get all audit logs for a user

```bash
curl -X GET "http://localhost:8080/api/audit-logs/by-user?userId=<user-id>" \
  -H "Authorization: Bearer <token>"
```

### Get audit logs by event type

```bash
curl -X GET "http://localhost:8080/api/audit-logs/by-event-type?eventType=LOGIN" \
  -H "Authorization: Bearer <token>"
```

### Get audit logs for a date range

```bash
curl -X GET "http://localhost:8080/api/audit-logs?startDate=2024-01-01T00:00:00&endDate=2024-01-31T23:59:59" \
  -H "Authorization: Bearer <token>"
```

## Audit Log Retention

### Retention Policy

- **Active logs**: Keep for 90 days
- **Archived logs**: Keep for 7 years (for compliance)
- **Deletion**: Automatically delete logs older than retention period

### Archive Old Logs

```sql
-- Archive logs older than 90 days
INSERT INTO audit_logs_archive
SELECT * FROM audit_logs
WHERE timestamp < NOW() - INTERVAL '90 days';

-- Delete archived logs
DELETE FROM audit_logs
WHERE timestamp < NOW() - INTERVAL '90 days';
```

## Best Practices

1. **Log sensitive operations**: Always log authentication, authorization, and data modifications
2. **Include context**: Log user, tenant, IP address, and timestamp
3. **Use consistent event types**: Define and use standard event types
4. **Protect audit logs**: Restrict access to audit logs to authorized users
5. **Archive old logs**: Archive logs older than retention period
6. **Monitor for anomalies**: Review audit logs for suspicious activity
7. **Implement retention policy**: Define and enforce log retention
8. **Use structured logging**: Log details as JSON for easy querying
9. **Encrypt sensitive data**: Encrypt sensitive details in audit logs
10. **Test audit logging**: Verify audit logging works correctly

## Compliance

### GDPR Compliance

- Log user consent for data processing
- Allow users to request audit logs about them
- Implement right to be forgotten (delete user's audit logs after retention period)

### SOC 2 Compliance

- Log all authentication events
- Log all authorization decisions
- Log all data access and modifications
- Maintain audit logs for at least 1 year

### HIPAA Compliance

- Log all access to protected health information
- Log all modifications to protected health information
- Maintain audit logs for at least 6 years
- Encrypt audit logs at rest and in transit

## Troubleshooting

### Audit logs not being created

**Check:**
- Audit logging service is running
- Database connection is working
- Audit logging aspect is registered

**Solution:**
```bash
# Check database connection
psql -h localhost -U keycloak -d keycloak -c "SELECT COUNT(*) FROM audit_logs;"

# Check logs
docker-compose logs audit-logging
```

### Audit logs are too large

**Check:**
- Retention policy is being enforced
- Old logs are being archived
- Log details are not too verbose

**Solution:**
```sql
-- Check log size
SELECT pg_size_pretty(pg_total_relation_size('audit_logs'));

-- Archive and delete old logs
INSERT INTO audit_logs_archive SELECT * FROM audit_logs WHERE timestamp < NOW() - INTERVAL '90 days';
DELETE FROM audit_logs WHERE timestamp < NOW() - INTERVAL '90 days';
```

## References

- [GDPR Compliance](https://gdpr-info.eu/)
- [SOC 2 Compliance](https://www.aicpa.org/interestareas/informationmanagement/sodp-system-and-organization-controls.html)
- [HIPAA Compliance](https://www.hhs.gov/hipaa/index.html)
- [Audit Logging Best Practices](https://owasp.org/www-community/attacks/Audit_Log_Forging)

</content>
