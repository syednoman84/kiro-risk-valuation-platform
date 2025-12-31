package com.riskvaluation.interservice.retry;

/**
 * Policy for implementing exponential backoff retry logic.
 * 
 * Validates: Requirements 5.5
 */
public class RetryPolicy {
    
    private final int maxRetries;
    private final long initialDelayMs;
    private final long maxDelayMs;
    private final double backoffMultiplier;
    
    public RetryPolicy(int maxRetries, long initialDelayMs, long maxDelayMs, double backoffMultiplier) {
        this.maxRetries = maxRetries;
        this.initialDelayMs = initialDelayMs;
        this.maxDelayMs = maxDelayMs;
        this.backoffMultiplier = backoffMultiplier;
    }
    
    /**
     * Creates a default retry policy with sensible defaults.
     * Max 3 retries, starting at 100ms, max 5 seconds, 2x multiplier.
     */
    public static RetryPolicy defaultPolicy() {
        return new RetryPolicy(3, 100, 5000, 2.0);
    }
    
    /**
     * Calculates the delay for a given retry attempt.
     * 
     * @param attemptNumber the retry attempt number (0-based)
     * @return the delay in milliseconds
     */
    public long calculateDelay(int attemptNumber) {
        long delay = (long) (initialDelayMs * Math.pow(backoffMultiplier, attemptNumber));
        return Math.min(delay, maxDelayMs);
    }
    
    /**
     * Checks if another retry should be attempted.
     * 
     * @param attemptNumber the current attempt number (0-based)
     * @return true if retry should be attempted, false otherwise
     */
    public boolean shouldRetry(int attemptNumber) {
        return attemptNumber < maxRetries;
    }
    
    public int getMaxRetries() {
        return maxRetries;
    }
    
    public long getInitialDelayMs() {
        return initialDelayMs;
    }
    
    public long getMaxDelayMs() {
        return maxDelayMs;
    }
    
    public double getBackoffMultiplier() {
        return backoffMultiplier;
    }
}
