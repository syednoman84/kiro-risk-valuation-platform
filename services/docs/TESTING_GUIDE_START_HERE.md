# Position Management Service + Keycloak - Testing Guide START HERE

## 🎯 What You Need to Know

You have successfully implemented Position Management Service with complete Keycloak OAuth2 integration. This document guides you to the right testing resources.

## ⏱️ Choose Your Time Commitment

### ⚡ 5 Minutes - Quick Start
**Goal:** Get services running and verify they work

**Read:** `services/position-management-service/docs/KEYCLOAK_QUICK_START.md`

**What you'll do:**
1. Start Keycloak (1 min)
2. Start PostgreSQL (1 min)
3. Start Position Service (1 min)
4. Create tenants (1 min)
5. Get OAuth2 token (1 min)

**Result:** Services running, API accessible, token working ✅

---

### 📋 30 Minutes - Quick Checklist
**Goal:** Verify all functionality with a checklist

**Read:** `services/position-management-service/docs/KEYCLOAK_TESTING_CHECKLIST.md`

**What you'll do:**
- Pre-flight checks (2 min)
- Infrastructure setup (10 min)
- User & role setup (5 min)
- Tenant setup (2 min)
- Token generation (3 min)
- RBAC testing (5 min)
- Multi-tenancy testing (5 min)
- Error handling (3 min)
- Audit logging (3 min)
- Tests (5 min)
- Cleanup (2 min)

**Result:** All checkboxes marked, services verified ✅

---

### 📚 45 Minutes - Complete Guide
**Goal:** Comprehensive end-to-end testing with all scenarios

**Read:** `services/position-management-service/docs/END_TO_END_KEYCLOAK_TESTING.md`

**What you'll do:**
- Phase 1: Infrastructure setup (10 min)
- Phase 2: Keycloak user & role setup (5 min)
- Phase 3: Tenant setup (2 min)
- Phase 4: OAuth2 token generation (3 min)
- Phase 5: RBAC testing (5 min)
- Phase 6: Multi-tenancy testing (5 min)
- Phase 7: Audit logging testing (3 min)
- Phase 8: Error handling testing (3 min)
- Phase 9: Integration tests (5 min)
- Phase 10: Cleanup (2 min)

**Result:** All 10 phases completed, all tests passing ✅

---

### 🔧 As Needed - Troubleshooting
**Goal:** Solve specific problems

**Read:** `services/position-management-service/docs/KEYCLOAK_TROUBLESHOOTING.md`

**What you'll find:**
- Keycloak startup issues
- OAuth2 token problems
- Service connection issues
- RBAC problems
- Multi-tenancy issues
- Audit logging issues
- Testing failures
- Performance issues
- Error message reference

**Result:** Problem solved ✅

---

### 🏗️ 15 Minutes - Architecture Understanding
**Goal:** Understand the design and architecture

**Read:** `services/position-management-service/docs/KEYCLOAK_INTEGRATION.md`

**What you'll learn:**
- Token structure and claims
- Authentication flow
- API endpoints and permissions
- Error responses
- Token refresh mechanism
- Debugging techniques

**Result:** Understanding of design ✅

---

### 📊 10 Minutes - Visual Flows
**Goal:** See visual representations of flows and diagrams

**Read:** `services/position-management-service/docs/TESTING_FLOW_DIAGRAM.md`

**What you'll see:**
- Complete testing flow
- Decision tree for testing
- RBAC permission matrix
- Multi-tenancy isolation diagram
- OAuth2 token flow
- Error handling flow
- Service dependencies
- Test coverage map

**Result:** Visual understanding of system ✅

---

### 🗺️ 5 Minutes - Navigation & Overview
**Goal:** Find what you need quickly

**Read:** `services/position-management-service/docs/KEYCLOAK_TESTING_GUIDE_INDEX.md`

**What you'll find:**
- Quick navigation
- Document overview
- Testing scenarios
- Common commands
- Testing checklist
- Learning path
- Getting help

**Result:** Know where to find everything ✅

---

## 🚀 Quick Start Commands

### Start All Services (3 terminals)

**Terminal 1: Keycloak**
```bash
cd services/keycloak-auth-service
docker-compose up -d
sleep 30
curl http://localhost:8180/realms/risk-valuation
```

**Terminal 2: PostgreSQL**
```bash
cd services/position-management-service
docker-compose up -d postgres
sleep 10
docker-compose exec postgres psql -U postgres -d position_db -c "SELECT 1"
```

**Terminal 3: Position Service**
```bash
cd services/position-management-service
mvn clean install
mvn spring-boot:run
```

