package com.riskvaluation.tenantservice.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for JWT Authentication Converter.
 * 
 * Tests verify:
 * - Roles are correctly extracted from JWT claims
 * - Tenant ID is correctly extracted from JWT claims
 * - Service account tokens are correctly identified
 * - Authorities are properly formatted with ROLE_ prefix
 * 
 * **Feature: tenant-management-service, Property 9: Token Validation**
 * **Validates: Requirements 6.1, 6.2**
 */
class JwtAuthenticationConverterTest {

    private JwtAuthenticationConverter converter;

    @BeforeEach
    void setUp() {
        converter = new JwtAuthenticationConverter();
    }

    /**
     * Test that roles are correctly extracted from JWT token.
     * 
     * Validates: Requirements 6.2
     */
    @Test
    void testExtractRolesFromToken() {
        // Create JWT with roles claim
        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", Arrays.asList("admin", "analyst"));
        claims.put("preferred_username", "testuser");
        claims.put("sub", "user-123");

        Jwt jwt = createJwt(claims);
        AbstractAuthenticationToken token = converter.convert(jwt);

        assertThat(token).isInstanceOf(JwtAuthenticationToken.class);
        Collection<GrantedAuthority> authorities = token.getAuthorities();
        assertThat(authorities).hasSize(2);
        assertThat(authorities).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_ANALYST");
    }

    /**
     * Test that tenant ID is correctly extracted from JWT token.
     * 
     * Validates: Requirements 6.3
     */
    @Test
    void testExtractTenantIdFromToken() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("tenant_id", "ABC");
        claims.put("roles", Arrays.asList("admin"));
        claims.put("sub", "user-123");

        Jwt jwt = createJwt(claims);
        String tenantId = converter.extractTenantId(jwt);

        assertThat(tenantId).isEqualTo("ABC");
    }

    /**
     * Test that service account tokens are correctly identified.
     * 
     * Validates: Requirements 7.1
     */
    @Test
    void testIdentifyServiceAccountToken() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("service_name", "position-service");
        claims.put("tenant_id", "ABC");
        claims.put("roles", Arrays.asList("service"));
        claims.put("sub", "service-123");

        Jwt jwt = createJwt(claims);
        boolean isServiceAccount = converter.isServiceAccountToken(jwt);

        assertThat(isServiceAccount).isTrue();
    }

    /**
     * Test that user tokens are correctly identified (not service accounts).
     * 
     * Validates: Requirements 6.2
     */
    @Test
    void testIdentifyUserToken() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("preferred_username", "testuser");
        claims.put("tenant_id", "ABC");
        claims.put("roles", Arrays.asList("admin"));
        claims.put("sub", "user-123");

        Jwt jwt = createJwt(claims);
        boolean isServiceAccount = converter.isServiceAccountToken(jwt);

        assertThat(isServiceAccount).isFalse();
    }

    /**
     * Test that empty roles list results in no authorities.
     * 
     * Validates: Requirements 6.2
     */
    @Test
    void testEmptyRolesList() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", Arrays.asList());
        claims.put("sub", "user-123");

        Jwt jwt = createJwt(claims);
        AbstractAuthenticationToken token = converter.convert(jwt);

        assertThat(token.getAuthorities()).isEmpty();
    }

    /**
     * Test that missing roles claim results in no authorities.
     * 
     * Validates: Requirements 6.2
     */
    @Test
    void testMissingRolesClaim() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("sub", "user-123");

        Jwt jwt = createJwt(claims);
        AbstractAuthenticationToken token = converter.convert(jwt);

        assertThat(token.getAuthorities()).isEmpty();
    }

    /**
     * Helper method to create a JWT token with given claims.
     */
    private Jwt createJwt(Map<String, Object> claims) {
        return new Jwt(
                "token-value",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "HS256"),
                claims
        );
    }
}
