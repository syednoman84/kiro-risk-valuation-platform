# Tenant Management Service - Migration Guide

## Overview

This guide documents the migration from tenant management in the Position Service to the centralized Tenant Management Service. This is a significant architectural change that decouples tenant management from domain services.

## Migration Strategy

The migration follows a phased approach to minimize disruption:

1. **Phase 1:** Deploy Tenant Management Service alongside Position Service
2. **Phase 2:** Update Position Service to call Tenant Service for validation
3. **Phase 3:** Remove tenant creation endpoints from Position Service
4. **Phase 4:** Verify all services work correctly
5. **Phase 5:** Decommission old tenant management code

## Breaking Changes

This migration introduces the following breaking changes that must be addressed:

### 1. Tenant Management Endpoints Removed from Position Service

**Old Endpoints (Position Service):**
- `POST /api/auth/tenants` - Create tenant
- `GET /api/auth/tenants/{id}` - Get tenant
- `DELETE /api/auth/tenants/{id}` - Delete tenant

**New Endpoints (Tenant Service):**
- `POST /api/tenants` - Create tenant
- `GET /api/tenants/{id}` - Get tenant
- `DELETE /api/tenants/{id}` - Delete tenant
- `PUT /api/tenants/{id}` - Update tenant
- `GET /api/tenants` - List tenants
- `POST /api/tenants/{id}/activate` - Activate tenant
- `POST /api/tenants/{id}/deactivate` - Deactivate tenant

**Migration Action:** Update all client code to use Tenant Service endpoints instead of Position Service endpoints.

### 2. Tenant Entity Removed from Position Service

**Impact:** Any code that imports `com.riskvaluation.positionservice.entity.Tenant` will fail to compile.

**Migration Action:** Remove all imports and references to Position Service Tenant entity. Use Tenant Service client instead.

### 3. Tenant Repository Removed from Position Service

**Impact:** Any code that injects `TenantRepository` from Position Service will fail at runtime.

**Migration Action:** Replace with `TenantServiceClient` for tenant validation and retrieval.

### 4. Tenant Validation Now Requires Network Call

**Before:** Tenant validation was local to Position Service (in-memory or database query)
**After:** Tenant validation requires HTTP call to Tenant Service

**Performance Impact:** 
- Additional network latency (~10-50ms per call)
- Potential for service unavailability if Tenant Service is down
- Mitigation: Implement caching and circuit breaker pattern

**Migration Action:** Update code to handle potential network failures and implement retry logic.

### 5. Tenant Database Schema Changes

**Before:** Tenant table in Position Service database
```sql
CREATE TABLE public.tenant (
  tenant_id VARCHAR(3) PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  schema_name VARCHAR(255) NOT NULL,
  is_active BOOLEAN NOT NULL,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL
);
```

**After:** Tenant table in Tenant Service database (same schema)
```sql
CREATE TABLE public.tenant (
  tenant_id VARCHAR(3) PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  schema_name VARCHAR(255) NOT NULL,
  is_active BOOLEAN NOT NULL,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL,
  description VARCHAR(500)
);
```

**Migration Action:** Migrate existing tenant data from Position Service database to Tenant Service database.

### 6. Audit Logging Changes

**Before:** Audit logs stored in Position Service database
**After:** Audit logs stored in Tenant Service database

**Migration Action:** Migrate existing audit logs if needed for compliance/historical records.

### 7. API Response Format Changes

**Before (Position Service):**
```json
{
  "tenantId": "ABC",
  "name": "Test Tenant",
  "schemaName": "tenant_abc",
  "isActive": true
}
```

**After (Tenant Service):**
```json
{
  "tenantId": "ABC",
  "name": "Test Tenant",
  "schemaName": "tenant_abc",
  "isActive": true,
  "createdAt": "2024-01-15T10:30:00Z",
  "updatedAt": "2024-01-15T10:30:00Z",
  "description": "Optional description"
}
```

**Migration Action:** Update client code to handle additional fields in response.

### 8. Authorization Changes

**Before:** Tenant operations required `ADMIN` role
**After:** Tenant operations require `TENANT_ADMIN` role

