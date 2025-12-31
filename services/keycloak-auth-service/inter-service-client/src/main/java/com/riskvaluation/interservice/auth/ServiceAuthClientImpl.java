package com.riskvaluation.interservice.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;

import java.util.Base64;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Implementation of ServiceAuthClient for obtaining OAuth2 service tokens.
 * Caches tokens and handles refresh logic.
 * 
 * Validates: Requirements 5.1, 5.2
 */
@Component
public class ServiceAuthClientImpl implements ServiceAuthClient {
    
    private static final Logger logger = LoggerFactory.getLogger(ServiceAuthClientImpl.class);
    
    @Value("${keycloak.server-url:http://localhost:8180}")
    private String keycloakServerUrl;
    
    @Value("${keycloak.realm:risk-valuation}")
    private String realm;
    
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    
    private String cachedToken;
    private long tokenExpirationTime;
    
    public ServiceAuthClientImpl(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }
    
    @Override
    public String getServiceToken(String clientId, String clientSecret) {
        lock.readLock().lock();
        try {
            if (isTokenValid()) {
                logger.debug("Using cached service token for client: {}", clientId);
                return cachedToken;
            }
        } finally {
            lock.readLock().unlock();
        }
        
        return requestNewToken(clientId, clientSecret);
    }
    
    @Override
    public void refreshServiceToken() {
        lock.writeLock().lock();
        try {
            cachedToken = null;
            tokenExpirationTime = 0;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public String getCachedToken() {
        lock.readLock().lock();
        try {
            if (isTokenValid()) {
                return cachedToken;
            }
            return null;
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public boolean isTokenValid() {
        lock.readLock().lock();
        try {
            if (cachedToken == null) {
                return false;
            }
            long currentTime = System.currentTimeMillis();
            // Add 30 second buffer before expiration
            return currentTime < (tokenExpirationTime - 30000);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    private String requestNewToken(String clientId, String clientSecret) {
        try {
            String tokenUrl = String.format("%s/realms/%s/protocol/openid-connect/token", 
                keycloakServerUrl, realm);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("grant_type", "client_credentials");
            body.add("client_id", clientId);
            body.add("client_secret", clientSecret);
            
            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);
            
            ResponseEntity<String> response = restTemplate.postForEntity(tokenUrl, request, String.class);
            
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new ServiceAuthException("Failed to obtain service token: " + response.getStatusCode());
            }
            
            JsonNode jsonNode = objectMapper.readTree(response.getBody());
            String token = jsonNode.get("access_token").asText();
            long expiresIn = jsonNode.get("expires_in").asLong();
            
            lock.writeLock().lock();
            try {
                cachedToken = token;
                tokenExpirationTime = System.currentTimeMillis() + (expiresIn * 1000);
            } finally {
                lock.writeLock().unlock();
            }
            
            logger.info("Successfully obtained service token for client: {}", clientId);
            return token;
            
        } catch (RestClientException e) {
            logger.error("Failed to request service token from Keycloak", e);
            throw new ServiceAuthException("Failed to request service token: " + e.getMessage(), e);
        } catch (Exception e) {
            logger.error("Error processing service token response", e);
            throw new ServiceAuthException("Error processing token response: " + e.getMessage(), e);
        }
    }
    
    /**
     * Extracts expiration time from JWT token claims.
     * Used for validation purposes.
     */
    private long extractExpirationFromToken(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                throw new ServiceAuthException("Invalid token format");
            }
            
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]));
            JsonNode claims = objectMapper.readTree(payload);
            return claims.get("exp").asLong() * 1000;
        } catch (Exception e) {
            logger.error("Failed to extract expiration from token", e);
            throw new ServiceAuthException("Failed to extract token expiration: " + e.getMessage(), e);
        }
    }
}
