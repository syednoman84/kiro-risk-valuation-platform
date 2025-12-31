package com.riskvaluation.tenantservice.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.riskvaluation.tenantservice.dto.TenantRequest;
import com.riskvaluation.tenantservice.dto.TenantResponse;
import com.riskvaluation.tenantservice.entity.AuditLog;
import com.riskvaluation.tenantservice.entity.Tenant;
import com.riskvaluation.tenantservice.repository.AuditLogRepository;
import com.riskvaluation.tenantservice.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-End Integration Tests for Tenant Management Service.
 * 
 * This test suite validates the complete workflow of the Tenant Management Service:
 * 
 * 1. Tenant Creation: Verifies that tenants can be created with proper schema initialization
 * 2. Tenant Isolation: Ensures that multiple tenants are properly isolated
 * 3. RBAC Enforcement: Validates that role-based access control is properly enforced
 * 4. Audit Logging: Confirms that all operations are properly logged
 * 5. Inter-Service Validation: Tests that the service can validate tenants for other services
 * 
 * Test Scenarios:
 * - Create multiple tenants and verify isolation
 * - Attempt unauthorized operations and verify rejection
 * - Verify audit logs capture all operations
 * - Test tenant activation/deactivation workflow
 * - Test tenant deletion and cleanup
 * 
 * Requirements Addressed:
 * - Requirement 1: Tenant creation and initialization
 * - Requirement 2: Tenant retrieval and listing
 * - Requirement 3: Tenant updates
 * - Requirement 4: Tenant deletion and schema cleanup
 * - Requirement 5: Tenant validation and context propagation
 * - Requirement 6: OAuth2 authentication and authorization
 * - Requirement 8: Schema management and isolation
 * - Requirement 9: Audit logging
 * - Requirement 10: Error handling and validation
 * - Requirement 11: Tenant status management
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("End-to-End Integration Tests")
class EndToEndIntegrationTest extends com.riskvaluation.tenantservice.AbstractTestcontainersTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @BeforeEach
    void setUp() {
        // Clean up before each test
        auditLogRepository.deleteAll();
        tenantRepository.deleteAll();
    }

    // ==================== Scenario 1: Create Multiple Tenants ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    @DisplayName("E2E: Create multiple tenants and verify they are isolated")
    void testCreateMultipleTenants_VerifyIsolation() throws Exception {
        // Arrange
        TenantRequest tenantABC = TenantRequest.builder()
                .tenantId("ABC")
                .name("Tenant ABC")
                .description("First tenant")
                .build();

        TenantRequest tenantXYZ = TenantRequest.builder()
                .tenantId("XYZ")
                .name("Tenant XYZ")
                .description("Second tenant")
                .build();

        // Act - Create first tenant
        MvcResult result1 = mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tenantABC)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenantId").value("ABC"))
                .andExpect(jsonPath("$.schemaName").value("tenant_abc"))
                .andReturn();

        TenantResponse response1 = objectMapper.readValue(
                result1.getResponse().getContentAsString(),
                TenantResponse.class);

        // Act - Create second tenant
        MvcResult result2 = mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tenantXYZ)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenantId").value("XYZ"))
                .andExpect(jsonPath("$.schemaName").value("tenant_xyz"))
                .andReturn();

        TenantResponse response2 = objectMapper.readValue(
                result2.getResponse().getContentAsString(),
                TenantResponse.class);

        // Assert - Verify both tenants exist and are isolated
        assertNotNull(response1);
        assertNotNull(response2);
        assertNotEquals(response1.getTenantId(), response2.getTenantId());
        assertNotEquals(response1.getSchemaName(), response2.getSchemaName());

        // Verify in database
        Tenant savedTenant1 = tenantRepository.findById("ABC").orElse(null);
        Tenant savedTenant2 = tenantRepository.findById("XYZ").orElse(null);

        assertNotNull(savedTenant1);
        assertNotNull(savedTenant2);
        assertEquals("Tenant ABC", savedTenant1.getName());
        assertEquals("Tenant XYZ", savedTenant2.getName());

        // Verify audit logs for both tenants
        List<AuditLog> logsABC = auditLogRepository.findByTenantId("ABC");
        List<AuditLog> logsXYZ = auditLogRepository.findByTenantId("XYZ");

        assertEquals(1, logsABC.size());
        assertEquals(1, logsXYZ.size());
        assertEquals("CREATE", logsABC.get(0).getAction());
        assertEquals("CREATE", logsXYZ.get(0).getAction());
    }

    // ==================== Scenario 2: RBAC Enforcement ====================

    @Test
    @WithMockUser(roles = "ANALYST")
    @DisplayName("E2E: Non-admin user cannot create tenant")
    void testRBACEnforcement_CreateTenant_Unauthorized() throws Exception {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .build();

        // Act & Assert
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        // Verify no tenant was created
        Tenant tenant = tenantRepository.findById("ABC").orElse(null);
        assertNull(tenant);
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    @DisplayName("E2E: Non-admin user cannot update tenant")
    void testRBACEnforcement_UpdateTenant_Unauthorized() throws Exception {
        // Arrange - Create a tenant first as admin
        Tenant tenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        tenantRepository.save(tenant);

        TenantRequest updateRequest = TenantRequest.builder()
                .tenantId("ABC")
                .name("Updated Name")
                .build();

        // Act & Assert
        mockMvc.perform(put("/api/tenants/ABC")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isForbidden());

        // Verify tenant was not updated
        Tenant unchangedTenant = tenantRepository.findById("ABC").orElse(null);
        assertNotNull(unchangedTenant);
        assertEquals("Test Tenant", unchangedTenant.getName());
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    @DisplayName("E2E: Non-admin user cannot delete tenant")
    void testRBACEnforcement_DeleteTenant_Unauthorized() throws Exception {
        // Arrange - Create a tenant first as admin
        Tenant tenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        tenantRepository.save(tenant);

        // Act & Assert
        mockMvc.perform(delete("/api/tenants/ABC"))
                .andExpect(status().isForbidden());

        // Verify tenant was not deleted
        Tenant unchangedTenant = tenantRepository.findById("ABC").orElse(null);
        assertNotNull(unchangedTenant);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("E2E: Admin user can list tenants")
    void testRBACEnforcement_ListTenants_AdminAllowed() throws Exception {
        // Arrange - Create some tenants
        Tenant tenant1 = Tenant.builder()
                .tenantId("ABC")
                .name("Tenant 1")
                .schemaName("tenant_abc")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Tenant tenant2 = Tenant.builder()
                .tenantId("XYZ")
                .name("Tenant 2")
                .schemaName("tenant_xyz")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        tenantRepository.save(tenant1);
        tenantRepository.save(tenant2);

        // Act & Assert
        mockMvc.perform(get("/api/tenants?page=0&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    // ==================== Scenario 3: Audit Logging ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN", username = "admin_user")
    @DisplayName("E2E: All operations are properly audited")
    void testAuditLogging_CompleteWorkflow() throws Exception {
        // Arrange
        TenantRequest createRequest = TenantRequest.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .build();

        // Act - Create tenant
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated());

        // Act - Update tenant
        TenantRequest updateRequest = TenantRequest.builder()
                .tenantId("ABC")
                .name("Updated Tenant")
                .build();

        mockMvc.perform(put("/api/tenants/ABC")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk());

        // Act - Deactivate tenant
        mockMvc.perform(post("/api/tenants/ABC/deactivate"))
                .andExpect(status().isOk());

        // Act - Activate tenant
        mockMvc.perform(post("/api/tenants/ABC/activate"))
                .andExpect(status().isOk());

        // Assert - Verify all operations were logged
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertEquals(4, auditLogs.size());

        // Verify log details
        assertTrue(auditLogs.stream().anyMatch(log -> "CREATE".equals(log.getAction())));
        assertTrue(auditLogs.stream().anyMatch(log -> "UPDATE".equals(log.getAction())));
        assertTrue(auditLogs.stream().anyMatch(log -> "DEACTIVATE".equals(log.getAction())));
        assertTrue(auditLogs.stream().anyMatch(log -> "ACTIVATE".equals(log.getAction())));

        // Verify all logs have success status
        assertTrue(auditLogs.stream().allMatch(log -> "SUCCESS".equals(log.getStatus())));

        // Verify all logs have timestamps
        assertTrue(auditLogs.stream().allMatch(log -> log.getTimestamp() != null));
    }

    // ==================== Scenario 4: Tenant Activation/Deactivation Workflow ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    @DisplayName("E2E: Tenant activation and deactivation workflow")
    void testTenantActivationDeactivationWorkflow() throws Exception {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .build();

        // Act - Create tenant (should be active by default)
        MvcResult createResult = mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isActive").value(true))
                .andReturn();

        TenantResponse createdTenant = objectMapper.readValue(
                createResult.getResponse().getContentAsString(),
                TenantResponse.class);

        assertTrue(createdTenant.isActive());

        // Act - Deactivate tenant
        MvcResult deactivateResult = mockMvc.perform(post("/api/tenants/ABC/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(false))
                .andReturn();

        TenantResponse deactivatedTenant = objectMapper.readValue(
                deactivateResult.getResponse().getContentAsString(),
                TenantResponse.class);

        assertFalse(deactivatedTenant.isActive());

        // Act - Activate tenant
        MvcResult activateResult = mockMvc.perform(post("/api/tenants/ABC/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(true))
                .andReturn();

        TenantResponse activatedTenant = objectMapper.readValue(
                activateResult.getResponse().getContentAsString(),
                TenantResponse.class);

        assertTrue(activatedTenant.isActive());

        // Assert - Verify audit logs
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertEquals(3, auditLogs.size());
        assertTrue(auditLogs.stream().anyMatch(log -> "DEACTIVATE".equals(log.getAction())));
        assertTrue(auditLogs.stream().anyMatch(log -> "ACTIVATE".equals(log.getAction())));
    }

    // ==================== Scenario 5: Tenant Deletion and Cleanup ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    @DisplayName("E2E: Tenant deletion with complete cleanup")
    void testTenantDeletionWithCleanup() throws Exception {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .build();

        // Act - Create tenant
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Verify tenant exists
        Tenant createdTenant = tenantRepository.findById("ABC").orElse(null);
        assertNotNull(createdTenant);

        // Verify audit logs exist
        List<AuditLog> logsBeforeDeletion = auditLogRepository.findByTenantId("ABC");
        assertEquals(1, logsBeforeDeletion.size());

        // Act - Delete tenant
        mockMvc.perform(delete("/api/tenants/ABC"))
                .andExpect(status().isNoContent());

        // Assert - Verify tenant is deleted
        Tenant deletedTenant = tenantRepository.findById("ABC").orElse(null);
        assertNull(deletedTenant);

        // Assert - Verify audit logs are cleaned up
        List<AuditLog> logsAfterDeletion = auditLogRepository.findByTenantId("ABC");
        assertEquals(0, logsAfterDeletion.size());
    }

    // ==================== Scenario 6: Tenant Validation for Inter-Service Communication ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("E2E: Tenant validation for inter-service communication")
    void testTenantValidationForInterService() throws Exception {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .build();

        // Act - Create tenant
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Act - Retrieve tenant (simulating inter-service call)
        MvcResult result = mockMvc.perform(get("/api/tenants/ABC"))
                .andExpect(status().isOk())
                .andReturn();

        TenantResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                TenantResponse.class);

        // Assert - Verify tenant information is complete for inter-service use
        assertNotNull(response);
        assertEquals("ABC", response.getTenantId());
        assertEquals("Test Tenant", response.getName());
        assertEquals("tenant_abc", response.getSchemaName());
        assertTrue(response.isActive());
        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getUpdatedAt());
    }

    // ==================== Scenario 7: Error Handling and Validation ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    @DisplayName("E2E: Invalid tenant ID format is rejected")
    void testErrorHandling_InvalidTenantIdFormat() throws Exception {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("ABCD")  // Invalid - 4 letters instead of 3
                .name("Test Tenant")
                .build();

        // Act & Assert
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        // Verify no tenant was created
        Tenant tenant = tenantRepository.findById("ABCD").orElse(null);
        assertNull(tenant);
    }

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    @DisplayName("E2E: Duplicate tenant ID is rejected")
    void testErrorHandling_DuplicateTenantId() throws Exception {
        // Arrange
        TenantRequest request1 = TenantRequest.builder()
                .tenantId("ABC")
                .name("First Tenant")
                .build();

        TenantRequest request2 = TenantRequest.builder()
                .tenantId("ABC")
                .name("Duplicate Tenant")
                .build();

        // Act - Create first tenant
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isCreated());

        // Act & Assert - Attempt to create duplicate
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isConflict());

        // Verify only one tenant exists
        Tenant tenant = tenantRepository.findById("ABC").orElse(null);
        assertNotNull(tenant);
        assertEquals("First Tenant", tenant.getName());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("E2E: Non-existent tenant returns 404")
    void testErrorHandling_TenantNotFound() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/api/tenants/XYZ"))
                .andExpect(status().isNotFound());
    }

    // ==================== Scenario 8: Complete Workflow ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    @DisplayName("E2E: Complete workflow - Create, Update, List, Deactivate, Activate, Delete")
    void testCompleteWorkflow() throws Exception {
        // Step 1: Create first tenant
        TenantRequest tenant1Request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Tenant ABC")
                .description("First tenant")
                .build();

        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tenant1Request)))
                .andExpect(status().isCreated());

        // Step 2: Create second tenant
        TenantRequest tenant2Request = TenantRequest.builder()
                .tenantId("XYZ")
                .name("Tenant XYZ")
                .description("Second tenant")
                .build();

        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tenant2Request)))
                .andExpect(status().isCreated());

        // Step 3: Update first tenant
        TenantRequest updateRequest = TenantRequest.builder()
                .tenantId("ABC")
                .name("Updated Tenant ABC")
                .description("Updated description")
                .build();

        mockMvc.perform(put("/api/tenants/ABC")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk());

        // Step 4: List all tenants
        mockMvc.perform(get("/api/tenants?page=0&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));

        // Step 5: Deactivate first tenant
        mockMvc.perform(post("/api/tenants/ABC/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(false));

        // Step 6: Activate first tenant
        mockMvc.perform(post("/api/tenants/ABC/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(true));

        // Step 7: Delete first tenant
        mockMvc.perform(delete("/api/tenants/ABC"))
                .andExpect(status().isNoContent());

        // Step 8: Verify first tenant is deleted
        mockMvc.perform(get("/api/tenants/ABC"))
                .andExpect(status().isNotFound());

        // Step 9: Verify second tenant still exists
        mockMvc.perform(get("/api/tenants/XYZ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value("XYZ"));

        // Step 10: Verify audit logs
        List<AuditLog> auditLogsABC = auditLogRepository.findByTenantId("ABC");
        List<AuditLog> auditLogsXYZ = auditLogRepository.findByTenantId("XYZ");

        // ABC should have: CREATE, UPDATE, DEACTIVATE, ACTIVATE, DELETE
        assertEquals(5, auditLogsABC.size());
        assertTrue(auditLogsABC.stream().anyMatch(log -> "CREATE".equals(log.getAction())));
        assertTrue(auditLogsABC.stream().anyMatch(log -> "UPDATE".equals(log.getAction())));
        assertTrue(auditLogsABC.stream().anyMatch(log -> "DEACTIVATE".equals(log.getAction())));
        assertTrue(auditLogsABC.stream().anyMatch(log -> "ACTIVATE".equals(log.getAction())));
        assertTrue(auditLogsABC.stream().anyMatch(log -> "DELETE".equals(log.getAction())));

        // XYZ should have: CREATE only
        assertEquals(1, auditLogsXYZ.size());
        assertEquals("CREATE", auditLogsXYZ.get(0).getAction());
    }
}
