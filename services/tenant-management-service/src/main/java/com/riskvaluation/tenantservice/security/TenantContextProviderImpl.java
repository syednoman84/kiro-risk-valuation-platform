package com.riskvaluation.tenantservice.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Thread-local implementation of TenantContextProvider.
 * 
 * Uses ThreadLocal to store tenant context for the current request thread.
 * This allows tenant ID to be accessed from any layer of the application
 * without passing it as a parameter.
 */
@Slf4j
@Component
public class TenantContextProviderImpl implements TenantContextProvider {

    private static final ThreadLocal<String> tenantIdHolder = new ThreadLocal<>();

    @Override
    public void setTenantId(String tenantId) {
        if (tenantId != null) {
            tenantIdHolder.set(tenantId);
            log.debug("Tenant context set: {}", tenantId);
        }
    }

    @Override
    public String getTenantId() {
        return tenantIdHolder.get();
    }

    @Override
    public boolean isSet() {
        return tenantIdHolder.get() != null;
    }

    @Override
    public void clearTenantId() {
        tenantIdHolder.remove();
        log.debug("Tenant context cleared");
    }
}
