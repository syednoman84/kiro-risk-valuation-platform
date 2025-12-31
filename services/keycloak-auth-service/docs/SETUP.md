# Keycloak Setup Guide

## Overview

This guide provides instructions for setting up and configuring Keycloak for the Risk Valuation Platform. Keycloak serves as the centralized OAuth2 and OpenID Connect identity provider for all microservices and the React frontend.

## Prerequisites

- Docker and Docker Compose installed
- Basic understanding of OAuth2 and OpenID Connect
- Access to the Keycloak admin console

## Quick Start

### 1. Start Keycloak with Docker Compose

Navigate to the `services/keycloak-auth-service/` directory and run:

```bash
docker-compose up -d
```

This will:
- Start a PostgreSQL database for Keycloak persistence
- Start Keycloak server
- Automatically import the realm configuration from `scripts/realm-export.json`

### 2. Verify Keycloak is Running

Check that Keycloak is accessible:

```bash
curl http://localhost:8180/admin
```

You should receive a response indicating the admin console is available.

### 3. Access the Admin Console

Open your browser and navigate to:

```
http://localhost:8180/admin
```

Login with:
- **Username**: `admin`
- **Password**: `admin_password`

## Realm Configuration

### Realm: risk-valuation

The realm is automatically created with the following configuration:

- **Realm Name**: `risk-valuation`
- **Display Name**: Risk Valuation Platform
- **Access Token Lifespan**: 300 seconds (5 minutes)
- **Offline Session Idle Timeout**: 2592000 seconds (30 days)
- **Events Enabled**: Yes (for audit logging)

### Roles

Three roles are created by default:

1. **admin**: Full platform access, user management
2. **analyst**: Can create and run models
3. **viewer**: Read-only access to results

### Clients

#### Service Accounts (for service-to-service communication)

1. **position-service**
   - Client ID: `position-service`
   - Secret: `position-service-secret`
   - Grant Type: Client Credentials
   - Service Account Enabled: Yes

2. **assumption-service**
   - Client ID: `assumption-service`
   - Secret: `assumption-service-secret`
   - Grant Type: Client Credentials
   - Service Account Enabled: Yes

3. **model-management-service**
   - Client ID: `model-management-service`
   - Secret: `model-management-service-secret`
   - Grant Type: Client Credentials
   - Service Account Enabled: Yes

4. **model-execution-service**
   - Client ID: `model-execution-service`
   - Secret: `model-execution-service-secret`
   - Grant Type: Client Credentials
   - Service Account Enabled: Yes

#### Frontend Client (for React application)

- **Client ID**: `risk-valuation-frontend`
- **Secret**: `frontend-secret`
- **Grant Type**: Authorization Code
- **Redirect URIs**: `http://localhost:3000/*`, `http://localhost:3000/callback`
- **Web Origins**: `http://localhost:3000`
- **Public Client**: Yes

### Users

Three test users are created by default:

1. **admin**
   - Username: `admin`
   - Password: `admin_password`
   - Email: `admin@example.com`
   - Role: `admin`
   - Tenant: `ABC`

2. **analyst**
   - Username: `analyst`
   - Password: `analyst_password`
   - Email: `analyst@example.com`
   - Role: `analyst`
   - Tenant: `ABC`

3. **viewer**
   - Username: `viewer`
   - Password: `viewer_password`
   - Email: `viewer@example.com`
   - Role: `viewer`
   - Tenant: `ABC`

## Manual Realm Initialization

If the automatic import doesn't work, you can manually initialize the realm:

```bash
chmod +x scripts/init-realm.sh
./scripts/init-realm.sh
```

This script will:
1. Wait for Keycloak to be ready
2. Authenticate as the admin user
3. Create the realm
4. Create roles
5. Create service clients
6. Create the frontend client

## Obtaining Tokens

### Service-to-Service Token (Client Credentials Flow)

To obtain a token for service-to-service communication:

```bash
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials"
```

Response:
```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cC...",
  "expires_in": 300,
  "refresh_expires_in": 0,
  "token_type": "Bearer",
  "not-before-policy": 0,
  "scope": "profile email"
}
```

### User Token (Authorization Code Flow)

For the React frontend, the authorization code flow is used:

1. Redirect user to login:
```
http://localhost:8180/realms/risk-valuation/protocol/openid-connect/auth?
  client_id=risk-valuation-frontend&
  response_type=code&
  redirect_uri=http://localhost:3000/callback&
  scope=openid%20profile%20email
```

2. User logs in and grants permission

3. Keycloak redirects to callback with authorization code:
```
http://localhost:3000/callback?code=<authorization_code>&session_state=<session_state>
```

4. Frontend exchanges code for tokens:
```bash
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=risk-valuation-frontend" \
  -d "client_secret=frontend-secret" \
  -d "code=<authorization_code>" \
  -d "grant_type=authorization_code" \
  -d "redirect_uri=http://localhost:3000/callback"
```

## Token Claims

### User Token Claims

```json
{
  "sub": "user-uuid",
  "preferred_username": "admin",
  "email": "admin@example.com",
  "tenant_id": "ABC",
  "roles": ["admin"],
  "iat": 1234567890,
  "exp": 1234571490,
  "iss": "http://localhost:8180/realms/risk-valuation",
  "aud": "risk-valuation-frontend"
}
```

### Service Token Claims

```json
{
  "sub": "service-account-position-service",
  "service_name": "position-service",
  "client_id": "position-service",
  "iat": 1234567890,
  "exp": 1234571490,
  "iss": "http://localhost:8180/realms/risk-valuation",
  "aud": "position-service"
}
```

## Verifying Token Claims

To decode and verify a token, use an online JWT decoder or the following command:

```bash
# Extract the payload (second part of the JWT)
TOKEN="eyJhbGciOiJSUzI1NiIsInR5cC..."
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .
```

## Stopping Keycloak

To stop Keycloak and clean up:

```bash
docker-compose down
```

To remove all data (including the database):

```bash
docker-compose down -v
```

## Troubleshooting

### Keycloak won't start

1. Check Docker is running:
```bash
docker ps
```

2. Check logs:
```bash
docker-compose logs keycloak
```

3. Ensure port 8180 is not in use:
```bash
lsof -i :8180
```

### Database connection errors

1. Verify PostgreSQL is running:
```bash
docker-compose logs keycloak-db
```

2. Check database credentials in `docker-compose.yml`

3. Restart the database:
```bash
docker-compose restart keycloak-db
```

### Admin console not accessible

1. Wait a few seconds for Keycloak to fully start
2. Check the Keycloak logs for errors
3. Verify the URL is correct: `http://localhost:8180/admin`

### Realm import failed

1. Check the `realm-export.json` file for syntax errors
2. Verify the file is in the correct location: `scripts/realm-export.json`
3. Run the manual initialization script: `./scripts/init-realm.sh`

## Next Steps

- Configure microservices to use Keycloak for authentication (see `RESOURCE_SERVER_SETUP.md`)
- Set up the React frontend to use Keycloak (see `REACT_INTEGRATION.md`)
- Configure audit logging (see `AUDIT_LOGGING.md`)
- Review OAuth2 flows (see `OAUTH2_FLOWS.md`)
