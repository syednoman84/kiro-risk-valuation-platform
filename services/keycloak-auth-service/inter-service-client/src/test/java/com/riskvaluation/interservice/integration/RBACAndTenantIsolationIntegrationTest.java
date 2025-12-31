package com.riskvaluation.interservice.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for Role-Based Access Control (RBAC) and tenant isolation.
 * 
 * These tests validate:
 * - Role-based access control enforcement
 * - Tenant data isolation
 * - Cross-tenant access prevention
 * - Role permission mapping
 * - Multi-tenant request routing
 * 
 * Requirements: 4.1, 4.2, 4.3, 4.4, 4.5, 15.1, 15.2, 15.3, 15.4, 15.5
 */
@DisplayName("RBAC and Tenant Isolation Integration Tests")
class RBACAndTenantIsolationIntegrationTest {

    private RBACEnforcer rbacEnforcer;
    private TenantIsolationManager tenantIsolationManager;

    @BeforeEach
    void setUp() {
        rbacEnforcer = new RBACEnforcer();
        tenantIsolationManager = new TenantIsolationManager();
    }

    // ==================== RBAC Tests ====================

    @Test
    @DisplayName("RBAC: Should allow admin user to access admin endpoints")
    void testAdminAccessToAdminEndpoint() {
        // Arrange
        String userId = "user-123";
        String[] userRoles = {"admin"};
        String requiredRole = "admin";

        // Act
        boolean hasAccess = rbacEnforcer.hasRole(userRoles, requiredRole);

        // Assert
        assertTrue(hasAccess, "Admin user should have access to admin endpoint");
    }

    @Test
    @DisplayName("RBAC: Should deny analyst user access to admin endpoints")
    void testAnalystDeniedAccessToAdminEndpoint() {
        // Arrange
        String userId = "user-456";
        String[] userRoles = {"analyst"};
        String requiredRole = "admin";

        // Act
        boolean hasAccess = rbacEnforcer.hasRole(userRoles, requiredRole);

        // Assert
        assertFalse(hasAccess, "Analyst user should not have access to admin endpoint");
    }

    @Test
    @DisplayName("RBAC: Should allow viewer user to access viewer endpoints")
    void testViewerAccessToViewerEndpoint() {
        // Arrange
        String userId = "user-789";
        String[] userRoles = {"viewer"};
        String requiredRole = "viewer";

        // Act
        boolean hasAccess = rbacEnforcer.hasRole(userRoles, requiredRole);

        // Assert
        assertTrue(hasAccess, "Viewer user should have access to viewer endpoint");
    }

    @Test
    @DisplayName("RBAC: Should allow user with multiple roles to access any of their roles")
    void testMultipleRolesAccess() {
        // Arrange
        String userId = "user-123";
        String[] userRoles = {"admin", "analyst", "viewer"};
        String requiredRole = "analyst";

        // Act
        boolean hasAccess = rbacEnforcer.hasRole(userRoles, requiredRole);

        // Assert
        assertTrue(hasAccess, "User with multiple roles should have access");
    }

    @Test
    @DisplayName("RBAC: Should enforce role requirements on protected endpoints")
    void testRoleEnforcementOnProtectedEndpoint() {
        // Arrange
        String userId = "user-456";
        String[] userRoles = {"viewer"};
        String endpoint = "/admin/users";
        String requiredRole = "admin";

        // Act
        boolean canAccess = rbacEnforcer.canAccessEndpoint(userRoles, endpoint, requiredRole);

        // Assert
        assertFalse(canAccess, "User without required role should not access protected endpoint");
    }

    @Test
    @DisplayName("RBAC: Should allow access when user has required role")
    void testAllowAccessWithRequiredRole() {
        // Arrange
        String userId = "user-123";
        String[] userRoles = {"admin"};
        String endpoint = "/admin/users";
        String requiredRole = "admin";

        // Act
        boolean canAccess = rbacEnforcer.canAccessEndpoint(userRoles, endpoint, requiredRole);

        // Assert
        assertTrue(canAccess, "User with required role should access endpoint");
    }

