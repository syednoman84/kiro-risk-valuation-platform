package com.riskvaluation.positionservice.entity;

/**
 * Enum representing the type of action performed on a position file.
 */
public enum AuditAction {
    UPLOAD,
    UPDATE,
    DELETE,
    MARK_AS_USED,
    MARK_AS_UNUSED,
    ACCESS
}
