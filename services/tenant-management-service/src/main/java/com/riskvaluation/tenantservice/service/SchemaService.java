package com.riskvaluation.tenantservice.service;

/**
 * Service interface for PostgreSQL schema management.
 * 
 * Handles all schema-related operations for tenant data isolation:
 * - Schema creation for new tenants
 * - Schema deletion when tenants are removed
 * - Schema existence checks
 * - Schema name generation
 * 
 * Requirements Addressed:
 * - Requirement 8: Schema management and isolation
 */
public interface SchemaService {

    /**
     * Create a new PostgreSQL schema for a tenant.
     * 
     * Creates a schema with the naming convention: tenant_<id>
     * Initializes the schema with necessary tables and indexes.
     * 
     * @param tenantId the tenant ID (3-letter identifier)
     * @throws RuntimeException if schema creation fails
     * 
     * Validates: Requirements 8.1, 8.2
     */
    void createSchema(String tenantId);

    /**
     * Drop a PostgreSQL schema for a tenant.
     * 
     * Removes the schema and all its data. This operation is irreversible.
     * 
     * @param tenantId the tenant ID (3-letter identifier)
     * @throws RuntimeException if schema deletion fails
     * 
     * Validates: Requirements 8.3, 8.4
     */
    void dropSchema(String tenantId);

    /**
     * Check if a schema exists for a tenant.
     * 
     * @param tenantId the tenant ID (3-letter identifier)
     * @return true if schema exists, false otherwise
     * 
     * Validates: Requirements 8.5
     */
    boolean schemaExists(String tenantId);

    /**
     * Get the schema name for a tenant.
     * 
     * Returns the PostgreSQL schema name following the convention: tenant_<id>
     * 
     * @param tenantId the tenant ID (3-letter identifier)
     * @return the schema name (e.g., "tenant_abc")
     * 
     * Validates: Requirements 8.1
     */
    String getSchemaName(String tenantId);
}
