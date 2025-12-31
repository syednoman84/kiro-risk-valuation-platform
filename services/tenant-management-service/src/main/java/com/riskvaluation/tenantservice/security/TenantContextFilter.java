package com.riskvaluation.tenantservice.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Tenant Context Filter for X-TENANT-ID header handling.
 * 
 * This filter:
 * - Extracts tenant ID from OAuth2 token claims
 * - Validates tenant ID format (3-letter string)
 * - Sets X-TENANT-ID header for downstream processing
 * - Validates tenant ID consistency between token and header
 * - Stores tenant context in thread-local storage for application use
 * 
 * Tenant ID Format: Exactly 3 uppercase letters (e.g., "ABC", "XYZ")
 * 
 * Requirements Addressed:
 * - Requirement 6.1: Extracts tenant ID from OAuth2 token claims
 * - Requirement 6.2: Validates tenant ID format (3-letter string)
 * - Requirement 6.3: Adds X-TENANT-ID header to request for downstream processing
 * - Requirement 10.1-10.5: Rejects requests lacking valid tenant context with 400 Bad Request
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantContextFilter extends OncePerRequestFilter {

    private final TenantContextProvider tenantContextProvider;
    private final JwtAuthenticationConverter jwtAuthenticationConverter;

    private static final String X_TENANT_ID_HEADER = "X-TENANT-ID";
    private static final String TENANT_ID_CLAIM = "tenant_id";
    private static final Pattern TENANT_ID_PATTERN = Pattern.compile("^[A-Z]{3}$");
    private static final int TENANT_ID_LENGTH = 3;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        String requestPath = request.getRequestURI();
        
        // Skip tenant context extraction for public endpoints
        if (isPublicEndpoint(requestPath)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // Check if this is a service account (client credentials flow)
            boolean isServiceAccount = isServiceAccount(request);
            
            if (isServiceAccount) {
                log.debug("Service account request detected - skipping tenant context validation");
                filterChain.doFilter(request, response);
                return;
            }

            // Extract tenant ID from OAuth2 token (for user tokens)
            String tenantId = extractTenantIdFromToken();
            
            if (tenantId == null) {
                log.warn("Request to {} lacks tenant context in token", requestPath);
                response.setStatus(400);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"error\": \"Bad Request\", \"message\": \"Tenant context required\"}"
                );
                return;
            }

            // Validate tenant ID format
            if (!isValidTenantIdFormat(tenantId)) {
                log.warn("Invalid tenant ID format: {}. Expected 3-letter string.", tenantId);
                response.setStatus(400);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"error\": \"Bad Request\", \"message\": \"Invalid tenant ID format\"}"
                );
                return;
            }

            // Check for tenant ID mismatch between header and token
            String headerTenantId = request.getHeader(X_TENANT_ID_HEADER);
            if (headerTenantId != null && !headerTenantId.equals(tenantId)) {
                log.warn("Tenant ID mismatch - Header: {}, Token: {}", headerTenantId, tenantId);
                response.setStatus(403);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"error\": \"Forbidden\", \"message\": \"Tenant mismatch\"}"
                );
                return;
            }

            // Set tenant context for application use
            tenantContextProvider.setTenantId(tenantId);
            
            // Add X-TENANT-ID header to request for downstream processing
            request = new TenantIdHeaderWrapper(request, tenantId);
            
            log.debug("Tenant context set for request to {} - Tenant: {}", requestPath, tenantId);
            
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            log.error("Error processing tenant context: {}", e.getMessage(), e);
            response.setStatus(500);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"error\": \"Internal Server Error\", \"message\": \"Error processing tenant context\"}"
            );
        } finally {
            // Clear tenant context after request processing
            tenantContextProvider.clearTenantId();
        }
    }

    /**
     * Detect if the request is from a service account (client credentials flow).
     * 
     * Service accounts are identified by:
     * - Having a 'preferred_username' that starts with 'service-account-'
     * - This is the Keycloak convention for service account usernames
     * 
     * @param request The HTTP request
     * @return true if service account, false if user account
     */
    private boolean isServiceAccount(HttpServletRequest request) {
        try {
            // First try to get from SecurityContext (if already populated)
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            
            if (authentication instanceof JwtAuthenticationToken) {
                JwtAuthenticationToken jwtAuth = (JwtAuthenticationToken) authentication;
                Jwt jwt = jwtAuth.getToken();
                
                String preferredUsername = jwt.getClaimAsString("preferred_username");
                boolean isService = preferredUsername != null && preferredUsername.startsWith("service-account-");
                
                if (isService) {
                    log.debug("Detected service account from SecurityContext: {}", preferredUsername);
                }
                
                return isService;
            }
            
            log.debug("No JWT in SecurityContext yet, checking Authorization header");
            return false;
        } catch (Exception e) {
            log.debug("Error detecting service account: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Extract tenant ID from OAuth2 token claims.
     * 
     * @return Tenant ID or null if not found
     */
    private String extractTenantIdFromToken() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            
            if (authentication instanceof JwtAuthenticationToken) {
                JwtAuthenticationToken jwtAuth = (JwtAuthenticationToken) authentication;
                Jwt jwt = jwtAuth.getToken();
                
                String tenantId = jwt.getClaimAsString(TENANT_ID_CLAIM);
                if (tenantId != null) {
                    log.debug("Extracted tenant ID from token: {}", tenantId);
                    return tenantId;
                }
            }
            
            log.debug("No tenant ID found in authentication token");
            return null;
        } catch (Exception e) {
            log.warn("Error extracting tenant ID from token: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Validate tenant ID format.
     * 
     * Tenant ID must be exactly 3 uppercase letters (e.g., "ABC", "XYZ").
     * 
     * @param tenantId The tenant ID to validate
     * @return true if valid, false otherwise
     */
    private boolean isValidTenantIdFormat(String tenantId) {
        if (tenantId == null || tenantId.length() != TENANT_ID_LENGTH) {
            return false;
        }
        return TENANT_ID_PATTERN.matcher(tenantId).matches();
    }

    /**
     * Check if the request path is a public endpoint that doesn't require tenant context.
     * 
     * @param requestPath The request path
     * @return true if public endpoint, false otherwise
     */
    private boolean isPublicEndpoint(String requestPath) {
        return requestPath.startsWith("/api/health") ||
               requestPath.startsWith("/api/actuator") ||
               requestPath.startsWith("/actuator/health") ||
               requestPath.equals("/health") ||
               requestPath.equals("/info");
    }

    /**
     * HTTP Servlet Request wrapper to add X-TENANT-ID header.
     * 
     * This wrapper allows us to inject the X-TENANT-ID header into the request
     * so that downstream code can access it via request.getHeader().
     */
    private static class TenantIdHeaderWrapper extends org.springframework.web.util.ContentCachingRequestWrapper {
        private final String tenantId;

        public TenantIdHeaderWrapper(HttpServletRequest request, String tenantId) {
            super(request);
            this.tenantId = tenantId;
        }

        @Override
        public String getHeader(String name) {
            if (X_TENANT_ID_HEADER.equalsIgnoreCase(name)) {
                return tenantId;
            }
            return super.getHeader(name);
        }
    }
}
