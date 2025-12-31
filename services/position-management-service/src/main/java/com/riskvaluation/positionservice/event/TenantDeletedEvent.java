package com.riskvaluation.positionservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Event published when a tenant is successfully deleted.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class TenantDeletedEvent extends TenantEvent {

    private String deletedTenantId;

    public TenantDeletedEvent(String tenantId, String userId, String username) {
        super("TENANT_DELETED", tenantId, userId, username);
        this.deletedTenantId = tenantId;
    }
}
