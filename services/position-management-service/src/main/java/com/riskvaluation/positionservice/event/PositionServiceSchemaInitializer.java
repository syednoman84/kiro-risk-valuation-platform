package com.riskvaluation.positionservice.event;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Implementation of TenantSchemaInitializer for Position Management Service.
 * 
 * This component is responsible for creating tenant-specific database schemas
 * and tables when a new tenant is created. It implements the TenantSchemaInitializer
 * interface and is automatically discovered by Spring's component scanning.
 * 
 * When a TenantCreatedEvent is processed, this initializer will be invoked to:
 * 1. Create the tenant-specific schema
 * 2. Create all required tables (loans, payment_schedules, custom_fields, rate_schedules)
 * 3. Create indexes for efficient querying
 * 4. Verify that the schema was created successfully
 * 
 * The schema initialization is idempotent - calling it multiple times with the same
 * tenant ID will not cause errors if the schema already exists.
 */
@Component
@RequiredArgsConstructor
public class PositionServiceSchemaInitializer implements TenantSchemaInitializer {
    
    private static final Logger log = LoggerFactory.getLogger(PositionServiceSchemaInitializer.class);
    
    private final JdbcTemplate jdbcTemplate;
    
    /**
     * Initialize schema for a tenant.
     * 
     * This method creates all necessary tables and indexes for the Position Management Service
     * in the tenant-specific schema. The tables created are:
     * - position_metadata: Stores position file metadata
     * - loan: Stores loan information from position files
     * - payment_schedule: Stores payment schedule information for loans
     * - custom_field: Stores custom field values for loans
     * - rate_schedule: Stores rate schedule information for loans
     * 
     * @param tenantId The unique identifier of the tenant
     * @param schemaName The PostgreSQL schema name for this tenant
     * @throws Exception if schema initialization fails
     */
    @Override
    public void initializeSchema(String tenantId, String schemaName) throws Exception {
        try {
            log.info(
                "Initializing Position Management Service schema: tenantId={}, schemaName={}",
                tenantId,
                schemaName
            );
            
            // Step 1: Create schema if it doesn't exist
            createSchema(schemaName);
            
            // Step 2: Create position_metadata table
            createPositionMetadataTable(schemaName);
            
            // Step 3: Create loan table
            createLoanTable(schemaName);
            
            // Step 4: Create payment_schedule table
            createPaymentScheduleTable(schemaName);
            
            // Step 5: Create custom_field table
            createCustomFieldTable(schemaName);
            
            // Step 6: Create rate_schedule table
            createRateScheduleTable(schemaName);
            
            log.info(
                "Successfully initialized Position Management Service schema: tenantId={}, schemaName={}",
                tenantId,
                schemaName
            );
        } catch (Exception e) {
            log.error(
                "Failed to initialize Position Management Service schema: tenantId={}, schemaName={}, error={}",
                tenantId,
                schemaName,
                e.getMessage(),
                e
            );
            throw e;
        }
    }
    
    /**
     * Get the service name for logging and identification.
     * 
     * @return The service name
     */
    @Override
    public String getServiceName() {
        return "position-management-service";
    }
    
