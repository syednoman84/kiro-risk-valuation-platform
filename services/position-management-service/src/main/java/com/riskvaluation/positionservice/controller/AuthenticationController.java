package com.riskvaluation.positionservice.controller;

import com.riskvaluation.positionservice.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Authentication Controller for JWT token generation.
 * 
 * Provides endpoints for users to obtain JWT tokens for API access.
 * 
 * Tenant management has been moved to the dedicated Tenant Management Service.
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthenticationController {

    private final JwtTokenProvider jwtTokenProvider;

    /**
     * Generate a JWT token for a user.
     * 
     * In a real application, this would validate credentials against a user database.
     * For now, it accepts any user ID, username, and tenant ID.
     * 
     * Note: Tenant validation is performed by the TenantContextValidationFilter
     * on subsequent API requests.
     * 
     * @param request Request containing userId, username, and tenantId
     * @return JWT token
     */
    @PostMapping("/token")
    public ResponseEntity<?> generateToken(@RequestBody TokenRequest request) {
        log.info("Token generation request for user: {} in tenant: {}", request.getUserId(), request.getTenantId());

        // Validate input
        if (request.getUserId() == null || request.getUserId().trim().isEmpty()) {
            log.warn("Token request received with empty userId");
            return ResponseEntity.badRequest().body(Map.of(
                    "errorCode", "INVALID_INPUT",
                    "message", "User ID cannot be empty"
            ));
        }

        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            log.warn("Token request received with empty username");
            return ResponseEntity.badRequest().body(Map.of(
                    "errorCode", "INVALID_INPUT",
                    "message", "Username cannot be empty"
            ));
        }

        if (request.getTenantId() == null || request.getTenantId().trim().isEmpty()) {
            log.warn("Token request received with empty tenantId");
            return ResponseEntity.badRequest().body(Map.of(
                    "errorCode", "INVALID_INPUT",
                    "message", "Tenant ID cannot be empty"
            ));
        }

        // Validate tenant ID format (3-letter string)
        if (!isValidTenantId(request.getTenantId())) {
            log.warn("Token request received with invalid tenantId format: {}", request.getTenantId());
            return ResponseEntity.badRequest().body(Map.of(
                    "errorCode", "INVALID_TENANT_ID",
                    "message", "Tenant ID must be exactly 3 letters (e.g., ABC, XYZ)"
            ));
        }

        try {
            String token = jwtTokenProvider.generateToken(
                    request.getUserId(),
                    request.getUsername(),
                    request.getTenantId()
            );

            log.info("JWT token generated successfully for user: {} in tenant: {}", 
                    request.getUserId(), request.getTenantId());

            return ResponseEntity.ok(Map.of(
                    "token", token,
                    "userId", request.getUserId(),
                    "username", request.getUsername(),
                    "tenantId", request.getTenantId()
            ));
        } catch (Exception e) {
            log.error("Error generating JWT token: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of(
                    "errorCode", "TOKEN_GENERATION_FAILED",
                    "message", "Failed to generate JWT token"
            ));
        }
    }



    /**
     * Validate tenant ID format.
     * 
     * Tenant ID must be exactly 3 letters (uppercase or lowercase).
     * 
     * @param tenantId The tenant ID to validate
     * @return true if valid, false otherwise
     */
    private boolean isValidTenantId(String tenantId) {
        if (tenantId == null || tenantId.isEmpty()) {
            return false;
        }
        // Must be exactly 3 letters (uppercase or lowercase)
        return tenantId.matches("^[a-zA-Z]{3}$");
    }

    /**
     * Request body for token generation.
     */
    public static class TokenRequest {
        private String userId;
        private String username;
        private String tenantId;

        public TokenRequest() {}

        public TokenRequest(String userId, String username, String tenantId) {
            this.userId = userId;
            this.username = username;
            this.tenantId = tenantId;
        }

        public String getUserId() {
            return userId;
        }

        public void setUserId(String userId) {
            this.userId = userId;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getTenantId() {
            return tenantId;
        }

        public void setTenantId(String tenantId) {
            this.tenantId = tenantId;
        }
    }

}