**Migration Action:** Update Keycloak role assignments for users who manage tenants.

## Pre-Migration Checklist

Before starting the migration, ensure:

- [ ] All existing tenants are backed up
- [ ] Keycloak is configured with tenant-management-service client
- [ ] Keycloak has `TENANT_ADMIN` role created
- [ ] PostgreSQL is running and accessible
- [ ] Tenant Management Service is built and tested
- [ ] Position Service is built and tested
- [ ] All tests pass
- [ ] Team is notified of migration window
- [ ] Breaking changes are communicated to all teams
- [ ] Client applications are updated to use new endpoints

## Data Migration Procedures

### Backup Existing Data

Before starting migration, create backups of all databases:

```bash
# Backup Position Service database
pg_dump -U postgres -d position_service > /tmp/position_service_backup.sql

# Backup Tenant Service database (if exists)
pg_dump -U postgres -d tenant_service > /tmp/tenant_service_backup.sql

# Verify backups
ls -lh /tmp/*_backup.sql
```

### Migrate Tenant Data

If you have existing tenants in the Position Service database:

```bash
# Export tenants from Position Service
psql -U postgres -d position_service -c \
  "COPY (SELECT tenant_id, name, schema_name, is_active, created_at, updated_at FROM public.tenant) TO STDOUT WITH CSV HEADER" \
  > /tmp/tenants_export.csv

# Import into Tenant Service
psql -U postgres -d tenant_service -c \
  "COPY public.tenant(tenant_id, name, schema_name, is_active, created_at, updated_at) FROM STDIN WITH CSV HEADER" \
  < /tmp/tenants_export.csv

# Verify import
psql -U postgres -d tenant_service -c "SELECT COUNT(*) FROM public.tenant;"
```

### Migrate Audit Logs

If you need to preserve audit logs:

```bash
# Export audit logs from Position Service (if they exist)
psql -U postgres -d position_service -c \
  "COPY (SELECT * FROM public.audit_log) TO STDOUT WITH CSV HEADER" \
  > /tmp/audit_logs_export.csv

# Import into Tenant Service
psql -U postgres -d tenant_service -c \
  "COPY public.audit_log FROM STDIN WITH CSV HEADER" \
  < /tmp/audit_logs_export.csv

# Verify import
psql -U postgres -d tenant_service -c "SELECT COUNT(*) FROM public.audit_log;"
```

### Verify Data Integrity

After migration, verify data integrity:

```bash
# Check tenant count matches
echo "Position Service tenant count:"
psql -U postgres -d position_service -c "SELECT COUNT(*) FROM public.tenant;"

echo "Tenant Service tenant count:"
psql -U postgres -d tenant_service -c "SELECT COUNT(*) FROM public.tenant;"

# Check for missing tenants
psql -U postgres -d position_service -c \
  "SELECT tenant_id FROM public.tenant WHERE tenant_id NOT IN (SELECT tenant_id FROM tenant_service.public.tenant);"

# Check schema existence for each tenant
psql -U postgres -d tenant_service -c \
  "SELECT tenant_id, schema_name FROM public.tenant ORDER BY tenant_id;"
```

## Phase 1: Deploy Tenant Management Service

### 1.1 Start Tenant Management Service

```bash
cd services/tenant-management-service
docker-compose up -d
```

This starts:
- PostgreSQL database
- Tenant Management Service on port 8081

### 1.2 Verify Service is Running

```bash
curl -X GET http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>"
```

Expected response: 200 OK with empty tenant list

### 1.3 Migrate Existing Tenants

If you have existing tenants in the Position Service database, migrate them:

```bash
# Export existing tenants from Position Service
psql -U postgres -d position_service -c \
  "SELECT tenant_id, name, schema_name, is_active, created_at, updated_at FROM tenant" \
  > /tmp/existing_tenants.sql

# Import into Tenant Service database
psql -U postgres -d tenant_service < /tmp/existing_tenants.sql
```

Or use the migration script:

```bash
bash services/tenant-management-service/scripts/migrate-tenants.sh
```

### 1.4 Verify Migration

