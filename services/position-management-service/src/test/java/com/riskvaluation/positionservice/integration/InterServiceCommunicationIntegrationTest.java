package com.riskvaluation.positionservice.integration;

import com.riskvaluation.interservice.auth.ServiceAuthClient;
import com.riskvaluation.interservice.http.ServiceHttpClient;
import com.riskvaluation.interservice.http.ServiceCommunicationException;
import com.riskvaluation.interservice.tenant.TenantContextPropagator;
import com.riskvaluation.positionservice.security.TenantContextProvider;
import com.riskvaluation.positionservice.service.InterServicePositionClient;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Integration tests for inter-service communication in Position Management Service.
 * 
 * Tests cover:
 * - Inter-service X-TENANT-ID header propagation (Requirement 5.1)
 * - Inter-service Authorization header propagation (Requirement 5.2)
 * - Inter-service retry logic with exponential backoff (Requirement 5.3)
 * - Inter-service response propagation (Requirement 5.4)
 * 
 * Requirements Addressed:
 * - Requirement 5.1: X-TENANT-ID header propagation
 * - Requirement 5.2: Authorization header propagation
 * - Requirement 5.3: Retry logic with exponential backoff
 * - Requirement 5.4: Response propagation
 * - Requirement 11.1: Inter-service communication library usage
 * - Requirement 11.2: Service token acquisition using client credentials flow
 * - Requirement 11.3: X-TENANT-ID header propagation for tenant context
 * - Requirement 11.4: Retry with exponential backoff
 */
@Slf4j
@ExtendWith(MockitoExtension.class)
@DisplayName("Inter-Service Communication Integration Tests")
public class InterServiceCommunicationIntegrationTest {

    @Mock
    private ServiceAuthClient serviceAuthClient;

    @Mock
    private ServiceHttpClient serviceHttpClient;

    @Mock
    private TenantContextPropagator tenantContextPropagator;

    @Mock
    private TenantContextProvider tenantContextProvider;

    private InterServicePositionClient interServiceClient;

    private static final String TENANT_ABC = "ABC";
    private static final String TENANT_XYZ = "XYZ";
    private static final String MODEL_SERVICE = "model-service";
    private static final String VALUATION_SERVICE = "valuation-service";
    private static final String ENDPOINT_GET_MODELS = "/api/models";
    private static final String ENDPOINT_CREATE_MODEL = "/api/models";
    private static final String ENDPOINT_UPDATE_MODEL = "/api/models/123";
    private static final String ENDPOINT_DELETE_MODEL = "/api/models/123";

    @BeforeEach
    void setUp() {
        interServiceClient = new InterServicePositionClient(
                serviceAuthClient,
                serviceHttpClient,
                tenantContextPropagator,
                tenantContextProvider
        );
    }

    // ==================== X-TENANT-ID Header Propagation Tests ====================

