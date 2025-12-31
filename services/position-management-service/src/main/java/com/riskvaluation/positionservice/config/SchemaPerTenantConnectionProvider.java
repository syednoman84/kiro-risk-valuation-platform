package com.riskvaluation.positionservice.config;

import com.riskvaluation.positionservice.security.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Hibernate connection provider for schema-per-tenant multi-tenancy.
 * 
 * Routes database connections to the appropriate schema based on tenant ID.
 * Each tenant's data is isolated in their own schema.
 */
@Slf4j
public class SchemaPerTenantConnectionProvider implements MultiTenantConnectionProvider {

    private DataSource dataSource;
    private TenantContext tenantContext;

    /**
     * No-arg constructor required by Hibernate for instantiation.
     */
    public SchemaPerTenantConnectionProvider() {
    }

    /**
     * Constructor for Spring dependency injection.
     */
    public SchemaPerTenantConnectionProvider(DataSource dataSource, TenantContext tenantContext) {
        this.dataSource = dataSource;
        this.tenantContext = tenantContext;
    }

    /**
     * Get connection for specific tenant.
     * 
     * @param tenantIdentifier Tenant ID (3-letter string)
     * @return Database connection with schema set
     * @throws SQLException if connection fails
     */
    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        Connection connection = dataSource.getConnection();
        
        try {
            // Set schema for this connection
            // Tenant ID is already a 3-letter string, just convert to lowercase
            String schemaName = "tenant_" + tenantIdentifier.toLowerCase();
            connection.createStatement().execute("SET search_path TO " + schemaName);
            log.debug("Connection routed to schema: {}", schemaName);
        } catch (SQLException e) {
            log.error("Failed to set schema for tenant: {}", tenantIdentifier, e);
            connection.close();
            throw e;
        }

        return connection;
    }

    /**
     * Release connection back to pool.
     * 
     * @param tenantIdentifier Tenant ID
     * @param connection Connection to release
     * @throws SQLException if release fails
     */
    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        try {
            // Reset to public schema before returning to pool
            connection.createStatement().execute("SET search_path TO public");
            connection.close();
        } catch (SQLException e) {
            log.error("Failed to release connection for tenant: {}", tenantIdentifier, e);
            throw e;
        }
    }

    /**
     * Get any connection (for operations that don't require tenant context).
     * 
     * @return Database connection
     * @throws SQLException if connection fails
     */
    @Override
    public Connection getAnyConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /**
     * Release any connection.
     * 
     * @param connection Connection to release
     * @throws SQLException if release fails
     */
    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    /**
     * Check if provider supports aggressive release.
     * 
     * @return true if aggressive release is supported
     */
    @Override
    public boolean supportsAggressiveRelease() {
        return true;
    }

    /**
     * Check if this is the default tenant connection provider.
     * 
     * @return false (this is a multi-tenant provider)
     */
    @Override
    public boolean isUnwrappableAs(Class unwrapType) {
        return false;
    }

    /**
     * Unwrap to specific type.
     * 
     * @param unwrapType Type to unwrap to
     * @return Unwrapped object
     */
    @Override
    public <T> T unwrap(Class<T> unwrapType) {
        return null;
    }
}
