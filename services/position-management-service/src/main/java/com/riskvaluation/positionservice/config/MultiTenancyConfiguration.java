package com.riskvaluation.positionservice.config;

import com.riskvaluation.positionservice.security.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateProperties;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateSettings;
import org.springframework.boot.autoconfigure.orm.jpa.JpaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * Configuration for schema-per-tenant multi-tenancy using Hibernate.
 * 
 * Each tenant gets their own database schema for complete data isolation.
 * Tenant identification is extracted from JWT token and stored in TenantContext.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class MultiTenancyConfiguration {

    private final TenantContext tenantContext;
    private final DataSource dataSource;

    /**
     * Configure Hibernate for schema-per-tenant multi-tenancy.
     * 
     * Note: Multi-tenancy is configured via beans (currentTenantIdentifierResolver and multiTenantConnectionProvider)
     * rather than string-based class names to ensure proper Spring dependency injection.
     * 
     * @param jpaProperties JPA properties
     * @param hibernateProperties Hibernate properties
     * @return Map of Hibernate properties
     */
    @Bean
    public Map<String, Object> hibernateProperties(
            JpaProperties jpaProperties,
            HibernateProperties hibernateProperties) {
        
        Map<String, Object> properties = new HashMap<>(
                hibernateProperties.determineHibernateProperties(
                        jpaProperties.getProperties(),
                        new HibernateSettings()
                )
        );

        // Enable multi-tenancy - beans will be auto-discovered by Hibernate
        properties.put("hibernate.multiTenancy", "SCHEMA");
        
        // Don't try to instantiate connection provider via reflection
        // We're providing it as a Spring bean instead
        properties.remove("hibernate.multi_tenant_connection_provider");
        properties.remove("hibernate.tenant_identifier_resolver");

        log.info("Multi-tenancy configuration enabled with SCHEMA strategy");
        return properties;
    }

    /**
     * Resolver for determining current tenant identifier.
     * 
     * Extracts tenant ID from TenantContext (set by JWT filter).
     */
    @Bean
    public CurrentTenantIdentifierResolver currentTenantIdentifierResolver() {
        return new SchemaPerTenantIdentifierResolver(tenantContext);
    }

    /**
     * Connection provider for schema-per-tenant multi-tenancy.
     * 
     * Routes connections to appropriate schema based on tenant ID.
     */
    @Bean
    public MultiTenantConnectionProvider multiTenantConnectionProvider() {
        return new SchemaPerTenantConnectionProvider(dataSource, tenantContext);
    }
}