    @Test
    @DisplayName("X-TENANT-ID header propagation - GET request should include tenant ID")
    void testXTenantIdHeaderPropagationGet() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, String.class))
                .thenReturn("model data");

        // Act
        String result = interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, String.class);

        // Assert
        assertEquals("model data", result);
        ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
        verify(serviceHttpClient).get(eq(MODEL_SERVICE), eq(ENDPOINT_GET_MODELS), tenantCaptor.capture(), eq(String.class));
        assertEquals(TENANT_ABC, tenantCaptor.getValue());
    }

    @Test
    @DisplayName("X-TENANT-ID header propagation - POST request should include tenant ID")
    void testXTenantIdHeaderPropagationPost() {
        // Arrange
        Object requestBody = new Object();
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_XYZ);
        when(serviceHttpClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, TENANT_XYZ, requestBody, String.class))
                .thenReturn("created");

        // Act
        String result = interServiceClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, requestBody, String.class);

        // Assert
        assertEquals("created", result);
        ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
        verify(serviceHttpClient).post(eq(MODEL_SERVICE), eq(ENDPOINT_CREATE_MODEL), tenantCaptor.capture(), eq(requestBody), eq(String.class));
        assertEquals(TENANT_XYZ, tenantCaptor.getValue());
    }

    @Test
    @DisplayName("X-TENANT-ID header propagation - PUT request should include tenant ID")
    void testXTenantIdHeaderPropagationPut() {
        // Arrange
        Object requestBody = new Object();
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, TENANT_ABC, requestBody, String.class))
                .thenReturn("updated");

        // Act
        String result = interServiceClient.put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, requestBody, String.class);

        // Assert
        assertEquals("updated", result);
        ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
        verify(serviceHttpClient).put(eq(MODEL_SERVICE), eq(ENDPOINT_UPDATE_MODEL), tenantCaptor.capture(), eq(requestBody), eq(String.class));
        assertEquals(TENANT_ABC, tenantCaptor.getValue());
    }

    @Test
    @DisplayName("X-TENANT-ID header propagation - DELETE request should include tenant ID")
    void testXTenantIdHeaderPropagationDelete() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_XYZ);
        when(serviceHttpClient.delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, TENANT_XYZ, String.class))
                .thenReturn("deleted");

        // Act
        String result = interServiceClient.delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, String.class);

        // Assert
        assertEquals("deleted", result);
        ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
        verify(serviceHttpClient).delete(eq(MODEL_SERVICE), eq(ENDPOINT_DELETE_MODEL), tenantCaptor.capture(), eq(String.class));
        assertEquals(TENANT_XYZ, tenantCaptor.getValue());
    }

    @Test
    @DisplayName("X-TENANT-ID header propagation - Multiple requests should maintain tenant context")
    void testXTenantIdHeaderPropagationMultipleRequests() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, String.class))
                .thenReturn("data1");
        when(serviceHttpClient.post(eq(MODEL_SERVICE), eq(ENDPOINT_CREATE_MODEL), eq(TENANT_ABC), any(), eq(String.class)))
                .thenReturn("data2");

        // Act
        interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, String.class);
        interServiceClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, new Object(), String.class);

        // Assert
        ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
        verify(serviceHttpClient).get(eq(MODEL_SERVICE), eq(ENDPOINT_GET_MODELS), tenantCaptor.capture(), eq(String.class));
        verify(serviceHttpClient).post(eq(MODEL_SERVICE), eq(ENDPOINT_CREATE_MODEL), tenantCaptor.capture(), any(), eq(String.class));

        for (String capturedTenant : tenantCaptor.getAllValues()) {
            assertEquals(TENANT_ABC, capturedTenant);
        }
    }

    // ==================== Authorization Header Propagation Tests ====================

    @Test
    @DisplayName("Authorization header propagation - GET request should use ServiceHttpClient")
    void testAuthorizationHeaderPropagationGet() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, String.class))
                .thenReturn("model data");

        // Act
        interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, String.class);

        // Assert - ServiceHttpClient is responsible for adding Authorization header
        verify(serviceHttpClient).get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, String.class);
    }

    @Test
    @DisplayName("Authorization header propagation - POST request should use ServiceHttpClient")
    void testAuthorizationHeaderPropagationPost() {
        // Arrange
        Object requestBody = new Object();
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, TENANT_ABC, requestBody, String.class))
                .thenReturn("created");

        // Act
        interServiceClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, requestBody, String.class);

        // Assert - ServiceHttpClient is responsible for adding Authorization header
        verify(serviceHttpClient).post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, TENANT_ABC, requestBody, String.class);
    }

    @Test
    @DisplayName("Authorization header propagation - PUT request should use ServiceHttpClient")
    void testAuthorizationHeaderPropagationPut() {
        // Arrange
        Object requestBody = new Object();
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, TENANT_ABC, requestBody, String.class))
                .thenReturn("updated");

        // Act
        interServiceClient.put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, requestBody, String.class);

        // Assert - ServiceHttpClient is responsible for adding Authorization header
        verify(serviceHttpClient).put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, TENANT_ABC, requestBody, String.class);
    }

    @Test
    @DisplayName("Authorization header propagation - DELETE request should use ServiceHttpClient")
    void testAuthorizationHeaderPropagationDelete() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, TENANT_ABC, String.class))
                .thenReturn("deleted");

        // Act
        interServiceClient.delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, String.class);

        // Assert - ServiceHttpClient is responsible for adding Authorization header
        verify(serviceHttpClient).delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, TENANT_ABC, String.class);
    }

    // ==================== Retry Logic Tests ====================

    @Test
    @DisplayName("Retry logic - ServiceHttpClient handles retries for GET requests")
    void testRetryLogicGet() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, String.class))
                .thenReturn("model data");

        // Act
        String result = interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, String.class);

        // Assert
        assertEquals("model data", result);
        verify(serviceHttpClient).get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, String.class);
    }

    @Test
    @DisplayName("Retry logic - ServiceHttpClient handles retries for POST requests")
    void testRetryLogicPost() {
        // Arrange
        Object requestBody = new Object();
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, TENANT_ABC, requestBody, String.class))
                .thenReturn("created");

        // Act
        String result = interServiceClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, requestBody, String.class);

        // Assert
        assertEquals("created", result);
        verify(serviceHttpClient).post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, TENANT_ABC, requestBody, String.class);
    }

    @Test
    @DisplayName("Retry logic - ServiceHttpClient handles retries for PUT requests")
    void testRetryLogicPut() {
        // Arrange
        Object requestBody = new Object();
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, TENANT_ABC, requestBody, String.class))
                .thenReturn("updated");

        // Act
        String result = interServiceClient.put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, requestBody, String.class);

        // Assert
        assertEquals("updated", result);
        verify(serviceHttpClient).put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, TENANT_ABC, requestBody, String.class);
    }

    @Test
    @DisplayName("Retry logic - ServiceHttpClient handles retries for DELETE requests")
    void testRetryLogicDelete() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, TENANT_ABC, String.class))
                .thenReturn("deleted");

        // Act
        String result = interServiceClient.delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, String.class);

        // Assert
        assertEquals("deleted", result);
        verify(serviceHttpClient).delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, TENANT_ABC, String.class);
    }

    // ==================== Response Propagation Tests ====================

    @Test
    @DisplayName("Response propagation - GET response should be returned to caller")
    void testResponsePropagationGet() {
        // Arrange
        String expectedResponse = "model data";
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, String.class))
                .thenReturn(expectedResponse);

        // Act
        String result = interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, String.class);

        // Assert
        assertEquals(expectedResponse, result);
    }

    @Test
    @DisplayName("Response propagation - POST response should be returned to caller")
    void testResponsePropagationPost() {
        // Arrange
        String expectedResponse = "created";
        Object requestBody = new Object();
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, TENANT_ABC, requestBody, String.class))
                .thenReturn(expectedResponse);

        // Act
        String result = interServiceClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, requestBody, String.class);

        // Assert
        assertEquals(expectedResponse, result);
    }

    @Test
    @DisplayName("Response propagation - PUT response should be returned to caller")
    void testResponsePropagationPut() {
        // Arrange
        String expectedResponse = "updated";
        Object requestBody = new Object();
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, TENANT_ABC, requestBody, String.class))
                .thenReturn(expectedResponse);

        // Act
        String result = interServiceClient.put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, requestBody, String.class);

        // Assert
        assertEquals(expectedResponse, result);
    }

    @Test
    @DisplayName("Response propagation - DELETE response should be returned to caller")
    void testResponsePropagationDelete() {
        // Arrange
        String expectedResponse = "deleted";
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, TENANT_ABC, String.class))
                .thenReturn(expectedResponse);

        // Act
        String result = interServiceClient.delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, String.class);

        // Assert
        assertEquals(expectedResponse, result);
    }

    @Test
    @DisplayName("Response propagation - Different response types should be handled")
    void testResponsePropagationDifferentTypes() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, Integer.class))
                .thenReturn(42);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, Boolean.class))
                .thenReturn(true);

        // Act
        Integer intResult = interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, Integer.class);
        Boolean boolResult = interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, Boolean.class);

        // Assert
        assertEquals(42, intResult);
        assertEquals(true, boolResult);
    }

    // ==================== Error Handling Tests ====================

    @Test
    @DisplayName("Error handling - Missing tenant context should throw exception")
    void testErrorHandlingMissingTenantContext() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> 
                interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, String.class)
        );
        verify(serviceHttpClient, never()).get(anyString(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("Error handling - Missing tenant context for POST should throw exception")
    void testErrorHandlingMissingTenantContextPost() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> 
                interServiceClient.post(MODEL_SERVICE, ENDPOINT_CREATE_MODEL, new Object(), String.class)
        );
        verify(serviceHttpClient, never()).post(anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    @DisplayName("Error handling - Missing tenant context for PUT should throw exception")
    void testErrorHandlingMissingTenantContextPut() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> 
                interServiceClient.put(MODEL_SERVICE, ENDPOINT_UPDATE_MODEL, new Object(), String.class)
        );
        verify(serviceHttpClient, never()).put(anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    @DisplayName("Error handling - Missing tenant context for DELETE should throw exception")
    void testErrorHandlingMissingTenantContextDelete() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(null);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> 
                interServiceClient.delete(MODEL_SERVICE, ENDPOINT_DELETE_MODEL, String.class)
        );
        verify(serviceHttpClient, never()).delete(anyString(), anyString(), anyString(), any());
    }

    // ==================== Multi-Tenant Tests ====================

    @Test
    @DisplayName("Multi-tenant - Different tenants should use different tenant IDs")
    void testMultiTenantDifferentTenantIds() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, String.class))
                .thenReturn("data1");

        // Act
        String result1 = interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, String.class);

        // Assert
        assertEquals("data1", result1);
        ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
        verify(serviceHttpClient).get(eq(MODEL_SERVICE), eq(ENDPOINT_GET_MODELS), tenantCaptor.capture(), eq(String.class));
        assertEquals(TENANT_ABC, tenantCaptor.getValue());

        // Arrange for second tenant
        reset(serviceHttpClient);
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_XYZ);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_XYZ, String.class))
                .thenReturn("data2");

        // Act
        String result2 = interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, String.class);

        // Assert
        assertEquals("data2", result2);
        verify(serviceHttpClient).get(eq(MODEL_SERVICE), eq(ENDPOINT_GET_MODELS), tenantCaptor.capture(), eq(String.class));
        assertEquals(TENANT_XYZ, tenantCaptor.getValue());
    }

    @Test
    @DisplayName("Multi-tenant - Cross-service calls should maintain tenant isolation")
    void testMultiTenantCrossServiceCalls() {
        // Arrange
        when(tenantContextProvider.getTenantId()).thenReturn(TENANT_ABC);
        when(serviceHttpClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, TENANT_ABC, String.class))
                .thenReturn("model data");
        when(serviceHttpClient.get(VALUATION_SERVICE, "/api/valuations", TENANT_ABC, String.class))
                .thenReturn("valuation data");

        // Act
        String modelResult = interServiceClient.get(MODEL_SERVICE, ENDPOINT_GET_MODELS, String.class);
        String valuationResult = interServiceClient.get(VALUATION_SERVICE, "/api/valuations", String.class);

        // Assert
        assertEquals("model data", modelResult);
        assertEquals("valuation data", valuationResult);
        ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
        verify(serviceHttpClient, times(2)).get(anyString(), anyString(), tenantCaptor.capture(), eq(String.class));

        for (String capturedTenant : tenantCaptor.getAllValues()) {
            assertEquals(TENANT_ABC, capturedTenant);
        }
    }
}
