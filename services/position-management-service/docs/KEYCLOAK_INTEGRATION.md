# Keycloak Integration Guide

## Overview

The Position Management Service is integrated with Keycloak for centralized OAuth2 authentication and authorization. This guide covers setup, configuration, and troubleshooting.

## Prerequisites

- Keycloak server running (typically at `http://localhost:8180`)
- Position Management Service configured with OAuth2 resource server
- PostgreSQL database with tenant schemas
- Audit logging service running

## Quick Start

### 1. Keycloak Configuration

Ensure your Keycloak realm is configured with:

```
Realm: risk-valuation
Client: position-service
  - Client ID: position-service
  - Client Secret: <your-secret>
  - Valid Redirect URIs: http://localhost:3000/*
  - Web Origins: http://localhost:3000
```

### 2. Position Service Configuration

Update `application.yml`:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/risk-valuation
          jwk-set-uri: http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs

keycloak:
  auth-server-url: http://localhost:8180
  realm: risk-valuation
  resource: position-service
  credentials:
    secret: ${KEYCLOAK_CLIENT_SECRET}

inter-service:
  client-id: position-service
  client-secret: ${KEYCLOAK_CLIENT_SECRET}
  token-endpoint: http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token
```

### 3. Start Services

```bash
# Start Keycloak
docker-compose up keycloak

# Start Position Management Service
mvn spring-boot:run

# Start Audit Logging Service
cd audit-logging && mvn spring-boot:run
```

## Token Structure

OAuth2 tokens issued by Keycloak contain the following claims:

```json
{
  "sub": "user-uuid",
  "preferred_username": "john.doe",
  "email": "john@example.com",
  "tenant_id": "ABC",
  "roles": ["analyst", "viewer"],
  "iat": 1234567890,
  "exp": 1234571490,
  "iss": "http://localhost:8180/realms/risk-valuation",
  "aud": "position-service"
}
```

### Key Claims

- **sub**: Unique user identifier
- **preferred_username**: Username
- **email**: User email
- **tenant_id**: Tenant identifier (3 letters)
- **roles**: Array of user roles
- **iat**: Token issued at timestamp
- **exp**: Token expiration timestamp

## Authentication Flow

### 1. User Login

```
User Browser
    ↓
React Frontend (http://localhost:3000)
    ↓
Keycloak Login Page (http://localhost:8180)
    ↓
User enters credentials
    ↓
Keycloak issues access token
    ↓
React Frontend stores token in localStorage
```

### 2. API Request

```
React Frontend
    ↓
HTTP Request with:
  - Authorization: Bearer <access_token>
  - X-TENANT-ID: ABC
    ↓
Position Management Service
    ↓
Token Validation
    ↓
Tenant Context Extraction
    ↓
RBAC Enforcement
    ↓
Process Request
    ↓
Return Response
```

## Endpoints

### Public Endpoints

None - all endpoints require authentication.

### Protected Endpoints

#### Upload Position File

```
POST /api/positions/upload
Authorization: Bearer <token>
X-TENANT-ID: ABC
Content-Type: multipart/form-data

Required Roles: analyst, admin
```

#### Retrieve Position

```
GET /api/positions/{id}
Authorization: Bearer <token>
X-TENANT-ID: ABC

Required Roles: viewer, analyst, admin
```

#### Update Position

```
PUT /api/positions/{id}
Authorization: Bearer <token>
X-TENANT-ID: ABC
Content-Type: application/json

Required Roles: analyst, admin
```

#### Delete Position

```
DELETE /api/positions/{id}
Authorization: Bearer <token>
X-TENANT-ID: ABC

Required Roles: admin
```

#### List Positions

```
GET /api/positions
Authorization: Bearer <token>
X-TENANT-ID: ABC

Required Roles: viewer, analyst, admin
```

## Error Responses

### 401 Unauthorized

```json
{
  "error": "Unauthorized",
  "message": "Missing or invalid authentication token",
  "timestamp": "2024-01-15T10:30:00Z"
}
```

Causes:
- Missing Authorization header
- Invalid token signature
- Expired token
- Token issued by different issuer

### 403 Forbidden

```json
{
  "error": "Forbidden",
  "message": "Insufficient permissions for this operation",
  "timestamp": "2024-01-15T10:30:00Z"
}
```

Causes:
- User lacks required role
- Tenant ID mismatch
- Cross-tenant access attempt

### 400 Bad Request

```json
{
  "error": "Bad Request",
  "message": "Invalid tenant context",
  "timestamp": "2024-01-15T10:30:00Z"
}
```

Causes:
- Missing X-TENANT-ID header
- Invalid tenant ID format
- Tenant ID doesn't match token claim

## Token Refresh

Tokens expire after a configured duration (default: 5 minutes). The React frontend automatically handles token refresh:

```typescript
// AuthService.ts
async refreshToken(): Promise<string> {
  const response = await fetch(
    `${this.keycloakUrl}/realms/${this.realm}/protocol/openid-connect/token`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({
        grant_type: 'refresh_token',
        client_id: this.clientId,
        refresh_token: this.refreshToken,
      }),
    }
  );
  
  const data = await response.json();
  this.accessToken = data.access_token;
  return data.access_token;
}
```

## Testing with Postman

### 1. Get Access Token

```
POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token

Body (form-data):
  grant_type: password
  client_id: position-service
  client_secret: <your-secret>
  username: john.doe
  password: <password>
  scope: openid profile email
```

Response:
```json
{
  "access_token": "eyJhbGc...",
  "refresh_token": "eyJhbGc...",
  "expires_in": 300,
  "token_type": "Bearer"
}
```

### 2. Call Protected Endpoint

```
GET http://localhost:8080/api/positions

Headers:
  Authorization: Bearer <access_token>
  X-TENANT-ID: ABC
```

## Debugging

### Enable Debug Logging

Add to `application.yml`:

```yaml
logging:
  level:
    org.springframework.security: DEBUG
    com.riskvaluation.positionservice.security: DEBUG
    com.riskvaluation.positionservice.config: DEBUG
```

### Check Token Claims

Decode JWT tokens at https://jwt.io to inspect claims.

### Verify Keycloak Connection

```bash
# Check Keycloak is running
curl http://localhost:8180/realms/risk-valuation

# Get public keys
curl http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs
```

### Check Service Logs

```bash
# Position Management Service
tail -f logs/position-service.log

# Audit Logging Service
tail -f services/keycloak-auth-service/audit-logging/logs/audit-logging.log
```

## Common Issues

See [TROUBLESHOOTING.md](TROUBLESHOOTING.md) for solutions to common problems.

## Next Steps

- [RBAC Guide](RBAC_GUIDE.md) - Learn about role-based access control
- [Tenant Isolation](TENANT_ISOLATION.md) - Understand multi-tenant setup
- [Audit Logging](AUDIT_LOGGING_GUIDE.md) - Track operations and security events
