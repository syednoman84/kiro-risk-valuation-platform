package com.riskvaluation.positionservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Service for managing tenant schemas.
 * 
 * Handles creation, deletion, and management of tenant-specific database schemas.
 * Tenant IDs are 3-letter strings (e.g., "ABC", "XYZ").
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantSchemaService {

    private final JdbcTemplate jdbcTemplate;

    /**
     * Create a new schema for a tenant.
     * 
     * @param tenantId The tenant ID (3-letter string)
     * @return true if schema was created successfully
     */
    public boolean createTenantSchema(String tenantId) {
        String schemaName = "tenant_" + tenantId.toLowerCase();
        
        try {
            // Check if schema already exists
            String checkSchema = "SELECT schema_name FROM information_schema.schemata WHERE schema_name = ?";
            var result = jdbcTemplate.queryForList(checkSchema, schemaName);
            
            if (!result.isEmpty()) {
                log.info("Schema already exists for tenant: {}", tenantId);
                return true;
            }

            // Create schema
            String createSchema = "CREATE SCHEMA " + schemaName;
            jdbcTemplate.execute(createSchema);
            
            log.info("Schema created successfully for tenant: {}", tenantId);
            return true;
        } catch (Exception e) {
            log.error("Failed to create schema for tenant: {}", tenantId, e);
            return false;
        }
    }

    /**
     * Delete a tenant schema.
     * 
     * @param tenantId The tenant ID (3-letter string)
     * @return true if schema was deleted successfully
     */
    public boolean deleteTenantSchema(String tenantId) {
        String schemaName = "tenant_" + tenantId.toLowerCase();
        
        try {
            // Drop schema and all objects
            String dropSchema = "DROP SCHEMA IF EXISTS " + schemaName + " CASCADE";
            jdbcTemplate.execute(dropSchema);
            
            log.info("Schema deleted successfully for tenant: {}", tenantId);
            return true;
        } catch (Exception e) {
            log.error("Failed to delete schema for tenant: {}", tenantId, e);
            return false;
        }
    }

    /**
     * Check if a tenant schema exists.
     * 
     * @param tenantId The tenant ID (3-letter string)
     * @return true if schema exists
     */
    public boolean tenantSchemaExists(String tenantId) {
        String schemaName = "tenant_" + tenantId.toLowerCase();
        
        try {
            String checkSchema = "SELECT schema_name FROM information_schema.schemata WHERE schema_name = ?";
            var result = jdbcTemplate.queryForList(checkSchema, schemaName);
            return !result.isEmpty();
        } catch (Exception e) {
            log.error("Failed to check if schema exists for tenant: {}", tenantId, e);
            return false;
        }
    }

    /**
     * Initialize tenant schema with tables.
     * 
     * @param tenantId The tenant ID (3-letter string)
     * @return true if initialization was successful
     */
    public boolean initializeTenantSchema(String tenantId) {
        String schemaName = "tenant_" + tenantId.toLowerCase();
        
        try {
            // Set search path to tenant schema
            jdbcTemplate.execute("SET search_path TO " + schemaName);

            // Create all tables for this tenant
            createTenantTables(schemaName);

            // Reset search path
            jdbcTemplate.execute("SET search_path TO public");

            log.info("Tenant schema initialized successfully for tenant: {}", tenantId);
            return true;
        } catch (Exception e) {
            log.error("Failed to initialize schema for tenant: {}", tenantId, e);
            return false;
        }
    }

    /**
     * Create all required tables in tenant schema.
     * 
     * @param schemaName The schema name
     */
    private void createTenantTables(String schemaName) {
        try {
            // Create position_metadata table
            String createPositionMetadata = "CREATE TABLE IF NOT EXISTS " + schemaName + ".position_metadata (" +
                    "position_id UUID PRIMARY KEY, " +
                    "name VARCHAR(255) NOT NULL, " +
                    "upload_timestamp TIMESTAMP NOT NULL, " +
                    "file_size BIGINT NOT NULL, " +
                    "loan_count INTEGER NOT NULL, " +
                    "used_in_execution BOOLEAN DEFAULT FALSE, " +
                    "validation_status VARCHAR(50) NOT NULL, " +
                    "upload_status VARCHAR(50) NOT NULL, " +
                    "upload_progress INTEGER DEFAULT 0, " +
                    "position_date DATE NOT NULL, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")";
            jdbcTemplate.execute(createPositionMetadata);
            
            // Create loan table
            String createLoan = "CREATE TABLE IF NOT EXISTS " + schemaName + ".loan (" +
                    "loan_id VARCHAR(255) NOT NULL, " +
                    "position_id UUID NOT NULL, " +
                    "position_date DATE NOT NULL, " +
                    "current_loan_balance DECIMAL(19, 2), " +
                    "original_loan_balance DECIMAL(19, 2), " +
                    "term INTEGER, " +
                    "maturity_date DATE, " +
                    "interest_rate DECIMAL(10, 6), " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "PRIMARY KEY (loan_id, position_id), " +
                    "FOREIGN KEY (position_id) REFERENCES " + schemaName + ".position_metadata(position_id) ON DELETE CASCADE" +
                    ")";
            jdbcTemplate.execute(createLoan);
            
            // Create payment_schedule table
            String createPaymentSchedule = "CREATE TABLE IF NOT EXISTS " + schemaName + ".payment_schedule (" +
                    "payment_schedule_id UUID PRIMARY KEY, " +
                    "loan_id VARCHAR(255) NOT NULL, " +
                    "position_id UUID NOT NULL, " +
                    "position_date DATE NOT NULL, " +
                    "start_date DATE, " +
                    "end_date DATE, " +
                    "interest_rate DECIMAL(10, 6), " +
                    "frequency VARCHAR(50), " +
                    "payment_type VARCHAR(50), " +
                    "num_payments INTEGER, " +
                    "amount DECIMAL(19, 2), " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (position_id) REFERENCES " + schemaName + ".position_metadata(position_id) ON DELETE CASCADE, " +
                    "FOREIGN KEY (loan_id, position_id) REFERENCES " + schemaName + ".loan(loan_id, position_id) ON DELETE CASCADE" +
                    ")";
            jdbcTemplate.execute(createPaymentSchedule);
            
            // Create custom_field table
            String createCustomField = "CREATE TABLE IF NOT EXISTS " + schemaName + ".custom_field (" +
                    "custom_field_id UUID PRIMARY KEY, " +
                    "loan_id VARCHAR(255) NOT NULL, " +
                    "position_id UUID NOT NULL, " +
                    "position_date DATE NOT NULL, " +
                    "field_name VARCHAR(255) NOT NULL, " +
                    "field_value TEXT, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (position_id) REFERENCES " + schemaName + ".position_metadata(position_id) ON DELETE CASCADE, " +
                    "FOREIGN KEY (loan_id, position_id) REFERENCES " + schemaName + ".loan(loan_id, position_id) ON DELETE CASCADE" +
                    ")";
            jdbcTemplate.execute(createCustomField);
            
            // Create rate_schedule table
            String createRateSchedule = "CREATE TABLE IF NOT EXISTS " + schemaName + ".rate_schedule (" +
                    "rate_schedule_id UUID PRIMARY KEY, " +
                    "loan_id VARCHAR(255) NOT NULL, " +
                    "position_id UUID NOT NULL, " +
                    "position_date DATE NOT NULL, " +
                    "term INTEGER, " +
                    "initial_fixed_rate_period INTEGER, " +
                    "initial_interest_rate DECIMAL(10, 6), " +
                    "index VARCHAR(50), " +
                    "margin DECIMAL(10, 6), " +
                    "rate_cap DECIMAL(10, 6), " +
                    "adjustment_frequency VARCHAR(50), " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (position_id) REFERENCES " + schemaName + ".position_metadata(position_id) ON DELETE CASCADE, " +
                    "FOREIGN KEY (loan_id, position_id) REFERENCES " + schemaName + ".loan(loan_id, position_id) ON DELETE CASCADE" +
                    ")";
            jdbcTemplate.execute(createRateSchedule);
            
            // Create validation_error table
            String createValidationError = "CREATE TABLE IF NOT EXISTS " + schemaName + ".validation_error (" +
                    "validation_error_id UUID PRIMARY KEY, " +
                    "position_id UUID NOT NULL, " +
                    "csv_file VARCHAR(50) NOT NULL, " +
                    "row_number INTEGER, " +
                    "column_name VARCHAR(255), " +
                    "error_message TEXT, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (position_id) REFERENCES " + schemaName + ".position_metadata(position_id) ON DELETE CASCADE" +
                    ")";
            jdbcTemplate.execute(createValidationError);
            
            // Create upload_queue table
            String createUploadQueue = "CREATE TABLE IF NOT EXISTS " + schemaName + ".upload_queue (" +
                    "message_id UUID PRIMARY KEY, " +
                    "position_id UUID NOT NULL, " +
                    "file_name VARCHAR(255), " +
                    "file_path VARCHAR(255), " +
                    "user_id VARCHAR(255), " +
                    "username VARCHAR(255), " +
                    "ip_address VARCHAR(45), " +
                    "status VARCHAR(50) NOT NULL DEFAULT 'PENDING', " +
                    "error_message TEXT, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (position_id) REFERENCES " + schemaName + ".position_metadata(position_id) ON DELETE CASCADE" +
                    ")";
            jdbcTemplate.execute(createUploadQueue);
            
            // Create position_execution_mapping table
            String createPositionExecutionMapping = "CREATE TABLE IF NOT EXISTS " + schemaName + ".position_execution_mapping (" +
                    "mapping_id UUID PRIMARY KEY, " +
                    "position_id UUID NOT NULL, " +
                    "execution_id UUID NOT NULL, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (position_id) REFERENCES " + schemaName + ".position_metadata(position_id) ON DELETE CASCADE, " +
                    "UNIQUE(position_id, execution_id)" +
                    ")";
            jdbcTemplate.execute(createPositionExecutionMapping);
            
            // Create position_audit_log table
            String createPositionAuditLog = "CREATE TABLE IF NOT EXISTS " + schemaName + ".position_audit_log (" +
                    "audit_log_id UUID PRIMARY KEY, " +
                    "position_id UUID NOT NULL, " +
                    "action VARCHAR(50) NOT NULL, " +
                    "user_id VARCHAR(255), " +
                    "username VARCHAR(255), " +
                    "timestamp TIMESTAMP NOT NULL, " +
                    "details TEXT, " +
                    "ip_address VARCHAR(45), " +
                    "status VARCHAR(50) NOT NULL, " +
                    "error_message TEXT, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (position_id) REFERENCES " + schemaName + ".position_metadata(position_id) ON DELETE CASCADE" +
                    ")";
            jdbcTemplate.execute(createPositionAuditLog);
            
            log.info("All tenant tables created successfully for schema: {}", schemaName);
        } catch (Exception e) {
            log.error("Failed to create tenant tables for schema: {}", schemaName, e);
            throw new RuntimeException("Failed to create tenant tables", e);
        }
    }
}
