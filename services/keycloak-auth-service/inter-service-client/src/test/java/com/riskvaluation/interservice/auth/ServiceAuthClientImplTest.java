package com.riskvaluation.interservice.auth;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Unit tests for ServiceAuthClientImpl.
 * 
 * Validates: Requirements 5.1, 5.2
 */
class ServiceAuthClientImplTest {
    
    private ServiceAuthClientImpl serviceAuthClient;
    private RestTemplate restTemplate;
    private ObjectMapper objectMapper;
    
    @BeforeEach
    void setUp() {
        restTemplate = new RestTemplateBuilder().build();
        objectMapper = new ObjectMapper();
        serviceAuthClient = new ServiceAuthClientImpl(restTemplate, objectMapper);
    }
    
    @Test
    void testServiceAuthClientInitialization() {
        assertNotNull(serviceAuthClient);
        assertFalse(serviceAuthClient.isTokenValid());
        assertNull(serviceAuthClient.getCachedToken());
    }
    
    @Test
    void testRefreshServiceToken() {
        // Refresh should clear cached token
        serviceAuthClient.refreshServiceToken();
        
        assertFalse(serviceAuthClient.isTokenValid());
        assertNull(serviceAuthClient.getCachedToken());
    }
    
    @Test
    void testIsTokenValid_WithoutToken() {
        assertFalse(serviceAuthClient.isTokenValid());
    }
    
    @Test
    void testGetCachedToken_WithoutToken() {
        assertNull(serviceAuthClient.getCachedToken());
    }
}
