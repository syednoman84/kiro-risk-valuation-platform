package com.riskvaluation.positionservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ValidationService implementation.
 */
@DisplayName("ValidationService Unit Tests")
class ValidationServiceTest {
    
    private ValidationService validationService;
    
    @BeforeEach
    void setUp() {
        validationService = new ValidationServiceImpl();
    }
    
    // ==================== ZIP File Validation Tests ====================
    
    @Test
    @DisplayName("Should validate a valid ZIP file")
    void testValidateZipFile_ValidZip() {
        MultipartFile zipFile = createValidZipFile();
        ValidationResult result = validationService.validateZipFile(zipFile);
        
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
    }
    
    @Test
    @DisplayName("Should reject an empty file")
    void testValidateZipFile_EmptyFile() {
        MultipartFile emptyFile = new MockMultipartFile("file", new byte[0]);
        ValidationResult result = validationService.validateZipFile(emptyFile);
        
        assertFalse(result.isValid());
        assertFalse(result.getErrors().isEmpty());
        assertEquals("EMPTY_FILE", result.getErrors().get(0).getType());
    }
    
    @Test
    @DisplayName("Should reject a non-ZIP file")
    void testValidateZipFile_InvalidZip() {
        MultipartFile invalidFile = new MockMultipartFile("file", "test.txt", "text/plain", "not a zip".getBytes());
        ValidationResult result = validationService.validateZipFile(invalidFile);
        
        assertFalse(result.isValid());
        assertFalse(result.getErrors().isEmpty());
        assertEquals("INVALID_FILE_FORMAT", result.getErrors().get(0).getType());
    }
    
    // ==================== Required CSV Files Validation Tests ====================
    
    @Test
    @DisplayName("Should validate ZIP with all required CSV files")
    void testValidateRequiredCsvFiles_AllPresent() throws IOException {
        MultipartFile zipFile = createValidZipFile();
        java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(zipFile.getInputStream());
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(createTempFile(zipFile));
        
        ValidationResult result = validationService.validateRequiredCsvFiles(zf);
        
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
        zf.close();
        zis.close();
    }
    
    @Test
    @DisplayName("Should reject ZIP missing required CSV files")
    void testValidateRequiredCsvFiles_MissingFiles() throws IOException {
        MultipartFile zipFile = createZipWithMissingFiles();
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(createTempFile(zipFile));
        
        ValidationResult result = validationService.validateRequiredCsvFiles(zf);
        
        assertFalse(result.isValid());
        assertFalse(result.getErrors().isEmpty());
        assertTrue(result.getErrors().stream()
                .anyMatch(e -> "MISSING_CSV_FILE".equals(e.getType())));
        zf.close();
    }
    
    // ==================== CSV Column Validation Tests ====================
    
    @Test
    @DisplayName("Should validate CSV with all required columns")
    void testValidateCsvColumns_AllPresent() {
        String csvContent = "LOANID,POSITIONDATE,CURRENTLOANBALANCE\n" +
                "LOAN001,2024-01-15,100000\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        List<String> requiredColumns = List.of("LOANID", "POSITIONDATE", "CURRENTLOANBALANCE");
        ValidationResult result = validationService.validateCsvColumns(csvStream, "loans.csv", requiredColumns);
        
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
    }
    
    @Test
    @DisplayName("Should reject CSV missing required columns")
    void testValidateCsvColumns_MissingColumns() {
        String csvContent = "LOANID,POSITIONDATE\n" +
                "LOAN001,2024-01-15\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        List<String> requiredColumns = List.of("LOANID", "POSITIONDATE", "CURRENTLOANBALANCE");
        ValidationResult result = validationService.validateCsvColumns(csvStream, "loans.csv", requiredColumns);
        
        assertFalse(result.isValid());
        assertFalse(result.getErrors().isEmpty());
        assertTrue(result.getErrors().stream()
                .anyMatch(e -> "MISSING_COLUMN".equals(e.getType()) && 
                        "CURRENTLOANBALANCE".equals(e.getColumnName())));
    }
    
