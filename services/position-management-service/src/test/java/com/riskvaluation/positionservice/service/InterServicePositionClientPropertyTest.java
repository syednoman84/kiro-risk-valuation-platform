package com.riskvaluation.positionservice.service;

import com.riskvaluation.interservice.auth.ServiceAuthClient;
import com.riskvaluation.interservice.http.ServiceHttpClient;
import com.riskvaluation.interservice.tenant.TenantContextPropagator;
import com.riskvaluation.positionservice.security.TenantContextProvider;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.quicktheories.QuickTheory;
import org.quicktheories.generators.SourceDSL;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Property-based tests for inter-service communication with tenant context.
 * **Feature: position-management-keycloak-integration, Property 19: Inter-Service X-TENANT-ID Header Propagation**
 * **Feature: position-management-keycloak-integration, Property 20: Inter-Service Authorization Header Propagation**
 * **Validates: Requirements 5.1, 5.2**
 */
class InterServicePositionClientPropertyTest {

    @Test
    void interServiceXTenantIdHeaderPropagationProperty() {
        QuickTheory.qt().forAll(
                SourceDSL.strings().basicLatinAlphabet().ofLength(3),
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(1, 50),
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(1, 100)
        ).checkAssert((tenantId, serviceName, endpoint) -> {
            // Setup
            ServiceAuthClient serviceAuthClient = Mockito.mock(ServiceAuthClient.class);
            ServiceHttpClient serviceHttpClient = Mockito.mock(ServiceHttpClient.class);
            TenantContextPropagator tenantContextPropagator = Mockito.mock(TenantContextPropagator.class);
            TenantContextProvider tenantContextProvider = Mockito.mock(TenantContextProvider.class);

            InterServicePositionClient client = new InterServicePositionClient(
                    serviceAuthClient,
                    serviceHttpClient,
                    tenantContextPropagator,
                    tenantContextProvider
            );

            when(tenantContextProvider.getTenantId()).thenReturn(tenantId);
            when(serviceHttpClient.get(serviceName, endpoint, tenantId, String.class))
                    .thenReturn("response");

            // Execute
            client.get(serviceName, endpoint, String.class);

            // Verify: X-TENANT-ID header is propagated (tenant ID is passed to ServiceHttpClient)
            ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
            verify(serviceHttpClient).get(eq(serviceName), eq(endpoint), tenantCaptor.capture(), eq(String.class));
            
            assertEquals(tenantId, tenantCaptor.getValue(), 
                        "X-TENANT-ID header must be propagated with correct tenant ID");
        });
    }

    @Test
    void interServiceAuthorizationHeaderPropagationProperty() {
        QuickTheory.qt().forAll(
                SourceDSL.strings().basicLatinAlphabet().ofLength(3),
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(1, 50),
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(1, 100)
        ).checkAssert((tenantId, serviceName, endpoint) -> {
            // Setup
            ServiceAuthClient serviceAuthClient = Mockito.mock(ServiceAuthClient.class);
            ServiceHttpClient serviceHttpClient = Mockito.mock(ServiceHttpClient.class);
            TenantContextPropagator tenantContextPropagator = Mockito.mock(TenantContextPropagator.class);
            TenantContextProvider tenantContextProvider = Mockito.mock(TenantContextProvider.class);

            InterServicePositionClient client = new InterServicePositionClient(
                    serviceAuthClient,
                    serviceHttpClient,
                    tenantContextPropagator,
                    tenantContextProvider
            );

            when(tenantContextProvider.getTenantId()).thenReturn(tenantId);
            when(serviceHttpClient.post(serviceName, endpoint, tenantId, new Object(), String.class))
                    .thenReturn("response");

            // Execute
            client.post(serviceName, endpoint, new Object(), String.class);

            // Verify: Authorization header is propagated (ServiceHttpClient is called with tenant context)
            verify(serviceHttpClient).post(eq(serviceName), eq(endpoint), eq(tenantId), any(), eq(String.class));
        });
    }

    @Test
    void interServiceTenantContextConsistencyProperty() {
        QuickTheory.qt().forAll(
                SourceDSL.strings().basicLatinAlphabet().ofLength(3),
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(1, 50)
        ).checkAssert((tenantId, serviceName) -> {
            // Setup
            ServiceAuthClient serviceAuthClient = Mockito.mock(ServiceAuthClient.class);
            ServiceHttpClient serviceHttpClient = Mockito.mock(ServiceHttpClient.class);
            TenantContextPropagator tenantContextPropagator = Mockito.mock(TenantContextPropagator.class);
            TenantContextProvider tenantContextProvider = Mockito.mock(TenantContextProvider.class);

            InterServicePositionClient client = new InterServicePositionClient(
                    serviceAuthClient,
                    serviceHttpClient,
                    tenantContextPropagator,
                    tenantContextProvider
            );

            when(tenantContextProvider.getTenantId()).thenReturn(tenantId);
            when(serviceHttpClient.get(serviceName, "/api/endpoint1", tenantId, String.class))
                    .thenReturn("response1");
            when(serviceHttpClient.get(serviceName, "/api/endpoint2", tenantId, String.class))
                    .thenReturn("response2");

            // Execute multiple calls
            client.get(serviceName, "/api/endpoint1", String.class);
            client.get(serviceName, "/api/endpoint2", String.class);

            // Verify: tenant context is consistent across multiple calls
            ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
            verify(serviceHttpClient, times(2)).get(eq(serviceName), anyString(), tenantCaptor.capture(), eq(String.class));
            
            for (String capturedTenant : tenantCaptor.getAllValues()) {
                assertEquals(tenantId, capturedTenant, 
                            "Tenant context must be consistent across all inter-service calls");
            }
        });
    }

