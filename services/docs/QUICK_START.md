# Quick Start Guide - Docker Compose

## Prerequisites

- Docker and Docker Compose installed
- At least 4GB RAM available
- Ports 5432, 5433, 5434, 8080, 8081, 8180 available

## Start All Services

```bash
# 1. Copy environment file
cp .env.example .env

# 2. Start all services
docker-compose up -d

# 3. Wait for services to be healthy (2-3 minutes)
docker-compose ps

# 4. Verify services are running
curl http://localhost:8180/health/ready
curl http://localhost:8081/actuator/health
curl http://localhost:8080/actuator/health
```

## Access Services

| Service | URL | Credentials |
|---------|-----|-------------|
| Keycloak Admin | http://localhost:8180/admin | admin / admin_password |
| Tenant Management Service | http://localhost:8081 | OAuth2 token required |
| Position Service | http://localhost:8080 | OAuth2 token required |

## Stop Services

```bash
# Stop all services (keep volumes)
docker-compose down

# Stop and remove all data
docker-compose down -v
```

## View Logs

```bash
# All services
docker-compose logs -f

# Specific service
docker-compose logs -f position-service
docker-compose logs -f keycloak
docker-compose logs -f audit-logging-service
```

## Troubleshooting

### Services not starting?
```bash
# Check service status
docker-compose ps

# View detailed logs
docker-compose logs <service-name>

# Restart a service
docker-compose restart <service-name>
```

### Database connection issues?
```bash
# Test Tenant Service database connection
docker exec tenant-management-db psql -U postgres -d tenant_service -c "SELECT 1"

# Test Position Service database connection
docker exec position-service-db psql -U postgres -d position_service -c "SELECT 1"

# View database logs
docker-compose logs tenant-management-db
docker-compose logs position-db
```

### Keycloak not responding?
```bash
# Check Keycloak health
curl http://localhost:8180/health/ready

# View Keycloak logs
docker-compose logs keycloak

# Wait 30-60 seconds for Keycloak to fully start
```

### Tenant Service not responding?
```bash
# Check Tenant Service health
curl http://localhost:8081/actuator/health

# View Tenant Service logs
docker-compose logs tenant-management-service

# Verify Tenant Service can reach Keycloak
docker exec tenant-management-service curl http://keycloak:8080/health/ready
```

## Service Connectivity

Services communicate using Docker container names:

- Tenant Service → Keycloak: `http://keycloak:8080`
- Tenant Service → Tenant DB: `jdbc:postgresql://tenant-management-db:5432`
- Position Service → Keycloak: `http://keycloak:8080`
- Position Service → Position DB: `jdbc:postgresql://position-db:5432`
- Position Service → Tenant Service: `http://tenant-management-service:8081`

## Next Steps

1. Access Keycloak Admin Console: http://localhost:8180/admin
2. Create test users and roles
3. Configure OAuth2 clients
4. Create a tenant via Tenant Management Service
5. Test Position Management Service endpoints
6. Review audit logs

For detailed setup instructions, see [DOCKER_COMPOSE_SETUP.md](DOCKER_COMPOSE_SETUP.md)

For end-to-end testing, see [END_TO_END_TESTING_GUIDE.md](END_TO_END_TESTING_GUIDE.md)
