package com.riskvaluation.positionservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import lombok.Data;

/**
 * Upload queue configuration for the Position Management Service.
 * 
 * Supports multiple queue backends: database (default), RabbitMQ, and Kafka.
 * The active backend is determined by the upload.queue.provider property.
 * 
 * This pluggable architecture allows easy migration between queue implementations
 * without code changes - only configuration changes are needed.
 */
@Configuration
@Data
public class UploadQueueConfiguration {

    @Value("${upload.queue.provider:database}")
    private String provider;

    // Database queue configuration
    @Value("${upload.queue.database.poll-interval-ms:1000}")
    private long databasePollIntervalMs;

    @Value("${upload.queue.database.batch-size:10}")
    private int databaseBatchSize;

    // RabbitMQ queue configuration
    @Value("${upload.queue.rabbitmq.enabled:false}")
    private boolean rabbitMqEnabled;

    @Value("${upload.queue.rabbitmq.queue-name:position-uploads}")
    private String rabbitMqQueueName;

    @Value("${upload.queue.rabbitmq.exchange-name:position-exchange}")
    private String rabbitMqExchangeName;

    @Value("${upload.queue.rabbitmq.routing-key:position.upload}")
    private String rabbitMqRoutingKey;

    // Kafka queue configuration
    @Value("${upload.queue.kafka.enabled:false}")
    private boolean kafkaEnabled;

    @Value("${upload.queue.kafka.topic:position-uploads}")
    private String kafkaTopic;

    @Value("${upload.queue.kafka.consumer-group:position-service}")
    private String kafkaConsumerGroup;

    /**
     * Validates that the configured queue provider is valid.
     * 
     * @throws IllegalArgumentException if provider is not one of: database, rabbitmq, kafka
     */
    public void validateProvider() {
        if (!provider.matches("^(database|rabbitmq|kafka)$")) {
            throw new IllegalArgumentException(
                "Invalid upload queue provider: " + provider + 
                ". Must be one of: database, rabbitmq, kafka"
            );
        }
    }

    /**
     * Checks if the configured provider is database-backed queue.
     */
    public boolean isDatabaseProvider() {
        return "database".equalsIgnoreCase(provider);
    }

    /**
     * Checks if the configured provider is RabbitMQ.
     */
    public boolean isRabbitMqProvider() {
        return "rabbitmq".equalsIgnoreCase(provider);
    }

    /**
     * Checks if the configured provider is Kafka.
     */
    public boolean isKafkaProvider() {
        return "kafka".equalsIgnoreCase(provider);
    }
}
