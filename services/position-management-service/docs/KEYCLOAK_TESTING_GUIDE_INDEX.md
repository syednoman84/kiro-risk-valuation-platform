# Keycloak Integration Testing - Complete Guide Index

Your comprehensive guide to testing Position Management Service with Keycloak OAuth2 authentication, RBAC, multi-tenancy, and audit logging.

## 📋 Quick Navigation

### For First-Time Setup
1. **[END_TO_END_KEYCLOAK_TESTING.md](END_TO_END_KEYCLOAK_TESTING.md)** - Complete step-by-step guide
   - Infrastructure setup (Keycloak, PostgreSQL, Position Service)
   - User and role creation
   - Tenant setup
   - OAuth2 token generation
   - RBAC testing
   - Multi-tenancy testing
   - Audit logging verification
   - Error handling tests
   - Integration tests

### For Quick Reference
2. **[KEYCLOAK_TESTING_CHECKLIST.md](KEYCLOAK_TESTING_CHECKLIST.md)** - Fast checklist format
   - Pre-flight checks
   - Infrastructure setup (10 min)
   - User & role setup (5 min)
   - Tenant setup (2 min)
   - Token generation (3 min)
   - RBAC testing (5 min)
   - Multi-tenancy testing (5 min)
   - Error handling (3 min)
   - Audit logging (3 min)
   - Tests (5 min)
   - Quick commands reference

### For Troubleshooting
3. **[KEYCLOAK_TROUBLESHOOTING.md](KEYCLOAK_TROUBLESHOOTING.md)** - Solutions to common issues
   - Keycloak startup issues
   - OAuth2 token problems
   - Service connection issues
   - RBAC problems
   - Multi-tenancy issues
   - Audit logging issues
   - Testing failures
   - Performance issues
   - Error message reference

### For Deep Understanding
4. **[KEYCLOAK_INTEGRATION.md](KEYCLOAK_INTEGRATION.md)** - Architecture and concepts
   - Token structure and claims
   - Authentication flow
   - API endpoints and permissions
   - Error responses
   - Token refresh mechanism
   - Postman testing guide
   - Debugging techniques

## 🚀 Getting Started (Choose Your Path)

### Path 1: I Want to Test Everything (45 minutes)
```
1. Read: END_TO_END_KEYCLOAK_TESTING.md (Phases 1-10)
2. Follow: All steps in order
3. Verify: All tests pass
4. Reference: KEYCLOAK_TROUBLESHOOTING.md if issues arise
```

### Path 2: I Want a Quick Checklist (30 minutes)
```
1. Read: KEYCLOAK_TESTING_CHECKLIST.md
2. Follow: Each section in order
3. Check: All boxes as you complete
4. Reference: Quick commands at bottom
```

### Path 3: I Have a Specific Problem
```
1. Go to: KEYCLOAK_TROUBLESHOOTING.md
2. Find: Your symptom
3. Follow: Solution steps
4. Verify: Issue resolved
```

### Path 4: I Want to Understand the Architecture
```
1. Read: KEYCLOAK_INTEGRATION.md
2. Understand: Token structure and flows
3. Learn: API endpoints and permissions
4. Reference: Debugging techniques
```

## 📚 Document Overview

### END_TO_END_KEYCLOAK_TESTING.md
**Purpose:** Complete step-by-step testing guide
**Length:** ~500 lines
**Time:** 45 minutes
**Covers:**
- Architecture overview
- Phase 1: Infrastructure setup
- Phase 2: Keycloak user and role setup
- Phase 3: Tenant setup
- Phase 4: OAuth2 token generation
- Phase 5: RBAC testing
- Phase 6: Multi-tenancy testing
- Phase 7: Audit logging testing
- Phase 8: Error handling testing
- Phase 9: Integration tests
- Phase 10: Cleanup

### KEYCLOAK_TESTING_CHECKLIST.md
**Purpose:** Quick reference checklist
**Length:** ~300 lines
**Time:** 30 minutes
**Covers:**
- Pre-flight checks
- Infrastructure setup
- User & role setup
- Tenant setup
- Token generation
- RBAC testing
- Multi-tenancy testing
- Error handling
- Audit logging
- Tests
- Cleanup
- Quick commands

