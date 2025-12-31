# Keycloak Authentication Service

## Overview

This directory contains the Keycloak authentication service for the Risk Valuation Platform. Keycloak is an open-source identity and access management solution that provides OAuth2 and OpenID Connect support for centralized authentication and authorization.

## Quick Start

### Prerequisites

- Docker and Docker Compose installed
- Port 8180 available (Keycloak)
- Port 5433 available (PostgreSQL)

### Start Keycloak

```bash
cd services/keycloak-auth-service
docker-compose up -d
```

### Access Admin Console

Open your browser and navigate to:

```
http://localhost:8180/admin
```

Login with:
- **Username**: `admin`
- **Password**: `admin_password`

## Directory Structure

```
keycloak-auth-service/
├── docker-compose.yml              # Docker Compose configuration
├── README.md                        # This file
├── scripts/
│   ├── realm-export.json           # Realm configuration (auto-imported)
│   └── init-realm.sh               # Manual realm initialization script
├── docs/
│   ├── SETUP.md                    # Keycloak setup guide
│   ├── OAUTH2_FLOWS.md             # OAuth2 flows documentation
│   ├── CONFIGURATION.md            # Configuration guide
│   └── TROUBLESHOOTING.md          # Troubleshooting guide
└── config/
    └── (future configuration files)
```

## Documentation

- **[SETUP.md](docs/SETUP.md)**: Complete setup and configuration guide
- **[OAUTH2_FLOWS.md](docs/OAUTH2_FLOWS.md)**: Detailed OAuth2 flow documentation
- **[CONFIGURATION.md](docs/CONFIGURATION.md)**: Advanced configuration options
- **[TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md)**: Common issues and solutions

## Key Features

### Realm: risk-valuation

- Centralized identity management for all services
- Support for multiple tenants
- Role-based access control (RBAC)
- Audit logging for compliance

### Clients

#### Service Accounts (for service-to-service communication)

- `position-service`: Position Management Service
- `assumption-service`: Assumption Management Service
- `model-management-service`: Model Management Service
- `model-execution-service`: Model Execution Service

#### Frontend Client

- `risk-valuation-frontend`: React frontend application

### Roles

- **admin**: Full platform access, user management
- **analyst**: Can create and run models
- **viewer**: Read-only access to results

### Users (for testing)

- **admin**: admin_password (admin role)
- **analyst**: analyst_password (analyst role)
- **viewer**: viewer_password (viewer role)

## Common Tasks

### Obtain Service Token

```bash
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials"
```

### Verify Token

```bash
TOKEN="eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .
```

### Stop Keycloak

```bash
docker-compose down
```

### View Logs

```bash
docker-compose logs -f keycloak
```

### Reset Everything

```bash
docker-compose down -v
docker-compose up -d
```

## Integration with Microservices

Each microservice needs to:

1. **Validate OAuth2 tokens** from Keycloak
2. **Extract tenant context** from token claims
3. **Enforce role-based access control** (RBAC)
4. **Propagate X-TENANT-ID header** to downstream services

See the design document for detailed integration patterns.

## Integration with React Frontend

The React frontend needs to:

1. **Redirect users to Keycloak login** for authentication
2. **Exchange authorization code for tokens** after login
3. **Store tokens securely** (httpOnly cookies)
4. **Include tokens in API requests** (Authorization header)
5. **Handle token refresh** when tokens expire
6. **Extract tenant context** from token claims

## Token Claims

### User Token

```json
{
  "sub": "user-uuid",
  "preferred_username": "admin",
  "email": "admin@example.com",
  "tenant_id": "ABC",
  "roles": ["admin"],
  "iat": 1234567890,
  "exp": 1234571490
}
```

### Service Token

```json
{
  "sub": "service-account-position-service",
  "service_name": "position-service",
  "client_id": "position-service",
  "iat": 1234567890,
  "exp": 1234571490
}
```

## Security Considerations

- **HTTPS in Production**: Always use HTTPS for Keycloak in production
- **Rotate Secrets**: Regularly rotate client secrets
- **Monitor Events**: Monitor authentication and admin events
- **Rate Limiting**: Implement rate limiting on token endpoint
- **Strong Passwords**: Enforce strong password policies
- **MFA**: Enable multi-factor authentication for admin users

## Troubleshooting

For common issues and solutions, see [TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md).

### Quick Checks

```bash
# Check if Keycloak is running
curl http://localhost:8180/admin

# Check if PostgreSQL is running
docker-compose logs keycloak-db

# View Keycloak logs
docker-compose logs keycloak

# Test token endpoint
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials"
```

## Next Steps

1. **Review the design document** for OAuth2 integration patterns
2. **Configure microservices** to validate tokens (see `RESOURCE_SERVER_SETUP.md`)
3. **Set up React frontend** to use Keycloak (see `REACT_INTEGRATION.md`)
4. **Configure audit logging** (see `AUDIT_LOGGING.md`)
5. **Test OAuth2 flows** with Postman collection

## References

- [Keycloak Official Documentation](https://www.keycloak.org/documentation)
- [OAuth2 Specification](https://tools.ietf.org/html/rfc6749)
- [OpenID Connect Specification](https://openid.net/specs/openid-connect-core-1_0.html)
- [JWT Specification](https://tools.ietf.org/html/rfc7519)

## Support

For issues or questions:

1. Check [TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md)
2. Review Keycloak logs: `docker-compose logs keycloak`
3. Check Keycloak documentation: https://www.keycloak.org/documentation
4. Review the design document for integration patterns