    @Test
    @DisplayName("Should reject empty CSV file")
    void testValidateCsvColumns_EmptyFile() {
        String csvContent = "";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        List<String> requiredColumns = List.of("LOANID");
        ValidationResult result = validationService.validateCsvColumns(csvStream, "loans.csv", requiredColumns);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream()
                .anyMatch(e -> "EMPTY_CSV_FILE".equals(e.getType())));
    }
    
    // ==================== Numeric Fields Validation Tests ====================
    
    @Test
    @DisplayName("Should validate CSV with valid numeric fields")
    void testValidateNumericFields_Valid() {
        String csvContent = "LOANID,AMOUNT,RATE\n" +
                "LOAN001,100000.50,5.25\n" +
                "LOAN002,250000,3.75\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        List<String> numericColumns = List.of("AMOUNT", "RATE");
        ValidationResult result = validationService.validateNumericFields(csvStream, "loans.csv", numericColumns);
        
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
    }
    
    @Test
    @DisplayName("Should reject CSV with invalid numeric fields")
    void testValidateNumericFields_Invalid() {
        String csvContent = "LOANID,AMOUNT,RATE\n" +
                "LOAN001,not_a_number,5.25\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        List<String> numericColumns = List.of("AMOUNT", "RATE");
        ValidationResult result = validationService.validateNumericFields(csvStream, "loans.csv", numericColumns);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream()
                .anyMatch(e -> "INVALID_NUMERIC_VALUE".equals(e.getType())));
    }
    
    @Test
    @DisplayName("Should allow empty numeric fields")
    void testValidateNumericFields_EmptyAllowed() {
        String csvContent = "LOANID,AMOUNT,RATE\n" +
                "LOAN001,,5.25\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        List<String> numericColumns = List.of("AMOUNT", "RATE");
        ValidationResult result = validationService.validateNumericFields(csvStream, "loans.csv", numericColumns);
        
        assertTrue(result.isValid());
    }
    
    // ==================== Date Fields Validation Tests ====================
    
    @Test
    @DisplayName("Should validate CSV with valid date fields")
    void testValidateDateFields_Valid() {
        String csvContent = "LOANID,POSITIONDATE,MATURITYDATE\n" +
                "LOAN001,2024-01-15,2025-01-15\n" +
                "LOAN002,2024-02-20,2026-02-20\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        List<String> dateColumns = List.of("POSITIONDATE", "MATURITYDATE");
        ValidationResult result = validationService.validateDateFields(csvStream, "loans.csv", dateColumns);
        
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
    }
    
    @Test
    @DisplayName("Should reject CSV with invalid date fields")
    void testValidateDateFields_Invalid() {
        String csvContent = "LOANID,POSITIONDATE,MATURITYDATE\n" +
                "LOAN001,2024-01-15,invalid-date\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        List<String> dateColumns = List.of("POSITIONDATE", "MATURITYDATE");
        ValidationResult result = validationService.validateDateFields(csvStream, "loans.csv", dateColumns);
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream()
                .anyMatch(e -> "INVALID_DATE_VALUE".equals(e.getType())));
    }
    
    @Test
    @DisplayName("Should allow empty date fields")
    void testValidateDateFields_EmptyAllowed() {
        String csvContent = "LOANID,POSITIONDATE,MATURITYDATE\n" +
                "LOAN001,2024-01-15,\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        List<String> dateColumns = List.of("POSITIONDATE", "MATURITYDATE");
        ValidationResult result = validationService.validateDateFields(csvStream, "loans.csv", dateColumns);
        
        assertTrue(result.isValid());
    }
    
    // ==================== Loan ID Uniqueness Validation Tests ====================
    
    @Test
    @DisplayName("Should validate CSV with unique loan IDs")
    void testValidateLoanIdUniqueness_Unique() {
        String csvContent = "LOANID,AMOUNT\n" +
                "LOAN001,100000\n" +
                "LOAN002,200000\n" +
                "LOAN003,300000\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        ValidationResult result = validationService.validateLoanIdUniqueness(csvStream, "loans.csv");
        
        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
    }
    
    @Test
    @DisplayName("Should reject CSV with duplicate loan IDs")
    void testValidateLoanIdUniqueness_Duplicates() {
        String csvContent = "LOANID,AMOUNT\n" +
                "LOAN001,100000\n" +
                "LOAN002,200000\n" +
                "LOAN001,300000\n";
        InputStream csvStream = new ByteArrayInputStream(csvContent.getBytes());
        
        ValidationResult result = validationService.validateLoanIdUniqueness(csvStream, "loans.csv");
        
        assertFalse(result.isValid());
        assertTrue(result.getErrors().stream()
                .anyMatch(e -> "DUPLICATE_LOAN_ID".equals(e.getType())));
    }
    
    // ==================== Helper Methods ====================
    
    private java.io.File createTempFile(MultipartFile file) throws IOException {
        java.io.File tempFile = java.io.File.createTempFile("test", ".zip");
        tempFile.deleteOnExit();
        file.transferTo(tempFile);
        return tempFile;
    }
    
    private MultipartFile createValidZipFile() {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ZipOutputStream zos = new ZipOutputStream(baos);
            
            // Add required CSV files
            addZipEntry(zos, "loans.csv", "LOANID,POSITIONDATE\nLOAN001,2024-01-15\n");
            addZipEntry(zos, "paymentschedule.csv", "LOANID,POSITIONDATE\nLOAN001,2024-01-15\n");
            addZipEntry(zos, "customfields.csv", "LOANID,POSITIONDATE\nLOAN001,2024-01-15\n");
            addZipEntry(zos, "rateschedule.csv", "LOANID,POSITIONDATE\nLOAN001,2024-01-15\n");
            
            zos.close();
            return new MockMultipartFile("file", "test.zip", "application/zip", baos.toByteArray());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    
    private MultipartFile createZipWithMissingFiles() {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ZipOutputStream zos = new ZipOutputStream(baos);
            
            // Add only some CSV files
            addZipEntry(zos, "loans.csv", "LOANID,POSITIONDATE\nLOAN001,2024-01-15\n");
            addZipEntry(zos, "paymentschedule.csv", "LOANID,POSITIONDATE\nLOAN001,2024-01-15\n");
            
            zos.close();
            return new MockMultipartFile("file", "test.zip", "application/zip", baos.toByteArray());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    
    private void addZipEntry(ZipOutputStream zos, String fileName, String content) throws IOException {
        ZipEntry entry = new ZipEntry(fileName);
        zos.putNextEntry(entry);
        zos.write(content.getBytes());
        zos.closeEntry();
    }
}
