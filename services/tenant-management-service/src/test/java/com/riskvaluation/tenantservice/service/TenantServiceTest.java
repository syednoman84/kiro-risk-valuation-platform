package com.riskvaluation.tenantservice.service;

import com.riskvaluation.tenantservice.dto.TenantRequest;
import com.riskvaluation.tenantservice.entity.Tenant;
import com.riskvaluation.tenantservice.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for TenantService.
 * 
 * Tests core business logic for tenant management operations including:
 * - Tenant creation with validation
 * - Tenant retrieval
 * - Tenant updates
 * - Tenant deletion
 * - Tenant listing
 * - Tenant activation/deactivation
 * - Tenant validation
 */
@ExtendWith(MockitoExtension.class)
class TenantServiceTest {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private SchemaService schemaService;

    @Mock
    private AuditService auditService;

    @Mock
    private EventPublisher eventPublisher;

    private TenantService tenantService;

    @BeforeEach
    void setUp() {
        tenantService = new TenantServiceImpl(tenantRepository, schemaService, auditService, eventPublisher);
    }

    // ==================== Create Tenant Tests ====================

    @Test
    void testCreateTenant_Success() {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .description("Test Description")
                .build();

        Tenant expectedTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .description("Test Description")
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(tenantRepository.existsByTenantId("ABC")).thenReturn(false);
        when(schemaService.getSchemaName("ABC")).thenReturn("tenant_abc");
        when(tenantRepository.save(any(Tenant.class))).thenReturn(expectedTenant);

        // Act
        Tenant result = tenantService.createTenant(request, "user123", "testuser");

        // Assert
        assertNotNull(result);
        assertEquals("ABC", result.getTenantId());
        assertEquals("Test Tenant", result.getName());
        assertEquals("tenant_abc", result.getSchemaName());
        assertTrue(result.isActive());

        verify(tenantRepository).existsByTenantId("ABC");
        verify(schemaService).createSchema("ABC");
        verify(tenantRepository).save(any(Tenant.class));
        verify(auditService).logOperation("ABC", "user123", "testuser", "CREATE", "TENANT", "SUCCESS", anyString());
    }

    @Test
    void testCreateTenant_InvalidTenantId() {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("AB")  // Invalid - only 2 letters
                .name("Test Tenant")
                .build();

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
                () -> tenantService.createTenant(request, "user123", "testuser"));
        
