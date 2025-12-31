package com.riskvaluation.positionservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Event published when a tenant is successfully created.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class TenantCreatedEvent extends TenantEvent {

    private String tenantName;
    private String schemaName;
    private String description;

    public TenantCreatedEvent(String tenantId, String tenantName, String schemaName, 
                             String description, String userId, String username) {
        super("TENANT_CREATED", tenantId, userId, username);
        this.tenantName = tenantName;
        this.schemaName = schemaName;
        this.description = description;
    }
}
