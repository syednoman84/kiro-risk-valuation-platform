package com.riskvaluation.positionservice.config;

import com.riskvaluation.positionservice.security.JwtAuthenticationConverter;
import com.riskvaluation.positionservice.security.TenantContextFilter;
import com.riskvaluation.positionservice.security.TenantContextValidationFilter;
import com.riskvaluation.positionservice.security.RoleBasedAccessControlFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;

/**
 * OAuth2 Resource Server Configuration Template
 * 
 * This configuration template provides a reusable pattern for setting up OAuth2 resource server
 * authentication with Keycloak. It includes:
 * - JWT token validation against Keycloak's public key
 * - Tenant context extraction and propagation via X-TENANT-ID header
 * - Role-based access control (RBAC) enforcement
 * - Consistent error handling for authentication failures
 * 
 * To use this template in a new microservice:
 * 1. Copy this class to your service's config package
 * 2. Update the package name to match your service
 * 3. Configure the Keycloak issuer URI in application.yml:
 *    spring:
 *      security:
 *        oauth2:
 *          resourceserver:
 *            jwt:
 *              issuer-uri: http://localhost:8180/realms/risk-valuation
 * 4. Ensure JwtAuthenticationConverter, TenantContextFilter, and RoleBasedAccessControlFilter
 *    are available in your classpath
 * 5. Add @EnableWebSecurity and @EnableMethodSecurity annotations to enable security
 * 
 * Requirements Addressed:
 * - Requirement 6.1: Provides standard Spring Security OAuth2 resource server configuration template
 * - Requirement 6.2: Automatically validates tokens from Keycloak
 * - Requirement 6.3: Automatically extracts and propagates tenant context via X-TENANT-ID header
 * - Requirement 6.4: Provides consistent error handling for authentication failures across all services
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class OAuth2ResourceServerConfiguration {

    private final JwtAuthenticationConverter jwtAuthenticationConverter;
    private final TenantContextFilter tenantContextFilter;
    private final TenantContextValidationFilter tenantContextValidationFilter;
    private final RoleBasedAccessControlFilter roleBasedAccessControlFilter;

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String issuerUri;
    
    private JwtDecoder cachedJwtDecoder;
    private boolean jwtDecoderInitialized = false;

    /**
     * Configure HTTP security for OAuth2 resource server.
     * 
     * This configuration:
     * - Enables OAuth2 resource server with JWT validation (if available)
     * - Sets up stateless session management
     * - Configures tenant context extraction via custom filter
     * - Enforces role-based access control
     * - Provides consistent error handling
     * 
     * @param http HttpSecurity object
     * @return SecurityFilterChain
     * @throws Exception if configuration fails
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        JwtDecoder decoder = getJwtDecoder();
        
        http
                .securityMatcher("/api/**")
                
                // Disable CSRF for stateless API
                .csrf(csrf -> csrf.disable())
                
                // Set session management to stateless
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        
        // Only configure OAuth2 if JWT decoder is available
        if (decoder != null) {
            http.oauth2ResourceServer(oauth2 -> oauth2
                    .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                    .authenticationEntryPoint((request, response, authException) -> {
                        response.setStatus(401);
                        response.setContentType("application/json");
                        response.getWriter().write(
                                "{\"error\": \"Unauthorized\", \"message\": \"Invalid or missing OAuth2 token\"}"
                        );
                    })
                    .accessDeniedHandler((request, response, accessDeniedException) -> {
                        response.setStatus(403);
                        response.setContentType("application/json");
                        response.getWriter().write(
                                "{\"error\": \"Forbidden\", \"message\": \"Insufficient permissions\"}"
                        );
                    })
            );
        } else {
            System.out.println("JWT decoder is not available - OAuth2 validation will be skipped (development mode)");
        }
        
        // Configure authorization rules
        http.authorizeHttpRequests(authz -> authz
                // Public endpoints - no authentication required
                .requestMatchers("/api/health/**").permitAll()
                .requestMatchers("/api/actuator/**").permitAll()
                
                // All other /api endpoints require authentication (if JWT is available)
                .anyRequest().authenticated()
        )
        
        // Add custom filters for tenant context and RBAC
        .addFilterAfter(tenantContextFilter, UsernamePasswordAuthenticationFilter.class)
        .addFilterAfter(tenantContextValidationFilter, TenantContextFilter.class)
        .addFilterAfter(roleBasedAccessControlFilter, TenantContextValidationFilter.class);

        return http.build();
    }

    /**
     * Get or initialize JWT decoder with retry logic.
     * Returns null if Keycloak is not available (suitable for local development).
     * 
     * @return JwtDecoder or null if unavailable
     */
    private JwtDecoder getJwtDecoder() {
        if (jwtDecoderInitialized) {
            return cachedJwtDecoder;
        }
        
        jwtDecoderInitialized = true;
        cachedJwtDecoder = initializeJwtDecoder();
        return cachedJwtDecoder;
    }

    /**
     * Initialize JWT decoder with retry logic.
     * 
     * @return JwtDecoder or null if unavailable after retries
     */
    private JwtDecoder initializeJwtDecoder() {
        int maxRetries = 5;
        int retryDelayMs = 2000;
        
        for (int attempt = 0; attempt < maxRetries; attempt++) {
            try {
                return NimbusJwtDecoder.withIssuerLocation(issuerUri).build();
            } catch (Exception e) {
                if (attempt < maxRetries - 1) {
                    System.out.println("Failed to initialize JWT decoder (attempt " + (attempt + 1) + "/" + maxRetries + "), retrying in " + retryDelayMs + "ms...");
                    try {
                        Thread.sleep(retryDelayMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        System.err.println("JWT decoder initialization interrupted");
                        return null;
                    }
                } else {
                    System.out.println("Failed to initialize JWT decoder after " + maxRetries + " attempts.");
                    System.out.println("Keycloak may not be available. Continuing without JWT validation (development mode only).");
                    return null;
                }
            }
        }
        
        return null;
    }
}
