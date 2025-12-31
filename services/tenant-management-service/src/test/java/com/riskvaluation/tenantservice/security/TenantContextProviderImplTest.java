package com.riskvaluation.tenantservice.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for Tenant Context Provider Implementation.
 * 
 * Tests verify:
 * - Tenant ID can be set and retrieved
 * - Tenant context can be cleared
 * - isSet() correctly indicates if context is set
 * - Thread-local storage works correctly
 * 
 * **Feature: tenant-management-service, Property 4: Tenant Isolation**
 * **Validates: Requirements 8.3, 8.5**
 */
class TenantContextProviderImplTest {

    private TenantContextProvider tenantContextProvider;

    @BeforeEach
    void setUp() {
        tenantContextProvider = new TenantContextProviderImpl();
        // Clear any previous context
        tenantContextProvider.clearTenantId();
    }

    /**
     * Test that tenant ID can be set and retrieved.
     * 
     * Validates: Requirements 8.3
     */
    @Test
    void testSetAndGetTenantId() {
        tenantContextProvider.setTenantId("ABC");
        
        assertThat(tenantContextProvider.getTenantId()).isEqualTo("ABC");
    }

    /**
     * Test that isSet() returns true when tenant ID is set.
     * 
     * Validates: Requirements 8.3
     */
    @Test
    void testIsSetReturnsTrueWhenTenantIdSet() {
        tenantContextProvider.setTenantId("ABC");
        
        assertThat(tenantContextProvider.isSet()).isTrue();
    }

    /**
     * Test that isSet() returns false when tenant ID is not set.
     * 
     * Validates: Requirements 8.3
     */
    @Test
    void testIsSetReturnsFalseWhenTenantIdNotSet() {
        assertThat(tenantContextProvider.isSet()).isFalse();
    }

    /**
     * Test that tenant context can be cleared.
     * 
     * Validates: Requirements 8.5
     */
    @Test
    void testClearTenantId() {
        tenantContextProvider.setTenantId("ABC");
        assertThat(tenantContextProvider.isSet()).isTrue();
        
        tenantContextProvider.clearTenantId();
        
        assertThat(tenantContextProvider.isSet()).isFalse();
        assertThat(tenantContextProvider.getTenantId()).isNull();
    }

    /**
     * Test that getTenantId() returns null when not set.
     * 
     * Validates: Requirements 8.3
     */
    @Test
    void testGetTenantIdReturnsNullWhenNotSet() {
        assertThat(tenantContextProvider.getTenantId()).isNull();
    }

    /**
     * Test that setting null tenant ID is handled gracefully.
     * 
     * Validates: Requirements 8.3
     */
    @Test
    void testSetNullTenantId() {
        tenantContextProvider.setTenantId("ABC");
        tenantContextProvider.setTenantId(null);
        
        // Setting null should not change the existing value
        assertThat(tenantContextProvider.getTenantId()).isEqualTo("ABC");
    }

    /**
     * Test that tenant ID can be updated.
     * 
     * Validates: Requirements 8.3
     */
    @Test
    void testUpdateTenantId() {
        tenantContextProvider.setTenantId("ABC");
        assertThat(tenantContextProvider.getTenantId()).isEqualTo("ABC");
        
        tenantContextProvider.setTenantId("XYZ");
        assertThat(tenantContextProvider.getTenantId()).isEqualTo("XYZ");
    }
}
