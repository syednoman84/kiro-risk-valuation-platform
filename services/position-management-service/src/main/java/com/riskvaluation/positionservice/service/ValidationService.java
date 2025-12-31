package com.riskvaluation.positionservice.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

/**
 * Service for validating position files and their contents.
 * Provides methods to validate ZIP structure, CSV files, columns, and data types.
 */
public interface ValidationService {
    
    /**
     * Validates that the uploaded file is a valid ZIP archive.
     * 
     * @param file the file to validate
     * @return ValidationResult indicating if the file is a valid ZIP
     */
    ValidationResult validateZipFile(MultipartFile file);
    
    /**
     * Validates that the ZIP file contains all required CSV files.
     * Required files: loans.csv, paymentschedule.csv, customfields.csv, rateschedule.csv
     * 
     * @param zipFile the ZIP file to validate
     * @return ValidationResult indicating if all required CSV files are present
     */
    ValidationResult validateRequiredCsvFiles(ZipFile zipFile);
    
    /**
     * Validates that a CSV file contains all required columns.
     * 
     * @param csvInputStream the CSV file input stream
     * @param fileName the name of the CSV file (for error reporting)
     * @param requiredColumns list of required column names
     * @return ValidationResult indicating if all required columns are present
     */
    ValidationResult validateCsvColumns(InputStream csvInputStream, String fileName, List<String> requiredColumns);
    
    /**
     * Validates that CSV columns have appropriate data types.
     * 
     * @param csvInputStream the CSV file input stream
     * @param fileName the name of the CSV file (for error reporting)
     * @param columnTypes map of column names to expected data types
     * @return ValidationResult indicating if all columns have valid data types
     */
    ValidationResult validateDataTypes(InputStream csvInputStream, String fileName, Map<String, String> columnTypes);
    
    /**
     * Validates that LOANID values are unique in the CSV file.
     * 
     * @param csvInputStream the CSV file input stream
     * @param fileName the name of the CSV file (for error reporting)
     * @return ValidationResult indicating if all LOANID values are unique
     */
    ValidationResult validateLoanIdUniqueness(InputStream csvInputStream, String fileName);
    
    /**
     * Validates that numeric fields contain valid numeric values.
     * 
     * @param csvInputStream the CSV file input stream
     * @param fileName the name of the CSV file (for error reporting)
     * @param numericColumns list of column names that should contain numeric values
     * @return ValidationResult indicating if all numeric fields are valid
     */
    ValidationResult validateNumericFields(InputStream csvInputStream, String fileName, List<String> numericColumns);
    
    /**
     * Validates that date fields contain valid date values.
     * 
     * @param csvInputStream the CSV file input stream
     * @param fileName the name of the CSV file (for error reporting)
     * @param dateColumns list of column names that should contain date values
     * @return ValidationResult indicating if all date fields are valid
     */
    ValidationResult validateDateFields(InputStream csvInputStream, String fileName, List<String> dateColumns);
}