```bash
# Check Tenant Service has all tenants
curl -X GET "http://localhost:8081/api/tenants?page=0&size=100" \
  -H "Authorization: Bearer <token>"

# Verify tenant count matches
psql -U postgres -d tenant_service -c "SELECT COUNT(*) FROM tenant;"
```

## Phase 2: Update Position Service

### 2.1 Add Tenant Service Client Dependency

Update Position Service `pom.xml`:

```xml
<dependency>
  <groupId>com.riskvaluation</groupId>
  <artifactId>inter-service-client</artifactId>
  <version>1.0.0</version>
</dependency>
```

### 2.2 Configure Tenant Service URL

Update Position Service `application.yml`:

```yaml
tenant-service:
  url: http://localhost:8081
  client-id: position-service
  client-secret: <client-secret>
```

### 2.3 Update Tenant Validation

Update `TenantContextValidator` to call Tenant Service:

```java
@Component
public class TenantContextValidator {
  
  @Autowired
  private TenantServiceClient tenantServiceClient;
  
  public void validateTenantContext(String tenantId) {
    // Call Tenant Service to validate tenant
    Tenant tenant = tenantServiceClient.validateTenant(tenantId);
    
    if (tenant == null || !tenant.isActive()) {
      throw new TenantContextException("Tenant is inactive");
    }
  }
}
```

### 2.4 Update Tests

Update Position Service tests to mock `TenantServiceClient`:

```java
@MockBean
private TenantServiceClient tenantServiceClient;

@Before
public void setup() {
  Tenant tenant = new Tenant();
  tenant.setTenantId("ABC");
  tenant.setActive(true);
  
  when(tenantServiceClient.validateTenant("ABC"))
    .thenReturn(tenant);
}
```

### 2.5 Rebuild and Test

```bash
cd services/position-management-service
mvn clean install
mvn test
```

Verify all tests pass.

## Phase 3: Remove Tenant Creation Endpoints

### 3.1 Remove Tenant Controller

Delete `TenantController` from Position Service:

```bash
rm services/position-management-service/src/main/java/com/riskvaluation/positionservice/controller/TenantController.java
```

### 3.2 Remove Tenant Service Methods

Remove tenant creation methods from Position Service:

- Remove `createTenant()` method
- Remove `getTenant()` method
- Remove `deleteTenant()` method
- Remove `updateTenant()` method

### 3.3 Remove Tenant Repository

Delete `TenantRepository` from Position Service:

```bash
rm services/position-management-service/src/main/java/com/riskvaluation/positionservice/repository/TenantRepository.java
```

### 3.4 Remove Tenant Entity

Delete `Tenant` entity from Position Service:

```bash
rm services/position-management-service/src/main/java/com/riskvaluation/positionservice/entity/Tenant.java
```

### 3.5 Update Database Schema

Remove tenant table from Position Service database:

```sql
DROP TABLE IF EXISTS position_service.public.tenant;
```

Or use a Flyway migration:

```sql
-- V4__remove_tenant_table.sql
DROP TABLE IF EXISTS public.tenant;
```

### 3.6 Rebuild and Test

```bash
cd services/position-management-service
mvn clean install
mvn test
```

Verify all tests pass and no compilation errors.

## Phase 4: Verify Integration

### 4.1 Start All Services

```bash
# Start Keycloak
docker run -d -p 8080:8080 \
  -e KEYCLOAK_ADMIN=admin \
  -e KEYCLOAK_ADMIN_PASSWORD=admin \
  quay.io/keycloak/keycloak:latest start-dev

# Start Tenant Service
cd services/tenant-management-service
docker-compose up -d

# Start Position Service
cd services/position-management-service
docker-compose up -d
```

### 4.2 Test Tenant Creation

```bash
# Create tenant via Tenant Service
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Test Tenant"
  }'
```

### 4.3 Test Position Creation

```bash
# Create position via Position Service
curl -X POST http://localhost:8080/api/positions \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test Position",
    "description": "A test position"
  }'
```

### 4.4 Verify Tenant Isolation

```bash
# Create another tenant
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "XYZ",
    "name": "Another Tenant"
  }'

# Try to access ABC's position from XYZ context
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: XYZ"

# Should return empty list (no positions in XYZ schema)
```

