package com.riskvaluation.tenantservice.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.riskvaluation.tenantservice.dto.TenantRequest;
import com.riskvaluation.tenantservice.dto.TenantResponse;
import com.riskvaluation.tenantservice.entity.AuditLog;
import com.riskvaluation.tenantservice.entity.Tenant;
import com.riskvaluation.tenantservice.repository.AuditLogRepository;
import com.riskvaluation.tenantservice.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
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
 * Integration tests for Tenant Management Service.
 * 
 * Tests the complete flow of tenant operations including:
 * - Tenant creation with schema creation
 * - Tenant retrieval
 * - Tenant updates
 * - Tenant deletion with schema cleanup
 * - Tenant listing
 * - Tenant activation/deactivation
 * - Audit logging
 * 
 * Uses Spring Boot Test with MockMvc for HTTP endpoint testing.
 * Tests real database operations through the service layer.
 * 
 * Requirements Addressed:
 * - Requirement 1: Tenant creation and initialization
 * - Requirement 2: Tenant retrieval and listing
 * - Requirement 3: Tenant updates
 * - Requirement 4: Tenant deletion and schema cleanup
 * - Requirement 8: Schema management and isolation
 * - Requirement 9: Audit logging
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TenantServiceIntegrationTest extends com.riskvaluation.tenantservice.AbstractTestcontainersTest {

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

    // ==================== Tenant Creation Tests ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testCreateTenant_Success() throws Exception {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .description("Test Description")
                .build();

        // Act
        MvcResult result = mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenantId").value("ABC"))
                .andExpect(jsonPath("$.name").value("Test Tenant"))
                .andExpect(jsonPath("$.schemaName").value("tenant_abc"))
                .andExpect(jsonPath("$.isActive").value(true))
                .andReturn();

        // Assert
        TenantResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                TenantResponse.class);

        assertNotNull(response);
        assertEquals("ABC", response.getTenantId());
        assertEquals("Test Tenant", response.getName());
        assertEquals("tenant_abc", response.getSchemaName());
        assertTrue(response.isActive());

        // Verify tenant was saved to database
        Tenant savedTenant = tenantRepository.findById("ABC").orElse(null);
        assertNotNull(savedTenant);
        assertEquals("Test Tenant", savedTenant.getName());

        // Verify audit log was created
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertEquals(1, auditLogs.size());
        assertEquals("CREATE", auditLogs.get(0).getAction());
        assertEquals("SUCCESS", auditLogs.get(0).getStatus());
    }

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testCreateTenant_InvalidTenantId() throws Exception {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("AB")  // Invalid - only 2 letters
                .name("Test Tenant")
                .build();

        // Act & Assert
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testCreateTenant_DuplicateTenantId() throws Exception {
        // Arrange
        Tenant existingTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Existing Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        tenantRepository.save(existingTenant);

        TenantRequest request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Duplicate Tenant")
                .build();

        // Act & Assert
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    void testCreateTenant_Unauthorized() throws Exception {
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
    }

    // ==================== Tenant Retrieval Tests ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    void testGetTenant_Success() throws Exception {
        // Arrange
        Tenant tenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .description("Test Description")
                .build();
        tenantRepository.save(tenant);

        // Act & Assert
        mockMvc.perform(get("/api/tenants/ABC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value("ABC"))
                .andExpect(jsonPath("$.name").value("Test Tenant"))
                .andExpect(jsonPath("$.schemaName").value("tenant_abc"))
                .andExpect(jsonPath("$.isActive").value(true));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testGetTenant_NotFound() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/api/tenants/XYZ"))
                .andExpect(status().isNotFound());
    }

    // ==================== Tenant Update Tests ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testUpdateTenant_Success() throws Exception {
        // Arrange
        Tenant tenant = Tenant.builder()
                .tenantId("ABC")
                .name("Old Name")
                .schemaName("tenant_abc")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        tenantRepository.save(tenant);

        TenantRequest updateRequest = TenantRequest.builder()
                .tenantId("ABC")
                .name("New Name")
                .description("New Description")
                .build();

        // Act & Assert
        mockMvc.perform(put("/api/tenants/ABC")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New Name"))
                .andExpect(jsonPath("$.description").value("New Description"));

        // Verify update in database
        Tenant updatedTenant = tenantRepository.findById("ABC").orElse(null);
        assertNotNull(updatedTenant);
        assertEquals("New Name", updatedTenant.getName());
        assertEquals("New Description", updatedTenant.getDescription());

        // Verify audit log
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertTrue(auditLogs.stream().anyMatch(log -> "UPDATE".equals(log.getAction())));
    }

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testUpdateTenant_NotFound() throws Exception {
        // Arrange
        TenantRequest updateRequest = TenantRequest.builder()
                .tenantId("XYZ")
                .name("New Name")
                .build();

        // Act & Assert
        mockMvc.perform(put("/api/tenants/XYZ")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isNotFound());
    }

    // ==================== Tenant Deletion Tests ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testDeleteTenant_Success() throws Exception {
        // Arrange
        Tenant tenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        tenantRepository.save(tenant);

        // Act
        mockMvc.perform(delete("/api/tenants/ABC"))
                .andExpect(status().isNoContent());

        // Assert - tenant should be deleted
        Tenant deletedTenant = tenantRepository.findById("ABC").orElse(null);
        assertNull(deletedTenant);

        // Verify audit log
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertTrue(auditLogs.stream().anyMatch(log -> "DELETE".equals(log.getAction())));
    }

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testDeleteTenant_NotFound() throws Exception {
        // Act & Assert
        mockMvc.perform(delete("/api/tenants/XYZ"))
                .andExpect(status().isNotFound());
    }

    // ==================== Tenant Listing Tests ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    void testListTenants_Success() throws Exception {
        // Arrange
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
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].tenantId").value("ABC"))
                .andExpect(jsonPath("$.content[1].tenantId").value("XYZ"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testListTenants_Pagination() throws Exception {
        // Arrange - create 25 tenants
        for (int i = 0; i < 25; i++) {
            String tenantId = String.format("T%02d", i);
            Tenant tenant = Tenant.builder()
                    .tenantId(tenantId)
                    .name("Tenant " + i)
                    .schemaName("tenant_" + tenantId.toLowerCase())
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            tenantRepository.save(tenant);
        }

        // Act & Assert - first page
        mockMvc.perform(get("/api/tenants?page=0&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(20))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(2));

        // Act & Assert - second page
        mockMvc.perform(get("/api/tenants?page=1&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5));
    }

    // ==================== Tenant Activation/Deactivation Tests ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testActivateTenant_Success() throws Exception {
        // Arrange
        Tenant tenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        tenantRepository.save(tenant);

        // Act & Assert
        mockMvc.perform(post("/api/tenants/ABC/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(true));

        // Verify in database
        Tenant activatedTenant = tenantRepository.findById("ABC").orElse(null);
        assertNotNull(activatedTenant);
        assertTrue(activatedTenant.isActive());

        // Verify audit log
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertTrue(auditLogs.stream().anyMatch(log -> "ACTIVATE".equals(log.getAction())));
    }

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testDeactivateTenant_Success() throws Exception {
        // Arrange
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
        mockMvc.perform(post("/api/tenants/ABC/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(false));

        // Verify in database
        Tenant deactivatedTenant = tenantRepository.findById("ABC").orElse(null);
        assertNotNull(deactivatedTenant);
        assertFalse(deactivatedTenant.isActive());

        // Verify audit log
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertTrue(auditLogs.stream().anyMatch(log -> "DEACTIVATE".equals(log.getAction())));
    }



    // ==================== Audit Logging Tests ====================

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testAuditLogging_OnTenantCreation() throws Exception {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .build();

        // Act
        mockMvc.perform(post("/api/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Assert - audit log should be created
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertEquals(1, auditLogs.size());

        AuditLog log = auditLogs.get(0);
        assertEquals("ABC", log.getTenantId());
        assertEquals("CREATE", log.getAction());
        assertEquals("TENANT", log.getResource());
        assertEquals("SUCCESS", log.getStatus());
        assertNotNull(log.getTimestamp());
    }

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testAuditLogging_OnTenantUpdate() throws Exception {
        // Arrange
        Tenant tenant = Tenant.builder()
                .tenantId("ABC")
                .name("Old Name")
                .schemaName("tenant_abc")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        tenantRepository.save(tenant);

        TenantRequest updateRequest = TenantRequest.builder()
                .tenantId("ABC")
                .name("New Name")
                .build();

        // Act
        mockMvc.perform(put("/api/tenants/ABC")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk());

        // Assert - audit log should be created
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertTrue(auditLogs.stream().anyMatch(log -> "UPDATE".equals(log.getAction())));
    }

    @Test
    @WithMockUser(roles = "TENANT_ADMIN")
    void testAuditLogging_OnTenantDeletion() throws Exception {
        // Arrange
        Tenant tenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        tenantRepository.save(tenant);

        // Act
        mockMvc.perform(delete("/api/tenants/ABC"))
                .andExpect(status().isNoContent());

        // Assert - audit log should be created
        List<AuditLog> auditLogs = auditLogRepository.findByTenantId("ABC");
        assertTrue(auditLogs.stream().anyMatch(log -> "DELETE".equals(log.getAction())));
    }
}
