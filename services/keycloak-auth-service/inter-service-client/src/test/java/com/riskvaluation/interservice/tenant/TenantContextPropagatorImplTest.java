package com.riskvaluation.interservice.tenant;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * Unit tests for TenantContextPropagatorImpl.
 * 
 * Validates: Requirements 5.4
 */
class TenantContextPropagatorImplTest {
    
    private TenantContextPropagatorImpl propagator;
    
    @BeforeEach
    void setUp() {
        propagator = new TenantContextPropagatorImpl();
    }
    
    @Test
    void testPropagateTenantContext_ValidTenantId() {
        HttpHeaders headers = new HttpHeaders();
        String tenantId = "ABC";
        
        propagator.propagateTenantContext(headers, tenantId);
        
        assertEquals(tenantId, headers.getFirst("X-TENANT-ID"));
    }
    
    @Test
    void testPropagateTenantContext_InvalidTenantId_Lowercase() {
        HttpHeaders headers = new HttpHeaders();
        String tenantId = "abc";
        
        assertThrows(IllegalArgumentException.class, () -> 
            propagator.propagateTenantContext(headers, tenantId));
    }
    
    @Test
    void testPropagateTenantContext_InvalidTenantId_TooShort() {
        HttpHeaders headers = new HttpHeaders();
        String tenantId = "AB";
        
        assertThrows(IllegalArgumentException.class, () -> 
            propagator.propagateTenantContext(headers, tenantId));
    }
    
    @Test
    void testPropagateTenantContext_InvalidTenantId_TooLong() {
        HttpHeaders headers = new HttpHeaders();
        String tenantId = "ABCD";
        
        assertThrows(IllegalArgumentException.class, () -> 
            propagator.propagateTenantContext(headers, tenantId));
    }
    
    @Test
    void testPropagateTenantContext_InvalidTenantId_WithNumbers() {
        HttpHeaders headers = new HttpHeaders();
        String tenantId = "AB1";
        
        assertThrows(IllegalArgumentException.class, () -> 
            propagator.propagateTenantContext(headers, tenantId));
    }
    
    @Test
    void testPropagateTenantContext_InvalidTenantId_Null() {
        HttpHeaders headers = new HttpHeaders();
        
        assertThrows(IllegalArgumentException.class, () -> 
            propagator.propagateTenantContext(headers, null));
    }
    
    @Test
    void testIsValidTenantId_Valid() {
        assertTrue(propagator.isValidTenantId("ABC"));
        assertTrue(propagator.isValidTenantId("XYZ"));
        assertTrue(propagator.isValidTenantId("DEF"));
    }
    
    @Test
    void testIsValidTenantId_Invalid_Lowercase() {
        assertFalse(propagator.isValidTenantId("abc"));
    }
    
    @Test
    void testIsValidTenantId_Invalid_TooShort() {
        assertFalse(propagator.isValidTenantId("AB"));
    }
    
    @Test
    void testIsValidTenantId_Invalid_TooLong() {
        assertFalse(propagator.isValidTenantId("ABCD"));
    }
    
    @Test
    void testIsValidTenantId_Invalid_WithNumbers() {
        assertFalse(propagator.isValidTenantId("AB1"));
    }
    
    @Test
    void testIsValidTenantId_Invalid_Null() {
        assertFalse(propagator.isValidTenantId(null));
    }
    
    @Test
    void testIsValidTenantId_Invalid_Empty() {
        assertFalse(propagator.isValidTenantId(""));
    }
    
    @Test
    void testExtractTenantId_Valid() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-TENANT-ID", "ABC");
        
        String tenantId = propagator.extractTenantId(headers);
        
        assertEquals("ABC", tenantId);
    }
    
    @Test
    void testExtractTenantId_NotPresent() {
        HttpHeaders headers = new HttpHeaders();
        
        String tenantId = propagator.extractTenantId(headers);
        
        assertNull(tenantId);
    }
    
    @Test
    void testExtractTenantId_Invalid() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-TENANT-ID", "invalid");
        
        String tenantId = propagator.extractTenantId(headers);
        
        assertNull(tenantId);
    }
}
