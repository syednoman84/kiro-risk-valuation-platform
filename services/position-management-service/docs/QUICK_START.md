# Quick Start - 5 Minutes to Running

## TL;DR - Get it Running Now

```bash
# Terminal 1: Start database
cd services/position-management-service
docker-compose up -d postgres

# Terminal 2: Run application
cd services/position-management-service
mvn spring-boot:run

# Terminal 3: Test it
# Create tenant
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId":"ABC","name":"Acme Corp"}'

# Get token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{"userId":"user1","username":"alice","tenantId":"ABC"}' | jq -r '.token')

# Use token
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN"
```

## Common Commands

### Setup

```bash
# Start database
docker-compose up -d postgres

# Build project
mvn clean install

# Run application
mvn spring-boot:run

# Run tests
mvn test

# Stop everything
docker-compose down
```

### API Calls

```bash
# Create tenant
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId":"ABC","name":"Acme","description":"Main"}'

# Get tenant
curl http://localhost:8080/api/auth/tenants/ABC

# Delete tenant
curl -X DELETE http://localhost:8080/api/auth/tenants/ABC

# Generate token
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{"userId":"u1","username":"alice","tenantId":"ABC"}'

# Health check
curl http://localhost:8080/api/actuator/health
```

### Database

```bash
# Connect to database
docker-compose exec postgres psql -U postgres -d position_db

# List tenants
SELECT * FROM public.tenant;

# List schemas
\dn

# Exit
\q
```

## What You Get

- ✅ JWT authentication on all endpoints
- ✅ Schema-per-tenant multi-tenancy
- ✅ 3-letter tenant IDs (ABC, XYZ, etc.)
- ✅ Tenant names and descriptions
- ✅ Complete data isolation
- ✅ 42 passing tests
- ✅ Full REST API

## Key Endpoints

| Method | Endpoint | Purpose |
|--------|----------|---------|
| POST | `/api/auth/tenants` | Create tenant |
| GET | `/api/auth/tenants/{id}` | Get tenant |
| DELETE | `/api/auth/tenants/{id}` | Delete tenant |
| POST | `/api/auth/token` | Generate JWT token |
| GET | `/api/actuator/health` | Health check |

## Tenant ID Rules

- Exactly 3 letters (a-z, A-Z)
- Case-insensitive (ABC = abc)
- Must be unique
- Examples: ABC, XYZ, acme, BNK

## Tenant Name Rules

- Any string (no restrictions)
- Can have spaces, special chars, numbers
- Examples: "Acme Corp", "Bank of America", "Insurance Co. Ltd."

## Default Credentials

- Database: `postgres` / `postgres`
- Database name: `position_db`
- Port: `5432`

## Ports

- Application: `8080`
- PostgreSQL: `5432`

## Troubleshooting

| Issue | Solution |
|-------|----------|
| Port 8080 in use | `lsof -ti:8080 \| xargs kill -9` |
| DB connection failed | `docker-compose logs postgres` |
| Tests failing | `mvn clean install` |
| Out of memory | `export MAVEN_OPTS="-Xmx1024m"` |

## Next Steps

1. Read [LOCAL_TESTING_GUIDE.md](LOCAL_TESTING_GUIDE.md) for detailed testing
2. Read [TENANT_MANAGEMENT.md](TENANT_MANAGEMENT.md) for tenant operations
3. Read [JWT_AND_MULTITENANCY.md](JWT_AND_MULTITENANCY.md) for architecture
4. Check [README.md](README.md) for full documentation

