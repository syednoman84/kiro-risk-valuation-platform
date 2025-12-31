package com.riskvaluation.positionservice.service;

import com.riskvaluation.interservice.auth.ServiceAuthClient;
import com.riskvaluation.interservice.http.ServiceHttpClient;
import com.riskvaluation.interservice.tenant.TenantContextPropagator;
import com.riskvaluation.positionservice.security.TenantContextProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Client for making inter-service calls with tenant context propagation.
 * 
 * Handles:
 * - Service token acquisition using client credentials flow
 * - X-TENANT-ID header propagation in inter-service calls
 * - Retry logic with exponential backoff (delegated to ServiceHttpClient)
 * 
 * Validates: Requirements 5.1, 5.2, 5.3, 5.4, 11.1, 11.2, 11.3, 11.4
 */
@Slf4j
@Component
public class InterServicePositionClient {

    private final ServiceAuthClient serviceAuthClient;
    private final ServiceHttpClient serviceHttpClient;
    private final TenantContextPropagator tenantContextPropagator;
    private final TenantContextProvider tenantContextProvider;

    @Value("${inter-service.client-id:position-service}")
    private String clientId;

    @Value("${inter-service.client-secret:}")
    private String clientSecret;

    @Autowired
    public InterServicePositionClient(
            ServiceAuthClient serviceAuthClient,
            ServiceHttpClient serviceHttpClient,
            TenantContextPropagator tenantContextPropagator,
            TenantContextProvider tenantContextProvider) {
        this.serviceAuthClient = serviceAuthClient;
        this.serviceHttpClient = serviceHttpClient;
        this.tenantContextPropagator = tenantContextPropagator;
        this.tenantContextProvider = tenantContextProvider;
    }

    /**
     * Makes a GET request to another service with tenant context.
     * 
     * Automatically includes:
     * - OAuth2 token via Authorization header (obtained using client credentials flow)
     * - X-TENANT-ID header for tenant context propagation
     * - Retry logic with exponential backoff
     * 
     * @param serviceName the name of the target service
     * @param endpoint the API endpoint path
     * @param responseType the expected response type
     * @param <T> the response type
     * @return the response object
     * @throws IllegalStateException if tenant context is not set
     * @throws RuntimeException if the call fails after retries
     */
    public <T> T get(String serviceName, String endpoint, Class<T> responseType) {
        String tenantId = getTenantIdOrThrow();
        log.debug("Making GET request to {} service, endpoint: {}, tenant: {}", 
                  serviceName, endpoint, tenantId);
        return serviceHttpClient.get(serviceName, endpoint, tenantId, responseType);
    }

    /**
     * Makes a POST request to another service with tenant context.
     * 
     * Automatically includes:
     * - OAuth2 token via Authorization header (obtained using client credentials flow)
     * - X-TENANT-ID header for tenant context propagation
     * - Retry logic with exponential backoff
     * 
     * @param serviceName the name of the target service
     * @param endpoint the API endpoint path
     * @param requestBody the request payload
     * @param responseType the expected response type
     * @param <T> the response type
     * @return the response object
     * @throws IllegalStateException if tenant context is not set
     * @throws RuntimeException if the call fails after retries
     */
    public <T> T post(String serviceName, String endpoint, Object requestBody, Class<T> responseType) {
        String tenantId = getTenantIdOrThrow();
        log.debug("Making POST request to {} service, endpoint: {}, tenant: {}", 
                  serviceName, endpoint, tenantId);
        return serviceHttpClient.post(serviceName, endpoint, tenantId, requestBody, responseType);
    }

    /**
     * Makes a PUT request to another service with tenant context.
     * 
     * Automatically includes:
     * - OAuth2 token via Authorization header (obtained using client credentials flow)
     * - X-TENANT-ID header for tenant context propagation
     * - Retry logic with exponential backoff
     * 
     * @param serviceName the name of the target service
     * @param endpoint the API endpoint path
     * @param requestBody the request payload
     * @param responseType the expected response type
     * @param <T> the response type
     * @return the response object
     * @throws IllegalStateException if tenant context is not set
     * @throws RuntimeException if the call fails after retries
     */
    public <T> T put(String serviceName, String endpoint, Object requestBody, Class<T> responseType) {
        String tenantId = getTenantIdOrThrow();
        log.debug("Making PUT request to {} service, endpoint: {}, tenant: {}", 
                  serviceName, endpoint, tenantId);
        return serviceHttpClient.put(serviceName, endpoint, tenantId, requestBody, responseType);
    }

    /**
     * Makes a DELETE request to another service with tenant context.
     * 
     * Automatically includes:
     * - OAuth2 token via Authorization header (obtained using client credentials flow)
     * - X-TENANT-ID header for tenant context propagation
     * - Retry logic with exponential backoff
     * 
     * @param serviceName the name of the target service
     * @param endpoint the API endpoint path
     * @param responseType the expected response type
     * @param <T> the response type
     * @return the response object
     * @throws IllegalStateException if tenant context is not set
     * @throws RuntimeException if the call fails after retries
     */
    public <T> T delete(String serviceName, String endpoint, Class<T> responseType) {
        String tenantId = getTenantIdOrThrow();
        log.debug("Making DELETE request to {} service, endpoint: {}, tenant: {}", 
                  serviceName, endpoint, tenantId);
        return serviceHttpClient.delete(serviceName, endpoint, tenantId, responseType);
    }

    /**
     * Gets the current tenant ID from context or throws an exception.
     * 
     * @return the tenant ID
     * @throws IllegalStateException if tenant context is not set
     */
    private String getTenantIdOrThrow() {
        String tenantId = tenantContextProvider.getTenantId();
        if (tenantId == null) {
            log.error("Tenant context is not set for inter-service call");
            throw new IllegalStateException("Tenant context is required for inter-service calls");
        }
        return tenantId;
    }
}
