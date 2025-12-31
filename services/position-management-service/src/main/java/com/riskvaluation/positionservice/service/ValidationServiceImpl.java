package com.riskvaluation.positionservice.service;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Implementation of ValidationService for validating position files.
 * Handles ZIP structure validation, CSV file validation, and data type validation.
 */
@Slf4j
@Service
public class ValidationServiceImpl implements ValidationService {
    
    private static final List<String> REQUIRED_CSV_FILES = List.of(
            "loans.csv",
            "paymentschedule.csv",
            "customfields.csv",
            "rateschedule.csv"
    );
    
    private static final Map<String, List<String>> REQUIRED_COLUMNS = Map.ofEntries(
            Map.entry("loans.csv", List.of("LOANID", "POSITIONDATE", "CURRENTLOANBALANCE", 
                    "ORIGINALLOANBALANCE", "TERM", "MATURITYDATE", "INTERESTRATE")),
            Map.entry("paymentschedule.csv", List.of("LOANID", "POSITIONDATE", "STARTDATE", 
                    "ENDDATE", "INTERESTRATE", "FREQUENCY", "PAYMENTTYPE", "NUMPAYMENTS", "AMOUNT")),
            Map.entry("customfields.csv", List.of("LOANID", "POSITIONDATE")),
            Map.entry("rateschedule.csv", List.of("LOANID", "POSITIONDATE", "TERM", 
                    "INITIALFIXEDRATEPERIOD", "INITIALINTERESTRATE", "INDEX", "MARGIN", 
                    "RATECAP", "ADJUSTMENTFREQUENCY"))
    );
    
    private static final Map<String, List<String>> NUMERIC_COLUMNS = Map.ofEntries(
            Map.entry("loans.csv", List.of("CURRENTLOANBALANCE", "ORIGINALLOANBALANCE", 
                    "TERM", "INTERESTRATE")),
            Map.entry("paymentschedule.csv", List.of("INTERESTRATE", "NUMPAYMENTS", "AMOUNT")),
            Map.entry("rateschedule.csv", List.of("TERM", "INITIALFIXEDRATEPERIOD", 
                    "INITIALINTERESTRATE", "MARGIN", "RATECAP"))
    );
    
    private static final Map<String, List<String>> DATE_COLUMNS = Map.ofEntries(
            Map.entry("loans.csv", List.of("POSITIONDATE", "MATURITYDATE")),
            Map.entry("paymentschedule.csv", List.of("POSITIONDATE", "STARTDATE", "ENDDATE")),
            Map.entry("customfields.csv", List.of("POSITIONDATE")),
            Map.entry("rateschedule.csv", List.of("POSITIONDATE"))
    );
    
