package com.riskvaluation.positionservice.service;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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
 * Implementation of ParsingService for parsing position files.
 * Handles CSV parsing with record-level error handling to continue on individual record failures.
 */
@Slf4j
@Service
public class ParsingServiceImpl implements ParsingService {
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    
    @Override
    public ParsedPositionData parsePositionFile(ZipFile zipFile) {
        log.info("Starting to parse position file");
        
        ParsedPositionData.ParsedPositionDataBuilder builder = ParsedPositionData.builder();
        
        try {
            // Parse loans.csv
            ZipEntry loansEntry = zipFile.getEntry("loans.csv");
            if (loansEntry != null) {
                try (InputStream is = zipFile.getInputStream(loansEntry)) {
                    List<LoanRecord> loans = parseLoans(is);
                    builder.loans(loans);
                    log.info("Parsed {} loan records", loans.size());
                }
            }
            
            // Parse paymentschedule.csv
            ZipEntry paymentEntry = zipFile.getEntry("paymentschedule.csv");
            if (paymentEntry != null) {
                try (InputStream is = zipFile.getInputStream(paymentEntry)) {
                    List<PaymentScheduleRecord> schedules = parsePaymentSchedules(is);
                    builder.paymentSchedules(schedules);
                    log.info("Parsed {} payment schedule records", schedules.size());
                }
            }
            
            // Parse customfields.csv
            ZipEntry customEntry = zipFile.getEntry("customfields.csv");
            if (customEntry != null) {
                try (InputStream is = zipFile.getInputStream(customEntry)) {
                    List<CustomFieldRecord> customFields = parseCustomFields(is);
                    builder.customFields(customFields);
                    log.info("Parsed {} custom field records", customFields.size());
                }
            }
            
            // Parse rateschedule.csv
            ZipEntry rateEntry = zipFile.getEntry("rateschedule.csv");
            if (rateEntry != null) {
                try (InputStream is = zipFile.getInputStream(rateEntry)) {
                    List<RateScheduleRecord> rateSchedules = parseRateSchedules(is);
                    builder.rateSchedules(rateSchedules);
                    log.info("Parsed {} rate schedule records", rateSchedules.size());
                }
            }
            
            ParsedPositionData result = builder.build();
            log.info("Position file parsing completed. Total successful records: {}, Total error records: {}",
                    result.getTotalSuccessfulRecords(), result.getTotalErrorRecords());
            return result;
        } catch (IOException e) {
            log.error("Error parsing position file", e);
            throw new RuntimeException("Error parsing position file: " + e.getMessage(), e);
        }
    }
    
    @Override
    public List<LoanRecord> parseLoans(InputStream csvInputStream) {
        List<LoanRecord> records = new ArrayList<>();
        
        try {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader reader = new CSVReaderBuilder(new InputStreamReader(csvInputStream))
                    .withCSVParser(parser)
                    .build();
            
            String[] headers;
            try {
                headers = reader.readNext();
            } catch (CsvValidationException e) {
                log.error("Error reading CSV headers from loans.csv: {}", e.getMessage());
                return records;
            }
            
            if (headers == null) {
                log.warn("loans.csv is empty or has no headers");
                return records;
            }
            
            // Build column index map
            Map<String, Integer> columnIndexMap = buildColumnIndexMap(headers);
            
            String[] row;
            int rowNumber = 2; // Start at 2 because row 1 is headers
            
            try {
                while ((row = reader.readNext()) != null) {
                    LoanRecord record = parseLoanRow(row, columnIndexMap, rowNumber);
                    records.add(record);
                    rowNumber++;
                }
            } catch (CsvValidationException e) {
                log.error("Error reading CSV data from loans.csv: {}", e.getMessage());
            }
        } catch (IOException e) {
            log.error("Error parsing loans.csv: {}", e.getMessage());
        }
        
        return records;
    }
    
