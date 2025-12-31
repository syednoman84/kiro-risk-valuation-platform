package com.riskvaluation.positionservice.config;

import com.riskvaluation.positionservice.security.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;

/**
 * Hibernate resolver for determining the current tenant identifier.
 * 
 * Extracts tenant ID from TenantContext (set by JWT authentication filter).
 * The tenant ID is used as the schema name for schema-per-tenant multi-tenancy.
 * Tenant ID is a 3-letter string (e.g., "ABC", "XYZ").
 */
@Slf4j
@RequiredArgsConstructor
public class SchemaPerTenantIdentifierResolver implements CurrentTenantIdentifierResolver {

    private final TenantContext tenantContext;

    /**
     * Resolve the current tenant identifier.
     * 
     * @return Tenant ID as string (used as schema name)
     */
    @Override
    public String resolveCurrentTenantIdentifier() {
        String tenantId = tenantContext.getTenantId();
        
        if (tenantId == null) {
            log.warn("Tenant context is not set, using default schema");
            return "public";  // Fallback to public schema
        }

        String schemaName = "tenant_" + tenantId.toLowerCase();
        log.debug("Resolved tenant schema: {}", schemaName);
        return schemaName;
    }

    /**
     * Validate if tenant identifier is required.
     * 
     * @return true if tenant identifier is required
     */
    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }
}
