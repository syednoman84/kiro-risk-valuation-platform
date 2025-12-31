# Audit Logging Guide

## Overview

The Position Management Service logs all sensitive operations to provide a complete audit trail. This guide explains how audit logging works, how to query logs, and how to investigate security events.

## Audit Events

### Position Upload

**Event Type**: `POSITION_UPLOADED`

**Triggered When**: User uploads a position file

**Logged Information**:
- User ID
- Tenant ID
- Position ID
- File name
- File size
- Number of loans
- Upload timestamp

**Example Log Entry**:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "tenantId": "ABC",
  "userId": "user-123",
  "positionId": "pos-456",
  "operationType": "POSITION_UPLOADED",
  "details": {
    "fileName": "positions_2024-01-15.zip",
    "fileSize": 1024000,
    "totalLoans": 150,
    "uploadStatus": "IN_PROGRESS"
  },
  "timestamp": "2024-01-15T10:30:00Z"
}
```

### Position Update

**Event Type**: `POSITION_UPDATED`

**Triggered When**: User updates position metadata

**Logged Information**:
- User ID
- Tenant ID
- Position ID
- Changed fields
- Old values
- New values
- Update timestamp

**Example Log Entry**:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "tenantId": "ABC",
  "userId": "user-123",
  "positionId": "pos-456",
  "operationType": "POSITION_UPDATED",
  "details": {
    "changedFields": ["uploadStatus", "successfulLoans"],
    "oldValues": {
      "uploadStatus": "IN_PROGRESS",
      "successfulLoans": 0
    },
    "newValues": {
      "uploadStatus": "COMPLETED",
      "successfulLoans": 150
    }
  },
  "timestamp": "2024-01-15T10:35:00Z"
}
```

### Position Delete

**Event Type**: `POSITION_DELETED`

**Triggered When**: Admin deletes a position file

**Logged Information**:
- User ID
- Tenant ID
- Position ID
- Position metadata (for recovery)
- Delete timestamp

**Example Log Entry**:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440002",
  "tenantId": "ABC",
  "userId": "admin-789",
  "positionId": "pos-456",
  "operationType": "POSITION_DELETED",
  "details": {
    "positionName": "positions_2024-01-15.zip",
    "positionDate": "2024-01-15",
    "totalLoans": 150,
    "reason": "Duplicate upload"
  },
  "timestamp": "2024-01-15T11:00:00Z"
}
```

### Position Access

**Event Type**: `POSITION_ACCESSED`

**Triggered When**: User retrieves position data

**Logged Information**:
- User ID
- Tenant ID
- Position ID
- Access timestamp

**Example Log Entry**:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440003",
  "tenantId": "ABC",
  "userId": "user-123",
  "positionId": "pos-456",
  "operationType": "POSITION_ACCESSED",
  "details": {
    "endpoint": "/api/positions/pos-456",
    "method": "GET"
  },
  "timestamp": "2024-01-15T10:45:00Z"
}
```

### Authorization Failure

**Event Type**: `AUTHORIZATION_FAILED`

**Triggered When**: User attempts unauthorized action

**Logged Information**:
- User ID
- Tenant ID
- Attempted action
- Required role
- User's roles
- Failure timestamp