    @Override
    public List<PaymentScheduleRecord> parsePaymentSchedules(InputStream csvInputStream) {
        List<PaymentScheduleRecord> records = new ArrayList<>();
        
        try {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader reader = new CSVReaderBuilder(new InputStreamReader(csvInputStream))
                    .withCSVParser(parser)
                    .build();
            
            String[] headers;
            try {
                headers = reader.readNext();
            } catch (CsvValidationException e) {
                log.error("Error reading CSV headers from paymentschedule.csv: {}", e.getMessage());
                return records;
            }
            
            if (headers == null) {
                log.warn("paymentschedule.csv is empty or has no headers");
                return records;
            }
            
            // Build column index map
            Map<String, Integer> columnIndexMap = buildColumnIndexMap(headers);
            
            String[] row;
            int rowNumber = 2;
            
            try {
                while ((row = reader.readNext()) != null) {
                    PaymentScheduleRecord record = parsePaymentScheduleRow(row, columnIndexMap, rowNumber);
                    records.add(record);
                    rowNumber++;
                }
            } catch (CsvValidationException e) {
                log.error("Error reading CSV data from paymentschedule.csv: {}", e.getMessage());
            }
        } catch (IOException e) {
            log.error("Error parsing paymentschedule.csv: {}", e.getMessage());
        }
        
        return records;
    }
    
    @Override
    public List<CustomFieldRecord> parseCustomFields(InputStream csvInputStream) {
        List<CustomFieldRecord> records = new ArrayList<>();
        
        try {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader reader = new CSVReaderBuilder(new InputStreamReader(csvInputStream))
                    .withCSVParser(parser)
                    .build();
            
            String[] headers;
            try {
                headers = reader.readNext();
            } catch (CsvValidationException e) {
                log.error("Error reading CSV headers from customfields.csv: {}", e.getMessage());
                return records;
            }
            
            if (headers == null) {
                log.warn("customfields.csv is empty or has no headers");
                return records;
            }
            
            // Build column index map
            Map<String, Integer> columnIndexMap = buildColumnIndexMap(headers);
            
            String[] row;
            int rowNumber = 2;
            
            try {
                while ((row = reader.readNext()) != null) {
                    // Parse each column after LOANID and POSITIONDATE as a custom field
                    List<CustomFieldRecord> rowRecords = parseCustomFieldRow(row, columnIndexMap, headers, rowNumber);
                    records.addAll(rowRecords);
                    rowNumber++;
                }
            } catch (CsvValidationException e) {
                log.error("Error reading CSV data from customfields.csv: {}", e.getMessage());
            }
        } catch (IOException e) {
            log.error("Error parsing customfields.csv: {}", e.getMessage());
        }
        
        return records;
    }
    
    @Override
    public List<RateScheduleRecord> parseRateSchedules(InputStream csvInputStream) {
        List<RateScheduleRecord> records = new ArrayList<>();
        
        try {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader reader = new CSVReaderBuilder(new InputStreamReader(csvInputStream))
                    .withCSVParser(parser)
                    .build();
            
            String[] headers;
            try {
                headers = reader.readNext();
            } catch (CsvValidationException e) {
                log.error("Error reading CSV headers from rateschedule.csv: {}", e.getMessage());
                return records;
            }
            
            if (headers == null) {
                log.warn("rateschedule.csv is empty or has no headers");
                return records;
            }
            
            // Build column index map
            Map<String, Integer> columnIndexMap = buildColumnIndexMap(headers);
            
            String[] row;
            int rowNumber = 2;
            
            try {
                while ((row = reader.readNext()) != null) {
                    RateScheduleRecord record = parseRateScheduleRow(row, columnIndexMap, rowNumber);
                    records.add(record);
                    rowNumber++;
                }
            } catch (CsvValidationException e) {
                log.error("Error reading CSV data from rateschedule.csv: {}", e.getMessage());
            }
        } catch (IOException e) {
            log.error("Error parsing rateschedule.csv: {}", e.getMessage());
        }
        
        return records;
    }
    
