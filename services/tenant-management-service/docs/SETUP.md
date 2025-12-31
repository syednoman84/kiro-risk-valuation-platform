# Tenant Management Service - Setup Guide

## Overview

This guide walks you through setting up the Tenant Management Service locally for development and testing.

## Prerequisites

- Java 17 or higher
- Maven 3.8+
- Docker and Docker Compose
- PostgreSQL 14+ (or use Docker)
- Keycloak instance running (see Keycloak setup below)

## Quick Start

### 1. Start Dependencies with Docker Compose

```bash
cd services/tenant-management-service
docker-compose up -d
```

This starts:
- PostgreSQL database on port 5432
- Tenant Management Service on port 8081

### 2. Build the Service

```bash
cd services/tenant-management-service
mvn clean install
```

### 3. Run the Service

```bash
mvn spring-boot:run
```

The service will start on `http://localhost:8081`

## Configuration

### Environment Variables

Create a `.env` file in `services/tenant-management-service/`:

```env
# Database Configuration
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/tenant_service
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres
SPRING_JPA_HIBERNATE_DDL_AUTO=validate

# Keycloak Configuration
SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=http://localhost:8080/realms/risk-valuation
SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI=http://localhost:8080/realms/risk-valuation/protocol/openid-connect/certs

# Server Configuration
SERVER_PORT=8081
SERVER_SERVLET_CONTEXT_PATH=/
```

### Application Configuration

The service uses `application.yml` for Spring Boot configuration:

```yaml
spring:
  application:
    name: tenant-management-service
  datasource:
    url: jdbc:postgresql://localhost:5432/tenant_service
    username: postgres
    password: postgres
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
          issuer-uri: http://localhost:8080/realms/risk-valuation
          jwk-set-uri: http://localhost:8080/realms/risk-valuation/protocol/openid-connect/certs

server:
  port: 8081
  servlet:
    context-path: /
```

## Keycloak Setup

### 1. Start Keycloak

```bash
docker run -d \
  -p 8080:8080 \
  -e KEYCLOAK_ADMIN=admin \
  -e KEYCLOAK_ADMIN_PASSWORD=admin \
  quay.io/keycloak/keycloak:latest \
  start-dev
```

### 2. Create Realm and Client

1. Access Keycloak at `http://localhost:8080`
2. Login with admin/admin
3. Create a new realm called `risk-valuation`
4. Create a new client called `tenant-management-service`
5. Configure client credentials grant type
6. Create `tenant-admin` role
7. Assign role to admin users

Or use the initialization script:

```bash
bash services/keycloak-auth-service/scripts/init-tenant-management-service.sh
```

## Database Setup

### 1. Create Database

```bash
psql -U postgres -c "CREATE DATABASE tenant_service;"
```

### 2. Run Migrations

Migrations run automatically on startup via Flyway. The service creates:

- `public.tenant` table - stores tenant metadata
- `public.audit_log` table - stores audit logs
- Indexes for performance

### 3. Verify Database

```bash
psql -U postgres -d tenant_service -c "\dt"
```

You should see:
- `public.tenant`
- `public.audit_log`

## Testing the Service

### 1. Get an Access Token

```bash
curl -X POST http://localhost:8080/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=tenant-management-service" \
  -d "client_secret=<client-secret>" \
  -d "grant_type=client_credentials"
```

### 2. Create a Tenant

```bash
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <access-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Test Tenant",
    "description": "A test tenant"
  }'
```

### 3. Get Tenant

```bash
curl -X GET http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <access-token>"
```

### 4. List Tenants

```bash
curl -X GET "http://localhost:8081/api/tenants?page=0&size=20" \
  -H "Authorization: Bearer <access-token>"
```

## Running Tests

### Unit Tests

```bash
mvn test
```

### Integration Tests

```bash
mvn verify
```

### Property-Based Tests

```bash
mvn test -Dgroups=property-test
```

## Troubleshooting

### Connection Refused

If you get "Connection refused" errors:

1. Verify PostgreSQL is running: `docker ps | grep postgres`
2. Verify Keycloak is running: `docker ps | grep keycloak`
3. Check database credentials in `.env`

### Token Validation Errors

If you get "Invalid token" errors:

1. Verify Keycloak is running
2. Verify the token issuer URI is correct
3. Verify the client is configured correctly in Keycloak

### Schema Not Found

If you get "Schema not found" errors:

1. Verify the database migrations ran: `psql -U postgres -d tenant_service -c "\dt"`
2. Check the application logs for migration errors
3. Manually run migrations if needed

### Port Already in Use

If port 8081 is already in use:

1. Change the port in `application.yml`: `server.port: 8082`
2. Or kill the process using the port: `lsof -i :8081 | grep LISTEN | awk '{print $2}' | xargs kill -9`

## Development Workflow

### 1. Make Code Changes

Edit files in `src/main/java` or `src/main/resources`

### 2. Rebuild

```bash
mvn clean install
```

### 3. Restart Service

```bash
mvn spring-boot:run
```

### 4. Test Changes

Use curl or Postman to test endpoints

### 5. Check Logs

```bash
tail -f logs/tenant-service.log
```

## Next Steps

- Read [API.md](API.md) for API documentation
- Read [ARCHITECTURE.md](ARCHITECTURE.md) for architecture overview
- Read [MIGRATION.md](MIGRATION.md) for migration guide
- Read [TROUBLESHOOTING.md](TROUBLESHOOTING.md) for common issues
