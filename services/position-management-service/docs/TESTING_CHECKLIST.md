# Local Testing Checklist

Use this checklist to verify all functionality works correctly in your local environment.

## Pre-Testing Setup

- [ ] Java 17+ installed (`java -version`)
- [ ] Maven 3.8.0+ installed (`mvn -version`)
- [ ] Docker installed (`docker --version`)
- [ ] Docker Compose installed (`docker-compose --version`)
- [ ] PostgreSQL client installed (optional, `psql --version`)
- [ ] curl installed (`curl --version`)
- [ ] Postman installed (optional, for API testing)

## Phase 1: Environment Setup

### Database Setup
- [ ] Navigate to `services/position-management-service`
- [ ] Start PostgreSQL: `docker-compose up -d postgres`
- [ ] Wait for PostgreSQL to be healthy: `docker-compose logs postgres`
- [ ] Verify PostgreSQL is running: `docker-compose ps`

### Project Build
- [ ] Build project: `mvn clean install`
- [ ] Verify build succeeds: `BUILD SUCCESS`
- [ ] Verify all 42 tests pass: `Tests run: 42, Failures: 0`

### Application Start
- [ ] Run application: `mvn spring-boot:run`
- [ ] Wait for startup: `Started PositionManagementServiceApplication`
- [ ] Verify port 8080 is listening: `lsof -i :8080`

## Phase 2: Basic Functionality

### Health Check
- [ ] Health endpoint responds: `curl http://localhost:8080/api/actuator/health`
- [ ] Response status is UP

### Tenant Creation
- [ ] Create tenant ABC: `curl -X POST http://localhost:8080/api/auth/tenants ...`
- [ ] Response status is 201 Created
- [ ] Response contains tenantId: "ABC"
- [ ] Response contains schemaName: "tenant_abc"
- [ ] Response contains isActive: true

- [ ] Create tenant XYZ: `curl -X POST http://localhost:8080/api/auth/tenants ...`
- [ ] Response status is 201 Created
- [ ] Response contains tenantId: "XYZ"

### Tenant Retrieval
- [ ] Get tenant ABC: `curl http://localhost:8080/api/auth/tenants/ABC`
- [ ] Response status is 200 OK
- [ ] Response contains name: "Acme Corporation"
- [ ] Response contains description

- [ ] Get tenant XYZ: `curl http://localhost:8080/api/auth/tenants/XYZ`
- [ ] Response status is 200 OK

## Phase 3: JWT Authentication

### Token Generation
- [ ] Generate token for ABC: `curl -X POST http://localhost:8080/api/auth/token ...`
- [ ] Response status is 200 OK
- [ ] Response contains token field
- [ ] Response contains userId: "user-1"
- [ ] Response contains username: "alice"
- [ ] Response contains tenantId: "ABC"

- [ ] Generate token for XYZ: `curl -X POST http://localhost:8080/api/auth/token ...`
- [ ] Response status is 200 OK
- [ ] Response contains different token than ABC

### Token Validation
- [ ] Save ABC token to variable: `TOKEN_ABC="..."`
- [ ] Save XYZ token to variable: `TOKEN_XYZ="..."`
- [ ] Tokens are different (verify by comparing)

## Phase 4: Multi-Tenancy Isolation

### Protected Endpoint Access
- [ ] Access protected endpoint with ABC token: `curl -H "Authorization: Bearer $TOKEN_ABC" ...`
- [ ] Response status is 200 OK

- [ ] Access protected endpoint with XYZ token: `curl -H "Authorization: Bearer $TOKEN_XYZ" ...`
- [ ] Response status is 200 OK

### Missing Token
- [ ] Access protected endpoint without token: `curl http://localhost:8080/api/positions`
- [ ] Response status is 401 Unauthorized
- [ ] Response contains error message

### Invalid Token
- [ ] Access protected endpoint with invalid token: `curl -H "Authorization: Bearer invalid" ...`
- [ ] Response status is 401 Unauthorized

## Phase 5: Error Handling

### Invalid Tenant ID
- [ ] Try to create tenant with 4 letters: `curl -X POST ... -d '{"tenantId":"ABCD",...}'`
- [ ] Response status is 400 Bad Request
- [ ] Response contains errorCode: "INVALID_TENANT_ID"
- [ ] Response contains helpful message

- [ ] Try to create tenant with 2 letters: `curl -X POST ... -d '{"tenantId":"AB",...}'`
- [ ] Response status is 400 Bad Request

- [ ] Try to create tenant with numbers: `curl -X POST ... -d '{"tenantId":"123",...}'`
- [ ] Response status is 400 Bad Request

### Duplicate Tenant
- [ ] Try to create duplicate ABC: `curl -X POST ... -d '{"tenantId":"ABC",...}'`
- [ ] Response status is 409 Conflict
- [ ] Response contains errorCode: "TENANT_ALREADY_EXISTS"

