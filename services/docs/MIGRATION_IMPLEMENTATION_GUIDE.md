# Tenant Management Service Migration - Implementation Guide

## Executive Summary

You are about to migrate tenant management from the Position Management Service to a dedicated Tenant Management Service. This guide provides a clear roadmap for the entire migration process.

## Why This Migration?

### Current Problem
- Tenant creation logic is in Position Service
- Duplicating logic across multiple services is inefficient
- Tight coupling between tenant management and domain logic
- Difficult to add new services (Assumption, Model, etc.)

### Solution
- Create dedicated Tenant Management Service
- All services call Tenant Service for tenant operations
- Single source of truth for tenant metadata
- Easy to add new services

## Migration Phases

### Phase 1: Keycloak Configuration (30 minutes)
**Goal:** Prepare Keycloak for Tenant Service

**Tasks:**
1. Add `tenant-management-service` OAuth2 client
2. Add `tenant-admin` role
3. Assign `tenant-admin` to admin users

**Outcome:** Keycloak ready for Tenant Service authentication

### Phase 2: Tenant Management Service Creation (4-6 hours)
**Goal:** Build the new Tenant Management Service

**Tasks:**
1. Create project structure
2. Implement OAuth2 configuration
3. Create data models
4. Implement repository layer
5. Implement service layer
6. Implement schema management
7. Implement audit logging
8. Implement REST controller
9. Create integration tests
10. Create unit tests
11. Create Docker Compose
12. Verify all tests pass

**Outcome:** Tenant Service fully functional and tested

### Phase 3: Position Service Updates (2-3 hours)
**Goal:** Update Position Service to use Tenant Service

**Tasks:**
1. Add TenantServiceClient
2. Update tenant validation logic
3. Remove tenant creation endpoints
4. Update tests
5. Update configuration
6. Verify all tests pass

**Outcome:** Position Service delegates tenant operations to Tenant Service

### Phase 4: End-to-End Testing and Documentation (2-3 hours)
**Goal:** Verify everything works together and document

**Tasks:**
1. End-to-end integration testing
2. Create Tenant Service documentation
3. Update platform architecture documentation
4. Create migration guide
5. Final verification

**Outcome:** Complete migration with full documentation

## Implementation Checklist

### Pre-Migration
- [ ] Review this guide
- [ ] Review spec documents
- [ ] Understand the architecture
- [ ] Prepare development environment

### Phase 1: Keycloak Configuration
- [ ] Add tenant-management-service client to Keycloak
- [ ] Add tenant-admin role to Keycloak
- [ ] Assign tenant-admin role to admin users
- [ ] Verify Keycloak configuration

### Phase 2: Tenant Service Creation
- [ ] Create project structure
- [ ] Implement OAuth2 configuration
- [ ] Create data models
- [ ] Implement repository layer
- [ ] Implement service layer
- [ ] Implement schema management
- [ ] Implement audit logging
- [ ] Implement REST controller
- [ ] Create integration tests
- [ ] Create unit tests
- [ ] Create Docker Compose
- [ ] Run all tests
- [ ] Verify Tenant Service works in isolation

### Phase 3: Position Service Updates
- [ ] Add TenantServiceClient to Position Service
- [ ] Update tenant validation logic
- [ ] Remove tenant creation endpoints
- [ ] Update tests
- [ ] Update configuration
- [ ] Run all tests
- [ ] Verify Position Service still works

### Phase 4: End-to-End Testing
- [ ] Start Keycloak
- [ ] Start PostgreSQL
- [ ] Start Tenant Service
- [ ] Start Position Service
- [ ] Test complete workflow
- [ ] Create documentation
- [ ] Update architecture diagrams
- [ ] Create migration guide
- [ ] Final verification

### Post-Migration
- [ ] Verify all services working
- [ ] Verify all tests passing
- [ ] Verify documentation complete
- [ ] Plan for new services (Assumption, Model, etc.)

## Key Endpoints

### Tenant Management Service (New)
```
POST   /api/tenants                    - Create tenant
GET    /api/tenants/{id}               - Get tenant
PUT    /api/tenants/{id}               - Update tenant
DELETE /api/tenants/{id}               - Delete tenant
GET    /api/tenants                    - List tenants
POST   /api/tenants/{id}/activate      - Activate tenant
POST   /api/tenants/{id}/deactivate    - Deactivate tenant
```

### Position Service (Updated)
```
REMOVED:
POST   /api/auth/tenants               - Create tenant (REMOVED)
GET    /api/auth/tenants/{id}          - Get tenant (REMOVED)
DELETE /api/auth/tenants/{id}          - Delete tenant (REMOVED)

UNCHANGED:
POST   /api/positions/upload           - Upload position
GET    /api/positions                  - List positions
GET    /api/positions/{id}             - Get position
PUT    /api/positions/{id}             - Update position
DELETE /api/positions/{id}             - Delete position
```

