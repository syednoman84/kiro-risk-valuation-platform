package com.riskvaluation.tenantservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for filtering events in queries
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventFilterRequest {

    private String tenantId;
    private String eventType;
    private String userId;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
}
