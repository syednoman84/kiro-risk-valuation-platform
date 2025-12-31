# Testing Flow Diagram - Position Management Service with Keycloak

## Complete Testing Flow

```
START
  │
  ├─→ [1] Infrastructure Setup (10 min)
  │   ├─→ Start Keycloak (docker-compose up)
  │   ├─→ Start PostgreSQL (docker-compose up)
  │   ├─→ Build Position Service (mvn clean install)
  │   └─→ Start Position Service (mvn spring-boot:run)
  │
  ├─→ [2] User & Role Setup (5 min)
  │   ├─→ Create Keycloak users (alice, bob, charlie)
  │   ├─→ Assign roles (admin, analyst, viewer)
  │   └─→ Verify in admin console
  │
  ├─→ [3] Tenant Setup (2 min)
  │   ├─→ Create tenant ABC
  │   ├─→ Create tenant XYZ
  │   └─→ Verify schemas created
  │
  ├─→ [4] Token Generation (3 min)
  │   ├─→ Get token for alice (admin)
  │   ├─→ Get token for bob (analyst)
  │   ├─→ Get token for charlie (viewer)
  │   └─→ Verify token claims
  │
  ├─→ [5] RBAC Testing (5 min)
  │   ├─→ Test upload (analyst/admin only)
  │   │   ├─→ Bob (analyst) → ✅ Success
  │   │   └─→ Charlie (viewer) → ❌ Forbidden
  │   ├─→ Test retrieval (all roles)
  │   │   ├─→ Alice (admin) → ✅ Success
  │   │   ├─→ Bob (analyst) → ✅ Success
  │   │   └─→ Charlie (viewer) → ✅ Success
  │   └─→ Test delete (admin only)
  │       ├─→ Alice (admin) → ✅ Success
  │       └─→ Bob (analyst) → ❌ Forbidden
  │
  ├─→ [6] Multi-Tenancy Testing (5 min)
  │   ├─→ Create position in ABC
  │   ├─→ Create position in XYZ
  │   ├─→ Try cross-tenant access
  │   │   └─→ ABC user accessing XYZ → ❌ Denied
  │   └─→ Verify database isolation
  │
  ├─→ [7] Audit Logging Testing (3 min)
  │   ├─→ Perform operations (upload, delete)
  │   ├─→ Retrieve audit logs
  │   ├─→ Verify log completeness
  │   └─→ Verify tenant isolation
  │
  ├─→ [8] Error Handling Testing (3 min)
  │   ├─→ Missing token → ❌ 401
  │   ├─→ Invalid token → ❌ 401
  │   ├─→ Missing tenant context → ❌ 400
  │   └─→ Invalid tenant ID → ❌ 400
  │
  ├─→ [9] Integration Tests (5 min)
  │   ├─→ Run all tests (mvn test)
  │   │   └─→ 42 tests pass ✅
  │   ├─→ Run specific suites
  │   │   ├─→ Authentication tests ✅
  │   │   ├─→ RBAC tests ✅
  │   │   ├─→ Tenant isolation tests ✅
  │   │   └─→ Audit logging tests ✅
  │   └─→ Run property-based tests
  │       └─→ All properties verified ✅
  │
  ├─→ [10] Cleanup (2 min)
  │   ├─→ Stop Position Service
  │   ├─→ Stop PostgreSQL
  │   └─→ Stop Keycloak
  │
  └─→ END ✅ All tests passing
```

## Decision Tree for Testing

```
START: Want to test Position Management Service with Keycloak?
  │
  ├─→ "I want to test everything right now"
  │   └─→ Follow: KEYCLOAK_QUICK_START.md (5 min)
  │       └─→ Result: Services running, API working
  │
  ├─→ "I want a comprehensive test"
  │   └─→ Follow: END_TO_END_KEYCLOAK_TESTING.md (45 min)
  │       └─→ Result: All 10 phases completed
  │
  ├─→ "I want a quick checklist"
  │   └─→ Follow: KEYCLOAK_TESTING_CHECKLIST.md (30 min)
  │       └─→ Result: All checkboxes marked
  │
  ├─→ "I have a problem"
  │   └─→ Go to: KEYCLOAK_TROUBLESHOOTING.md
  │       ├─→ Find: Your symptom
  │       └─→ Follow: Solution steps
  │
  └─→ "I want to understand the architecture"
      └─→ Read: KEYCLOAK_INTEGRATION.md (15 min)
          └─→ Result: Understanding of design
```

## RBAC Permission Matrix

```
┌─────────────────────────────────────────────────────────────────┐
│                    ROLE-BASED ACCESS CONTROL                    │
├─────────────────────────────────────────────────────────────────┤
│ Operation      │ Admin │ Analyst │ Viewer │ Unauthenticated    │
├────────────────┼───────┼─────────┼────────┼────────────────────┤
│ Upload         │  ✅   │   ✅    │   ❌   │        ❌           │
│ Retrieve       │  ✅   │   ✅    │   ✅   │        ❌           │
│ Update         │  ✅   │   ✅    │   ❌   │        ❌           │
│ Delete         │  ✅   │   ❌    │   ❌   │        ❌           │
│ View Audit     │  ✅   │   ✅    │   ✅   │        ❌           │
└────────────────┴───────┴─────────┴────────┴────────────────────┘
```

