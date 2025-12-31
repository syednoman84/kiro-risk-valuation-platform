package com.riskvaluation.positionservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Event published when a tenant is successfully updated.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class TenantUpdatedEvent extends TenantEvent {

    private Map<String, Object> changes;
    private String tenantName;
    private String description;

    public TenantUpdatedEvent(String tenantId, Map<String, Object> changes, 
                             String tenantName, String description, 
                             String userId, String username) {
        super("TENANT_UPDATED", tenantId, userId, username);
        this.changes = changes;
        this.tenantName = tenantName;
        this.description = description;
    }
}
