package com.riskvaluation.positionservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * JWT Token Provider for generating and validating JWT tokens.
 * 
 * Handles token creation, validation, and claim extraction.
 */
@Slf4j
@Component
public class JwtTokenProvider {

    @Value("${jwt.secret:your-secret-key-change-this-in-production-with-at-least-256-bits}")
    private String jwtSecret;

    @Value("${jwt.expiration:86400000}")  // 24 hours in milliseconds
    private long jwtExpirationMs;

    /**
     * Generate a JWT token for a user.
     * 
     * @param userId The user ID
     * @param username The username
     * @param tenantId The tenant ID (3-letter string)
     * @return JWT token string
     */
    public String generateToken(String userId, String username, String tenantId) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
        
        return Jwts.builder()
                .subject(userId)
                .claim("username", username)
                .claim("tenantId", tenantId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
                .signWith(key, SignatureAlgorithm.HS512)
                .compact();
    }

    /**
     * Validate a JWT token.
     * 
     * @param token The JWT token
     * @return true if token is valid, false otherwise
     */
    public boolean validateToken(String token) {
        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
            Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            log.warn("JWT token validation failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Extract user ID from JWT token.
     * 
     * @param token The JWT token
     * @return User ID
     */
    public String extractUserId(String token) {
        return extractClaims(token).getSubject();
    }

    /**
     * Extract username from JWT token.
     * 
     * @param token The JWT token
     * @return Username
     */
    public String extractUsername(String token) {
        return (String) extractClaims(token).get("username");
    }

    /**
     * Extract tenant ID from JWT token.
     * 
     * @param token The JWT token
     * @return Tenant ID (3-letter string)
     */
    public String extractTenantId(String token) {
        return (String) extractClaims(token).get("tenantId");
    }

    /**
     * Extract all claims from JWT token.
     * 
     * @param token The JWT token
     * @return Claims object
     */
    private Claims extractClaims(String token) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