## Multi-Tenancy Isolation

```
┌─────────────────────────────────────────────────────────────────┐
│                    TENANT ISOLATION                             │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  Tenant ABC                          Tenant XYZ                │
│  ┌──────────────────────┐           ┌──────────────────────┐  │
│  │ Schema: tenant_abc   │           │ Schema: tenant_xyz   │  │
│  │ ┌──────────────────┐ │           │ ┌──────────────────┐ │  │
│  │ │ Positions        │ │           │ │ Positions        │ │  │
│  │ │ - ABC-001        │ │           │ │ - XYZ-001        │ │  │
│  │ │ - ABC-002        │ │           │ │ - XYZ-002        │ │  │
│  │ └──────────────────┘ │           │ └──────────────────┘ │  │
│  │ ┌──────────────────┐ │           │ ┌──────────────────┐ │  │
│  │ │ Audit Logs       │ │           │ │ Audit Logs       │ │  │
│  │ │ - User: alice    │ │           │ │ - User: alice    │ │  │
│  │ │ - Action: UPLOAD │ │           │ │ - Action: UPLOAD │ │  │
│  │ └──────────────────┘ │           │ └──────────────────┘ │  │
│  └──────────────────────┘           └──────────────────────┘  │
│                                                                 │
│  ❌ ABC user CANNOT access XYZ data                            │
│  ❌ XYZ user CANNOT access ABC data                            │
│  ✅ Complete isolation enforced at database level              │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

## OAuth2 Token Flow

```
┌─────────────────────────────────────────────────────────────────┐
│                    OAUTH2 TOKEN FLOW                            │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  1. User Login                                                  │
│     ┌──────────────┐                                            │
│     │ React App    │                                            │
│     └──────┬───────┘                                            │
│            │ username/password                                  │
│            ↓                                                    │
│     ┌──────────────────┐                                        │
│     │ Keycloak Login   │                                        │
│     └──────┬───────────┘                                        │
│            │ JWT Token                                          │
│            ↓                                                    │
│     ┌──────────────┐                                            │
│     │ React App    │ (token stored)                             │
│     └──────┬───────┘                                            │
│                                                                 │
│  2. API Request                                                 │
│     ┌──────────────┐                                            │
│     │ React App    │                                            │
│     └──────┬───────┘                                            │
│            │ GET /api/positions                                 │
│            │ Authorization: Bearer <token>                      │
│            │ X-TENANT-ID: ABC                                   │
│            ↓                                                    │
│     ┌──────────────────────────┐                                │
│     │ Position Service         │                                │
│     │ 1. Validate token        │                                │
│     │ 2. Extract claims        │                                │
│     │ 3. Check RBAC            │                                │
│     │ 4. Validate tenant       │                                │
│     │ 5. Route to schema       │                                │
│     │ 6. Execute query         │                                │
│     │ 7. Log audit event       │                                │
│     └──────┬───────────────────┘                                │
│            │ Response                                           │
│            ↓                                                    │
│     ┌──────────────┐                                            │
│     │ React App    │ (display data)                             │
│     └──────────────┘                                            │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

## Error Handling Flow

```
┌─────────────────────────────────────────────────────────────────┐
│                    ERROR HANDLING FLOW                          │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  API Request                                                    │
│     ↓                                                           │
│  ┌─────────────────────────────────────────┐                   │
│  │ Has Authorization header?                │                   │
│  └────────┬──────────────────────┬──────────┘                   │
│           │ NO                   │ YES                          │
│           ↓                      ↓                              │
│      ❌ 401                  ┌──────────────────┐               │
│      Unauthorized            │ Valid signature? │               │
│                              └────┬─────────┬──┘                │
│                                   │ NO      │ YES               │
│                                   ↓         ↓                   │
│                              ❌ 401    ┌──────────────┐         │
│                              Invalid   │ Token expired?│         │
│                              signature └────┬─────┬──┘          │
│                                             │ YES │ NO          │
│                                             ↓     ↓             │
│                                        ❌ 401  ┌──────────────┐ │
│                                        Expired │ Has X-TENANT │ │
│                                                │ -ID header?  │ │
│                                                └────┬─────┬──┘ │
│                                                     │ NO  │ YES │
│                                                     ↓     ↓     │
│                                                ❌ 400  ┌──────┐ │
│                                                Missing │ Valid │ │
│                                                header  │ format│ │
│                                                        └──┬──┬┘ │
│                                                           │NO│YES
│                                                           ↓ ↓   │
│                                                      ❌ 400 ┌──┐ │
│                                                      Invalid│OK│ │
│                                                      format └──┘ │
│                                                           ↓      │
│                                                      ┌──────────┐│
│                                                      │ Check    ││
│                                                      │ RBAC     ││
│                                                      └────┬──┬──┘│
│                                                           │NO│YES
│                                                           ↓ ↓   │
│                                                      ❌ 403 ✅ 200
│                                                      Forbidden OK
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

## Testing Timeline

```
Phase 1: Infrastructure (10 min)
├─ Keycloak startup: 2 min
├─ PostgreSQL startup: 2 min
├─ Build service: 4 min
└─ Start service: 2 min

