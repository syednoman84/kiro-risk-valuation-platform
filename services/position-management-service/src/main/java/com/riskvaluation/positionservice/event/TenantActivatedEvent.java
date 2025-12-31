package com.riskvaluation.positionservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Event published when a tenant is successfully activated.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class TenantActivatedEvent extends TenantEvent {

    private String tenantName;

    public TenantActivatedEvent(String tenantId, String tenantName, String userId, String username) {
        super("TENANT_ACTIVATED", tenantId, userId, username);
        this.tenantName = tenantName;
    }
}
