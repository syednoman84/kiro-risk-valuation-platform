package com.riskvaluation.tenantservice.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * JWT Authentication Converter for extracting claims from Keycloak tokens.
 * 
 * This converter:
 * - Extracts roles from JWT token claims
 * - Converts roles to Spring Security GrantedAuthority objects
 * - Preserves tenant ID and other custom claims for later use
 * - Handles both user tokens and service account tokens
 * 
 * Token Claims Expected:
 * - "roles": Array of role names (e.g., ["admin", "analyst"])
 * - "tenant_id": Tenant identifier (3-letter string)
 * - "service_name": Service name (for service account tokens)
 * 
 * Requirements Addressed:
 * - Requirement 6.2: Automatically validates tokens from Keycloak
 * - Requirement 6.3: Extracts tenant context from token claims
 */
@Slf4j
@Component
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final String ROLES_CLAIM = "roles";
    private static final String TENANT_ID_CLAIM = "tenant_id";
    private static final String SERVICE_NAME_CLAIM = "service_name";
    private static final String ROLE_PREFIX = "ROLE_";

    private final JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter;

    public JwtAuthenticationConverter() {
        this.jwtGrantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
    }

    /**
     * Convert JWT token to JwtAuthenticationToken with extracted claims and authorities.
     * 
     * @param jwt The JWT token
     * @return JwtAuthenticationToken with authorities and claims
     */
    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        
        String principalName = jwt.getClaimAsString("preferred_username");
        if (principalName == null) {
            principalName = jwt.getClaimAsString("sub");
        }

        JwtAuthenticationToken token = new JwtAuthenticationToken(jwt, authorities, principalName);
        
        // Log token details for debugging
        logTokenDetails(jwt, authorities);
        
        return token;
    }

    /**
     * Extract authorities (roles) from JWT token claims.
     * 
     * Looks for roles in:
     * 1. "realm_access.roles" (Keycloak realm roles)
     * 2. "roles" claim (custom roles)
     * 
     * Converts them to GrantedAuthority objects with ROLE_ prefix for Spring Security compatibility.
     * 
     * @param jwt The JWT token
     * @return Collection of GrantedAuthority objects
     */
    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        try {
            // First try to extract roles from Keycloak's realm_access.roles
            List<String> roles = new java.util.ArrayList<>();
            
            try {
                java.util.Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
                if (realmAccess != null && realmAccess.containsKey("roles")) {
                    Object rolesObj = realmAccess.get("roles");
                    if (rolesObj instanceof List) {
                        roles.addAll((List<String>) rolesObj);
                    }
                }
            } catch (Exception e) {
                log.debug("No realm_access.roles found in token");
            }
            
            // If no realm roles, try custom "roles" claim
            if (roles.isEmpty()) {
                try {
                    List<String> customRoles = jwt.getClaimAsStringList(ROLES_CLAIM);
                    if (customRoles != null && !customRoles.isEmpty()) {
                        roles.addAll(customRoles);
                    }
                } catch (Exception e) {
                    log.debug("No custom roles claim found in token");
                }
            }
            
            if (!roles.isEmpty()) {
                log.debug("Extracted roles from token: {}", roles);
                return roles.stream()
                        .map(role -> new SimpleGrantedAuthority(ROLE_PREFIX + role.toUpperCase()))
                        .collect(Collectors.toList());
            }
            
            log.debug("No roles found in token claims");
            return Collections.emptyList();
        } catch (Exception e) {
            log.warn("Error extracting roles from JWT token: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Log token details for debugging and audit purposes.
     * 
     * @param jwt The JWT token
     * @param authorities Extracted authorities
     */
    private void logTokenDetails(Jwt jwt, Collection<GrantedAuthority> authorities) {
        try {
            String subject = jwt.getClaimAsString("sub");
            String username = jwt.getClaimAsString("preferred_username");
            String tenantId = jwt.getClaimAsString(TENANT_ID_CLAIM);
            String serviceName = jwt.getClaimAsString(SERVICE_NAME_CLAIM);
            
            if (serviceName != null) {
                log.debug("Service token validated - Service: {}, Tenant: {}, Authorities: {}",
                        serviceName, tenantId, authorities);
            } else {
                log.debug("User token validated - User: {}, Tenant: {}, Authorities: {}",
                        username != null ? username : subject, tenantId, authorities);
            }
        } catch (Exception e) {
            log.debug("Error logging token details: {}", e.getMessage());
        }
    }

    /**
     * Extract tenant ID from JWT token claims.
     * 
     * @param jwt The JWT token
     * @return Tenant ID or null if not found
     */
    public String extractTenantId(Jwt jwt) {
        try {
            return jwt.getClaimAsString(TENANT_ID_CLAIM);
        } catch (Exception e) {
            log.warn("Error extracting tenant ID from JWT token: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Extract service name from JWT token claims (for service account tokens).
     * 
     * @param jwt The JWT token
     * @return Service name or null if not found
     */
    public String extractServiceName(Jwt jwt) {
        try {
            return jwt.getClaimAsString(SERVICE_NAME_CLAIM);
        } catch (Exception e) {
            log.warn("Error extracting service name from JWT token: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Check if token is a service account token.
     * 
     * @param jwt The JWT token
     * @return true if token contains service_name claim, false otherwise
     */
    public boolean isServiceAccountToken(Jwt jwt) {
        return extractServiceName(jwt) != null;
    }
}
