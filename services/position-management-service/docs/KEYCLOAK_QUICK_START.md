# Keycloak Integration - Quick Start (5 Minutes)

Get Position Management Service running with Keycloak in 5 minutes.

## Prerequisites Check

```bash
java -version          # Should be 17+
mvn -version          # Should be 3.8.0+
docker --version      # Should be installed
docker-compose --version  # Should be installed
```

## Step 1: Start Keycloak (1 minute)

**Terminal 1:**
```bash
cd services/keycloak-auth-service
docker-compose up -d
sleep 30  # Wait for startup
curl http://localhost:8180/realms/risk-valuation
```

✅ Should return JSON with realm configuration

## Step 2: Start PostgreSQL (1 minute)

**Terminal 2:**
```bash
cd services/position-management-service
docker-compose up -d postgres
sleep 10  # Wait for startup
docker-compose exec postgres psql -U postgres -d position_db -c "SELECT 1"
```

✅ Should return `1`

## Step 3: Start Position Service (1 minute)

**Terminal 3:**
```bash
cd services/position-management-service
mvn clean install
mvn spring-boot:run
```

✅ Wait for: `Started PositionManagementServiceApplication`

## Step 4: Create Tenants (1 minute)

**Terminal 4:**
```bash
# Create tenant ABC
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId":"ABC","name":"Acme Corp"}'

# Create tenant XYZ
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId":"XYZ","name":"XYZ Bank"}'
```

✅ Both should return 201 Created

## Step 5: Get OAuth2 Token (1 minute)

```bash
# Get token for alice (admin)
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<your-secret>&username=alice&password=alice123" | jq -r '.access_token')

echo "Token: $TOKEN"

# Verify token
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.'
```

✅ Should show token claims with roles and tenant_id

## Step 6: Test API (1 minute)

```bash
# List positions (should work - all roles can retrieve)
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC"

# Expected: 200 OK with empty positions array
```

✅ Should return 200 OK

## Done! ✅

You now have:
- ✅ Keycloak running with OAuth2
- ✅ Position Management Service running
- ✅ PostgreSQL with tenant schemas
- ✅ OAuth2 tokens working
- ✅ API endpoints accessible

## Next Steps

### Option 1: Run Full Test Suite (5 minutes)
```bash
cd services/position-management-service
mvn test
```

### Option 2: Follow Complete Guide (45 minutes)
→ Read: [END_TO_END_KEYCLOAK_TESTING.md](END_TO_END_KEYCLOAK_TESTING.md)

### Option 3: Use Checklist (30 minutes)
→ Read: [KEYCLOAK_TESTING_CHECKLIST.md](KEYCLOAK_TESTING_CHECKLIST.md)

### Option 4: Troubleshoot Issues
→ Read: [KEYCLOAK_TROUBLESHOOTING.md](KEYCLOAK_TROUBLESHOOTING.md)

## Common Issues

### "Connection refused" on Keycloak
```bash
# Keycloak not started yet, wait 30 seconds
sleep 30
curl http://localhost:8180/realms/risk-valuation
```

### "Port already in use"
```bash
# Kill process using port
lsof -ti:8080 | xargs kill -9
lsof -ti:8180 | xargs kill -9
lsof -ti:5432 | xargs kill -9
```

### "Cannot get token"
```bash
# Verify Keycloak is running
curl http://localhost:8180/realms/risk-valuation

# Check client secret is correct
# Default: <your-secret> (check docker-compose.yml)
```

### "Invalid token signature"
```bash
# Token might be expired, get a new one
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<your-secret>&username=alice&password=alice123" | jq -r '.access_token')
```

## Cleanup

```bash
# Stop Position Service (Ctrl+C in Terminal 3)

# Stop PostgreSQL
cd services/position-management-service
docker-compose down

# Stop Keycloak
cd services/keycloak-auth-service
docker-compose down
```

## Quick Commands Reference

```bash
# Check service health
curl http://localhost:8080/api/actuator/health

# Check Keycloak
curl http://localhost:8180/realms/risk-valuation

# Get token
curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=alice&password=alice123" | jq -r '.access_token'

# Decode token
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.'

# List positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC"

# Run tests
mvn test

# View logs
tail -f logs/position-service.log
docker-compose logs -f keycloak
docker-compose logs -f postgres
```

---

**Total Time:** 5 minutes ⏱️
**Status:** Ready to test ✅

For more details, see [KEYCLOAK_TESTING_GUIDE_INDEX.md](KEYCLOAK_TESTING_GUIDE_INDEX.md)
