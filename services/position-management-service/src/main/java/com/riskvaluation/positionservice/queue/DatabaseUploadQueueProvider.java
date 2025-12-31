package com.riskvaluation.positionservice.queue;

import com.riskvaluation.positionservice.entity.QueueStatus;
import com.riskvaluation.positionservice.entity.UploadQueue;
import com.riskvaluation.positionservice.repository.UploadQueueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Database-backed implementation of UploadQueueProvider.
 * Uses PostgreSQL for queue storage, suitable for local development and single-instance deployments.
 */
@Component
@ConditionalOnProperty(
    name = "upload.queue.provider",
    havingValue = "database",
    matchIfMissing = true
)
@RequiredArgsConstructor
@Slf4j
public class DatabaseUploadQueueProvider implements UploadQueueProvider {
    
    private final UploadQueueRepository uploadQueueRepository;
    
    @Override
    public void enqueue(UploadQueueMessage message) {
        log.debug("Enqueueing upload for position: {}", message.getPositionId());
        
        UploadQueue queueEntry = UploadQueue.builder()
            .positionId(message.getPositionId())
            .fileName(message.getFileName())
            .filePath(message.getFilePath())
            .userId(message.getUserId())
            .username(message.getUsername())
            .ipAddress(message.getIpAddress())
            .status(QueueStatus.PENDING)
            .build();
        
        uploadQueueRepository.save(queueEntry);
        log.info("Upload enqueued for position: {}", message.getPositionId());
    }
    
    @Override
    public List<UploadQueueMessage> dequeue(int maxMessages) {
        log.debug("Dequeueing up to {} pending uploads", maxMessages);
        
        List<UploadQueue> pendingUploads = uploadQueueRepository.findByStatusOrderByCreatedAtAsc(QueueStatus.PENDING);
        
        // Limit to maxMessages
        List<UploadQueue> toProcess = pendingUploads.stream()
            .limit(maxMessages)
            .collect(Collectors.toList());
        
        log.debug("Found {} pending uploads to process", toProcess.size());
        
        return toProcess.stream()
            .map(this::convertToMessage)
            .collect(Collectors.toList());
    }
    
    @Override
    public void markProcessing(String messageId) {
        log.debug("Marking upload as processing: {}", messageId);
        
        UUID messageUUID = UUID.fromString(messageId);
        uploadQueueRepository.findById(messageUUID).ifPresent(queueEntry -> {
            queueEntry.setStatus(QueueStatus.PROCESSING);
            uploadQueueRepository.save(queueEntry);
            log.info("Upload marked as processing: {}", messageId);
        });
    }
    
    @Override
    public void markCompleted(String messageId) {
        log.debug("Marking upload as completed: {}", messageId);
        
        UUID messageUUID = UUID.fromString(messageId);
        uploadQueueRepository.findById(messageUUID).ifPresent(queueEntry -> {
            queueEntry.setStatus(QueueStatus.COMPLETED);
            uploadQueueRepository.save(queueEntry);
            log.info("Upload marked as completed: {}", messageId);
        });
    }
    
    @Override
    public void markFailed(String messageId, String errorMessage) {
        log.debug("Marking upload as failed: {} with error: {}", messageId, errorMessage);
        
        UUID messageUUID = UUID.fromString(messageId);
        uploadQueueRepository.findById(messageUUID).ifPresent(queueEntry -> {
            queueEntry.setStatus(QueueStatus.FAILED);
            queueEntry.setErrorMessage(errorMessage);
            uploadQueueRepository.save(queueEntry);
            log.error("Upload marked as failed: {} with error: {}", messageId, errorMessage);
        });
    }
    
    /**
     * Convert UploadQueue entity to UploadQueueMessage.
     */
    private UploadQueueMessage convertToMessage(UploadQueue queueEntry) {
        return UploadQueueMessage.builder()
            .positionId(queueEntry.getPositionId())
            .fileName(queueEntry.getFileName())
            .filePath(queueEntry.getFilePath())
            .userId(queueEntry.getUserId())
            .username(queueEntry.getUsername())
            .ipAddress(queueEntry.getIpAddress())
            .build();
    }
}
