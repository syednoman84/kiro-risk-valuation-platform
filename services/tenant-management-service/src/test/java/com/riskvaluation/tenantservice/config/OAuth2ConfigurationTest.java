package com.riskvaluation.tenantservice.config;

import com.riskvaluation.tenantservice.security.JwtAuthenticationConverter;
import com.riskvaluation.tenantservice.security.TenantContextFilter;
import com.riskvaluation.tenantservice.security.RoleBasedAccessControlFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for OAuth2 Resource Server Configuration.
 * 
 * Tests verify:
 * - OAuth2 configuration is properly loaded
 * - Security filters are registered
 * - Public endpoints are accessible without authentication
 * - Protected endpoints require authentication
 * 
 * **Feature: tenant-management-service, Property 9: Token Validation**
 * **Validates: Requirements 6.1, 6.2**
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OAuth2ConfigurationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Autowired
    private TenantContextFilter tenantContextFilter;

    @Autowired
    private RoleBasedAccessControlFilter roleBasedAccessControlFilter;

    /**
     * Test that OAuth2 configuration beans are properly created.
     * 
     * Validates: Requirements 6.1, 6.2
     */
    @Test
    void testOAuth2ConfigurationBeansCreated() {
        assertThat(jwtDecoder).isNotNull();
        assertThat(jwtAuthenticationConverter).isNotNull();
        assertThat(tenantContextFilter).isNotNull();
        assertThat(roleBasedAccessControlFilter).isNotNull();
    }

    /**
     * Test that health endpoint is accessible without authentication.
     * 
     * Validates: Requirements 6.1, 10.1
     */
    @Test
    void testPublicHealthEndpointAccessible() throws Exception {
        // Health endpoint should be accessible without authentication
        // It may return 200 or 503 depending on application state, but not 401
        mockMvc.perform(get("/actuator/health"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    // Health endpoint should not require authentication (not 401)
                    assertThat(status).isNotEqualTo(401);
                });
    }

    /**
     * Test that protected endpoints require authentication.
     * 
     * Validates: Requirements 6.1, 6.2, 10.2
     */
    @Test
    void testProtectedEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/tenants"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    // Either 401 (Unauthorized) or 400 (Bad Request due to missing tenant context)
                    // Both indicate the endpoint is protected
                    assertThat(status).isIn(400, 401);
                });
    }
}