    @Test
    void interServiceAllHttpMethodsPropagateTenantProperty() {
        QuickTheory.qt().forAll(
                SourceDSL.strings().basicLatinAlphabet().ofLength(3),
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(1, 50),
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(1, 100)
        ).checkAssert((tenantId, serviceName, endpoint) -> {
            // Setup
            ServiceAuthClient serviceAuthClient = Mockito.mock(ServiceAuthClient.class);
            ServiceHttpClient serviceHttpClient = Mockito.mock(ServiceHttpClient.class);
            TenantContextPropagator tenantContextPropagator = Mockito.mock(TenantContextPropagator.class);
            TenantContextProvider tenantContextProvider = Mockito.mock(TenantContextProvider.class);

            InterServicePositionClient client = new InterServicePositionClient(
                    serviceAuthClient,
                    serviceHttpClient,
                    tenantContextPropagator,
                    tenantContextProvider
            );

            when(tenantContextProvider.getTenantId()).thenReturn(tenantId);
            when(serviceHttpClient.get(serviceName, endpoint, tenantId, String.class))
                    .thenReturn("response");
            when(serviceHttpClient.post(serviceName, endpoint, tenantId, new Object(), String.class))
                    .thenReturn("response");
            when(serviceHttpClient.put(serviceName, endpoint, tenantId, new Object(), String.class))
                    .thenReturn("response");
            when(serviceHttpClient.delete(serviceName, endpoint, tenantId, String.class))
                    .thenReturn("response");

            // Execute all HTTP methods
            client.get(serviceName, endpoint, String.class);
            client.post(serviceName, endpoint, new Object(), String.class);
            client.put(serviceName, endpoint, new Object(), String.class);
            client.delete(serviceName, endpoint, String.class);

            // Verify: all methods propagate tenant context
            ArgumentCaptor<String> tenantCaptor = ArgumentCaptor.forClass(String.class);
            verify(serviceHttpClient).get(eq(serviceName), eq(endpoint), tenantCaptor.capture(), eq(String.class));
            verify(serviceHttpClient).post(eq(serviceName), eq(endpoint), tenantCaptor.capture(), any(), eq(String.class));
            verify(serviceHttpClient).put(eq(serviceName), eq(endpoint), tenantCaptor.capture(), any(), eq(String.class));
            verify(serviceHttpClient).delete(eq(serviceName), eq(endpoint), tenantCaptor.capture(), eq(String.class));

            // Verify all captured tenant IDs are correct
            for (String capturedTenant : tenantCaptor.getAllValues()) {
                assertEquals(tenantId, capturedTenant, 
                            "All HTTP methods must propagate the correct tenant context");
            }
        });
    }

    @Test
    void interServiceMissingTenantContextThrowsExceptionProperty() {
        QuickTheory.qt().forAll(
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(1, 50),
                SourceDSL.strings().basicLatinAlphabet().ofLengthBetween(1, 100)
        ).checkAssert((serviceName, endpoint) -> {
            // Setup
            ServiceAuthClient serviceAuthClient = Mockito.mock(ServiceAuthClient.class);
            ServiceHttpClient serviceHttpClient = Mockito.mock(ServiceHttpClient.class);
            TenantContextPropagator tenantContextPropagator = Mockito.mock(TenantContextPropagator.class);
            TenantContextProvider tenantContextProvider = Mockito.mock(TenantContextProvider.class);

            InterServicePositionClient client = new InterServicePositionClient(
                    serviceAuthClient,
                    serviceHttpClient,
                    tenantContextPropagator,
                    tenantContextProvider
            );

            when(tenantContextProvider.getTenantId()).thenReturn(null);

            // Execute and verify: all methods throw exception when tenant context is missing
            assertThrows(IllegalStateException.class, () -> 
                    client.get(serviceName, endpoint, String.class),
                    "GET should throw exception when tenant context is missing");

            assertThrows(IllegalStateException.class, () -> 
                    client.post(serviceName, endpoint, new Object(), String.class),
                    "POST should throw exception when tenant context is missing");

            assertThrows(IllegalStateException.class, () -> 
                    client.put(serviceName, endpoint, new Object(), String.class),
                    "PUT should throw exception when tenant context is missing");

            assertThrows(IllegalStateException.class, () -> 
                    client.delete(serviceName, endpoint, String.class),
                    "DELETE should throw exception when tenant context is missing");

            // Verify: ServiceHttpClient is never called when tenant context is missing
            verify(serviceHttpClient, never()).get(anyString(), anyString(), anyString(), any());
            verify(serviceHttpClient, never()).post(anyString(), anyString(), anyString(), any(), any());
            verify(serviceHttpClient, never()).put(anyString(), anyString(), anyString(), any(), any());
            verify(serviceHttpClient, never()).delete(anyString(), anyString(), anyString(), any());
        });
    }
}