    /**
     * Parse a single row from loans.csv.
     * Records errors for empty required columns but continues processing.
     */
    private LoanRecord parseLoanRow(String[] row, Map<String, Integer> columnIndexMap, int rowNumber) {
        List<String> errors = new ArrayList<>();
        
        String loanId = getColumnValue(row, columnIndexMap, "LOANID");
        LocalDate positionDate = parseDate(getColumnValue(row, columnIndexMap, "POSITIONDATE"), errors, "POSITIONDATE", rowNumber);
        BigDecimal currentLoanBalance = parseDecimal(getColumnValue(row, columnIndexMap, "CURRENTLOANBALANCE"), errors, "CURRENTLOANBALANCE", rowNumber);
        BigDecimal originalLoanBalance = parseDecimal(getColumnValue(row, columnIndexMap, "ORIGINALLOANBALANCE"), errors, "ORIGINALLOANBALANCE", rowNumber);
        Integer term = parseInteger(getColumnValue(row, columnIndexMap, "TERM"), errors, "TERM", rowNumber);
        LocalDate maturityDate = parseDate(getColumnValue(row, columnIndexMap, "MATURITYDATE"), errors, "MATURITYDATE", rowNumber);
        BigDecimal interestRate = parseDecimal(getColumnValue(row, columnIndexMap, "INTERESTRATE"), errors, "INTERESTRATE", rowNumber);
        
        // Check for empty required columns
        if (isEmpty(loanId)) {
            errors.add("Row " + rowNumber + ": Required column LOANID is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "POSITIONDATE"))) {
            errors.add("Row " + rowNumber + ": Required column POSITIONDATE is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "CURRENTLOANBALANCE"))) {
            errors.add("Row " + rowNumber + ": Required column CURRENTLOANBALANCE is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "ORIGINALLOANBALANCE"))) {
            errors.add("Row " + rowNumber + ": Required column ORIGINALLOANBALANCE is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "TERM"))) {
            errors.add("Row " + rowNumber + ": Required column TERM is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "MATURITYDATE"))) {
            errors.add("Row " + rowNumber + ": Required column MATURITYDATE is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "INTERESTRATE"))) {
            errors.add("Row " + rowNumber + ": Required column INTERESTRATE is empty");
        }
        
        return LoanRecord.builder()
                .loanId(loanId)
                .positionDate(positionDate)
                .currentLoanBalance(currentLoanBalance)
                .originalLoanBalance(originalLoanBalance)
                .term(term)
                .maturityDate(maturityDate)
                .interestRate(interestRate)
                .parsingErrors(errors.isEmpty() ? null : errors)
                .build();
    }
    
    /**
     * Parse a single row from paymentschedule.csv.
     * Records errors for empty required columns but continues processing.
     */
    private PaymentScheduleRecord parsePaymentScheduleRow(String[] row, Map<String, Integer> columnIndexMap, int rowNumber) {
        List<String> errors = new ArrayList<>();
        
        String loanId = getColumnValue(row, columnIndexMap, "LOANID");
        LocalDate positionDate = parseDate(getColumnValue(row, columnIndexMap, "POSITIONDATE"), errors, "POSITIONDATE", rowNumber);
        LocalDate startDate = parseDate(getColumnValue(row, columnIndexMap, "STARTDATE"), errors, "STARTDATE", rowNumber);
        LocalDate endDate = parseDate(getColumnValue(row, columnIndexMap, "ENDDATE"), errors, "ENDDATE", rowNumber);
        BigDecimal interestRate = parseDecimal(getColumnValue(row, columnIndexMap, "INTERESTRATE"), errors, "INTERESTRATE", rowNumber);
        String frequency = getColumnValue(row, columnIndexMap, "FREQUENCY");
        String paymentType = getColumnValue(row, columnIndexMap, "PAYMENTTYPE");
        Integer numPayments = parseInteger(getColumnValue(row, columnIndexMap, "NUMPAYMENTS"), errors, "NUMPAYMENTS", rowNumber);
        BigDecimal amount = parseDecimal(getColumnValue(row, columnIndexMap, "AMOUNT"), errors, "AMOUNT", rowNumber);
        
        // Check for empty required columns
        if (isEmpty(loanId)) {
            errors.add("Row " + rowNumber + ": Required column LOANID is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "POSITIONDATE"))) {
            errors.add("Row " + rowNumber + ": Required column POSITIONDATE is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "STARTDATE"))) {
            errors.add("Row " + rowNumber + ": Required column STARTDATE is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "ENDDATE"))) {
            errors.add("Row " + rowNumber + ": Required column ENDDATE is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "INTERESTRATE"))) {
            errors.add("Row " + rowNumber + ": Required column INTERESTRATE is empty");
        }
        if (isEmpty(frequency)) {
            errors.add("Row " + rowNumber + ": Required column FREQUENCY is empty");
        }
        if (isEmpty(paymentType)) {
            errors.add("Row " + rowNumber + ": Required column PAYMENTTYPE is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "NUMPAYMENTS"))) {
            errors.add("Row " + rowNumber + ": Required column NUMPAYMENTS is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "AMOUNT"))) {
            errors.add("Row " + rowNumber + ": Required column AMOUNT is empty");
        }
        
        return PaymentScheduleRecord.builder()
                .loanId(loanId)
                .positionDate(positionDate)
                .startDate(startDate)
                .endDate(endDate)
                .interestRate(interestRate)
                .frequency(frequency)
                .paymentType(paymentType)
                .numPayments(numPayments)
                .amount(amount)
                .parsingErrors(errors.isEmpty() ? null : errors)
                .build();
    }
    
    /**
     * Parse a single row from customfields.csv.
     * Each column after LOANID and POSITIONDATE becomes a separate CustomFieldRecord.
     * Records errors for empty required columns but continues processing.
     */
    private List<CustomFieldRecord> parseCustomFieldRow(String[] row, Map<String, Integer> columnIndexMap, String[] headers, int rowNumber) {
        List<CustomFieldRecord> records = new ArrayList<>();
        List<String> baseErrors = new ArrayList<>();
        
        String loanId = getColumnValue(row, columnIndexMap, "LOANID");
        LocalDate positionDate = parseDate(getColumnValue(row, columnIndexMap, "POSITIONDATE"), baseErrors, "POSITIONDATE", rowNumber);
        
        // Check for empty required columns
        if (isEmpty(loanId)) {
            baseErrors.add("Row " + rowNumber + ": Required column LOANID is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "POSITIONDATE"))) {
            baseErrors.add("Row " + rowNumber + ": Required column POSITIONDATE is empty");
        }
        
        // Process each column after LOANID and POSITIONDATE as a custom field
        for (int i = 0; i < headers.length; i++) {
            String columnName = headers[i];
            if (!columnName.equals("LOANID") && !columnName.equals("POSITIONDATE")) {
                String fieldValue = i < row.length ? row[i] : "";
                
                List<String> errors = new ArrayList<>(baseErrors);
                
                CustomFieldRecord record = CustomFieldRecord.builder()
                        .loanId(loanId)
                        .positionDate(positionDate)
                        .fieldName(columnName)
                        .fieldValue(fieldValue)
                        .parsingErrors(errors.isEmpty() ? null : errors)
                        .build();
                
                records.add(record);
            }
        }
        
        return records;
    }
    
    /**
     * Parse a single row from rateschedule.csv.
     * Records errors for empty required columns but continues processing.
     */
    private RateScheduleRecord parseRateScheduleRow(String[] row, Map<String, Integer> columnIndexMap, int rowNumber) {
        List<String> errors = new ArrayList<>();
        
        String loanId = getColumnValue(row, columnIndexMap, "LOANID");
        LocalDate positionDate = parseDate(getColumnValue(row, columnIndexMap, "POSITIONDATE"), errors, "POSITIONDATE", rowNumber);
        Integer term = parseInteger(getColumnValue(row, columnIndexMap, "TERM"), errors, "TERM", rowNumber);
        Integer initialFixedRatePeriod = parseInteger(getColumnValue(row, columnIndexMap, "INITIALFIXEDRATEPERIOD"), errors, "INITIALFIXEDRATEPERIOD", rowNumber);
        BigDecimal initialInterestRate = parseDecimal(getColumnValue(row, columnIndexMap, "INITIALINTERESTRATE"), errors, "INITIALINTERESTRATE", rowNumber);
        String index = getColumnValue(row, columnIndexMap, "INDEX");
        BigDecimal margin = parseDecimal(getColumnValue(row, columnIndexMap, "MARGIN"), errors, "MARGIN", rowNumber);
        BigDecimal rateCap = parseDecimal(getColumnValue(row, columnIndexMap, "RATECAP"), errors, "RATECAP", rowNumber);
        String adjustmentFrequency = getColumnValue(row, columnIndexMap, "ADJUSTMENTFREQUENCY");
        
        // Check for empty required columns
        if (isEmpty(loanId)) {
            errors.add("Row " + rowNumber + ": Required column LOANID is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "POSITIONDATE"))) {
            errors.add("Row " + rowNumber + ": Required column POSITIONDATE is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "TERM"))) {
            errors.add("Row " + rowNumber + ": Required column TERM is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "INITIALFIXEDRATEPERIOD"))) {
            errors.add("Row " + rowNumber + ": Required column INITIALFIXEDRATEPERIOD is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "INITIALINTERESTRATE"))) {
            errors.add("Row " + rowNumber + ": Required column INITIALINTERESTRATE is empty");
        }
        if (isEmpty(index)) {
            errors.add("Row " + rowNumber + ": Required column INDEX is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "MARGIN"))) {
            errors.add("Row " + rowNumber + ": Required column MARGIN is empty");
        }
        if (isEmpty(getColumnValue(row, columnIndexMap, "RATECAP"))) {
            errors.add("Row " + rowNumber + ": Required column RATECAP is empty");
        }
        if (isEmpty(adjustmentFrequency)) {
            errors.add("Row " + rowNumber + ": Required column ADJUSTMENTFREQUENCY is empty");
        }
        
        return RateScheduleRecord.builder()
                .loanId(loanId)
                .positionDate(positionDate)
                .term(term)
                .initialFixedRatePeriod(initialFixedRatePeriod)
                .initialInterestRate(initialInterestRate)
                .index(index)
                .margin(margin)
                .rateCap(rateCap)
                .adjustmentFrequency(adjustmentFrequency)
                .parsingErrors(errors.isEmpty() ? null : errors)
                .build();
    }
    
    /**
     * Get a column value from a row by column name.
     */
    private String getColumnValue(String[] row, Map<String, Integer> columnIndexMap, String columnName) {
        Integer index = columnIndexMap.get(columnName);
        if (index != null && index < row.length) {
            return row[index];
        }
        return null;
    }
    
    /**
     * Build a map of column names to their indices.
     */
    private Map<String, Integer> buildColumnIndexMap(String[] headers) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < headers.length; i++) {
            map.put(headers[i], i);
        }
        return map;
    }
    
    /**
     * Check if a value is empty or null.
     */
    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
    
    /**
     * Parse a date value.
     */
    private LocalDate parseDate(String value, List<String> errors, String columnName, int rowNumber) {
        if (isEmpty(value)) {
            return null;
        }
        try {
            return LocalDate.parse(value, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            errors.add("Row " + rowNumber + ", Column " + columnName + ": Invalid date format '" + value + "' (expected yyyy-MM-dd)");
            return null;
        }
    }
    
    /**
     * Parse a decimal value.
     */
    private BigDecimal parseDecimal(String value, List<String> errors, String columnName, int rowNumber) {
        if (isEmpty(value)) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            errors.add("Row " + rowNumber + ", Column " + columnName + ": Invalid numeric value '" + value + "'");
            return null;
        }
    }
    
    /**
     * Parse an integer value.
     */
    private Integer parseInteger(String value, List<String> errors, String columnName, int rowNumber) {
        if (isEmpty(value)) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            errors.add("Row " + rowNumber + ", Column " + columnName + ": Invalid integer value '" + value + "'");
            return null;
        }
    }
}
