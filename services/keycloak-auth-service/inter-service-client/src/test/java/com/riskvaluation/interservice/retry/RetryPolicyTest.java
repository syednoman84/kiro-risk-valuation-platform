package com.riskvaluation.interservice.retry;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for RetryPolicy.
 * 
 * Validates: Requirements 5.5
 */
class RetryPolicyTest {
    
    @Test
    void testCalculateDelay_FirstAttempt() {
        RetryPolicy policy = new RetryPolicy(3, 100, 5000, 2.0);
        
        long delay = policy.calculateDelay(0);
        
        assertEquals(100, delay);
    }
    
    @Test
    void testCalculateDelay_SecondAttempt() {
        RetryPolicy policy = new RetryPolicy(3, 100, 5000, 2.0);
        
        long delay = policy.calculateDelay(1);
        
        assertEquals(200, delay);
    }
    
    @Test
    void testCalculateDelay_ThirdAttempt() {
        RetryPolicy policy = new RetryPolicy(3, 100, 5000, 2.0);
        
        long delay = policy.calculateDelay(2);
        
        assertEquals(400, delay);
    }
    
    @Test
    void testCalculateDelay_ExceedsMaxDelay() {
        RetryPolicy policy = new RetryPolicy(5, 100, 1000, 2.0);
        
        long delay = policy.calculateDelay(4);
        
        // 100 * 2^4 = 1600, but max is 1000
        assertEquals(1000, delay);
    }
    
    @Test
    void testShouldRetry_WithinLimit() {
        RetryPolicy policy = new RetryPolicy(3, 100, 5000, 2.0);
        
        assertTrue(policy.shouldRetry(0));
        assertTrue(policy.shouldRetry(1));
        assertTrue(policy.shouldRetry(2));
    }
    
    @Test
    void testShouldRetry_ExceedsLimit() {
        RetryPolicy policy = new RetryPolicy(3, 100, 5000, 2.0);
        
        assertFalse(policy.shouldRetry(3));
        assertFalse(policy.shouldRetry(4));
    }
    
    @Test
    void testDefaultPolicy() {
        RetryPolicy policy = RetryPolicy.defaultPolicy();
        
        assertEquals(3, policy.getMaxRetries());
        assertEquals(100, policy.getInitialDelayMs());
        assertEquals(5000, policy.getMaxDelayMs());
        assertEquals(2.0, policy.getBackoffMultiplier());
    }
    
    @Test
    void testDefaultPolicy_CalculateDelay() {
        RetryPolicy policy = RetryPolicy.defaultPolicy();
        
        assertEquals(100, policy.calculateDelay(0));
        assertEquals(200, policy.calculateDelay(1));
        assertEquals(400, policy.calculateDelay(2));
    }
}