### KEYCLOAK_TROUBLESHOOTING.md
**Purpose:** Problem solving guide
**Length:** ~400 lines
**Time:** As needed
**Covers:**
- Keycloak issues
- OAuth2 token issues
- Service connection issues
- RBAC issues
- Multi-tenancy issues
- Audit logging issues
- Testing issues
- Performance issues
- Error message reference

### KEYCLOAK_INTEGRATION.md
**Purpose:** Architecture and concepts
**Length:** ~200 lines
**Time:** 15 minutes
**Covers:**
- Overview and prerequisites
- Quick start
- Token structure
- Authentication flow
- Endpoints and permissions
- Error responses
- Token refresh
- Postman testing
- Debugging

## 🎯 Testing Scenarios

### Scenario 1: Basic Authentication
**Goal:** Verify OAuth2 token generation and validation
**Documents:** END_TO_END_KEYCLOAK_TESTING.md (Phase 4)
**Time:** 5 minutes
**Steps:**
1. Get OAuth2 token from Keycloak
2. Verify token contains correct claims
3. Use token to access protected endpoint
4. Verify token validation works

### Scenario 2: Role-Based Access Control
**Goal:** Verify RBAC enforcement on endpoints
**Documents:** END_TO_END_KEYCLOAK_TESTING.md (Phase 5)
**Time:** 10 minutes
**Steps:**
1. Test upload permission (analyst/admin only)
2. Test retrieval permission (all roles)
3. Test delete permission (admin only)
4. Verify permission denied for unauthorized roles

### Scenario 3: Multi-Tenancy Isolation
**Goal:** Verify tenant data isolation
**Documents:** END_TO_END_KEYCLOAK_TESTING.md (Phase 6)
**Time:** 10 minutes
**Steps:**
1. Create positions in tenant ABC
2. Create positions in tenant XYZ
3. Verify ABC user cannot see XYZ positions
4. Verify database schemas are isolated

### Scenario 4: Audit Logging
**Goal:** Verify audit logs are created and isolated
**Documents:** END_TO_END_KEYCLOAK_TESTING.md (Phase 7)
**Time:** 5 minutes
**Steps:**
1. Perform operations (upload, delete, etc.)
2. Retrieve audit logs
3. Verify logs contain all required fields
4. Verify logs are tenant-isolated

### Scenario 5: Error Handling
**Goal:** Verify proper error responses
**Documents:** END_TO_END_KEYCLOAK_TESTING.md (Phase 8)
**Time:** 5 minutes
**Steps:**
1. Test missing token (401)
2. Test invalid token (401)
3. Test missing tenant context (400)
4. Test invalid tenant ID (400)

## 🔧 Common Commands

### Infrastructure
```bash
# Start Keycloak
cd services/keycloak-auth-service
docker-compose up -d

# Start PostgreSQL
cd services/position-management-service
docker-compose up -d postgres

# Start Position Service
mvn spring-boot:run

# Check health
curl http://localhost:8080/api/actuator/health
curl http://localhost:8180/realms/risk-valuation
```

### Tokens
```bash
# Get token
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=alice&password=alice123" | jq -r '.access_token')

# Decode token
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.'

# Check expiration
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.exp'
```

### API Calls
```bash
# List positions
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC"

# Create position
curl -X POST http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC" \
  -H "Content-Type: application/json" \
  -d '{"name":"Position 1"}'

# Get audit logs
curl -X GET "http://localhost:8080/api/audit-logs?tenantId=ABC" \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC"
```

### Database
```bash
# Connect to PostgreSQL
docker-compose exec postgres psql -U postgres -d position_db

# List schemas
\dn

# List tenants
SELECT * FROM public.tenant;

# Check tenant schema
SET search_path TO tenant_abc;
SELECT * FROM position_metadata;
```

### Testing
```bash
# Run all tests
mvn test

# Run specific test
mvn test -Dtest=AuthenticationAuthorizationIntegrationTest

# Run property tests
mvn test -Dtest=*PropertyTest

# Run with debug
mvn test -X
```

## ✅ Testing Checklist

### Pre-Testing
- [ ] Java 17+ installed
- [ ] Maven 3.8.0+ installed
- [ ] Docker & Docker Compose installed
- [ ] Ports available (8080, 8180, 5432)
- [ ] Source code committed