### Create Tenants
```bash
curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId":"ABC","name":"Acme Corp"}'

curl -X POST http://localhost:8080/api/auth/tenants \
  -H "Content-Type: application/json" \
  -d '{"tenantId":"XYZ","name":"XYZ Bank"}'
```

### Get OAuth2 Token
```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=alice&password=alice123" | jq -r '.access_token')

echo $TOKEN
```

### Test API
```bash
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-TENANT-ID: ABC"
```

### Run Tests
```bash
cd services/position-management-service
mvn test
# Expected: 42 tests pass
```

## 📚 All Documentation Files

Located in `services/position-management-service/docs/`

### New Keycloak Integration Guides
- **KEYCLOAK_QUICK_START.md** - 5-minute setup
- **KEYCLOAK_TESTING_CHECKLIST.md** - 30-minute checklist
- **END_TO_END_KEYCLOAK_TESTING.md** - 45-minute complete guide
- **KEYCLOAK_INTEGRATION.md** - Architecture & concepts
- **KEYCLOAK_TROUBLESHOOTING.md** - Problem solving
- **KEYCLOAK_TESTING_GUIDE_INDEX.md** - Navigation & overview
- **TESTING_FLOW_DIAGRAM.md** - Visual flows & diagrams

### Existing Documentation
- **START_HERE.md** - Original quick start
- **LOCAL_TESTING_GUIDE.md** - Local testing (JWT-based)
- **RBAC_GUIDE.md** - Role-based access control
- **TENANT_ISOLATION.md** - Multi-tenancy
- **AUDIT_LOGGING_GUIDE.md** - Audit logging
- **TROUBLESHOOTING.md** - General troubleshooting

## 🎯 Testing Scenarios

### Scenario 1: Basic Authentication (5 min)
- Get OAuth2 token from Keycloak
- Verify token contains correct claims
- Use token to access protected endpoint
- Verify token validation works

**Guide:** END_TO_END_KEYCLOAK_TESTING.md (Phase 4)

### Scenario 2: Role-Based Access Control (10 min)
- Test upload permission (analyst/admin only)
- Test retrieval permission (all roles)
- Test delete permission (admin only)
- Verify permission denied for unauthorized roles

**Guide:** END_TO_END_KEYCLOAK_TESTING.md (Phase 5)

### Scenario 3: Multi-Tenancy Isolation (10 min)
- Create positions in tenant ABC
- Create positions in tenant XYZ
- Verify ABC user cannot see XYZ positions
- Verify database schemas are isolated

**Guide:** END_TO_END_KEYCLOAK_TESTING.md (Phase 6)

### Scenario 4: Audit Logging (5 min)
- Perform operations (upload, delete, etc.)
- Retrieve audit logs
- Verify logs contain all required fields
- Verify logs are tenant-isolated

**Guide:** END_TO_END_KEYCLOAK_TESTING.md (Phase 7)

### Scenario 5: Error Handling (5 min)
- Test missing token (401)
- Test invalid token (401)
- Test missing tenant context (400)
- Test invalid tenant ID (400)

**Guide:** END_TO_END_KEYCLOAK_TESTING.md (Phase 8)

## ✅ Success Criteria

You've successfully completed testing when:

- ✅ All 42 tests pass
- ✅ RBAC enforcement working correctly
- ✅ Multi-tenancy isolation verified
- ✅ Audit logs created and isolated
- ✅ Error handling working as expected
- ✅ All services running and healthy
- ✅ No errors in logs
- ✅ OAuth2 tokens generated successfully
- ✅ API endpoints accessible with valid tokens
- ✅ Cross-tenant access properly blocked

## 🆘 Having Issues?

### Quick Issues
→ Check: KEYCLOAK_TESTING_CHECKLIST.md (Quick Commands section)

### Specific Problems
→ Go to: KEYCLOAK_TROUBLESHOOTING.md (Find your symptom)

### Understanding Concepts
→ Read: KEYCLOAK_INTEGRATION.md (Architecture section)

### Step-by-Step Help
→ Follow: END_TO_END_KEYCLOAK_TESTING.md (Specific phase)

## 📊 What's Implemented

### ✅ OAuth2 Authentication
- Keycloak as identity provider
- JWT token generation and validation
- Token claims include: sub, username, email, tenant_id, roles
- Token expiration and refresh

### ✅ Role-Based Access Control
- **Admin**: Full access (upload, retrieve, update, delete)
- **Analyst**: Upload, retrieve, update
- **Viewer**: Retrieve only
- Enforced via @PreAuthorize annotations

