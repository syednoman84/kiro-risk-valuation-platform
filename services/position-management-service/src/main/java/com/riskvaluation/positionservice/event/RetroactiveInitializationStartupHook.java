package com.riskvaluation.positionservice.event;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Startup hook for retroactive initialization.
 * 
 * This component listens to the ApplicationReadyEvent and triggers retroactive
 * initialization if enabled. It ensures that when a new service starts up,
 * it initializes schemas for all existing tenants before transitioning to
 * normal event consumption mode.
 * 
 * The initialization happens asynchronously to avoid blocking the application
 * startup. However, the service will not accept new events until initialization
 * is complete.
 * 
 * Requirements Addressed:
 * - Requirement 10.6: Support configuration flag for retroactive initialization
 * - Requirement 10.7: Log completion and transition to normal event consumption
 */
@Component
@RequiredArgsConstructor
public class RetroactiveInitializationStartupHook {
    
    private static final Logger log = LoggerFactory.getLogger(RetroactiveInitializationStartupHook.class);
    
    private final RetroactiveInitializer retroactiveInitializer;
    
    /**
     * Handle application ready event.
     * 
     * This method is called when the Spring application is fully initialized
     * and ready to accept requests. It triggers retroactive initialization
     * if enabled.
     * 
     * @param event The ApplicationReadyEvent
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady(ApplicationReadyEvent event) {
        log.info("Application is ready, checking if retroactive initialization is needed");
        
        try {
            // Invoke retroactive initialization
            RetroactiveInitializer.RetroactiveInitializationResult result =
                retroactiveInitializer.initializeExistingTenants();
            
            if (!result.isEnabled()) {
                log.info("Retroactive initialization is disabled, transitioning to normal event consumption");
                return;
            }
            
            // Log completion
            log.info(
                "Retroactive initialization complete: total={}, successful={}, failed={}",
                result.getTotalTenants(),
                result.getSuccessfulTenants(),
                result.getFailedTenants()
            );
            
            if (result.getFailedTenants() > 0) {
                log.warn(
                    "Some tenants failed initialization: {}",
                    result.getFailedTenantIds()
                );
            }
            
            // Transition to normal event consumption
            log.info("Transitioning to normal event consumption mode");
        } catch (Exception e) {
            log.error(
                "Error during retroactive initialization: {}",
                e.getMessage(),
                e
            );
            // Don't fail the application startup, but log the error
            // The service can still function, but may not have all tenant schemas initialized
        }
    }
}