### Infrastructure
- [ ] Keycloak running
- [ ] PostgreSQL running
- [ ] Position Service running
- [ ] All services healthy

### Setup
- [ ] Users created (alice, bob, charlie)
- [ ] Roles created (admin, analyst, viewer)
- [ ] Tenants created (ABC, XYZ)
- [ ] Tokens generated

### Testing
- [ ] RBAC enforcement working
- [ ] Multi-tenancy isolation verified
- [ ] Audit logs created
- [ ] Error handling correct
- [ ] All tests passing

### Cleanup
- [ ] Services stopped
- [ ] Containers stopped
- [ ] Volumes cleaned (optional)

## 📊 Test Coverage

| Area | Tests | Status |
|------|-------|--------|
| Authentication | 5 | ✅ |
| Authorization (RBAC) | 8 | ✅ |
| Multi-Tenancy | 6 | ✅ |
| Audit Logging | 5 | ✅ |
| Error Handling | 6 | ✅ |
| Integration | 7 | ✅ |
| **Total** | **42** | **✅** |

## 🎓 Learning Path

### Beginner
1. Read: KEYCLOAK_TESTING_CHECKLIST.md
2. Follow: Quick setup steps
3. Run: Basic tests
4. Verify: Services working

### Intermediate
1. Read: END_TO_END_KEYCLOAK_TESTING.md
2. Follow: All phases
3. Test: All scenarios
4. Understand: Architecture

### Advanced
1. Read: KEYCLOAK_INTEGRATION.md
2. Study: Token structure and flows
3. Debug: Using provided techniques
4. Extend: Add custom functionality

## 🆘 Getting Help

### Quick Issues
→ Check: KEYCLOAK_TESTING_CHECKLIST.md (Quick Commands)

### Specific Problems
→ Go to: KEYCLOAK_TROUBLESHOOTING.md (Find your symptom)

### Understanding Concepts
→ Read: KEYCLOAK_INTEGRATION.md (Architecture section)

### Step-by-Step Help
→ Follow: END_TO_END_KEYCLOAK_TESTING.md (Specific phase)

## 📝 Document Maintenance

**Last Updated:** December 15, 2024
**Status:** Ready for testing ✅
**Version:** 1.0

### Related Documents
- [KEYCLOAK_INTEGRATION.md](KEYCLOAK_INTEGRATION.md) - Architecture
- [RBAC_GUIDE.md](RBAC_GUIDE.md) - Role-based access control
- [TENANT_ISOLATION.md](TENANT_ISOLATION.md) - Multi-tenancy
- [AUDIT_LOGGING_GUIDE.md](AUDIT_LOGGING_GUIDE.md) - Audit logging
- [TROUBLESHOOTING.md](TROUBLESHOOTING.md) - General troubleshooting

## 🎯 Success Criteria

You've successfully completed end-to-end testing when:

✅ All 42 tests pass
✅ RBAC enforcement working correctly
✅ Multi-tenancy isolation verified
✅ Audit logs created and isolated
✅ Error handling working as expected
✅ All services running and healthy
✅ No errors in logs

## 🚀 Next Steps

After successful testing:

1. **Deploy to staging** - Use Docker Compose for multi-service deployment
2. **Load testing** - Test with multiple concurrent users
3. **Security audit** - Review token handling and RBAC
4. **Performance tuning** - Optimize queries and caching
5. **Documentation** - Update API docs with OAuth2 flows
6. **Production deployment** - Deploy to production environment

---

**Ready to test?** Start with [KEYCLOAK_TESTING_CHECKLIST.md](KEYCLOAK_TESTING_CHECKLIST.md) for a quick 30-minute setup, or [END_TO_END_KEYCLOAK_TESTING.md](END_TO_END_KEYCLOAK_TESTING.md) for a comprehensive 45-minute walkthrough.

**Having issues?** Check [KEYCLOAK_TROUBLESHOOTING.md](KEYCLOAK_TROUBLESHOOTING.md) for solutions.

**Want to understand more?** Read [KEYCLOAK_INTEGRATION.md](KEYCLOAK_INTEGRATION.md) for architecture and concepts.