## Testing Strategy

### Unit Tests
- Test each service method in isolation
- Mock dependencies
- Test error handling
- Test validation

### Integration Tests
- Test endpoints with real database
- Test OAuth2 authentication
- Test RBAC enforcement
- Test schema operations

### Property-Based Tests
- Test tenant creation idempotency
- Test schema creation consistency
- Test tenant retrieval completeness
- Test tenant isolation
- Test deletion cleanup
- Test status consistency
- Test audit log completeness
- Test authorization enforcement
- Test token validation
- Test inter-service validation

### End-to-End Tests
- Start all services
- Create tenant via Tenant Service
- Create position via Position Service
- Verify tenant isolation
- Verify RBAC enforcement
- Verify audit logging

## Rollback Plan

If something goes wrong at any phase:

### After Phase 1 (Keycloak)
- Remove Keycloak client and role
- No impact on services

### After Phase 2 (Tenant Service)
- Delete Tenant Service
- No impact on Position Service

### After Phase 3 (Position Service Updates)
- Restore old tenant endpoints
- Position Service works again

### After Phase 4 (Testing)
- All services working
- No rollback needed

## Estimated Timeline

| Phase | Tasks | Time | Effort |
|-------|-------|------|--------|
| 1 | Keycloak Config | 30 min | Low |
| 2 | Tenant Service | 4-6 hrs | High |
| 3 | Position Updates | 2-3 hrs | Medium |
| 4 | Testing & Docs | 2-3 hrs | Medium |
| **Total** | **24 tasks** | **9-15 hrs** | **High** |

## Success Criteria

### Phase 1 Complete When:
- ✅ Keycloak client created
- ✅ tenant-admin role created
- ✅ Admin users have tenant-admin role

### Phase 2 Complete When:
- ✅ Tenant Service project created
- ✅ All endpoints implemented
- ✅ All tests passing
- ✅ Service runs in Docker

### Phase 3 Complete When:
- ✅ TenantServiceClient added to Position Service
- ✅ Tenant endpoints removed from Position Service
- ✅ All Position Service tests passing
- ✅ Position Service calls Tenant Service

### Phase 4 Complete When:
- ✅ End-to-end testing passes
- ✅ All documentation created
- ✅ Migration guide complete
- ✅ All services working together

## Common Issues and Solutions

### Issue: Keycloak client not found
**Solution:** Verify client was created in correct realm (risk-valuation)

### Issue: Tenant Service won't start
**Solution:** Check PostgreSQL is running and accessible

### Issue: Position Service can't call Tenant Service
**Solution:** Verify Tenant Service URL in Position Service configuration

### Issue: Tests failing
**Solution:** Check database is clean, run tests individually

### Issue: Schema not created
**Solution:** Check PostgreSQL permissions, verify schema creation logic

## Next Steps

1. **Review the spec:**
   - Read `.kiro/specs/tenant-management-service/requirements.md`
   - Read `.kiro/specs/tenant-management-service/design.md`
   - Read `.kiro/specs/tenant-management-service/tasks.md`

2. **Start Phase 1:**
   - Open `.kiro/specs/tenant-management-service/tasks.md`
   - Click "Start task" next to Task 1
   - Follow the implementation steps

3. **Continue through all phases:**
   - Complete each task in order
   - Test after each phase
   - Document as you go

4. **Verify migration:**
   - Run end-to-end tests
   - Verify all services working
   - Verify documentation complete

## Support Resources

### Documentation
- [Tenant Management Service Spec](TENANT_MANAGEMENT_SERVICE_SPEC_COMPLETE.md)
- [Requirements](`.kiro/specs/tenant-management-service/requirements.md`)
- [Design](`.kiro/specs/tenant-management-service/design.md`)
- [Tasks](`.kiro/specs/tenant-management-service/tasks.md`)

### Existing Services
- [Position Management Service](services/position-management-service/)
- [Keycloak Auth Service](services/keycloak-auth-service/)

### Testing Guides
- [Keycloak Testing Guide](TESTING_GUIDE_START_HERE.md)
- [End-to-End Testing](services/position-management-service/docs/END_TO_END_KEYCLOAK_TESTING.md)

## Questions?

If you have questions during implementation:

1. **Check the troubleshooting guide** in the relevant documentation
2. **Review the design document** for architecture details
3. **Check the requirements** for acceptance criteria
4. **Review existing code** for patterns and examples

---

**Migration Status:** Ready to Start
**Last Updated:** December 15, 2024

**Ready to begin? Open `.kiro/specs/tenant-management-service/tasks.md` and start with Task 1!**
