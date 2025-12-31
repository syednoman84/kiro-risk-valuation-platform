package com.riskvaluation.interservice.http;

/**
 * Exception thrown when inter-service communication fails.
 */
public class ServiceCommunicationException extends RuntimeException {
    
    private final int retryCount;
    
    public ServiceCommunicationException(String message) {
        super(message);
        this.retryCount = 0;
    }
    
    public ServiceCommunicationException(String message, Throwable cause) {
        super(message, cause);
        this.retryCount = 0;
    }
    
    public ServiceCommunicationException(String message, int retryCount) {
        super(message);
        this.retryCount = retryCount;
    }
    
    public ServiceCommunicationException(String message, Throwable cause, int retryCount) {
        super(message, cause);
        this.retryCount = retryCount;
    }
    
    public int getRetryCount() {
        return retryCount;
    }
}