### 4.5 Verify Audit Logging

```bash
# Check audit logs
curl -X GET http://localhost:8081/api/audit-logs \
  -H "Authorization: Bearer <token>"

# Should show all tenant operations
```

## Phase 5: Decommission Old Code

### 5.1 Remove Migration Scripts

Delete old tenant migration scripts:

```bash
rm services/position-management-service/scripts/migrate-tenants.sh
```

### 5.2 Update Documentation

Update all documentation to reference Tenant Service:

- Update README.md
- Update API documentation
- Update architecture diagrams
- Update deployment guides

### 5.3 Archive Old Code

Archive old tenant management code for reference:

```bash
mkdir -p archive/tenant-management-old
cp -r services/position-management-service/src/main/java/com/riskvaluation/positionservice/entity/Tenant.java archive/tenant-management-old/
cp -r services/position-management-service/src/main/java/com/riskvaluation/positionservice/repository/TenantRepository.java archive/tenant-management-old/
```

## Rollback Procedure

If issues occur during migration, follow this rollback procedure:

### 5.1 Stop New Services

```bash
# Stop Tenant Service
cd services/tenant-management-service
docker-compose down

# Stop Position Service
cd services/position-management-service
docker-compose down
```

### 5.2 Restore Old Code

```bash
# Restore old Position Service code
git checkout HEAD -- services/position-management-service/src/main/java/com/riskvaluation/positionservice/entity/Tenant.java
git checkout HEAD -- services/position-management-service/src/main/java/com/riskvaluation/positionservice/repository/TenantRepository.java
git checkout HEAD -- services/position-management-service/src/main/java/com/riskvaluation/positionservice/controller/TenantController.java
```

### 5.3 Restore Database

```bash
# Restore Position Service database from backup
psql -U postgres -d position_service < /tmp/position_service_backup.sql
```

### 5.4 Restart Old Services

```bash
cd services/position-management-service
docker-compose up -d
```

### 5.5 Verify Rollback

```bash
# Test old endpoints
curl -X GET http://localhost:8080/api/tenants \
  -H "Authorization: Bearer <token>"
```

## Testing Procedures

### Unit Testing

Before migration, ensure all unit tests pass:

```bash
# Tenant Service unit tests
cd services/tenant-management-service
mvn test

# Position Service unit tests
cd services/position-management-service
mvn test
```

Expected result: All tests pass with no failures.

### Integration Testing

After migration, run integration tests:

```bash
# Tenant Service integration tests
cd services/tenant-management-service
mvn verify

# Position Service integration tests
cd services/position-management-service
mvn verify
```

Expected result: All integration tests pass.

### Property-Based Testing

Run property-based tests to verify correctness properties:

```bash
# Tenant Service property tests
cd services/tenant-management-service
mvn test -Dgroups=property-test
```

Expected result: All property tests pass with 100+ iterations each.

### Manual Testing

#### 1. Tenant Creation Test

```bash
# Create a new tenant
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "TST",
    "name": "Test Tenant",
    "description": "Migration test tenant"
  }'

# Expected: 201 Created with tenant data
# Verify: Schema tenant_tst is created in database
psql -U postgres -d tenant_service -c "\dn" | grep tenant_tst
```

#### 2. Tenant Retrieval Test

```bash
# Retrieve the created tenant
curl -X GET http://localhost:8081/api/tenants/TST \
  -H "Authorization: Bearer <token>"

# Expected: 200 OK with tenant data
```

#### 3. Position Creation Test

```bash
# Create a position in the tenant schema
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: TST" \
  -F "file=@test-position.csv"

# Expected: 201 Created with position data
# Verify: Position is stored in tenant_tst schema
psql -U postgres -d position_service -c "SELECT * FROM tenant_tst.position;"
```

#### 4. Tenant Isolation Test

```bash
# Create another tenant
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ISO",
    "name": "Isolation Test Tenant"
  }'

# Try to access TST's position from ISO context
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ISO"

# Expected: 200 OK with empty list (no positions in ISO schema)
```

#### 5. Tenant Deactivation Test

