package com.riskvaluation.interservice.auth;

/**
 * Exception thrown when service authentication fails.
 */
public class ServiceAuthException extends RuntimeException {
    
    public ServiceAuthException(String message) {
        super(message);
    }
    
    public ServiceAuthException(String message, Throwable cause) {
        super(message, cause);
    }
}
