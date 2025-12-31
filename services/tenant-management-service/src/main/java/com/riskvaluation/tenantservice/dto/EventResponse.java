package com.riskvaluation.tenantservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * DTO for event responses
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventResponse {

    private String eventId;
    private String eventType;
    private String tenantId;
    private LocalDateTime timestamp;
    private String source;
    private int version;
    private long sequenceNumber;
    private String userId;
    private String username;
    private Map<String, Object> payload;
}
