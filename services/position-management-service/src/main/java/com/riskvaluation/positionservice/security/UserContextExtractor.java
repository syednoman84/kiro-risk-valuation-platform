package com.riskvaluation.positionservice.security;

import lombok.Data;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Utility component for extracting user context from JWT tokens and HTTP requests.
 * 
 * Provides methods to extract user ID, username, and IP address from the current request context.
 */
@Component
public class UserContextExtractor {

    /**
     * Gets the current user context including user ID, username, and IP address.
     * 
     * @return UserContext with extracted information
     */
    public UserContext getCurrentUserContext() {
        String userId = extractUserId();
        String username = extractUsername();
        String ipAddress = extractIpAddress();

        return UserContext.builder()
            .userId(userId)
            .username(username)
            .ipAddress(ipAddress)
            .build();
    }

    /**
     * Extracts the user ID from the security context.
     * 
     * @return User ID or "UNKNOWN" if not found
     */
    public String extractUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof UserDetails) {
                    return ((UserDetails) principal).getUsername();
                }
                return principal.toString();
            }
        } catch (Exception e) {
            // Silently fail and return UNKNOWN
        }
        return "UNKNOWN";
    }

    /**
     * Extracts the username from the security context.
     * 
     * @return Username or "UNKNOWN" if not found
     */
    public String extractUsername() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof UserDetails) {
                    return ((UserDetails) principal).getUsername();
                }
                return principal.toString();
            }
        } catch (Exception e) {
            // Silently fail and return UNKNOWN
        }
        return "UNKNOWN";
    }

    /**
     * Extracts the client IP address from the HTTP request.
     * 
     * Checks X-Forwarded-For header first (for proxied requests), then falls back to
     * the direct request IP address.
     * 
     * @return IP address or "UNKNOWN" if not found
     */
    public String extractIpAddress() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                
                // Check X-Forwarded-For header first (for proxied requests)
                String xForwardedFor = request.getHeader("X-Forwarded-For");
                if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
                    // X-Forwarded-For can contain multiple IPs, get the first one
                    return xForwardedFor.split(",")[0].trim();
                }
                
                // Check X-Real-IP header
                String xRealIp = request.getHeader("X-Real-IP");
                if (xRealIp != null && !xRealIp.isEmpty()) {
                    return xRealIp;
                }
                
                // Fall back to direct request IP
                return request.getRemoteAddr();
            }
        } catch (Exception e) {
            // Silently fail and return UNKNOWN
        }
        return "UNKNOWN";
    }

    /**
     * Data class for holding user context information.
     */
    @Data
    public static class UserContext {
        private String userId;
        private String username;
        private String ipAddress;

        public static UserContextBuilder builder() {
            return new UserContextBuilder();
        }

        public static class UserContextBuilder {
            private String userId;
            private String username;
            private String ipAddress;

            public UserContextBuilder userId(String userId) {
                this.userId = userId;
                return this;
            }

            public UserContextBuilder username(String username) {
                this.username = username;
                return this;
            }

            public UserContextBuilder ipAddress(String ipAddress) {
                this.ipAddress = ipAddress;
                return this;
            }

            public UserContext build() {
                UserContext context = new UserContext();
                context.userId = this.userId;
                context.username = this.username;
                context.ipAddress = this.ipAddress;
                return context;
            }
        }
    }
}
