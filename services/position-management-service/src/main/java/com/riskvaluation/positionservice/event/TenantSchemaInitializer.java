package com.riskvaluation.positionservice.event;

/**
 * Interface for tenant schema initialization.
 * 
 * This interface defines a contract for services to implement tenant-specific schema
 * initialization. When a new tenant is created, all implementations of this interface
 * are automatically discovered and invoked to create service-specific schemas.
 * 
 * This pattern enables a reusable, extensible approach where:
 * - Each service implements this interface with its own schema creation logic
 * - The event consumer automatically discovers and invokes all implementations
 * - New services can be added without modifying the event consumer code
 * - Services initialize their schemas independently without blocking each other
 * 
 * Implementation Example:
 * 
 * {@code
 * @Component
 * public class PositionServiceSchemaInitializer implements TenantSchemaInitializer {
 *     
 *     @Override
 *     public void initializeSchema(String tenantId, String schemaName) throws Exception {
 *         // Create tenant-specific tables for position management
 *         // - position_files
 *         // - loans
 *         // - payment_schedules
 *         // - custom_fields
 *         // - rate_schedules
 *     }
 *     
 *     @Override
 *     public String getServiceName() {
 *         return "position-management-service";
 *     }
 *     
 *     @Override
 *     public boolean schemaExists(String tenantId) {
 *         // Check if schema exists in database
 *     }
 * }
 * }
 * 
 * Usage in Event Processor:
 * 
 * {@code
 * @Service
 * public class TenantEventProcessor {
 *     
 *     @Autowired
 *     private List<TenantSchemaInitializer> initializers;
 *     
 *     private void handleTenantCreatedEvent(TenantCreatedEvent event) throws Exception {
 *         // Invoke all initializers
 *         for (TenantSchemaInitializer initializer : initializers) {
 *             initializer.initializeSchema(event.getTenantId(), event.getSchemaName());
 *         }
 *     }
 * }
 * }
 */
public interface TenantSchemaInitializer {
    
    /**
     * Initialize schema for a tenant.
     * 
     * This method is called when a new tenant is created. Implementations should
     * create all necessary tables, indexes, and other schema objects required by
     * the service for this tenant.
     * 
     * The method should be idempotent - calling it multiple times with the same
     * tenant ID should result in the same state (no errors if schema already exists).
     * 
     * @param tenantId The unique identifier of the tenant
     * @param schemaName The PostgreSQL schema name for this tenant
     * @throws Exception if schema initialization fails
     */
    void initializeSchema(String tenantId, String schemaName) throws Exception;
    
    /**
     * Get the service name for logging and identification.
     * 
     * This method returns a human-readable name for the service implementing this
     * interface. It's used for logging which services have successfully initialized
     * their schemas.
     * 
     * Example: "position-management-service", "assumption-management-service"
     * 
     * @return The service name
     */
    String getServiceName();
    
    /**
     * Check if schema exists for a tenant.
     * 
     * This method is called to verify that the schema was successfully created.
     * It should check if all required tables and objects exist in the database.
     * 
     * @param tenantId The unique identifier of the tenant
     * @param schemaName The PostgreSQL schema name for this tenant
     * @return true if schema exists and is complete, false otherwise
     */
    boolean schemaExists(String tenantId, String schemaName);
}