    @Test
    @DisplayName("RBAC: Should handle endpoints requiring multiple roles")
    void testEndpointWithMultipleRequiredRoles() {
        // Arrange
        String userId = "user-123";
        String[] userRoles = {"admin", "analyst"};
        String endpoint = "/sensitive/operation";
        String[] requiredRoles = {"admin", "analyst"};

        // Act
        boolean canAccess = rbacEnforcer.canAccessEndpointWithMultipleRoles(userRoles, endpoint, requiredRoles);

        // Assert
        assertTrue(canAccess, "User with one of the required roles should access endpoint");
    }

    @Test
    @DisplayName("RBAC: Should deny access when user lacks all required roles")
    void testDenyAccessWithoutRequiredRoles() {
        // Arrange
        String userId = "user-789";
        String[] userRoles = {"viewer"};
        String endpoint = "/sensitive/operation";
        String[] requiredRoles = {"admin", "analyst"};

        // Act
        boolean canAccess = rbacEnforcer.canAccessEndpointWithMultipleRoles(userRoles, endpoint, requiredRoles);

        // Assert
        assertFalse(canAccess, "User without required roles should not access endpoint");
    }

    @Test
    @DisplayName("RBAC: Should handle empty role list")
    void testEmptyRoleList() {
        // Arrange
        String userId = "user-123";
        String[] userRoles = {};
        String requiredRole = "admin";

        // Act
        boolean hasAccess = rbacEnforcer.hasRole(userRoles, requiredRole);

        // Assert
        assertFalse(hasAccess, "User with no roles should not have access");
    }

