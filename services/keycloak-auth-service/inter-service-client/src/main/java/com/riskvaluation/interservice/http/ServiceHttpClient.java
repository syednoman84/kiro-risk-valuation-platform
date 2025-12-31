package com.riskvaluation.interservice.http;

/**
 * Interface for making authenticated inter-service HTTP calls.
 * Automatically includes OAuth2 tokens and tenant context headers.
 * 
 * Validates: Requirements 5.1, 5.3, 5.4, 5.5
 */
public interface ServiceHttpClient {
    
    /**
     * Makes a GET request to another service.
     * 
     * @param serviceName the name of the target service
     * @param endpoint the API endpoint path
     * @param tenantId the tenant ID for context propagation
     * @param responseType the expected response type
     * @param <T> the response type
     * @return the response object
     * @throws ServiceCommunicationException if the call fails
     */
    <T> T get(String serviceName, String endpoint, String tenantId, Class<T> responseType);
    
    /**
     * Makes a POST request to another service.
     * 
     * @param serviceName the name of the target service
     * @param endpoint the API endpoint path
     * @param tenantId the tenant ID for context propagation
     * @param requestBody the request payload
     * @param responseType the expected response type
     * @param <T> the response type
     * @return the response object
     * @throws ServiceCommunicationException if the call fails
     */
    <T> T post(String serviceName, String endpoint, String tenantId, 
               Object requestBody, Class<T> responseType);
    
    /**
     * Makes a PUT request to another service.
     * 
     * @param serviceName the name of the target service
     * @param endpoint the API endpoint path
     * @param tenantId the tenant ID for context propagation
     * @param requestBody the request payload
     * @param responseType the expected response type
     * @param <T> the response type
     * @return the response object
     * @throws ServiceCommunicationException if the call fails
     */
    <T> T put(String serviceName, String endpoint, String tenantId, 
              Object requestBody, Class<T> responseType);
    
    /**
     * Makes a DELETE request to another service.
     * 
     * @param serviceName the name of the target service
     * @param endpoint the API endpoint path
     * @param tenantId the tenant ID for context propagation
     * @param responseType the expected response type
     * @param <T> the response type
     * @return the response object
     * @throws ServiceCommunicationException if the call fails
     */
    <T> T delete(String serviceName, String endpoint, String tenantId, Class<T> responseType);
}