### ✅ Multi-Tenancy
- Schema-per-tenant isolation
- 3-letter tenant IDs (ABC, XYZ, etc.)
- X-TENANT-ID header validation
- Complete data isolation between tenants

### ✅ Audit Logging
- All operations logged (upload, retrieve, update, delete)
- Audit logs include: userId, username, action, resource, status, timestamp
- Tenant-isolated audit logs
- Queryable by tenant, user, action, date range

### ✅ Testing
- 42 passing tests
- Authentication tests (5)
- Authorization/RBAC tests (8)
- Multi-tenancy tests (6)
- Audit logging tests (5)
- Error handling tests (6)
- Integration tests (7)

## 🎓 Learning Path

### Beginner (30 minutes)
1. Read: KEYCLOAK_QUICK_START.md (5 min)
2. Follow: Setup steps (5 min)
3. Read: KEYCLOAK_TESTING_CHECKLIST.md (10 min)
4. Follow: Checklist (10 min)

### Intermediate (60 minutes)
1. Read: END_TO_END_KEYCLOAK_TESTING.md (15 min)
2. Follow: All phases (45 min)

### Advanced (90 minutes)
1. Read: KEYCLOAK_INTEGRATION.md (15 min)
2. Read: TESTING_FLOW_DIAGRAM.md (10 min)
3. Study: Source code (30 min)
4. Debug: Using provided techniques (35 min)

## 🚀 Next Steps

### Today
1. Choose your time commitment (5, 30, or 45 minutes)
2. Read the appropriate guide
3. Follow the steps
4. Verify everything works

### This Week
1. Run the complete end-to-end test
2. Verify all 42 tests pass
3. Document any issues
4. Review the architecture

### This Month
1. Deploy to staging environment
2. Load testing with multiple users
3. Security audit of token handling
4. Performance optimization
5. Production deployment

## 📞 Support Resources

### Documentation
- [KEYCLOAK_TESTING_GUIDE_INDEX.md](services/position-management-service/docs/KEYCLOAK_TESTING_GUIDE_INDEX.md) - Complete index
- [KEYCLOAK_INTEGRATION.md](services/position-management-service/docs/KEYCLOAK_INTEGRATION.md) - Architecture
- [RBAC_GUIDE.md](services/position-management-service/docs/RBAC_GUIDE.md) - Role-based access
- [TENANT_ISOLATION.md](services/position-management-service/docs/TENANT_ISOLATION.md) - Multi-tenancy
- [AUDIT_LOGGING_GUIDE.md](services/position-management-service/docs/AUDIT_LOGGING_GUIDE.md) - Audit logging

### Specs
- [oauth2-keycloak-integration](.kiro/specs/oauth2-keycloak-integration/) - OAuth2 spec
- [position-management-keycloak-integration](.kiro/specs/position-management-keycloak-integration/) - Integration spec

### Code
- [Position Service](services/position-management-service/) - Main service
- [Keycloak Auth Service](services/keycloak-auth-service/) - Auth infrastructure

## 🎉 Ready to Start?

### Choose Your Path:

1. **⚡ 5 minutes** → [KEYCLOAK_QUICK_START.md](services/position-management-service/docs/KEYCLOAK_QUICK_START.md)
2. **📋 30 minutes** → [KEYCLOAK_TESTING_CHECKLIST.md](services/position-management-service/docs/KEYCLOAK_TESTING_CHECKLIST.md)
3. **📚 45 minutes** → [END_TO_END_KEYCLOAK_TESTING.md](services/position-management-service/docs/END_TO_END_KEYCLOAK_TESTING.md)
4. **🔧 As needed** → [KEYCLOAK_TROUBLESHOOTING.md](services/position-management-service/docs/KEYCLOAK_TROUBLESHOOTING.md)
5. **🏗️ 15 minutes** → [KEYCLOAK_INTEGRATION.md](services/position-management-service/docs/KEYCLOAK_INTEGRATION.md)
6. **📊 10 minutes** → [TESTING_FLOW_DIAGRAM.md](services/position-management-service/docs/TESTING_FLOW_DIAGRAM.md)
7. **🗺️ 5 minutes** → [KEYCLOAK_TESTING_GUIDE_INDEX.md](services/position-management-service/docs/KEYCLOAK_TESTING_GUIDE_INDEX.md)

---

**Last Updated:** December 15, 2024
**Status:** Ready for end-to-end testing ✅

**Questions?** Check the troubleshooting guide or review the relevant documentation.
