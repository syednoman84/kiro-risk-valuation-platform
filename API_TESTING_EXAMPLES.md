# API Testing Examples

This guide provides curl examples for testing all services locally.

## Prerequisites

- All services running (see QUICK_START.md)
- `curl` installed
- `jq` installed (for JSON parsing)

## 1. Keycloak OAuth2 Authentication

### Get Access Token (Client Credentials Flow)

```bash
# Position Service Client
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials"

# Response:
# {
#   "access_token": "eyJhbGc...",
#   "expires_in": 300,
#   "refresh_expires_in": 0,
#   "token_type": "Bearer",
#   "not-before-policy": 0,
#   "scope": "profile email"
# }
```

### Get Token and Save to Variable

```bash
# Save token to variable
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials" | jq -r '.access_token')

echo "Token: $TOKEN"
```

### Verify Token

```bash
curl -X GET http://localhost:8180/realms/risk-valuation/protocol/openid-connect/userinfo \
  -H "Authorization: Bearer $TOKEN"
```

---

## 2. Tenant Management Service

### List All Tenants

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials" | jq -r '.access_token')

curl -X GET http://localhost:8081/api/tenants \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" | jq .
```

### Get Specific Tenant

```bash
curl -X GET http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" | jq .
```

### Create New Tenant

```bash
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "XYZ",
    "name": "Test Tenant",
    "schemaName": "tenant_xyz",
    "description": "A test tenant"
  }' | jq .
```

### Update Tenant

```bash
curl -X PUT http://localhost:8081/api/tenants/XYZ \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Updated Tenant Name",
    "description": "Updated description"
  }' | jq .
```

### Activate Tenant

```bash
curl -X POST http://localhost:8081/api/tenants/XYZ/activate \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" | jq .
```

### Deactivate Tenant

```bash
curl -X POST http://localhost:8081/api/tenants/XYZ/deactivate \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" | jq .
```

### Delete Tenant

```bash
curl -X DELETE http://localhost:8081/api/tenants/XYZ \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json"
```

### Health Check

```bash
curl -X GET http://localhost:8081/actuator/health | jq .
```

---

## 3. Position Management Service

### List All Positions

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials" | jq -r '.access_token')

curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" | jq .
```

### Get Specific Position

```bash
curl -X GET http://localhost:8080/api/positions/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" | jq .
```

### Create New Position

```bash
curl -X POST http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Senior Analyst",
    "description": "Senior analyst position",
    "department": "Analytics",
    "level": "Senior"
  }' | jq .
```

### Update Position

```bash
curl -X PUT http://localhost:8080/api/positions/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Lead Analyst",
    "description": "Lead analyst position",
    "department": "Analytics",
    "level": "Lead"
  }' | jq .
```

### Delete Position

```bash
curl -X DELETE http://localhost:8080/api/positions/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json"
```

### Health Check

```bash
curl -X GET http://localhost:8080/actuator/health | jq .
```

---

## 4. Audit Logging Service

### List Audit Logs

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials" | jq -r '.access_token')

curl -X GET http://localhost:8082/api/audit-logs \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" | jq .
```

### Get Specific Audit Log

```bash
curl -X GET http://localhost:8082/api/audit-logs/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" | jq .
```

### Create Audit Log Entry

```bash
curl -X POST http://localhost:8082/api/audit-logs \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{
    "action": "CREATE",
    "resource": "POSITION",
    "status": "SUCCESS",
    "details": "Created new position"
  }' | jq .
```

### Health Check

```bash
curl -X GET http://localhost:8082/actuator/health | jq .
```

---

## 5. Batch Testing Script

Create a file `test-apis.sh`:

```bash
#!/bin/bash

# Colors
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m'

echo -e "${BLUE}Getting OAuth2 Token...${NC}"
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials" | jq -r '.access_token')

echo -e "${GREEN}✓ Token obtained${NC}"
echo

echo -e "${BLUE}Testing Tenant Service...${NC}"
curl -s -X GET http://localhost:8081/api/tenants \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" | jq .
echo -e "${GREEN}✓ Tenant Service OK${NC}"
echo

echo -e "${BLUE}Testing Position Service...${NC}"
curl -s -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" | jq .
echo -e "${GREEN}✓ Position Service OK${NC}"
echo

echo -e "${BLUE}Testing Audit Service...${NC}"
curl -s -X GET http://localhost:8082/api/audit-logs \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" | jq .
echo -e "${GREEN}✓ Audit Service OK${NC}"
echo

echo -e "${GREEN}All services tested successfully!${NC}"
```

Run it:
```bash
chmod +x test-apis.sh
./test-apis.sh
```

---

## 6. Common Response Codes

| Code | Meaning |
|------|---------|
| 200 | OK - Request successful |
| 201 | Created - Resource created |
| 204 | No Content - Successful deletion |
| 400 | Bad Request - Invalid input |
| 401 | Unauthorized - Missing/invalid token |
| 403 | Forbidden - Insufficient permissions |
| 404 | Not Found - Resource not found |
| 500 | Internal Server Error |

---

## 7. Error Handling

### Missing Token
```bash
curl -X GET http://localhost:8081/api/tenants
# Response: 401 Unauthorized
```

### Invalid Tenant Context
```bash
curl -X GET http://localhost:8081/api/tenants \
  -H "Authorization: Bearer $TOKEN"
# Response: 400 Bad Request - Tenant context required
```

### Invalid Request Body
```bash
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{"invalid": "data"}'
# Response: 400 Bad Request - Validation failed
```

---

## 8. Performance Testing

### Load Test Tenant Service

```bash
# Install Apache Bench
# macOS: brew install httpd
# Linux: sudo apt-get install apache2-utils

TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=position-service" \
  -d "client_secret=position-service-secret" \
  -d "grant_type=client_credentials" | jq -r '.access_token')

ab -n 100 -c 10 \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  http://localhost:8081/api/tenants
```

---

## 9. Debugging Tips

### Pretty Print JSON
```bash
curl -s http://localhost:8081/api/tenants | jq .
```

### Show Response Headers
```bash
curl -i http://localhost:8081/api/tenants
```

### Show Request and Response
```bash
curl -v http://localhost:8081/api/tenants
```

### Save Response to File
```bash
curl -s http://localhost:8081/api/tenants > response.json
```

### Test with Custom Headers
```bash
curl -X GET http://localhost:8081/api/tenants \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "X-Custom-Header: value"
```

---

## 10. Postman Collection

Import the provided Postman collections:
- `services/keycloak-auth-service/OAuth2_Keycloak_Testing.postman_collection.json`
- `services/keycloak-auth-service/OAuth2_Advanced_Testing.postman_collection.json`

These collections contain pre-configured requests for all services.