    /**
     * Check if schema exists for a tenant.
     * 
     * This method verifies that the schema exists for the tenant.
     * Includes retry logic to handle transaction visibility delays.
     * 
     * @param tenantId The unique identifier of the tenant
     * @param schemaName The PostgreSQL schema name for this tenant
     * @return true if schema exists, false otherwise
     */
    @Override
    public boolean schemaExists(String tenantId, String schemaName) {
        int maxRetries = 5;
        int retryCount = 0;
        
        while (retryCount < maxRetries) {
            try {
                // Query to check if schema exists
                String schemaQuery = "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = ?";
                Integer schemaCount = jdbcTemplate.queryForObject(schemaQuery, Integer.class, schemaName);
                
                boolean exists = schemaCount != null && schemaCount > 0;
                if (exists) {
                    log.debug("Schema verification for tenantId={}, schemaName={}: exists=true (attempt {})", tenantId, schemaName, retryCount + 1);
                    return true;
                }
                
                // If not found, retry with a small delay
                if (retryCount < maxRetries - 1) {
                    log.debug("Schema not found for tenantId={}, schemaName={}, retrying... (attempt {}/{})", tenantId, schemaName, retryCount + 1, maxRetries);
                    Thread.sleep(100);
                    retryCount++;
                } else {
                    log.debug("Schema verification for tenantId={}, schemaName={}: exists=false after {} attempts", tenantId, schemaName, maxRetries);
                    return false;
                }
            } catch (Exception e) {
                log.debug(
                    "Error checking if schema exists for tenantId={}, schemaName={} (attempt {}/{}): {}",
                    tenantId,
                    schemaName,
                    retryCount + 1,
                    maxRetries,
                    e.getMessage()
                );
                
                if (retryCount < maxRetries - 1) {
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return false;
                    }
                    retryCount++;
                } else {
                    return false;
                }
            }
        }
        
