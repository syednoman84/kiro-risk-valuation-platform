package com.riskvaluation.tenantservice.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Standard error response format for all API errors.
 * 
 * This DTO provides a consistent error response structure across all endpoints,
 * making it easier for clients to handle errors uniformly.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {
    
    /**
     * Error type (e.g., "Unauthorized", "Forbidden", "Bad Request")
     */
    private String error;
    
    /**
     * Human-readable error message
     */
    private String message;
    
    /**
     * Timestamp when the error occurred
     */
    private LocalDateTime timestamp;
    
    /**
     * Request path that caused the error
     */
    private String path;
    
    /**
     * HTTP status code
     */
    private int status;
    
    /**
     * Additional error details (e.g., validation errors)
     */
    private Map<String, ?> details;
}
