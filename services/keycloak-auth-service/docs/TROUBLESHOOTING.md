# Keycloak Troubleshooting Guide

## Common Issues and Solutions

### 1. Keycloak Won't Start

#### Symptoms
- Docker container exits immediately
- `docker-compose logs keycloak` shows errors

#### Solutions

**Check Docker is running:**
```bash
docker ps
```

**Check logs for specific errors:**
```bash
docker-compose logs keycloak
```

**Common error messages:**

| Error | Cause | Solution |
|-------|-------|----------|
| `Connection refused` | PostgreSQL not ready | Wait for PostgreSQL to start, check `docker-compose logs keycloak-db` |
| `Port already in use` | Port 8180 is in use | Change port in docker-compose.yml or stop other services |
| `Database connection failed` | Wrong credentials | Verify credentials in docker-compose.yml match |
| `Out of memory` | Insufficient resources | Increase Docker memory allocation |

**Restart Keycloak:**
```bash
docker-compose restart keycloak
```

**Rebuild containers:**
```bash
docker-compose down
docker-compose up -d
```

### 2. Admin Console Not Accessible

#### Symptoms
- Cannot access `http://localhost:8180/admin`
- Connection timeout or refused

#### Solutions

**Wait for Keycloak to fully start:**
```bash
# Wait 30 seconds and try again
sleep 30
curl http://localhost:8180/admin
```

**Check if Keycloak is running:**
```bash
docker ps | grep keycloak
```

**Check Keycloak logs:**
```bash
docker-compose logs keycloak | tail -50
```

**Verify port mapping:**
```bash
docker port keycloak
```

**Try accessing from inside container:**
```bash
docker exec keycloak curl http://localhost:8080/admin
```

### 3. Database Connection Errors

#### Symptoms
- Keycloak logs show database connection errors
- `FATAL: remaining connection slots are reserved`

#### Solutions

**Check PostgreSQL is running:**
```bash
docker-compose logs keycloak-db
```

**Verify database credentials:**
```bash
docker exec keycloak-postgres psql -U keycloak -d keycloak -c "SELECT 1"
```

**Check database connection:**
```bash
docker exec keycloak psql -h keycloak-db -U keycloak -d keycloak -c "SELECT 1"
```

**Restart database:**
```bash
docker-compose restart keycloak-db
```

**Reset database (WARNING: deletes all data):**
```bash
docker-compose down -v
docker-compose up -d
```

### 4. Realm Import Failed

#### Symptoms
- Realm not created after startup
- Manual realm creation fails

#### Solutions

**Check realm-export.json syntax:**
```bash
cat services/keycloak-auth-service/scripts/realm-export.json | jq .
```

**Verify file location:**
```bash
ls -la services/keycloak-auth-service/scripts/realm-export.json
```

**Check Keycloak logs for import errors:**
```bash
docker-compose logs keycloak | grep -i import
```

**Run manual initialization script:**
```bash
chmod +x services/keycloak-auth-service/scripts/init-realm.sh
./services/keycloak-auth-service/scripts/init-realm.sh
```

**Manually create realm:**
1. Access admin console: `http://localhost:8180/admin`
2. Click "Create Realm"
3. Enter realm name: `risk-valuation`
4. Click "Create"

### 5. Login Fails

#### Symptoms
- Cannot log in with admin credentials
- "Invalid username or password" error

#### Solutions

**Verify admin credentials:**
- Username: `admin`
- Password: `admin_password`

**Check if user exists:**
```bash
docker exec keycloak /opt/keycloak/bin/kcadm.sh get users \
  -r risk-valuation \
  --server http://localhost:8080 \
  --realm master \
  --user admin \
  --password admin_password
```

**Reset admin password:**
```bash
docker exec keycloak /opt/keycloak/bin/kcadm.sh set-password \
  -r master \
  --username admin \
  --new-password new_password \
  --server http://localhost:8080
```

**Check user is enabled:**
1. Go to admin console
2. Go to Users
3. Click on user
4. Verify "Enabled" is ON

### 6. Token Validation Fails

#### Symptoms
- API requests return 401 Unauthorized
- "Invalid token" error

#### Solutions

**Verify token is valid:**
```bash
TOKEN="eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .
```

**Check token expiration:**
```bash
# Extract exp claim
TOKEN="eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."
EXP=$(echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .exp)
# Convert to readable date
date -d @$EXP
```

**Verify token signature:**
```bash
# Get realm public key
curl http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs
```

**Check token claims:**
```bash
TOKEN="eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .
```

**Verify tenant_id claim is present:**
```bash
TOKEN="eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq .tenant_id
```

### 7. Service-to-Service Communication Fails