        return false;
    }
    
    /**
     * Create schema if it doesn't exist.
     * 
     * @param schemaName The schema name to create
     */
    private void createSchema(String schemaName) {
        try {
            String sql = "CREATE SCHEMA IF NOT EXISTS " + schemaName;
            jdbcTemplate.execute(sql);
            log.debug("Created schema: {}", schemaName);
        } catch (Exception e) {
            log.error("Failed to create schema {}: {}", schemaName, e.getMessage(), e);
            throw new RuntimeException("Failed to create schema: " + schemaName, e);
        }
    }
    
    /**
     * Create position_metadata table.
     * 
     * @param schemaName The schema name
     */
    private void createPositionMetadataTable(String schemaName) {
        try {
            String sql = "CREATE TABLE IF NOT EXISTS " + schemaName + ".position_metadata (" +
                        "position_id UUID PRIMARY KEY DEFAULT gen_random_uuid(), " +
                        "file_name VARCHAR(255) NOT NULL, " +
                        "file_size BIGINT, " +
                        "position_date DATE NOT NULL, " +
                        "status VARCHAR(50) NOT NULL, " +
                        "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                        "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
                        ")";
            
            jdbcTemplate.execute(sql);
            
            // Create indexes
            String indexSql = "CREATE INDEX IF NOT EXISTS idx_position_metadata_date ON " + 
                            schemaName + ".position_metadata(position_date)";
            jdbcTemplate.execute(indexSql);
            
            log.debug("Created position_metadata table in schema: {}", schemaName);
        } catch (Exception e) {
            log.error("Failed to create position_metadata table in schema {}: {}", schemaName, e.getMessage(), e);
            throw new RuntimeException("Failed to create position_metadata table", e);
        }
    }
    
    /**
     * Create loan table.
     * 
     * @param schemaName The schema name
     */
    private void createLoanTable(String schemaName) {
        try {
            String sql = "CREATE TABLE IF NOT EXISTS " + schemaName + ".loan (" +
                        "loan_id VARCHAR(255) PRIMARY KEY, " +
                        "position_id UUID NOT NULL REFERENCES " + schemaName + ".position_metadata(position_id) ON DELETE CASCADE, " +
                        "position_date DATE, " +
                        "current_loan_balance NUMERIC(19, 2), " +
                        "original_loan_balance NUMERIC(19, 2), " +
                        "term INTEGER, " +
                        "maturity_date DATE, " +
                        "interest_rate NUMERIC(10, 4), " +
                        "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
                        ")";
            
            jdbcTemplate.execute(sql);
            
            // Create indexes
            String indexSql1 = "CREATE INDEX IF NOT EXISTS idx_loan_id ON " + 
                             schemaName + ".loan(loan_id)";
            jdbcTemplate.execute(indexSql1);
            
            String indexSql2 = "CREATE INDEX IF NOT EXISTS idx_loan_position_id ON " + 
                             schemaName + ".loan(position_id)";
            jdbcTemplate.execute(indexSql2);
            
            log.debug("Created loan table in schema: {}", schemaName);
        } catch (Exception e) {
            log.error("Failed to create loan table in schema {}: {}", schemaName, e.getMessage(), e);
            throw new RuntimeException("Failed to create loan table", e);
        }
    }
    
    /**
     * Create payment_schedule table.
     * 
     * @param schemaName The schema name
     */
    private void createPaymentScheduleTable(String schemaName) {
        try {
            String sql = "CREATE TABLE IF NOT EXISTS " + schemaName + ".payment_schedule (" +
                        "payment_schedule_id UUID PRIMARY KEY DEFAULT gen_random_uuid(), " +
                        "loan_id VARCHAR(255) NOT NULL REFERENCES " + schemaName + ".loan(loan_id) ON DELETE CASCADE, " +
                        "payment_number INTEGER, " +
                        "payment_date DATE, " +
                        "payment_amount NUMERIC(19, 2), " +
                        "principal_amount NUMERIC(19, 2), " +
                        "interest_amount NUMERIC(19, 2), " +
                        "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
                        ")";
            
            jdbcTemplate.execute(sql);
            
            // Create indexes
            String indexSql = "CREATE INDEX IF NOT EXISTS idx_payment_schedule_loan_id ON " + 
                            schemaName + ".payment_schedule(loan_id)";
            jdbcTemplate.execute(indexSql);
            
            log.debug("Created payment_schedule table in schema: {}", schemaName);
        } catch (Exception e) {
            log.error("Failed to create payment_schedule table in schema {}: {}", schemaName, e.getMessage(), e);
            throw new RuntimeException("Failed to create payment_schedule table", e);
        }
    }
    
    /**
     * Create custom_field table.
     * 
     * @param schemaName The schema name
     */
    private void createCustomFieldTable(String schemaName) {
        try {
            String sql = "CREATE TABLE IF NOT EXISTS " + schemaName + ".custom_field (" +
                        "custom_field_id UUID PRIMARY KEY DEFAULT gen_random_uuid(), " +
                        "loan_id VARCHAR(255) NOT NULL REFERENCES " + schemaName + ".loan(loan_id) ON DELETE CASCADE, " +
                        "field_name VARCHAR(255) NOT NULL, " +
                        "field_value TEXT, " +
                        "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
                        ")";
            
            jdbcTemplate.execute(sql);
            
            // Create indexes
            String indexSql = "CREATE INDEX IF NOT EXISTS idx_custom_field_loan_id ON " + 
                            schemaName + ".custom_field(loan_id)";
            jdbcTemplate.execute(indexSql);
            
            log.debug("Created custom_field table in schema: {}", schemaName);
        } catch (Exception e) {
            log.error("Failed to create custom_field table in schema {}: {}", schemaName, e.getMessage(), e);
            throw new RuntimeException("Failed to create custom_field table", e);
        }
    }
    
    /**
     * Create rate_schedule table.
     * 
     * @param schemaName The schema name
     */
    private void createRateScheduleTable(String schemaName) {
        try {
            String sql = "CREATE TABLE IF NOT EXISTS " + schemaName + ".rate_schedule (" +
                        "rate_schedule_id UUID PRIMARY KEY DEFAULT gen_random_uuid(), " +
                        "loan_id VARCHAR(255) NOT NULL REFERENCES " + schemaName + ".loan(loan_id) ON DELETE CASCADE, " +
                        "effective_date DATE, " +
                        "rate NUMERIC(10, 4), " +
                        "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
                        ")";
            
            jdbcTemplate.execute(sql);
            
            // Create indexes
            String indexSql = "CREATE INDEX IF NOT EXISTS idx_rate_schedule_loan_id ON " + 
                            schemaName + ".rate_schedule(loan_id)";
            jdbcTemplate.execute(indexSql);
            
            log.debug("Created rate_schedule table in schema: {}", schemaName);
        } catch (Exception e) {
            log.error("Failed to create rate_schedule table in schema {}: {}", schemaName, e.getMessage(), e);
            throw new RuntimeException("Failed to create rate_schedule table", e);
        }
    }
}