```bash
# Deactivate the test tenant
curl -X POST http://localhost:8081/api/tenants/TST/deactivate \
  -H "Authorization: Bearer <token>"

# Expected: 200 OK with tenant data (isActive: false)

# Try to create position in deactivated tenant
curl -X POST http://localhost:8080/api/positions/upload \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: TST" \
  -F "file=@test-position.csv"

# Expected: 403 Forbidden (tenant is inactive)
```

#### 6. Audit Logging Test

```bash
# Query audit logs
curl -X GET http://localhost:8081/api/audit-logs \
  -H "Authorization: Bearer <token>"

# Expected: 200 OK with audit log entries
# Verify: Logs include tenant creation, deactivation, and position operations
```

#### 7. Authorization Test

```bash
# Try to create tenant without TENANT_ADMIN role
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <viewer-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "UNZ",
    "name": "Unauthorized Tenant"
  }'

# Expected: 403 Forbidden (insufficient permissions)
```

#### 8. Error Handling Test

```bash
# Try to create tenant with invalid ID (not 3 letters)
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABCD",
    "name": "Invalid Tenant"
  }'

# Expected: 400 Bad Request with error message

# Try to create duplicate tenant
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "TST",
    "name": "Duplicate Tenant"
  }'

# Expected: 409 Conflict with error message
```

### End-to-End Testing

Run the complete end-to-end test suite:

```bash
# Start all services
docker-compose up -d

# Run end-to-end tests
bash services/tenant-management-service/scripts/e2e-tests.sh

# Expected: All tests pass
```

## Testing Checklist

After migration, verify:

- [ ] Tenant Service is running and accessible
- [ ] Position Service is running and accessible
- [ ] All existing tenants are migrated
- [ ] New tenants can be created via Tenant Service
- [ ] Positions can be created in tenant schemas
- [ ] Tenant isolation is working
- [ ] Audit logs are being recorded
- [ ] All unit tests pass
- [ ] All integration tests pass
- [ ] All property-based tests pass
- [ ] Manual testing procedures completed
- [ ] End-to-end testing completed
- [ ] No compilation errors
- [ ] No runtime errors in logs
- [ ] Performance is acceptable (< 100ms latency for tenant validation)

## Performance Considerations

### Before Migration

- Tenant operations were local to Position Service
- No inter-service communication overhead

### After Migration

- Tenant operations require HTTP call to Tenant Service
- Additional network latency
- Potential for service unavailability if Tenant Service is down

### Mitigation Strategies

1. **Caching:** Cache tenant metadata in Position Service
2. **Retry Logic:** Implement retry with exponential backoff
3. **Circuit Breaker:** Use circuit breaker pattern for resilience
4. **Monitoring:** Monitor inter-service communication latency

## Monitoring and Validation During Migration

### Health Checks

Monitor service health during migration:

```bash
# Check Tenant Service health
curl -X GET http://localhost:8081/actuator/health

# Check Position Service health
curl -X GET http://localhost:8080/actuator/health

# Expected: {"status":"UP"}
```

### Database Connectivity

Verify database connectivity:

```bash
# Check Tenant Service database
psql -U postgres -d tenant_service -c "SELECT 1;"

# Check Position Service database
psql -U postgres -d position_service -c "SELECT 1;"

# Expected: 1 (success)
```

### Service Logs

Monitor service logs for errors:

```bash
# Tail Tenant Service logs
docker logs -f tenant-management-service

# Tail Position Service logs
docker logs -f position-service

# Look for ERROR or WARN messages
```

### Performance Monitoring

Monitor performance during migration:

```bash
# Check inter-service call latency
curl -w "@curl-format.txt" -o /dev/null -s http://localhost:8080/api/positions \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"

# Expected: < 100ms response time
```

### Data Consistency Checks

Verify data consistency:

```bash
# Check tenant count consistency
psql -U postgres -d tenant_service -c \
  "SELECT COUNT(*) as tenant_count FROM public.tenant;"

# Check schema existence
psql -U postgres -d tenant_service -c \
  "SELECT schema_name FROM information_schema.schemata WHERE schema_name LIKE 'tenant_%' ORDER BY schema_name;"

# Check for orphaned schemas (schemas without tenant records)
psql -U postgres -d tenant_service -c \
  "SELECT schema_name FROM information_schema.schemata s 
   WHERE schema_name LIKE 'tenant_%' 
   AND NOT EXISTS (SELECT 1 FROM public.tenant WHERE schema_name = s.schema_name);"
```

