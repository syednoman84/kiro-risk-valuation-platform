package com.riskvaluation.positionservice.exception;

/**
 * Exception for tenant context validation and processing errors.
 * 
 * This exception is thrown when:
 * - Tenant context is missing from request or token
 * - Tenant ID format is invalid
 * - Tenant IDs in header and token do not match
 * - Tenant context cannot be extracted from token
 * 
 * Requirements Addressed:
 * - Requirement 9.1: Validates X-TENANT-ID matches token claim
 * - Requirement 9.2: Rejects requests with mismatched tenant IDs
 * - Requirement 9.3: Validates tenant ID format (3 letters)
 * - Requirement 9.4: Rejects requests with missing tenant context
 */
public class TenantContextException extends PositionServiceException {

    public TenantContextException(String errorCode, String message) {
        super(errorCode, message);
    }

    public TenantContextException(String errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
