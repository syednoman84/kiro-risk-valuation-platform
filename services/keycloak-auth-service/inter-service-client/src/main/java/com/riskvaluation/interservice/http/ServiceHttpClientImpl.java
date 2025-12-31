package com.riskvaluation.interservice.http;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.riskvaluation.interservice.auth.ServiceAuthClient;
import com.riskvaluation.interservice.retry.RetryPolicy;
import com.riskvaluation.interservice.tenant.TenantContextPropagator;

import java.util.HashMap;
import java.util.Map;

/**
 * Implementation of ServiceHttpClient with retry logic and exponential backoff.
 * 
 * Validates: Requirements 5.1, 5.3, 5.4, 5.5
 */
@Component
public class ServiceHttpClientImpl implements ServiceHttpClient {
    
    private static final Logger logger = LoggerFactory.getLogger(ServiceHttpClientImpl.class);
    
    @Value("${service.registry:}")
    private String serviceRegistry;
    
    private final RestTemplate restTemplate;
    private final ServiceAuthClient serviceAuthClient;
    private final TenantContextPropagator tenantContextPropagator;
    private final RetryPolicy retryPolicy;
    private final Map<String, ServiceConfig> serviceConfigs;
    
    public ServiceHttpClientImpl(RestTemplate restTemplate, 
                               ServiceAuthClient serviceAuthClient,
                               TenantContextPropagator tenantContextPropagator) {
        this.restTemplate = restTemplate;
        this.serviceAuthClient = serviceAuthClient;
        this.tenantContextPropagator = tenantContextPropagator;
        this.retryPolicy = RetryPolicy.defaultPolicy();
        this.serviceConfigs = new HashMap<>();
    }
    
    @Override
    public <T> T get(String serviceName, String endpoint, String tenantId, Class<T> responseType) {
        return executeWithRetry(serviceName, endpoint, tenantId, null, HttpMethod.GET, responseType);
    }
    
    @Override
    public <T> T post(String serviceName, String endpoint, String tenantId, 
                      Object requestBody, Class<T> responseType) {
        return executeWithRetry(serviceName, endpoint, tenantId, requestBody, HttpMethod.POST, responseType);
    }
    
    @Override
    public <T> T put(String serviceName, String endpoint, String tenantId, 
                     Object requestBody, Class<T> responseType) {
        return executeWithRetry(serviceName, endpoint, tenantId, requestBody, HttpMethod.PUT, responseType);
    }
    
    @Override
    public <T> T delete(String serviceName, String endpoint, String tenantId, Class<T> responseType) {
        return executeWithRetry(serviceName, endpoint, tenantId, null, HttpMethod.DELETE, responseType);
    }
    
    private <T> T executeWithRetry(String serviceName, String endpoint, String tenantId, 
                                   Object requestBody, HttpMethod method, Class<T> responseType) {
        int attemptNumber = 0;
        Exception lastException = null;
        
        while (true) {
            try {
                return executeRequest(serviceName, endpoint, tenantId, requestBody, method, responseType);
            } catch (Exception e) {
                lastException = e;
                
                if (!shouldRetry(e, attemptNumber)) {
                    logger.error("Failed to call service {} after {} attempts", serviceName, attemptNumber + 1, e);
                    throw new ServiceCommunicationException(
                        String.format("Failed to call service %s: %s", serviceName, e.getMessage()),
                        e,
                        attemptNumber
                    );
                }
                
                long delayMs = retryPolicy.calculateDelay(attemptNumber);
                logger.warn("Attempt {} failed for service {}. Retrying in {}ms", 
                    attemptNumber + 1, serviceName, delayMs);
                
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new ServiceCommunicationException("Retry interrupted", ie, attemptNumber);
                }
                
                attemptNumber++;
            }
        }
    }
    
    private <T> T executeRequest(String serviceName, String endpoint, String tenantId, 
                                 Object requestBody, HttpMethod method, Class<T> responseType) {
        String url = buildServiceUrl(serviceName, endpoint);
        HttpHeaders headers = buildHeaders(tenantId);
        HttpEntity<?> entity = new HttpEntity<>(requestBody, headers);
        
        logger.debug("Calling {} {} with tenant {}", method, url, tenantId);
        
        ResponseEntity<T> response = restTemplate.exchange(url, method, entity, responseType);
        
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new ServiceCommunicationException(
                String.format("Service returned status %s", response.getStatusCode())
            );
        }
        
        return response.getBody();
    }
    
    private String buildServiceUrl(String serviceName, String endpoint) {
        ServiceConfig config = getServiceConfig(serviceName);
        String baseUrl = config.getBaseUrl();
        
        if (!endpoint.startsWith("/")) {
            endpoint = "/" + endpoint;
        }
        
        return baseUrl + endpoint;
    }
    
    private HttpHeaders buildHeaders(String tenantId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Type", "application/json");
        
        // Get service token and add to Authorization header
        String token = serviceAuthClient.getCachedToken();
        if (token == null) {
            // This should be handled by the calling service
            logger.warn("No cached service token available");
        } else {
            headers.set("Authorization", "Bearer " + token);
        }
        
        // Propagate tenant context
        if (tenantId != null) {
            tenantContextPropagator.propagateTenantContext(headers, tenantId);
        }
        
        return headers;
    }
    
    private ServiceConfig getServiceConfig(String serviceName) {
        return serviceConfigs.computeIfAbsent(serviceName, name -> {
            // In a real implementation, this would look up service configuration
            // from a service registry or configuration file
            String baseUrl = System.getenv("SERVICE_" + name.toUpperCase() + "_URL");
            if (baseUrl == null) {
                baseUrl = "http://" + name + ":8080";
            }
            return new ServiceConfig(name, baseUrl);
        });
    }
    
    private boolean shouldRetry(Exception e, int attemptNumber) {
        // Don't retry if max retries exceeded
        if (!retryPolicy.shouldRetry(attemptNumber)) {
            return false;
        }
        
        // Retry on network errors
        if (e instanceof ResourceAccessException) {
            return true;
        }
        
        // Retry on 5xx errors
        if (e instanceof HttpClientErrorException) {
            HttpClientErrorException httpException = (HttpClientErrorException) e;
            return httpException.getStatusCode().is5xxServerError();
        }
        
        // Don't retry on other exceptions
        return false;
    }
    
    /**
     * Internal class to hold service configuration.
     */
    private static class ServiceConfig {
        private final String name;
        private final String baseUrl;
        
        ServiceConfig(String name, String baseUrl) {
            this.name = name;
            this.baseUrl = baseUrl;
        }
        
        String getBaseUrl() {
            return baseUrl;
        }
    }
}
