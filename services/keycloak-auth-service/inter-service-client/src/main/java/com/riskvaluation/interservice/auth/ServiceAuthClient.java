package com.riskvaluation.interservice.auth;

/**
 * Interface for obtaining OAuth2 service tokens from Keycloak.
 * Implements client credentials flow for service-to-service authentication.
 * 
 * Validates: Requirements 5.1, 5.2
 */
public interface ServiceAuthClient {
    
    /**
     * Obtains an OAuth2 access token using client credentials flow.
     * 
     * @param clientId the service client ID
     * @param clientSecret the service client secret
     * @return the access token string
     * @throws ServiceAuthException if token acquisition fails
     */
    String getServiceToken(String clientId, String clientSecret);
    
    /**
     * Refreshes the cached service token.
     * Useful when token is about to expire or has expired.
     * 
     * @throws ServiceAuthException if token refresh fails
     */
    void refreshServiceToken();
    
    /**
     * Gets the currently cached service token without making a new request.
     * Returns null if no token is cached or if cached token is expired.
     * 
     * @return the cached token or null
     */
    String getCachedToken();
    
    /**
     * Checks if the cached token is still valid (not expired).
     * 
     * @return true if token is valid, false otherwise
     */
    boolean isTokenValid();
}
