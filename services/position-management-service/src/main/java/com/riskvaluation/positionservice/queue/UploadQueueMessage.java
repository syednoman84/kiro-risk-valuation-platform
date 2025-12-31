package com.riskvaluation.positionservice.queue;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Message class representing an upload task in the queue.
 * Contains all information needed to process an upload.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadQueueMessage {
    
    private UUID positionId;
    private String fileName;
    private String filePath;
    private String userId;
    private String username;
    private String ipAddress;
    
    /**
     * Flag indicating if this is an update operation (true) or initial upload (false).
     * For updates, previous data should be deleted before storing new data.
     */
    @Builder.Default
    private Boolean isUpdate = false;
}
