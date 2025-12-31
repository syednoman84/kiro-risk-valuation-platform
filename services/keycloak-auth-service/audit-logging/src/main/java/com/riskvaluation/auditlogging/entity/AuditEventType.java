package com.riskvaluation.auditlogging.entity;

/**
 * Enumeration of audit event types that can be logged in the system.
 */
public enum AuditEventType {
    LOGIN("User login"),
    LOGOUT("User logout"),
    ROLE_ASSIGNMENT("Role assigned to user"),
    ROLE_CHANGE("User role changed"),
    USER_DEACTIVATION("User account deactivated"),
    PERMISSION_DENIED("Permission denied for user"),
    TOKEN_REFRESH("Token refreshed"),
    SERVICE_CALL("Service-to-service call"),
    DATA_ACCESS("Data accessed by user");

    private final String description;

    AuditEventType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
