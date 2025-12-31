package com.riskvaluation.positionservice.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Container for all parsed data from a position file.
 * Holds parsed records from all CSV files and tracks parsing errors.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParsedPositionData {
    
    // Parsed records from each CSV file
    private List<LoanRecord> loans;
    private List<PaymentScheduleRecord> paymentSchedules;
    private List<CustomFieldRecord> customFields;
    private List<RateScheduleRecord> rateSchedules;
    
    /**
     * Get total count of successfully parsed records (without errors).
     */
    public int getTotalSuccessfulRecords() {
        int count = 0;
        if (loans != null) {
            count += loans.stream().filter(r -> !r.hasErrors()).count();
        }
        if (paymentSchedules != null) {
            count += paymentSchedules.stream().filter(r -> !r.hasErrors()).count();
        }
        if (customFields != null) {
            count += customFields.stream().filter(r -> !r.hasErrors()).count();
        }
        if (rateSchedules != null) {
            count += rateSchedules.stream().filter(r -> !r.hasErrors()).count();
        }
        return count;
    }
    
    /**
     * Get total count of records with parsing errors.
     */
    public int getTotalErrorRecords() {
        int count = 0;
        if (loans != null) {
            count += loans.stream().filter(LoanRecord::hasErrors).count();
        }
        if (paymentSchedules != null) {
            count += paymentSchedules.stream().filter(PaymentScheduleRecord::hasErrors).count();
        }
        if (customFields != null) {
            count += customFields.stream().filter(CustomFieldRecord::hasErrors).count();
        }
        if (rateSchedules != null) {
            count += rateSchedules.stream().filter(RateScheduleRecord::hasErrors).count();
        }
        return count;
    }
    
    /**
     * Check if there are any parsing errors across all records.
     */
    public boolean hasErrors() {
        return getTotalErrorRecords() > 0;
    }
}
