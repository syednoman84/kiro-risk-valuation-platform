package com.riskvaluation.interservice.http;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.RestTemplate;

import com.riskvaluation.interservice.auth.ServiceAuthClient;
import com.riskvaluation.interservice.tenant.TenantContextPropagator;
import com.riskvaluation.interservice.tenant.TenantContextPropagatorImpl;

/**
 * Unit tests for ServiceHttpClientImpl.
 * 
 * Validates: Requirements 5.1, 5.3, 5.4, 5.5
 */
class ServiceHttpClientImplTest {
    
    private ServiceHttpClientImpl serviceHttpClient;
    private RestTemplate restTemplate;
    private TenantContextPropagator tenantContextPropagator;
    
    @BeforeEach
    void setUp() {
        restTemplate = new RestTemplateBuilder().build();
        tenantContextPropagator = new TenantContextPropagatorImpl();
        
        // Create a mock service auth client
        ServiceAuthClient serviceAuthClient = new ServiceAuthClient() {
            @Override
            public String getServiceToken(String clientId, String clientSecret) {
                return "test-token";
            }
            
            @Override
            public void refreshServiceToken() {
            }
            
            @Override
            public String getCachedToken() {
                return "test-token";
            }
            
            @Override
            public boolean isTokenValid() {
                return true;
            }
        };
        
        serviceHttpClient = new ServiceHttpClientImpl(restTemplate, serviceAuthClient, tenantContextPropagator);
    }
    
    @Test
    void testServiceHttpClientInitialization() {
        assertNotNull(serviceHttpClient);
    }
    
    @Test
    void testTenantContextPropagatorIntegration() {
        // Verify that tenant context propagator is properly integrated
        assertTrue(tenantContextPropagator.isValidTenantId("ABC"));
        assertFalse(tenantContextPropagator.isValidTenantId("invalid"));
    }
}