### Non-Existent Tenant
- [ ] Try to get non-existent tenant: `curl http://localhost:8080/api/auth/tenants/ZZZ`
- [ ] Response status is 404 Not Found
- [ ] Response contains errorCode: "TENANT_NOT_FOUND"

- [ ] Try to generate token for non-existent tenant: `curl -X POST ... -d '{"tenantId":"ZZZ",...}'`
- [ ] Response status is 404 Not Found

### Empty Fields
- [ ] Try to create tenant with empty tenantId: `curl -X POST ... -d '{"tenantId":"",...}'`
- [ ] Response status is 400 Bad Request

- [ ] Try to create tenant with empty name: `curl -X POST ... -d '{"tenantId":"ABC","name":""}'`
- [ ] Response status is 400 Bad Request

- [ ] Try to generate token with empty userId: `curl -X POST ... -d '{"userId":"",...}'`
- [ ] Response status is 400 Bad Request

## Phase 6: Database Verification

### Connect to Database
- [ ] Connect to PostgreSQL: `docker-compose exec postgres psql -U postgres -d position_db`
- [ ] Connection successful

### Verify Tenants
- [ ] List tenants: `SELECT * FROM public.tenant;`
- [ ] Result shows ABC and XYZ tenants
- [ ] Columns include: tenant_id, name, description, is_active, created_at, updated_at

### Verify Schemas
- [ ] List schemas: `\dn`
- [ ] Result shows: public, tenant_abc, tenant_xyz
- [ ] No other tenant schemas present

### Verify Schema Isolation
- [ ] Check ABC schema tables: `\dt tenant_abc.*`
- [ ] Result shows tenant-specific tables

- [ ] Check XYZ schema tables: `\dt tenant_xyz.*`
- [ ] Result shows tenant-specific tables

- [ ] Verify tables are different between schemas

### Disconnect
- [ ] Exit psql: `\q`
- [ ] Connection closed

## Phase 7: Tenant Deletion

### Delete Tenant
- [ ] Delete ABC tenant: `curl -X DELETE http://localhost:8080/api/auth/tenants/ABC`
- [ ] Response status is 200 OK
- [ ] Response contains message: "Tenant deleted successfully"

### Verify Deletion
- [ ] Try to get deleted tenant: `curl http://localhost:8080/api/auth/tenants/ABC`
- [ ] Response status is 404 Not Found

- [ ] Connect to database: `docker-compose exec postgres psql -U postgres -d position_db`
- [ ] Query deleted tenant: `SELECT * FROM public.tenant WHERE tenant_id = 'ABC';`
- [ ] Result shows no rows

- [ ] List schemas: `\dn`
- [ ] Result shows tenant_abc is gone
- [ ] Result still shows tenant_xyz

- [ ] Exit psql: `\q`

## Phase 8: Automated Testing

### Run All Tests
- [ ] Run tests: `mvn test`
- [ ] All tests pass: `Tests run: 42, Failures: 0, Errors: 0`

### Run Specific Test Class
- [ ] Run security tests: `mvn test -Dtest=MultiTenancySecurityTest`
- [ ] All security tests pass

### Test Coverage
- [ ] Generate coverage report: `mvn test jacoco:report`
- [ ] Report generated successfully

## Phase 9: Performance Testing

### Load Testing
- [ ] Create 5 additional tenants (DEF, GHI, JKL, MNO, PQR)
- [ ] All tenants created successfully
- [ ] Each creation takes < 100ms

### Token Generation
- [ ] Generate 10 tokens for different users
- [ ] All tokens generated successfully
- [ ] Each token generation takes < 50ms

### Concurrent Requests
- [ ] Send 10 concurrent requests with different tokens
- [ ] All requests succeed
- [ ] Response times are consistent

## Phase 10: Cleanup

### Stop Application
- [ ] Stop application: `Ctrl+C` in application terminal
- [ ] Application stops gracefully

### Stop Database
- [ ] Stop containers: `docker-compose down`
- [ ] All containers stopped

### Optional: Clean Everything
- [ ] Remove volumes: `docker-compose down -v`
- [ ] All data deleted
- [ ] Ready for fresh start

## Summary

### Passed Tests
- [ ] All 42 automated tests pass
- [ ] All manual test scenarios pass
- [ ] All error cases handled correctly
- [ ] Database verification successful
- [ ] Performance acceptable

### Issues Found
- [ ] No critical issues
- [ ] No data isolation issues
- [ ] No authentication issues
- [ ] No error handling issues

### Ready for Production
- [ ] All functionality working
- [ ] All tests passing
- [ ] Documentation complete
- [ ] Ready to deploy

## Notes

Use this space to record any observations or issues:

```
[Your notes here]
```

## Sign-Off

- [ ] All checklist items completed
- [ ] All tests passing
- [ ] Ready for next phase
- [ ] Date: _______________
- [ ] Tested by: _______________

