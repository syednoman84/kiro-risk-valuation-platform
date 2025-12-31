package com.riskvaluation.tenantservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Implementation of SchemaService for PostgreSQL schema management.
 * 
 * Handles creation, deletion, and validation of tenant-specific schemas.
 * Uses JdbcTemplate for direct SQL execution to manage schemas.
 */
@Slf4j
@Service
public class SchemaServiceImpl implements SchemaService {

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public SchemaServiceImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Create a new PostgreSQL schema for a tenant.
     * 
     * Schema naming convention: tenant_<id> (e.g., tenant_abc)
     * 
     * @param tenantId the tenant ID (3-letter identifier)
     * @throws RuntimeException if schema creation fails
     */
    @Override
    public void createSchema(String tenantId) {
        String schemaName = getSchemaName(tenantId);
        
        try {
            // Check if schema already exists
            if (schemaExists(tenantId)) {
                log.warn("Schema {} already exists for tenant {}", schemaName, tenantId);
                return;
            }
            
            // Create the schema
            String createSchemaSql = String.format("CREATE SCHEMA IF NOT EXISTS %s", schemaName);
            jdbcTemplate.execute(createSchemaSql);
            
            log.info("Successfully created schema {} for tenant {}", schemaName, tenantId);
        } catch (Exception e) {
            log.error("Failed to create schema {} for tenant {}: {}", schemaName, tenantId, e.getMessage(), e);
            throw new RuntimeException(String.format("Failed to create schema for tenant %s: %s", tenantId, e.getMessage()), e);
        }
    }

    /**
     * Drop a PostgreSQL schema for a tenant.
     * 
     * Removes the schema and all its data. This operation is irreversible.
     * 
     * @param tenantId the tenant ID (3-letter identifier)
     * @throws RuntimeException if schema deletion fails
     */
    @Override
    public void dropSchema(String tenantId) {
        String schemaName = getSchemaName(tenantId);
        
        try {
            // Check if schema exists before attempting to drop
            if (!schemaExists(tenantId)) {
                log.warn("Schema {} does not exist for tenant {}, skipping drop", schemaName, tenantId);
                return;
            }
            
            // Drop the schema with CASCADE to remove all objects
            String dropSchemaSql = String.format("DROP SCHEMA IF EXISTS %s CASCADE", schemaName);
            jdbcTemplate.execute(dropSchemaSql);
            
            log.info("Successfully dropped schema {} for tenant {}", schemaName, tenantId);
        } catch (Exception e) {
            log.error("Failed to drop schema {} for tenant {}: {}", schemaName, tenantId, e.getMessage(), e);
            throw new RuntimeException(String.format("Failed to drop schema for tenant %s: %s", tenantId, e.getMessage()), e);
        }
    }

    /**
     * Check if a schema exists for a tenant.
     * 
     * @param tenantId the tenant ID (3-letter identifier)
     * @return true if schema exists, false otherwise
     */
    @Override
    public boolean schemaExists(String tenantId) {
        String schemaName = getSchemaName(tenantId);
        
        try {
            String checkSchemaSql = 
                "SELECT EXISTS (SELECT 1 FROM information_schema.schemata WHERE schema_name = ?)";
            
            Boolean exists = jdbcTemplate.queryForObject(checkSchemaSql, Boolean.class, schemaName);
            return exists != null && exists;
        } catch (Exception e) {
            log.error("Failed to check if schema {} exists for tenant {}: {}", schemaName, tenantId, e.getMessage());
            return false;
        }
    }

    /**
     * Get the schema name for a tenant.
     * 
     * Returns the PostgreSQL schema name following the convention: tenant_<id>
     * 
     * @param tenantId the tenant ID (3-letter identifier)
     * @return the schema name (e.g., "tenant_abc")
     */
    @Override
    public String getSchemaName(String tenantId) {
        return String.format("tenant_%s", tenantId.toLowerCase());
    }
}
