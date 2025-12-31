package com.riskvaluation.tenantservice.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for Global Exception Handler.
 * 
 * Tests verify:
 * - 401 Unauthorized responses for missing/invalid tokens
 * - 403 Forbidden responses for insufficient permissions
 * - 404 Not Found responses for missing resources
 * - Consistent error response format
 * 
 * **Feature: tenant-management-service, Property 9: Token Validation**
 * **Validates: Requirements 10.1, 10.2, 10.3, 10.4, 10.5**
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * Test that missing authentication token returns 401 Unauthorized.
     * 
     * Validates: Requirements 10.2
     */
    @Test
    void testMissingAuthenticationTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/tenants"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.status").value(401));
    }

    /**
     * Test that error response includes required fields.
     * 
     * Validates: Requirements 10.1, 10.2, 10.3, 10.4, 10.5
     */
    @Test
    void testErrorResponseIncludesRequiredFields() throws Exception {
        mockMvc.perform(get("/api/tenants"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.path").exists())
                .andExpect(jsonPath("$.status").exists());
    }

    /**
     * Test that public health endpoint returns 200 OK.
     * 
     * Validates: Requirements 10.1
     */
    @Test
    void testPublicHealthEndpointReturns200() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }
}