## Troubleshooting

### Tenant Service Not Responding

```bash
# Check if service is running
docker ps | grep tenant-management-service

# Check logs
docker logs tenant-management-service

# Verify database connectivity
psql -U postgres -d tenant_service -c "SELECT COUNT(*) FROM tenant;"
```

### Position Service Can't Connect to Tenant Service

```bash
# Check network connectivity
curl -X GET http://localhost:8081/api/tenants

# Check firewall rules
sudo ufw status

# Check service configuration
cat services/position-management-service/application.yml | grep tenant-service
```

### Tenant Isolation Not Working

```bash
# Verify schemas exist
psql -U postgres -c "\dn" | grep tenant_

# Verify schema permissions
psql -U postgres -d tenant_service -c "SELECT schema_name FROM information_schema.schemata WHERE schema_name LIKE 'tenant_%';"
```

### Audit Logs Not Recording

```bash
# Check audit log table
psql -U postgres -d tenant_service -c "SELECT COUNT(*) FROM audit_log;"

# Check for errors in logs
docker logs tenant-management-service | grep -i error
```

## Communication and Stakeholder Management

### Pre-Migration Communication

Before starting migration, communicate with all stakeholders:

1. **Development Teams**
   - Notify about breaking changes
   - Share new API endpoints
   - Provide migration timeline
   - Schedule training sessions

2. **Operations Teams**
   - Provide deployment procedures
   - Share monitoring and alerting setup
   - Document rollback procedures
   - Schedule on-call coverage

3. **Product Teams**
   - Explain architectural benefits
   - Discuss performance implications
   - Plan feature releases around migration
   - Coordinate with other services

### Migration Window

Schedule migration during low-traffic period:

- **Recommended:** Off-peak hours (e.g., 2 AM - 6 AM)
- **Duration:** 2-4 hours
- **Rollback Plan:** Ready to rollback within 30 minutes
- **Communication:** Notify all stakeholders of start/end times

### Post-Migration Communication

After successful migration:

1. **Announce Success**
   - Send completion notification
   - Share metrics and results
   - Thank teams for participation

2. **Document Lessons Learned**
   - Identify what went well
   - Document issues encountered
   - Plan improvements for future migrations

3. **Update Documentation**
   - Update all internal wikis
   - Update API documentation
   - Update architecture diagrams
   - Update deployment guides

## Rollback Decision Criteria

Rollback should be initiated if:

- [ ] Tenant Service is unavailable for > 5 minutes
- [ ] Position Service cannot connect to Tenant Service
- [ ] Data corruption is detected
- [ ] Critical functionality is broken
- [ ] Performance degradation > 50%
- [ ] More than 10% of requests are failing

## Success Criteria

Migration is successful when:

- [ ] All services are running and healthy
- [ ] All existing tenants are migrated
- [ ] All tests pass (unit, integration, property-based)
- [ ] Tenant isolation is verified
- [ ] Audit logging is working
- [ ] Performance is acceptable (< 100ms latency)
- [ ] No critical errors in logs
- [ ] All stakeholders confirm success

## Post-Migration Tasks

After successful migration:

1. **Monitor for 24 hours**
   - Watch for errors and anomalies
   - Monitor performance metrics
   - Check audit logs for issues

2. **Decommission Old Code**
   - Remove old tenant management code
   - Archive for reference
   - Update documentation

3. **Plan Future Improvements**
   - Implement caching for tenant metadata
   - Add circuit breaker for resilience
   - Implement distributed tracing
   - Plan for additional services

## Next Steps

- Read [SETUP.md](SETUP.md) for setup instructions
- Read [API.md](API.md) for API documentation
- Read [ARCHITECTURE.md](ARCHITECTURE.md) for architecture overview
- Read [TROUBLESHOOTING.md](TROUBLESHOOTING.md) for common issues
