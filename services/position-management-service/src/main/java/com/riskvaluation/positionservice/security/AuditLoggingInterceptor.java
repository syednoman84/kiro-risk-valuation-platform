package com.riskvaluation.positionservice.security;

import com.riskvaluation.positionservice.service.AuditLoggingService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Audit Logging Interceptor for capturing position retrieval operations.
 * 
 * This filter:
 * - Intercepts GET requests to position endpoints
 * - Extracts position ID from the request path
 * - Logs access to position data for audit purposes
 * - Captures user context and IP address
 * 
 * Retrieval operations logged:
 * - GET /api/positions/{positionId} - Get position metadata
 * - GET /api/positions/{positionId}/loans - Get loans
 * - GET /api/positions/{positionId}/loans/{loanId} - Get specific loan
 * - GET /api/positions/{positionId}/payment-schedules - Get payment schedules
 * - GET /api/positions/{positionId}/custom-fields - Get custom fields
 * - GET /api/positions/{positionId}/rate-schedules - Get rate schedules
 * - GET /api/positions/{positionId}/audit-logs - Get audit logs
 * 
 * Requirements Addressed:
 * - Requirement 4.4: Audit logs include user ID, tenant ID, operation type, and timestamp
 * - Requirement 4.5: Audit logs support filtering by tenant ID
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLoggingInterceptor extends OncePerRequestFilter {

    private final AuditLoggingService auditLoggingService;
    private final UserContextExtractor userContextExtractor;

    private static final Pattern POSITION_ID_PATTERN = Pattern.compile("/api/positions/([a-f0-9-]+)");
    private static final String POSITION_ENDPOINT_PREFIX = "/api/positions/";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        String method = request.getMethod();
        String requestPath = request.getRequestURI();
        
        // Only log GET requests to position endpoints
        if ("GET".equalsIgnoreCase(method) && requestPath.startsWith(POSITION_ENDPOINT_PREFIX)) {
            try {
                // Extract position ID from the request path
                UUID positionId = extractPositionId(requestPath);
                
                if (positionId != null) {
                    // Extract user context
                    UserContextExtractor.UserContext userContext = userContextExtractor.getCurrentUserContext();
                    
                    if (userContext != null) {
                        // Log the access
                        auditLoggingService.logAccess(
                            positionId,
                            userContext.getUserId(),
                            userContext.getUsername(),
                            requestPath,
                            userContext.getIpAddress()
                        );
                        
                        log.debug("Audit log created for position access: {} by user: {}", 
                                 positionId, userContext.getUserId());
                    }
                }
            } catch (Exception e) {
                log.warn("Error logging position access: {}", e.getMessage());
                // Don't fail the request if audit logging fails
            }
        }
        
        // Continue with the filter chain
        filterChain.doFilter(request, response);
    }

    /**
     * Extract position ID from the request path.
     * 
     * Handles paths like:
     * - /api/positions/{positionId}
     * - /api/positions/{positionId}/loans
     * - /api/positions/{positionId}/loans/{loanId}
     * - /api/positions/{positionId}/payment-schedules
     * - /api/positions/{positionId}/custom-fields
     * - /api/positions/{positionId}/rate-schedules
     * - /api/positions/{positionId}/audit-logs
     * 
     * @param requestPath The request path
     * @return Position ID or null if not found
     */
    private UUID extractPositionId(String requestPath) {
        try {
            Matcher matcher = POSITION_ID_PATTERN.matcher(requestPath);
            if (matcher.find()) {
                String positionIdStr = matcher.group(1);
                return UUID.fromString(positionIdStr);
            }
        } catch (IllegalArgumentException e) {
            log.debug("Invalid position ID format in request path: {}", requestPath);
        }
        return null;
    }
}