#### Symptoms
- Service cannot obtain token
- "Invalid client credentials" error

#### Solutions

**Verify service client exists:**
```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/clients \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.[] | select(.clientId=="position-service")'
```

**Check client credentials:**
```bash
# Verify client_id and client_secret
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials"
```

**Verify service account is enabled:**
1. Go to admin console
2. Go to Clients
3. Click on service client
4. Go to Settings
5. Verify "Service Accounts Enabled" is ON

**Check service account roles:**
```bash
curl -X GET http://localhost:8180/admin/realms/risk-valuation/clients/{CLIENT_ID}/service-account-user/role-mappings \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

### 8. CORS Errors

#### Symptoms
- Frontend cannot call Keycloak
- "CORS policy" error in browser console

#### Solutions

**Verify web origins are configured:**
1. Go to admin console
2. Go to Clients
3. Click on `risk-valuation-frontend`
4. Go to Settings
5. Verify "Web Origins" includes `http://localhost:3000`

**Add web origin:**
1. Go to Settings
2. Add `http://localhost:3000` to "Web Origins"
3. Click "Save"

**Check CORS headers:**
```bash
curl -i -X OPTIONS http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Origin: http://localhost:3000"
```

### 9. Token Refresh Fails

#### Symptoms
- Cannot refresh token
- "Invalid refresh token" error

#### Solutions

**Verify refresh token is valid:**
```bash
# Check refresh token expiration
REFRESH_TOKEN="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
echo $REFRESH_TOKEN | cut -d'.' -f2 | base64 -d | jq .
```

**Check refresh token lifespan:**
1. Go to admin console
2. Go to Realm Settings
3. Go to Tokens
4. Verify "Refresh Token Max Reuse" is set correctly

**Attempt refresh:**
```bash
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=risk-valuation-frontend" \
  -d "client_secret=frontend-secret" \
  -d "grant_type=refresh_token" \
  -d "refresh_token=$REFRESH_TOKEN"
```

### 10. User Deactivation Not Working

#### Symptoms
- Deactivated user can still log in
- Existing tokens still work

#### Solutions

**Verify user is disabled:**
1. Go to admin console
2. Go to Users
3. Click on user
4. Verify "Enabled" is OFF

**Invalidate existing tokens:**
- Existing tokens will continue to work until they expire
- To immediately invalidate, restart Keycloak or use token revocation

**Revoke user tokens:**
```bash
curl -X POST http://localhost:8180/admin/realms/risk-valuation/users/{USER_ID}/logout \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

## Debugging Tips

### Enable Debug Logging

1. Go to admin console
2. Go to Realm Settings
3. Go to Events
4. Set "Events Enabled" to ON
5. Set "Admin Events Enabled" to ON

### View Logs

```bash
# View Keycloak logs
docker-compose logs keycloak

# View PostgreSQL logs
docker-compose logs keycloak-db

# Follow logs in real-time
docker-compose logs -f keycloak
```

### Access Keycloak Container

```bash
# Open shell in Keycloak container
docker exec -it keycloak /bin/bash

# Run commands inside container
docker exec keycloak curl http://localhost:8080/admin
```

### Test Token Endpoint

```bash
# Test service token endpoint
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials" \
  -v
```

### Verify Realm Configuration

```bash
# Get realm info
curl http://localhost:8180/realms/risk-valuation

# Get realm public key
curl http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs

# Get OpenID Connect configuration
curl http://localhost:8180/realms/risk-valuation/.well-known/openid-configuration
```

## Performance Issues

### Slow Login

**Causes:**
- Keycloak container has insufficient resources
- Database is slow
- Network latency

**Solutions:**
- Increase Docker memory allocation
- Check database performance
- Verify network connectivity

### High Memory Usage

**Causes:**
- Too many active sessions
- Memory leak in Keycloak
- Insufficient JVM heap size

**Solutions:**
- Increase Docker memory allocation
- Clear old sessions
- Restart Keycloak

### Database Performance

**Causes:**
- Database not indexed properly
- Too many connections
- Slow queries

**Solutions:**
- Check database logs
- Verify indexes are created
- Limit connection pool size

## Getting Help

### Check Keycloak Documentation

- Official docs: https://www.keycloak.org/documentation
- Admin guide: https://www.keycloak.org/docs/latest/server_admin/

### Check Logs

```bash
docker-compose logs keycloak | grep -i error
```

### Test with curl

```bash
# Test token endpoint
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials" \
  -v
```

### Verify Configuration

1. Check docker-compose.yml for correct settings
2. Check realm-export.json for valid JSON
3. Verify all required environment variables are set
4. Check firewall rules allow port 8180
