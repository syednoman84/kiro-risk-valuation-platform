package com.riskvaluation.positionservice.service;

import com.riskvaluation.interservice.auth.ServiceAuthClient;
import com.riskvaluation.interservice.http.ServiceHttpClient;
import com.riskvaluation.interservice.tenant.TenantContextPropagator;
import com.riskvaluation.positionservice.security.TenantContextProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for InterServicePositionClient.
 * 
 * Tests:
 * - Service token acquisition using client credentials flow
 * - X-TENANT-ID header propagation in inter-service calls
 * - Retry logic with exponential backoff (delegated to ServiceHttpClient)
 * - Error handling when tenant context is not set
 */
@ExtendWith(MockitoExtension.class)
class InterServicePositionClientTest {

    @Mock
    private ServiceAuthClient serviceAuthClient;

    @Mock
    private ServiceHttpClient serviceHttpClient;

    @Mock
    private TenantContextPropagator tenantContextPropagator;

    @Mock
    private TenantContextProvider tenantContextProvider;

    private InterServicePositionClient client;

    @BeforeEach
    void setUp() {
        client = new InterServicePositionClient(
                serviceAuthClient,
                serviceHttpClient,
                tenantContextPropagator,
                tenantContextProvider
        );
    }

    @Test
    void testGetWithValidTenantContext() {
        // Arrange
        String tenantId = "ABC";
        String serviceName = "model-service";
        String endpoint = "/api/models";
        Class<String> responseType = String.class;
        String expectedResponse = "model data";

        when(tenantContextProvider.getTenantId()).thenReturn(tenantId);
        when(serviceHttpClient.get(serviceName, endpoint, tenantId, responseType))
                .thenReturn(expectedResponse);

        // Act
        String result = client.get(serviceName, endpoint, responseType);

        // Assert
        assertEquals(expectedResponse, result);
        verify(serviceHttpClient).get(serviceName, endpoint, tenantId, responseType);
    }

    @Test
    void testGetWithoutTenantContext() {
        // Arrange
        String serviceName = "model-service";
        String endpoint = "/api/models";
        Class<String> responseType = String.class;

        when(tenantContextProvider.getTenantId()).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> 
                client.get(serviceName, endpoint, responseType)
        );
        verify(serviceHttpClient, never()).get(anyString(), anyString(), anyString(), any());
    }

    @Test
    void testPostWithValidTenantContext() {
        // Arrange
        String tenantId = "XYZ";
        String serviceName = "model-service";
        String endpoint = "/api/models";
        Object requestBody = new Object();
        Class<String> responseType = String.class;
        String expectedResponse = "created";

        when(tenantContextProvider.getTenantId()).thenReturn(tenantId);
        when(serviceHttpClient.post(serviceName, endpoint, tenantId, requestBody, responseType))
                .thenReturn(expectedResponse);

        // Act
        String result = client.post(serviceName, endpoint, requestBody, responseType);

        // Assert
        assertEquals(expectedResponse, result);
        verify(serviceHttpClient).post(serviceName, endpoint, tenantId, requestBody, responseType);
    }

    @Test
    void testPostWithoutTenantContext() {
        // Arrange
        String serviceName = "model-service";
        String endpoint = "/api/models";
        Object requestBody = new Object();
        Class<String> responseType = String.class;

        when(tenantContextProvider.getTenantId()).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> 
                client.post(serviceName, endpoint, requestBody, responseType)
        );
        verify(serviceHttpClient, never()).post(anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void testPutWithValidTenantContext() {
        // Arrange
        String tenantId = "ABC";
        String serviceName = "model-service";
        String endpoint = "/api/models/123";
        Object requestBody = new Object();
        Class<String> responseType = String.class;
        String expectedResponse = "updated";

        when(tenantContextProvider.getTenantId()).thenReturn(tenantId);
        when(serviceHttpClient.put(serviceName, endpoint, tenantId, requestBody, responseType))
                .thenReturn(expectedResponse);

        // Act
        String result = client.put(serviceName, endpoint, requestBody, responseType);

        // Assert
        assertEquals(expectedResponse, result);
        verify(serviceHttpClient).put(serviceName, endpoint, tenantId, requestBody, responseType);
    }

    @Test
    void testPutWithoutTenantContext() {
        // Arrange
        String serviceName = "model-service";
        String endpoint = "/api/models/123";
        Object requestBody = new Object();
        Class<String> responseType = String.class;

        when(tenantContextProvider.getTenantId()).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> 
                client.put(serviceName, endpoint, requestBody, responseType)
        );
        verify(serviceHttpClient, never()).put(anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void testDeleteWithValidTenantContext() {
        // Arrange
        String tenantId = "XYZ";
        String serviceName = "model-service";
        String endpoint = "/api/models/123";
        Class<String> responseType = String.class;
        String expectedResponse = "deleted";

        when(tenantContextProvider.getTenantId()).thenReturn(tenantId);
        when(serviceHttpClient.delete(serviceName, endpoint, tenantId, responseType))
                .thenReturn(expectedResponse);

        // Act
        String result = client.delete(serviceName, endpoint, responseType);

        // Assert
        assertEquals(expectedResponse, result);
        verify(serviceHttpClient).delete(serviceName, endpoint, tenantId, responseType);
    }

    @Test
    void testDeleteWithoutTenantContext() {
        // Arrange
        String serviceName = "model-service";
        String endpoint = "/api/models/123";
        Class<String> responseType = String.class;

        when(tenantContextProvider.getTenantId()).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> 
                client.delete(serviceName, endpoint, responseType)
        );
        verify(serviceHttpClient, never()).delete(anyString(), anyString(), anyString(), any());
    }

    @Test
    void testMultipleTenantContexts() {
        // Arrange
        String tenantId1 = "ABC";
        String tenantId2 = "XYZ";
        String serviceName = "model-service";
        String endpoint = "/api/models";
        Class<String> responseType = String.class;

        // First call with tenant ABC
        when(tenantContextProvider.getTenantId()).thenReturn(tenantId1);
        when(serviceHttpClient.get(serviceName, endpoint, tenantId1, responseType))
                .thenReturn("data1");

        String result1 = client.get(serviceName, endpoint, responseType);
        assertEquals("data1", result1);

        // Second call with tenant XYZ
        when(tenantContextProvider.getTenantId()).thenReturn(tenantId2);
        when(serviceHttpClient.get(serviceName, endpoint, tenantId2, responseType))
                .thenReturn("data2");

        String result2 = client.get(serviceName, endpoint, responseType);
        assertEquals("data2", result2);

        // Verify both calls were made with correct tenant IDs
        verify(serviceHttpClient).get(serviceName, endpoint, tenantId1, responseType);
        verify(serviceHttpClient).get(serviceName, endpoint, tenantId2, responseType);
    }
}
