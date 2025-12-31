package com.riskvaluation.positionservice.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;

/**
 * JWT Authentication Filter for validating JWT tokens in incoming requests.
 * 
 * Extracts JWT token from Authorization header, validates it, and sets up
 * Spring Security context with user information and tenant context.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final TenantContext tenantContext;

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String requestPath = request.getRequestURI();
        
        // Skip JWT validation for public endpoints - don't process at all
        if (requestPath.startsWith("/api/auth/") || 
            requestPath.startsWith("/api/actuator") ||
            requestPath.equals("/health") || 
            requestPath.equals("/info")) {
            filterChain.doFilter(request, response);
            return;
        }
        
        try {
            String token = extractToken(request);

            if (token != null && jwtTokenProvider.validateToken(token)) {
                String userId = jwtTokenProvider.extractUserId(token);
                String username = jwtTokenProvider.extractUsername(token);
                String tenantId = jwtTokenProvider.extractTenantId(token);

                // Set tenant context
                tenantContext.setTenantId(tenantId);

                // Create authentication token
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userId, null, new ArrayList<>());
                authentication.setDetails(username);

                // Set authentication in security context
                SecurityContextHolder.getContext().setAuthentication(authentication);

                log.debug("JWT token validated for user: {} in tenant: {}", userId, tenantId);
            } else if (token != null) {
                log.warn("Invalid JWT token provided");
            }
        } catch (Exception e) {
            log.error("Error processing JWT token: {}", e.getMessage());
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            // Clear tenant context after request processing
            tenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }



    /**
     * Extract JWT token from Authorization header.
     * 
     * @param request The HTTP request
     * @return JWT token or null if not found
     */
    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader(AUTHORIZATION_HEADER);
        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            return authHeader.substring(BEARER_PREFIX.length());
        }
        return null;
    }
}
