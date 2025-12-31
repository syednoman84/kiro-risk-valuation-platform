package com.riskvaluation.tenantservice.repository;

import com.riskvaluation.tenantservice.entity.Tenant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TenantRepository.
 * Tests CRUD operations and custom query methods.
 */
@DataJpaTest
@ActiveProfiles("test")
class TenantRepositoryTest {

    @Autowired
    private TenantRepository tenantRepository;

    private Tenant testTenant;

    @BeforeEach
    void setUp() {
        testTenant = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .description("Test description")
                .build();
    }

    @Test
    void testSaveTenant() {
        Tenant saved = tenantRepository.save(testTenant);

        assertNotNull(saved);
        assertEquals("ABC", saved.getTenantId());
        assertEquals("Test Tenant", saved.getName());
        assertEquals("tenant_abc", saved.getSchemaName());
        assertTrue(saved.isActive());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
    }

    @Test
    void testFindTenantById() {
        tenantRepository.save(testTenant);

        Optional<Tenant> found = tenantRepository.findById("ABC");

        assertTrue(found.isPresent());
        assertEquals("ABC", found.get().getTenantId());
        assertEquals("Test Tenant", found.get().getName());
    }

    @Test
    void testFindTenantByIdNotFound() {
        Optional<Tenant> found = tenantRepository.findById("XYZ");

        assertFalse(found.isPresent());
    }

    @Test
    void testUpdateTenant() {
        tenantRepository.save(testTenant);

        Tenant toUpdate = tenantRepository.findById("ABC").orElseThrow();
        toUpdate.setName("Updated Tenant");
        toUpdate.setDescription("Updated description");
        Tenant updated = tenantRepository.save(toUpdate);

        assertEquals("Updated Tenant", updated.getName());
        assertEquals("Updated description", updated.getDescription());
    }

    @Test
    void testDeleteTenant() {
        tenantRepository.save(testTenant);

        tenantRepository.deleteById("ABC");

        Optional<Tenant> found = tenantRepository.findById("ABC");
        assertFalse(found.isPresent());
    }

    @Test
    void testFindBySchemaName() {
        tenantRepository.save(testTenant);

        Optional<Tenant> found = tenantRepository.findBySchemaName("tenant_abc");

        assertTrue(found.isPresent());
        assertEquals("ABC", found.get().getTenantId());
    }

    @Test
    void testFindBySchemaNameNotFound() {
        Optional<Tenant> found = tenantRepository.findBySchemaName("tenant_xyz");

        assertFalse(found.isPresent());
    }

    @Test
    void testFindAllActiveTenants() {
        Tenant active1 = Tenant.builder()
                .tenantId("ABC")
                .name("Active Tenant 1")
                .schemaName("tenant_abc")
                .active(true)
                .build();
        Tenant active2 = Tenant.builder()
                .tenantId("DEF")
                .name("Active Tenant 2")
                .schemaName("tenant_def")
                .active(true)
                .build();
        Tenant inactive = Tenant.builder()
                .tenantId("GHI")
                .name("Inactive Tenant")
                .schemaName("tenant_ghi")
                .active(false)
                .build();

        tenantRepository.save(active1);
        tenantRepository.save(active2);
        tenantRepository.save(inactive);

        List<Tenant> activeTenants = tenantRepository.findAllActiveTenants();

        assertEquals(2, activeTenants.size());
        assertTrue(activeTenants.stream().allMatch(Tenant::isActive));
    }

    @Test
    void testFindAllActiveWithPagination() {
        Tenant active1 = Tenant.builder()
                .tenantId("ABC")
                .name("Active Tenant 1")
                .schemaName("tenant_abc")
                .active(true)
                .build();
        Tenant active2 = Tenant.builder()
                .tenantId("DEF")
                .name("Active Tenant 2")
                .schemaName("tenant_def")
                .active(true)
                .build();

        tenantRepository.save(active1);
        tenantRepository.save(active2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Tenant> page = tenantRepository.findAllActive(pageable);

        assertEquals(2, page.getTotalElements());
        assertTrue(page.getContent().stream().allMatch(Tenant::isActive));
    }

    @Test
    void testFindAllTenantsWithPagination() {
        Tenant active = Tenant.builder()
                .tenantId("ABC")
                .name("Active Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .build();
        Tenant inactive = Tenant.builder()
                .tenantId("DEF")
                .name("Inactive Tenant")
                .schemaName("tenant_def")
                .active(false)
                .build();

        tenantRepository.save(active);
        tenantRepository.save(inactive);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Tenant> page = tenantRepository.findAllTenants(pageable);

        assertEquals(2, page.getTotalElements());
    }

    @Test
    void testFindByNameContainingIgnoreCase() {
        Tenant tenant1 = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant One")
                .schemaName("tenant_abc")
                .active(true)
                .build();
        Tenant tenant2 = Tenant.builder()
                .tenantId("DEF")
                .name("Production Tenant")
                .schemaName("tenant_def")
                .active(true)
                .build();

        tenantRepository.save(tenant1);
        tenantRepository.save(tenant2);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Tenant> results = tenantRepository.findByNameContainingIgnoreCase("test", pageable);

        assertEquals(1, results.getTotalElements());
        assertEquals("ABC", results.getContent().get(0).getTenantId());
    }

    @Test
    void testFindActiveByNameContainingIgnoreCase() {
        Tenant active = Tenant.builder()
                .tenantId("ABC")
                .name("Test Tenant")
                .schemaName("tenant_abc")
                .active(true)
                .build();
        Tenant inactive = Tenant.builder()
                .tenantId("DEF")
                .name("Test Inactive")
                .schemaName("tenant_def")
                .active(false)
                .build();

        tenantRepository.save(active);
        tenantRepository.save(inactive);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Tenant> results = tenantRepository.findActiveByNameContainingIgnoreCase("test", pageable);

        assertEquals(1, results.getTotalElements());
        assertTrue(results.getContent().get(0).isActive());
    }

    @Test
    void testExistsByTenantId() {
        tenantRepository.save(testTenant);

        assertTrue(tenantRepository.existsByTenantId("ABC"));
        assertFalse(tenantRepository.existsByTenantId("XYZ"));
    }

    @Test
    void testExistsBySchemaName() {
        tenantRepository.save(testTenant);

        assertTrue(tenantRepository.existsBySchemaName("tenant_abc"));
        assertFalse(tenantRepository.existsBySchemaName("tenant_xyz"));
    }

    @Test
    void testCountActiveTenants() {
        Tenant active1 = Tenant.builder()
                .tenantId("ABC")
                .name("Active 1")
                .schemaName("tenant_abc")
                .active(true)
                .build();
        Tenant active2 = Tenant.builder()
                .tenantId("DEF")
                .name("Active 2")
                .schemaName("tenant_def")
                .active(true)
                .build();
        Tenant inactive = Tenant.builder()
                .tenantId("GHI")
                .name("Inactive")
                .schemaName("tenant_ghi")
                .active(false)
                .build();

        tenantRepository.save(active1);
        tenantRepository.save(active2);
        tenantRepository.save(inactive);

        long count = tenantRepository.countActiveTenants();

        assertEquals(2, count);
    }
}
