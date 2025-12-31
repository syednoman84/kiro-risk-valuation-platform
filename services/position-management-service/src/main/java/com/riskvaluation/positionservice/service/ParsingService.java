package com.riskvaluation.positionservice.service;

import java.io.InputStream;
import java.util.List;
import java.util.zip.ZipFile;

/**
 * Service interface for parsing position files.
 * Handles CSV parsing with record-level error handling.
 */
public interface ParsingService {
    
    /**
     * Parse a complete position file (ZIP archive containing CSV files).
     * 
     * @param zipFile the ZIP file to parse
     * @return ParsedPositionData containing all parsed records and errors
     */
    ParsedPositionData parsePositionFile(ZipFile zipFile);
    
    /**
     * Parse loans.csv file.
     * 
     * @param csvInputStream the input stream for loans.csv
     * @return list of parsed loan records
     */
    List<LoanRecord> parseLoans(InputStream csvInputStream);
    
    /**
     * Parse paymentschedule.csv file.
     * 
     * @param csvInputStream the input stream for paymentschedule.csv
     * @return list of parsed payment schedule records
     */
    List<PaymentScheduleRecord> parsePaymentSchedules(InputStream csvInputStream);
    
    /**
     * Parse customfields.csv file.
     * 
     * @param csvInputStream the input stream for customfields.csv
     * @return list of parsed custom field records
     */
    List<CustomFieldRecord> parseCustomFields(InputStream csvInputStream);
    
    /**
     * Parse rateschedule.csv file.
     * 
     * @param csvInputStream the input stream for rateschedule.csv
     * @return list of parsed rate schedule records
     */
    List<RateScheduleRecord> parseRateSchedules(InputStream csvInputStream);
}