        assertTrue(exception.getMessage().contains("exactly 3 uppercase letters"));
        verify(auditService).logOperation("AB", "user123", "testuser", "CREATE", "TENANT", "FAILURE", anyString());
    }

    @Test
    void testCreateTenant_DuplicateTenantId() {
        // Arrange
        TenantRequest request = TenantRequest.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .build();

        when(tenantRepository.existsByTenantId("ABC")).thenReturn(true);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
                () -> tenantService.createTenant(request, "user123", "testuser"));
        
        assertTrue(exception.getMessage().contains("already exists"));
        verify(auditService).logOperation("ABC", "user123", "testuser", "CREATE", "TENANT", "FAILURE", anyString());
    }

    // ==================== Get Tenant Tests ====================

    @Test
    void testGetTenant_Success() {
        // Arrange
        Tenant expectedTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .build();

        when(tenantRepository.findById("ABC")).thenReturn(Optional.of(expectedTenant));

        // Act
        Tenant result = tenantService.getTenant("ABC");

        // Assert
        assertNotNull(result);
        assertEquals("ABC", result.getTenantId());
        assertEquals("Test Tenant", result.getName());

        verify(tenantRepository).findById("ABC");
    }

    @Test
    void testGetTenant_NotFound() {
        // Arrange
        when(tenantRepository.findById("XYZ")).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
                () -> tenantService.getTenant("XYZ"));
        
        assertTrue(exception.getMessage().contains("not found"));
    }

    // ==================== Update Tenant Tests ====================

    @Test
    void testUpdateTenant_Success() {
        // Arrange
        Tenant existingTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Old Name")
                .schemaName("tenant_abc")
                .active(true)
                .build();

        TenantRequest updateRequest = TenantRequest.builder()
                .tenantId("ABC")
                .name("New Name")
                .description("New Description")
                .build();

        Tenant updatedTenant = Tenant.builder()
                .tenantId("ABC")
                .name("New Name")
                .schemaName("tenant_abc")
                .description("New Description")
                .active(true)
                .build();

        when(tenantRepository.findById("ABC")).thenReturn(Optional.of(existingTenant));
        when(tenantRepository.save(any(Tenant.class))).thenReturn(updatedTenant);

        // Act
        Tenant result = tenantService.updateTenant("ABC", updateRequest, "user123", "testuser");

        // Assert
        assertNotNull(result);
        assertEquals("New Name", result.getName());
        assertEquals("New Description", result.getDescription());

        verify(tenantRepository).findById("ABC");
        verify(tenantRepository).save(any(Tenant.class));
        verify(auditService).logOperation("ABC", "user123", "testuser", "UPDATE", "TENANT", "SUCCESS", anyString());
    }

    @Test
    void testUpdateTenant_NotFound() {
        // Arrange
        TenantRequest updateRequest = TenantRequest.builder()
                .tenantId("XYZ")
                .name("New Name")
                .build();

        when(tenantRepository.findById("XYZ")).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
                () -> tenantService.updateTenant("XYZ", updateRequest, "user123", "testuser"));
        
        assertTrue(exception.getMessage().contains("not found"));
    }

    // ==================== Delete Tenant Tests ====================

    @Test
    void testDeleteTenant_Success() {
        // Arrange
        Tenant existingTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .build();

        when(tenantRepository.findById("ABC")).thenReturn(Optional.of(existingTenant));

        // Act
        tenantService.deleteTenant("ABC", "user123", "testuser");

        // Assert
        verify(tenantRepository).findById("ABC");
        verify(schemaService).dropSchema("ABC");
        verify(tenantRepository).delete(existingTenant);
        verify(auditService).logOperation("ABC", "user123", "testuser", "DELETE", "TENANT", "SUCCESS", anyString());
    }

    @Test
    void testDeleteTenant_NotFound() {
        // Arrange
        when(tenantRepository.findById("XYZ")).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
                () -> tenantService.deleteTenant("XYZ", "user123", "testuser"));
        
        assertTrue(exception.getMessage().contains("not found"));
    }

    // ==================== List Tenants Tests ====================

    @Test
    void testListTenants_Success() {
        // Arrange
        Tenant tenant1 = Tenant.builder()
                .tenantId("ABC")
                .name("Tenant 1")
                .schemaName("tenant_abc")
                .active(true)
                .build();

        Tenant tenant2 = Tenant.builder()
                .tenantId("XYZ")
                .name("Tenant 2")
                .schemaName("tenant_xyz")
                .active(true)
                .build();

        Pageable pageable = PageRequest.of(0, 20);
        Page<Tenant> expectedPage = new PageImpl<>(Arrays.asList(tenant1, tenant2), pageable, 2);

        when(tenantRepository.findAllTenants(pageable)).thenReturn(expectedPage);

        // Act
        Page<Tenant> result = tenantService.listTenants(pageable);

        // Assert
        assertNotNull(result);
        assertEquals(2, result.getContent().size());
        assertEquals("ABC", result.getContent().get(0).getTenantId());
        assertEquals("XYZ", result.getContent().get(1).getTenantId());

        verify(tenantRepository).findAllTenants(pageable);
    }

    // ==================== Activate Tenant Tests ====================

    @Test
    void testActivateTenant_Success() {
        // Arrange
        Tenant inactiveTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(false)
                .build();

        Tenant activeTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .build();

        when(tenantRepository.findById("ABC")).thenReturn(Optional.of(inactiveTenant));
        when(tenantRepository.save(any(Tenant.class))).thenReturn(activeTenant);

        // Act
        Tenant result = tenantService.activateTenant("ABC", "user123", "testuser");

        // Assert
        assertNotNull(result);
        assertTrue(result.isActive());

        verify(tenantRepository).findById("ABC");
        verify(tenantRepository).save(any(Tenant.class));
        verify(auditService).logOperation("ABC", "user123", "testuser", "ACTIVATE", "TENANT", "SUCCESS", anyString());
    }

    // ==================== Deactivate Tenant Tests ====================

    @Test
    void testDeactivateTenant_Success() {
        // Arrange
        Tenant activeTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .build();

        Tenant inactiveTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(false)
                .build();

        when(tenantRepository.findById("ABC")).thenReturn(Optional.of(activeTenant));
        when(tenantRepository.save(any(Tenant.class))).thenReturn(inactiveTenant);

        // Act
        Tenant result = tenantService.deactivateTenant("ABC", "user123", "testuser");

        // Assert
        assertNotNull(result);
        assertFalse(result.isActive());

        verify(tenantRepository).findById("ABC");
        verify(tenantRepository).save(any(Tenant.class));
        verify(auditService).logOperation("ABC", "user123", "testuser", "DEACTIVATE", "TENANT", "SUCCESS", anyString());
    }

    // ==================== Validate Tenant Tests ====================

    @Test
    void testValidateTenant_Success() {
        // Arrange
        Tenant activeTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .build();

        when(tenantRepository.findById("ABC")).thenReturn(Optional.of(activeTenant));

        // Act
        Tenant result = tenantService.validateTenant("ABC");

        // Assert
        assertNotNull(result);
        assertEquals("ABC", result.getTenantId());
        assertTrue(result.isActive());

        verify(tenantRepository).findById("ABC");
    }

    @Test
    void testValidateTenant_InactiveTenant() {
        // Arrange
        Tenant inactiveTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(false)
                .build();

        when(tenantRepository.findById("ABC")).thenReturn(Optional.of(inactiveTenant));

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
                () -> tenantService.validateTenant("ABC"));
        
        assertTrue(exception.getMessage().contains("inactive"));
    }

    @Test
    void testValidateTenant_NotFound() {
        // Arrange
        when(tenantRepository.findById("XYZ")).thenReturn(Optional.empty());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
                () -> tenantService.validateTenant("XYZ"));
        
        assertTrue(exception.getMessage().contains("not found"));
    }
}