Phase 2: Setup (7 min)
├─ Create users: 2 min
├─ Create tenants: 2 min
└─ Generate tokens: 3 min

Phase 3: Testing (16 min)
├─ RBAC testing: 5 min
├─ Multi-tenancy: 5 min
├─ Audit logging: 3 min
└─ Error handling: 3 min

Phase 4: Verification (5 min)
├─ Run tests: 4 min
└─ Verify results: 1 min

Phase 5: Cleanup (2 min)
└─ Stop services: 2 min

TOTAL: ~45 minutes
```

## Service Dependencies

```
┌─────────────────────────────────────────────────────────────────┐
│                    SERVICE DEPENDENCIES                         │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  Position Management Service                                    │
│  ├─ Depends on: Keycloak (OAuth2)                              │
│  ├─ Depends on: PostgreSQL (Data)                              │
│  ├─ Depends on: Audit Logging Service (Audit)                  │
│  └─ Calls: Other services (Inter-service)                      │
│                                                                 │
│  Keycloak                                                       │
│  ├─ Depends on: PostgreSQL (Realm data)                        │
│  └─ Provides: OAuth2 tokens                                    │
│                                                                 │
│  PostgreSQL                                                     │
│  ├─ Stores: Tenant metadata (public schema)                    │
│  ├─ Stores: Tenant data (tenant_abc, tenant_xyz, etc.)         │
│  ├─ Stores: Audit logs                                         │
│  └─ Stores: Keycloak realm data                                │
│                                                                 │
│  Startup Order:                                                 │
│  1. PostgreSQL (required by all)                               │
│  2. Keycloak (required by Position Service)                    │
│  3. Position Service (depends on 1 & 2)                        │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

## Test Coverage Map

```
┌─────────────────────────────────────────────────────────────────┐
│                    TEST COVERAGE MAP                            │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  Authentication (5 tests)                                       │
│  ├─ Unauthenticated request rejection ✅                       │
│  ├─ Invalid token rejection ✅                                 │
│  ├─ Expired token rejection ✅                                 │
│  ├─ Valid token claim extraction ✅                            │
│  └─ Token validation error handling ✅                         │
│                                                                 │
│  Authorization/RBAC (8 tests)                                   │
│  ├─ Viewer role upload rejection ✅                            │
│  ├─ Analyst role upload permission ✅                          │
│  ├─ Admin role upload permission ✅                            │
│  ├─ Viewer role retrieval permission ✅                        │
│  ├─ Analyst role retrieval permission ✅                       │
│  ├─ Admin role retrieval permission ✅                         │
│  ├─ Admin role delete permission ✅                            │
│  └─ Non-admin delete rejection ✅                              │
│                                                                 │
│  Multi-Tenancy (6 tests)                                        │
│  ├─ Same tenant access allowed ✅                              │
│  ├─ Cross-tenant access rejected ✅                            │
│  ├─ Position tenant association ✅                             │
│  ├─ Query tenant filtering ✅                                  │
│  ├─ Schema routing ✅                                          │
│  └─ Tenant isolation verification ✅                           │
│                                                                 │
│  Audit Logging (5 tests)                                        │
│  ├─ Audit log creation on upload ✅                            │
│  ├─ Audit log creation on update ✅                            │
│  ├─ Audit log creation on delete ✅                            │
│  ├─ Audit log completeness ✅                                  │
│  └─ Audit log tenant filtering ✅                              │
│                                                                 │
│  Error Handling (6 tests)                                       │
│  ├─ Missing token error ✅                                     │
│  ├─ Invalid token error ✅                                     │
│  ├─ Missing tenant context error ✅                            │
│  ├─ Invalid tenant ID error ✅                                 │
│  ├─ Authorization error ✅                                     │
│  └─ Internal error handling ✅                                 │
│                                                                 │
│  Integration (7 tests)                                          │
│  ├─ End-to-end user login flow ✅                              │
│  ├─ End-to-end position upload ✅                              │
│  ├─ End-to-end position retrieval ✅                           │
│  ├─ End-to-end position deletion ✅                            │
│  ├─ Service-to-service communication ✅                        │
│  ├─ Token refresh flow ✅                                      │
│  └─ Complete workflow ✅                                       │
│                                                                 │
│  TOTAL: 42 tests ✅                                             │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

## Quick Reference

### Ports
- Keycloak: 8180
- Position Service: 8080
- PostgreSQL: 5432

### Default Credentials
- Keycloak Admin: admin/admin
- PostgreSQL: postgres/postgres
- Users: alice/alice123, bob/bob123, charlie/charlie123

### Tenants
- ABC: Acme Corporation
- XYZ: XYZ Bank

### Roles
- admin: Full access
- analyst: Upload, retrieve, update
- viewer: Retrieve only

### Key Headers
- Authorization: Bearer <token>
- X-TENANT-ID: ABC (or XYZ)
- Content-Type: application/json

---

**Last Updated:** December 15, 2024
**Status:** Ready for testing ✅