**Example Log Entry**:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440004",
  "tenantId": "ABC",
  "userId": "user-123",
  "operationType": "AUTHORIZATION_FAILED",
  "details": {
    "endpoint": "/api/positions/pos-456",
    "method": "DELETE",
    "requiredRole": "admin",
    "userRoles": ["viewer"],
    "reason": "Insufficient permissions"
  },
  "timestamp": "2024-01-15T10:50:00Z"
}
```

## Audit Log Schema

### Database Table

```sql
CREATE TABLE audit_logs (
  id UUID PRIMARY KEY,
  tenant_id VARCHAR(3) NOT NULL,
  user_id VARCHAR(255) NOT NULL,
  position_id UUID,
  operation_type VARCHAR(50) NOT NULL,
  details JSONB NOT NULL,
  timestamp TIMESTAMP NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  
  INDEX idx_tenant_id (tenant_id),
  INDEX idx_user_id (user_id),
  INDEX idx_operation_type (operation_type),
  INDEX idx_timestamp (timestamp)
);
```

### Fields

| Field | Type | Description |
|-------|------|-------------|
| id | UUID | Unique audit log identifier |
| tenant_id | VARCHAR(3) | Tenant identifier |
| user_id | VARCHAR(255) | User who performed action |
| position_id | UUID | Position affected (if applicable) |
| operation_type | VARCHAR(50) | Type of operation |
| details | JSONB | Operation-specific details |
| timestamp | TIMESTAMP | When operation occurred |
| created_at | TIMESTAMP | When log was created |

## Querying Audit Logs

### API Endpoint

```
GET /api/audit-logs
Authorization: Bearer <token>
X-TENANT-ID: ABC

Query Parameters:
  - userId: Filter by user ID
  - operationType: Filter by operation type
  - startDate: Filter by start date (ISO 8601)
  - endDate: Filter by end date (ISO 8601)
  - limit: Number of results (default: 100, max: 1000)
  - offset: Pagination offset (default: 0)
```

### Example Requests

#### Get All Logs for Tenant

```bash
curl -X GET "http://localhost:8080/api/audit-logs" \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"
```

#### Get Logs for Specific User

```bash
curl -X GET "http://localhost:8080/api/audit-logs?userId=user-123" \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"
```

#### Get Position Upload Events

```bash
curl -X GET "http://localhost:8080/api/audit-logs?operationType=POSITION_UPLOADED" \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"
```

#### Get Logs for Date Range

```bash
curl -X GET "http://localhost:8080/api/audit-logs?startDate=2024-01-01&endDate=2024-01-31" \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"
```

#### Get Failed Authorization Attempts

```bash
curl -X GET "http://localhost:8080/api/audit-logs?operationType=AUTHORIZATION_FAILED" \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"
```

### Response Format

```json
{
  "data": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "tenantId": "ABC",
      "userId": "user-123",
      "positionId": "pos-456",
      "operationType": "POSITION_UPLOADED",
      "details": {
        "fileName": "positions_2024-01-15.zip",
        "fileSize": 1024000,
        "totalLoans": 150
      },
      "timestamp": "2024-01-15T10:30:00Z"
    }
  ],
  "pagination": {
    "total": 150,
    "limit": 100,
    "offset": 0,
    "hasMore": true
  }
}
```

## Audit Log Implementation

### Logging Interceptor

```java
// AuditLoggingInterceptor.java
@Component
public class AuditLoggingInterceptor {
  
  @Autowired
  private AuditLoggingService auditLoggingService;
  
  @Around("@annotation(com.riskvaluation.positionservice.annotation.Audited)")
  public Object logAuditEvent(ProceedingJoinPoint joinPoint) 
      throws Throwable {
    
    String operationType = getOperationType(joinPoint);
    String userId = getCurrentUserId();
    String tenantId = getTenantId();
    
    try {
      Object result = joinPoint.proceed();
      
      auditLoggingService.log(
        operationType,
        userId,
        tenantId,
        extractDetails(joinPoint, result)
      );
      
      return result;
    } catch (Exception e) {
      auditLoggingService.logError(
        operationType,
        userId,
        tenantId,
        e.getMessage()
      );
      throw e;
    }
  }
}
```

### Audit Annotation

```java
// Audited.java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {
  String value();
}
```

### Usage Example

```java
// PositionService.java
@Audited("POSITION_UPLOADED")
public UploadPositionResponse uploadPosition(
    MultipartFile file,
    String tenantId) {
  // Implementation
}

@Audited("POSITION_UPDATED")
public PositionMetadataResponse updatePosition(
    UUID positionId,
    UpdatePositionRequest request,
    String tenantId) {
  // Implementation
}

