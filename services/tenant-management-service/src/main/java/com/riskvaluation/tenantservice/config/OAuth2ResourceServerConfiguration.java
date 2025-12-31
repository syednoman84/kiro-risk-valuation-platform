package com.riskvaluation.tenantservice.config;

import com.riskvaluation.tenantservice.security.JwtAuthenticationConverter;
import com.riskvaluation.tenantservice.security.TenantContextFilter;
import com.riskvaluation.tenantservice.security.RoleBasedAccessControlFilter;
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
 * OAuth2 Resource Server Configuration for Tenant Management Service.
 * 
 * This configuration provides:
 * - JWT token validation against Keycloak's public key
 * - Tenant context extraction and propagation via X-TENANT-ID header
 * - Role-based access control (RBAC) enforcement
 * - Consistent error handling for authentication failures
 * 
 * Requirements Addressed:
 * - Requirement 6.1: Provides OAuth2 resource server configuration
 * - Requirement 6.2: Automatically validates tokens from Keycloak
 * - Requirement 6.3: Automatically extracts and propagates tenant context
 * - Requirement 10.1-10.5: Provides consistent error handling
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class OAuth2ResourceServerConfiguration {

    private final JwtAuthenticationConverter jwtAuthenticationConverter;
    private final TenantContextFilter tenantContextFilter;
    private final RoleBasedAccessControlFilter roleBasedAccessControlFilter;

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String issuerUri;

    /**
     * Configure HTTP security for OAuth2 resource server.
     * 
     * This configuration:
     * - Enables OAuth2 resource server with JWT validation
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
        http
                // Disable CSRF for stateless API
                .csrf(csrf -> csrf.disable())
                
                // Set session management to stateless
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                
                // Configure OAuth2 resource server with JWT validation
                .oauth2ResourceServer(oauth2 -> oauth2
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
                )
                
                // Configure authorization rules
                .authorizeHttpRequests(authz -> authz
                        // Public endpoints - no authentication required
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/api/health/**").permitAll()
                        
                        // All /api endpoints require authentication
                        .requestMatchers("/api/**").authenticated()
                        
                        // All other endpoints require authentication
                        .anyRequest().authenticated()
                )
                
                // Add custom filters for tenant context and RBAC
                // Note: TenantContextFilter must run AFTER BearerTokenAuthenticationFilter
                // so that the JWT is already in the SecurityContext
                .addFilterAfter(tenantContextFilter, org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter.class)
                .addFilterAfter(roleBasedAccessControlFilter, TenantContextFilter.class);

        return http.build();
    }

    /**
     * Configure JWT decoder to validate tokens against Keycloak's public key.
     * 
     * The issuer URI is configured in application.yml:
     * spring.security.oauth2.resourceserver.jwt.issuer-uri
     * 
     * @return JwtDecoder configured for Keycloak
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        try {
            return NimbusJwtDecoder.withIssuerLocation(issuerUri).build();
        } catch (Exception e) {
            throw new IllegalStateException(
                "Failed to initialize JWT decoder. Keycloak may not be available at: " + issuerUri + 
                ". Error: " + e.getMessage(), e);
        }
    }
}