    @Override
    public ValidationResult validateZipFile(MultipartFile file) {
        try {
            // Check if file is empty
            if (file.isEmpty()) {
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("EMPTY_FILE")
                                .description("Uploaded file is empty")
                                .build()
                );
            }
            
            // Check for ZIP file magic number (PK)
            byte[] buffer = new byte[2];
            try (java.io.InputStream is = file.getInputStream()) {
                int bytesRead = is.read(buffer);
                if (bytesRead < 2 || buffer[0] != 0x50 || buffer[1] != 0x4B) {
                    // Not a ZIP file (magic number should be 'PK')
                    return ValidationResult.failure(
                            ValidationResult.ValidationErrorDetail.builder()
                                    .type("INVALID_FILE_FORMAT")
                                    .description("File is not a valid ZIP archive")
                                    .build()
                    );
                }
            }
            
            // Try to open as ZIP file using ZipInputStream for validation
            try (java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(file.getInputStream())) {
                // Try to read the first entry to validate it's a valid ZIP
                zis.getNextEntry();
                return ValidationResult.success();
            }
        } catch (IOException e) {
            log.warn("File is not a valid ZIP archive: {}", e.getMessage());
            return ValidationResult.failure(
                    ValidationResult.ValidationErrorDetail.builder()
                            .type("INVALID_FILE_FORMAT")
                            .description("File is not a valid ZIP archive")
                            .build()
            );
        }
    }
    
    @Override
    public ValidationResult validateRequiredCsvFiles(ZipFile zipFile) {
        List<ValidationResult.ValidationErrorDetail> errors = new ArrayList<>();
        
        for (String requiredFile : REQUIRED_CSV_FILES) {
            ZipEntry entry = zipFile.getEntry(requiredFile);
            if (entry == null) {
                errors.add(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("MISSING_CSV_FILE")
                                .csvFile(requiredFile)
                                .description("Required CSV file '" + requiredFile + "' is missing from ZIP archive")
                                .build()
                );
            }
        }
        
        if (errors.isEmpty()) {
            return ValidationResult.success();
        } else {
            return ValidationResult.failure(errors);
        }
    }
    
    @Override
    public ValidationResult validateCsvColumns(InputStream csvInputStream, String fileName, List<String> requiredColumns) {
        try {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader reader = new CSVReaderBuilder(new InputStreamReader(csvInputStream))
                    .withCSVParser(parser)
                    .build();
            
            String[] headers;
            try {
                headers = reader.readNext();
            } catch (CsvValidationException e) {
                log.error("Error reading CSV headers from {}: {}", fileName, e.getMessage());
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("CSV_READ_ERROR")
                                .csvFile(fileName)
                                .description("Error reading CSV file: " + e.getMessage())
                                .build()
                );
            }
            
            if (headers == null) {
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("EMPTY_CSV_FILE")
                                .csvFile(fileName)
                                .description("CSV file '" + fileName + "' is empty or has no headers")
                                .build()
                );
            }
            
            Set<String> headerSet = new HashSet<>(Arrays.asList(headers));
            List<ValidationResult.ValidationErrorDetail> errors = new ArrayList<>();
            
            for (String requiredColumn : requiredColumns) {
                if (!headerSet.contains(requiredColumn)) {
                    errors.add(
                            ValidationResult.ValidationErrorDetail.builder()
                                    .type("MISSING_COLUMN")
                                    .csvFile(fileName)
                                    .columnName(requiredColumn)
                                    .description("Required column '" + requiredColumn + "' is missing from " + fileName)
                                    .build()
                    );
                }
            }
            
            if (errors.isEmpty()) {
                return ValidationResult.success();
            } else {
                return ValidationResult.failure(errors);
            }
        } catch (IOException e) {
            log.error("Error reading CSV file {}: {}", fileName, e.getMessage());
            return ValidationResult.failure(
                    ValidationResult.ValidationErrorDetail.builder()
                            .type("CSV_READ_ERROR")
                            .csvFile(fileName)
                            .description("Error reading CSV file: " + e.getMessage())
                            .build()
            );
        }
    }
    
    @Override
    public ValidationResult validateDataTypes(InputStream csvInputStream, String fileName, Map<String, String> columnTypes) {
        try {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader reader = new CSVReaderBuilder(new InputStreamReader(csvInputStream))
                    .withCSVParser(parser)
                    .build();
            
            String[] headers;
            try {
                headers = reader.readNext();
            } catch (CsvValidationException e) {
                log.error("Error reading CSV headers from {}: {}", fileName, e.getMessage());
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("CSV_READ_ERROR")
                                .csvFile(fileName)
                                .description("Error reading CSV file: " + e.getMessage())
                                .build()
                );
            }
            
            if (headers == null) {
                return ValidationResult.success(); // No data to validate
            }
            
            Map<String, Integer> columnIndexMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                columnIndexMap.put(headers[i], i);
            }
            
            List<ValidationResult.ValidationErrorDetail> errors = new ArrayList<>();
            String[] row;
            int rowNumber = 2; // Start at 2 because row 1 is headers
            
            try {
                while ((row = reader.readNext()) != null) {
                for (Map.Entry<String, String> entry : columnTypes.entrySet()) {
                    String columnName = entry.getKey();
                    String dataType = entry.getValue();
                    
                    Integer columnIndex = columnIndexMap.get(columnName);
                    if (columnIndex != null && columnIndex < row.length) {
                        String value = row[columnIndex];
                        
                        if (!isValidDataType(value, dataType)) {
                            errors.add(
                                    ValidationResult.ValidationErrorDetail.builder()
                                            .type("INVALID_DATA_TYPE")
                                            .csvFile(fileName)
                                            .rowNumber(rowNumber)
                                            .columnName(columnName)
                                            .value(value)
                                            .expectedType(dataType)
                                            .description("Value '" + value + "' is not a valid " + dataType)
                                            .build()
                            );
                        }
                    }
                }
                    rowNumber++;
                }
            } catch (CsvValidationException e) {
                log.error("Error reading CSV data from {}: {}", fileName, e.getMessage());
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("CSV_READ_ERROR")
                                .csvFile(fileName)
                                .description("Error reading CSV file: " + e.getMessage())
                                .build()
                );
            }
            
            if (errors.isEmpty()) {
                return ValidationResult.success();
            } else {
                return ValidationResult.failure(errors);
            }
        } catch (IOException e) {
            log.error("Error validating data types in {}: {}", fileName, e.getMessage());
            return ValidationResult.failure(
                    ValidationResult.ValidationErrorDetail.builder()
                            .type("CSV_READ_ERROR")
                            .csvFile(fileName)
                            .description("Error reading CSV file: " + e.getMessage())
                            .build()
            );
        }
    }
    
    @Override
    public ValidationResult validateLoanIdUniqueness(InputStream csvInputStream, String fileName) {
        try {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader reader = new CSVReaderBuilder(new InputStreamReader(csvInputStream))
                    .withCSVParser(parser)
                    .build();
            
            String[] headers;
            try {
                headers = reader.readNext();
            } catch (CsvValidationException e) {
                log.error("Error reading CSV headers from {}: {}", fileName, e.getMessage());
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("CSV_READ_ERROR")
                                .csvFile(fileName)
                                .description("Error reading CSV file: " + e.getMessage())
                                .build()
                );
            }
            
            if (headers == null) {
                return ValidationResult.success(); // No data to validate
            }
            
            Integer loanIdIndex = null;
            for (int i = 0; i < headers.length; i++) {
                if ("LOANID".equals(headers[i])) {
                    loanIdIndex = i;
                    break;
                }
            }
            
            if (loanIdIndex == null) {
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("MISSING_COLUMN")
                                .csvFile(fileName)
                                .columnName("LOANID")
                                .description("LOANID column not found in " + fileName)
                                .build()
                );
            }
            
            Set<String> seenLoanIds = new HashSet<>();
            List<ValidationResult.ValidationErrorDetail> errors = new ArrayList<>();
            String[] row;
            int rowNumber = 2;
            
            try {
                while ((row = reader.readNext()) != null) {
                if (loanIdIndex < row.length) {
                    String loanId = row[loanIdIndex];
                    
                    if (loanId != null && !loanId.trim().isEmpty()) {
                        if (seenLoanIds.contains(loanId)) {
                            errors.add(
                                    ValidationResult.ValidationErrorDetail.builder()
                                            .type("DUPLICATE_LOAN_ID")
                                            .csvFile(fileName)
                                            .rowNumber(rowNumber)
                                            .columnName("LOANID")
                                            .value(loanId)
                                            .description("Duplicate LOANID '" + loanId + "' found in " + fileName)
                                            .build()
                            );
                        } else {
                            seenLoanIds.add(loanId);
                        }
                    }
                }
                    rowNumber++;
                }
            } catch (CsvValidationException e) {
                log.error("Error reading CSV data from {}: {}", fileName, e.getMessage());
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("CSV_READ_ERROR")
                                .csvFile(fileName)
                                .description("Error reading CSV file: " + e.getMessage())
                                .build()
                );
            }
            
            if (errors.isEmpty()) {
                return ValidationResult.success();
            } else {
                return ValidationResult.failure(errors);
            }
        } catch (IOException e) {
            log.error("Error validating loan ID uniqueness in {}: {}", fileName, e.getMessage());
            return ValidationResult.failure(
                    ValidationResult.ValidationErrorDetail.builder()
                            .type("CSV_READ_ERROR")
                            .csvFile(fileName)
                            .description("Error reading CSV file: " + e.getMessage())
                            .build()
            );
        }
    }
    
    @Override
    public ValidationResult validateNumericFields(InputStream csvInputStream, String fileName, List<String> numericColumns) {
        try {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader reader = new CSVReaderBuilder(new InputStreamReader(csvInputStream))
                    .withCSVParser(parser)
                    .build();
            
            String[] headers;
            try {
                headers = reader.readNext();
            } catch (CsvValidationException e) {
                log.error("Error reading CSV headers from {}: {}", fileName, e.getMessage());
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("CSV_READ_ERROR")
                                .csvFile(fileName)
                                .description("Error reading CSV file: " + e.getMessage())
                                .build()
                );
            }
            
            if (headers == null) {
                return ValidationResult.success(); // No data to validate
            }
            
            Map<String, Integer> columnIndexMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                columnIndexMap.put(headers[i], i);
            }
            
            List<ValidationResult.ValidationErrorDetail> errors = new ArrayList<>();
            String[] row;
            int rowNumber = 2;
            
            try {
                while ((row = reader.readNext()) != null) {
                for (String columnName : numericColumns) {
                    Integer columnIndex = columnIndexMap.get(columnName);
                    if (columnIndex != null && columnIndex < row.length) {
                        String value = row[columnIndex];
                        
                        if (value != null && !value.trim().isEmpty()) {
                            if (!isValidNumeric(value)) {
                                errors.add(
                                        ValidationResult.ValidationErrorDetail.builder()
                                                .type("INVALID_NUMERIC_VALUE")
                                                .csvFile(fileName)
                                                .rowNumber(rowNumber)
                                                .columnName(columnName)
                                                .value(value)
                                                .expectedType("NUMERIC")
                                                .description("Value '" + value + "' is not a valid number in column " + columnName)
                                                .build()
                                );
                            }
                        }
                    }
                }
                    rowNumber++;
                }
            } catch (CsvValidationException e) {
                log.error("Error reading CSV data from {}: {}", fileName, e.getMessage());
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("CSV_READ_ERROR")
                                .csvFile(fileName)
                                .description("Error reading CSV file: " + e.getMessage())
                                .build()
                );
            }
            
            if (errors.isEmpty()) {
                return ValidationResult.success();
            } else {
                return ValidationResult.failure(errors);
            }
        } catch (IOException e) {
            log.error("Error validating numeric fields in {}: {}", fileName, e.getMessage());
            return ValidationResult.failure(
                    ValidationResult.ValidationErrorDetail.builder()
                            .type("CSV_READ_ERROR")
                            .csvFile(fileName)
                            .description("Error reading CSV file: " + e.getMessage())
                            .build()
            );
        }
    }
    
    @Override
    public ValidationResult validateDateFields(InputStream csvInputStream, String fileName, List<String> dateColumns) {
        try {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader reader = new CSVReaderBuilder(new InputStreamReader(csvInputStream))
                    .withCSVParser(parser)
                    .build();
            
            String[] headers;
            try {
                headers = reader.readNext();
            } catch (CsvValidationException e) {
                log.error("Error reading CSV headers from {}: {}", fileName, e.getMessage());
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("CSV_READ_ERROR")
                                .csvFile(fileName)
                                .description("Error reading CSV file: " + e.getMessage())
                                .build()
                );
            }
            
            if (headers == null) {
                return ValidationResult.success(); // No data to validate
            }
            
            Map<String, Integer> columnIndexMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                columnIndexMap.put(headers[i], i);
            }
            
            List<ValidationResult.ValidationErrorDetail> errors = new ArrayList<>();
            String[] row;
            int rowNumber = 2;
            
            try {
                while ((row = reader.readNext()) != null) {
                for (String columnName : dateColumns) {
                    Integer columnIndex = columnIndexMap.get(columnName);
                    if (columnIndex != null && columnIndex < row.length) {
                        String value = row[columnIndex];
                        
                        if (value != null && !value.trim().isEmpty()) {
                            if (!isValidDate(value)) {
                                errors.add(
                                        ValidationResult.ValidationErrorDetail.builder()
                                                .type("INVALID_DATE_VALUE")
                                                .csvFile(fileName)
                                                .rowNumber(rowNumber)
                                                .columnName(columnName)
                                                .value(value)
                                                .expectedType("DATE")
                                                .description("Value '" + value + "' is not a valid date in column " + columnName)
                                                .build()
                                );
                            }
                        }
                    }
                }
                    rowNumber++;
                }
            } catch (CsvValidationException e) {
                log.error("Error reading CSV data from {}: {}", fileName, e.getMessage());
                return ValidationResult.failure(
                        ValidationResult.ValidationErrorDetail.builder()
                                .type("CSV_READ_ERROR")
                                .csvFile(fileName)
                                .description("Error reading CSV file: " + e.getMessage())
                                .build()
                );
            }
            
            if (errors.isEmpty()) {
                return ValidationResult.success();
            } else {
                return ValidationResult.failure(errors);
            }
        } catch (IOException e) {
            log.error("Error validating date fields in {}: {}", fileName, e.getMessage());
            return ValidationResult.failure(
                    ValidationResult.ValidationErrorDetail.builder()
                            .type("CSV_READ_ERROR")
                            .csvFile(fileName)
                            .description("Error reading CSV file: " + e.getMessage())
                            .build()
            );
        }
    }
    
    /**
     * Checks if a value is a valid numeric value.
     */
    private boolean isValidNumeric(String value) {
        try {
            new BigDecimal(value);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
    
    /**
     * Checks if a value is a valid date value.
     * Accepts dates in format: yyyy-MM-dd
     */
    private boolean isValidDate(String value) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE;
            LocalDate.parse(value, formatter);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
    
    /**
     * Checks if a value matches the expected data type.
     */
    private boolean isValidDataType(String value, String dataType) {
        if (value == null || value.trim().isEmpty()) {
            return true; // Empty values are handled separately
        }
        
        switch (dataType.toUpperCase()) {
            case "NUMERIC":
                return isValidNumeric(value);
            case "DATE":
                return isValidDate(value);
            case "STRING":
                return true; // Any non-empty string is valid
            default:
                return true;
        }
    }
}