@Audited("POSITION_DELETED")
public void deletePosition(UUID positionId, String tenantId) {
  // Implementation
}
```

## Investigating Security Events

### Find Unauthorized Access Attempts

```bash
curl -X GET "http://localhost:8080/api/audit-logs?operationType=AUTHORIZATION_FAILED" \
  -H "Authorization: Bearer <admin_token>" \
  -H "X-TENANT-ID: ABC" | jq '.data[] | select(.details.reason == "Insufficient permissions")'
```

### Find All Actions by User

```bash
curl -X GET "http://localhost:8080/api/audit-logs?userId=user-123" \
  -H "Authorization: Bearer <admin_token>" \
  -H "X-TENANT-ID: ABC"
```

### Find Deletions

```bash
curl -X GET "http://localhost:8080/api/audit-logs?operationType=POSITION_DELETED" \
  -H "Authorization: Bearer <admin_token>" \
  -H "X-TENANT-ID: ABC"
```

### Find Recent Changes

```bash
curl -X GET "http://localhost:8080/api/audit-logs?operationType=POSITION_UPDATED&startDate=2024-01-15" \
  -H "Authorization: Bearer <admin_token>" \
  -H "X-TENANT-ID: ABC"
```

## Audit Log Retention

### Retention Policy

- **Active Logs**: Kept in main audit_logs table
- **Archived Logs**: Moved to audit_logs_archive after 1 year
- **Deleted Logs**: Permanently deleted after 7 years

### Archive Process

```sql
-- Archive logs older than 1 year
INSERT INTO audit_logs_archive
SELECT * FROM audit_logs
WHERE timestamp < NOW() - INTERVAL '1 year';

DELETE FROM audit_logs
WHERE timestamp < NOW() - INTERVAL '1 year';
```

## Compliance

### SOX Compliance

Audit logs support SOX compliance by:
- Recording all user actions
- Maintaining immutable audit trail
- Enabling investigation of changes
- Tracking authorization failures

### GDPR Compliance

Audit logs support GDPR compliance by:
- Recording data access
- Enabling data subject access requests
- Supporting right to be forgotten (with retention policy)
- Tracking data modifications

## Performance Considerations

### Indexing

Audit logs are indexed on:
- `tenant_id`: For tenant-specific queries
- `user_id`: For user activity tracking
- `operation_type`: For event type filtering
- `timestamp`: For date range queries

### Query Optimization

```sql
-- Efficient query with indexes
SELECT * FROM audit_logs
WHERE tenant_id = 'ABC'
  AND timestamp >= '2024-01-01'
  AND timestamp < '2024-02-01'
ORDER BY timestamp DESC
LIMIT 100;
```

### Archival Strategy

- Archive logs older than 1 year to separate table
- Reduces main table size
- Improves query performance
- Maintains compliance requirements

## Troubleshooting

### Logs Not Appearing

1. Check AuditLoggingInterceptor is configured
2. Verify @Audited annotation is present
3. Check audit logging service is running
4. Review application logs for errors

### Slow Audit Log Queries

1. Check indexes are created
2. Verify query uses indexed columns
3. Consider archiving old logs
4. Review database statistics

### Missing Audit Details

1. Verify details are extracted correctly
2. Check JSONB column is properly configured
3. Review audit logging implementation
4. Check for serialization errors

## Best Practices

1. **Regular Review**: Review audit logs weekly for suspicious activity
2. **Retention Policy**: Maintain logs according to compliance requirements
3. **Access Control**: Restrict audit log access to authorized users
4. **Monitoring**: Set up alerts for failed authorization attempts
5. **Documentation**: Document investigation findings
6. **Testing**: Test audit logging in staging environment

## See Also

- [Keycloak Integration](KEYCLOAK_INTEGRATION.md)
- [RBAC Guide](RBAC_GUIDE.md)
- [Tenant Isolation](TENANT_ISOLATION.md)