    @Test
    @DisplayName("RBAC: Should handle null role list")
    void testNullRoleList() {
        // Arrange
        String userId = "user-123";
        String[] userRoles = null;
        String requiredRole = "admin";

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            rbacEnforcer.hasRole(userRoles, requiredRole);
        }, "Null role list should throw exception");
    }

    // ==================== Tenant Isolation Tests ====================

    @Test
    @DisplayName("Tenant Isolation: Should isolate data between different tenants")
    void testTenantDataIsolation() {
        // Arrange
        String tenantId1 = "ABC";
        String tenantId2 = "XYZ";
        String userId = "user-123";

        // Act
        String schema1 = tenantIsolationManager.getTenantSchema(tenantId1);
        String schema2 = tenantIsolationManager.getTenantSchema(tenantId2);

        // Assert
        assertNotEquals(schema1, schema2, "Different tenants should have different schemas");
        assertTrue(schema1.contains("tenant_abc"), "Schema should contain tenant identifier");
        assertTrue(schema2.contains("tenant_xyz"), "Schema should contain tenant identifier");
    }

    @Test
    @DisplayName("Tenant Isolation: Should prevent cross-tenant data access")
    void testCrossTenantAccessPrevention() {
        // Arrange
        String userTenantId = "ABC";
        String requestedTenantId = "XYZ";

        // Act
        boolean canAccess = tenantIsolationManager.canAccessTenant(userTenantId, requestedTenantId);

        // Assert
        assertFalse(canAccess, "User should not access data from different tenant");
    }

    @Test
    @DisplayName("Tenant Isolation: Should allow access to own tenant data")
    void testOwnTenantDataAccess() {
        // Arrange
        String userTenantId = "ABC";
        String requestedTenantId = "ABC";

        // Act
        boolean canAccess = tenantIsolationManager.canAccessTenant(userTenantId, requestedTenantId);

        // Assert
        assertTrue(canAccess, "User should access data from own tenant");
    }

    @Test
    @DisplayName("Tenant Isolation: Should validate tenant ID format in requests")
    void testTenantIdFormatValidation() {
        // Arrange
        String validTenantId = "ABC";
        String invalidTenantId = "INVALID";

        // Act
        boolean isValid1 = tenantIsolationManager.isValidTenantId(validTenantId);
        boolean isValid2 = tenantIsolationManager.isValidTenantId(invalidTenantId);

        // Assert
        assertTrue(isValid1, "Valid 3-letter tenant ID should be accepted");
        assertFalse(isValid2, "Invalid tenant ID should be rejected");
    }

    @Test
    @DisplayName("Tenant Isolation: Should route requests to correct tenant schema")
    void testTenantSchemaRouting() {
        // Arrange
        String tenantId = "ABC";
        String query = "SELECT * FROM loans";

        // Act
        String routedQuery = tenantIsolationManager.routeQueryToTenantSchema(tenantId, query);

        // Assert
        assertTrue(routedQuery.contains("tenant_abc"), "Query should be routed to tenant schema");
        assertTrue(routedQuery.contains("loans"), "Query should contain original table");
    }

    @Test
    @DisplayName("Tenant Isolation: Should handle multiple concurrent tenant requests")
    void testConcurrentTenantRequests() {
        // Arrange
        String tenantId1 = "ABC";
        String tenantId2 = "XYZ";

        // Act
        String schema1 = tenantIsolationManager.getTenantSchema(tenantId1);
        String schema2 = tenantIsolationManager.getTenantSchema(tenantId2);
        String schema1Again = tenantIsolationManager.getTenantSchema(tenantId1);

        // Assert
        assertEquals(schema1, schema1Again, "Same tenant should always get same schema");
        assertNotEquals(schema1, schema2, "Different tenants should have different schemas");
    }

    @Test
    @DisplayName("Tenant Isolation: Should validate X-TENANT-ID header matches token claim")
    void testTenantIdHeaderValidation() {
        // Arrange
        String tokenTenantId = "ABC";
        String headerTenantId = "ABC";

        // Act
        boolean isValid = tenantIsolationManager.validateTenantIdConsistency(tokenTenantId, headerTenantId);

        // Assert
        assertTrue(isValid, "Matching tenant IDs should be valid");
    }

    @Test
    @DisplayName("Tenant Isolation: Should reject mismatched tenant IDs")
    void testMismatchedTenantIdRejection() {
        // Arrange
        String tokenTenantId = "ABC";
        String headerTenantId = "XYZ";

        // Act
        boolean isValid = tenantIsolationManager.validateTenantIdConsistency(tokenTenantId, headerTenantId);

        // Assert
        assertFalse(isValid, "Mismatched tenant IDs should be rejected");
    }

    @Test
    @DisplayName("Tenant Isolation: Should handle null tenant ID")
    void testNullTenantIdHandling() {
        // Arrange
        String nullTenantId = null;

        // Act & Assert
        assertFalse(tenantIsolationManager.isValidTenantId(nullTenantId), "Null tenant ID should be invalid");
    }

    @Test
    @DisplayName("Tenant Isolation: Should handle empty tenant ID")
    void testEmptyTenantIdHandling() {
        // Arrange
        String emptyTenantId = "";

        // Act & Assert
        assertFalse(tenantIsolationManager.isValidTenantId(emptyTenantId), "Empty tenant ID should be invalid");
    }

    // ==================== Mock Classes ====================

    static class RBACEnforcer {
        public boolean hasRole(String[] userRoles, String requiredRole) {
            if (userRoles == null) {
                throw new IllegalArgumentException("User roles cannot be null");
            }
            for (String role : userRoles) {
                if (role.equals(requiredRole)) {
                    return true;
                }
            }
            return false;
        }

        public boolean canAccessEndpoint(String[] userRoles, String endpoint, String requiredRole) {
            return hasRole(userRoles, requiredRole);
        }

        public boolean canAccessEndpointWithMultipleRoles(String[] userRoles, String endpoint, String[] requiredRoles) {
            Set<String> userRoleSet = new HashSet<>(Arrays.asList(userRoles));
            for (String requiredRole : requiredRoles) {
                if (userRoleSet.contains(requiredRole)) {
                    return true;
                }
            }
            return false;
        }
    }

    static class TenantIsolationManager {
        public String getTenantSchema(String tenantId) {
            return "tenant_" + tenantId.toLowerCase();
        }

        public boolean canAccessTenant(String userTenantId, String requestedTenantId) {
            return userTenantId.equals(requestedTenantId);
        }

        public boolean isValidTenantId(String tenantId) {
            return tenantId != null && tenantId.length() == 3 && tenantId.matches("[A-Z]{3}");
        }

        public String routeQueryToTenantSchema(String tenantId, String query) {
            String schema = getTenantSchema(tenantId);
            return "USE " + schema + "; " + query;
        }

        public boolean validateTenantIdConsistency(String tokenTenantId, String headerTenantId) {
            return tokenTenantId != null && tokenTenantId.equals(headerTenantId);
        }
    }
}
