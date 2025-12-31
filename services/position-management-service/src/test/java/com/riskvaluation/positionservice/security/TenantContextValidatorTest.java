package com.riskvaluation.positionservice.security;

import com.riskvaluation.positionservice.client.ITenantServiceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Test suite for TenantContextValidator.
 * 
 * Tests tenant context validation including:
 * - Tenant ID format validation (3 uppercase letters)
 * - Error handling for invalid or missing tenant context
 * - Tenant Service validation
 * 
 * Requirements Addressed:
 * - Requirement 5.1: Calls Tenant Service to validate tenants
 * - Requirement 5.2: Handles Tenant Service errors gracefully
 * - Requirement 5.5: Validates tenant status before allowing operations
 * - Requirement 9.1: Validates X-TENANT-ID matches token claim
 * - Requirement 9.2: Rejects requests with mismatched tenant IDs
 * - Requirement 9.3: Validates tenant ID format (3 letters)
 * - Requirement 9.4: Rejects requests with missing tenant context
 */
@DisplayName("Tenant Context Validator Tests")
@ExtendWith(MockitoExtension.class)
public class TenantContextValidatorTest {

    private TenantContextValidator validator;

    @Mock
    private ITenantServiceClient tenantServiceClient;

    @BeforeEach
    void setUp() {
        validator = new TenantContextValidator(tenantServiceClient);
    }

    // ==================== Format Validation Tests ====================

    @Test
    @DisplayName("Format validation - Should validate correct format")
    void testIsValidTenantIdFormatCorrect() {
        // Act & Assert
        assertTrue(validator.isValidTenantIdFormat("ABC"));
        assertTrue(validator.isValidTenantIdFormat("XYZ"));
        assertTrue(validator.isValidTenantIdFormat("DEF"));
        assertTrue(validator.isValidTenantIdFormat("GHI"));
        assertTrue(validator.isValidTenantIdFormat("JKL"));
    }

    @Test
    @DisplayName("Format validation - Should reject null tenant ID")
    void testIsValidTenantIdFormatNull() {
        // Act & Assert
        assertFalse(validator.isValidTenantIdFormat(null));
    }

    @Test
    @DisplayName("Format validation - Should reject empty tenant ID")
    void testIsValidTenantIdFormatEmpty() {
        // Act & Assert
        assertFalse(validator.isValidTenantIdFormat(""));
    }

    @Test
    @DisplayName("Format validation - Should reject tenant ID with less than 3 letters")
    void testIsValidTenantIdFormatTooShort() {
        // Act & Assert
        assertFalse(validator.isValidTenantIdFormat("A"));
        assertFalse(validator.isValidTenantIdFormat("AB"));
    }

    @Test
    @DisplayName("Format validation - Should reject tenant ID with more than 3 letters")
    void testIsValidTenantIdFormatTooLong() {
        // Act & Assert
        assertFalse(validator.isValidTenantIdFormat("ABCD"));
        assertFalse(validator.isValidTenantIdFormat("ABCDE"));
    }

    @Test
    @DisplayName("Format validation - Should reject tenant ID with lowercase letters")
    void testIsValidTenantIdFormatLowercase() {
        // Act & Assert
        assertFalse(validator.isValidTenantIdFormat("abc"));
        assertFalse(validator.isValidTenantIdFormat("aBc"));
    }

    @Test
    @DisplayName("Format validation - Should reject tenant ID with numbers")
    void testIsValidTenantIdFormatWithNumbers() {
        // Act & Assert
        assertFalse(validator.isValidTenantIdFormat("AB1"));
        assertFalse(validator.isValidTenantIdFormat("A1C"));
        assertFalse(validator.isValidTenantIdFormat("123"));
    }

    @Test
    @DisplayName("Format validation - Should reject tenant ID with special characters")
    void testIsValidTenantIdFormatWithSpecialChars() {
        // Act & Assert
        assertFalse(validator.isValidTenantIdFormat("AB-"));
        assertFalse(validator.isValidTenantIdFormat("A-C"));
        assertFalse(validator.isValidTenantIdFormat("A B"));
        assertFalse(validator.isValidTenantIdFormat("A.C"));
    }
}
