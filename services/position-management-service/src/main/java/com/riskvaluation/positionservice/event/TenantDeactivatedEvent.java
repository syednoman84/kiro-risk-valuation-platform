package com.riskvaluation.positionservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Event published when a tenant is successfully deactivated.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class TenantDeactivatedEvent extends TenantEvent {

    private String tenantName;

    public TenantDeactivatedEvent(String tenantId, String tenantName, String userId, String username) {
        super("TENANT_DEACTIVATED", tenantId, userId, username);
        this.tenantName = tenantName;
    }
}
