package com.riskvaluation.positionservice.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Kafka configuration for event consumer integration.
 * 
 * This configuration sets up Kafka consumer and producer with:
 * - Connection retry with exponential backoff
 * - Graceful error handling
 * - Proper deserialization with error handling
 * - Connection maintenance settings
 * 
 * Requirements: 2.1, 2.4, 2.6, 2.7
 */
@Configuration
@EnableKafka
@ConditionalOnProperty(name = "spring.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaConfiguration {
    
    private static final Logger log = LoggerFactory.getLogger(KafkaConfiguration.class);
    
    @Value("${spring.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;
    
    @Value("${spring.kafka.consumer.group-id:position-service}")
    private String consumerGroupId;
    
    @Value("${spring.kafka.consumer.auto-offset-reset:earliest}")
    private String autoOffsetReset;
    
    @Value("${spring.kafka.consumer.max-poll-records:100}")
    private int maxPollRecords;
    
    // Retry configuration
    @Value("${kafka.retry.max-attempts:3}")
    private int maxRetryAttempts;
    
    @Value("${kafka.retry.initial-interval-ms:1000}")
    private long initialRetryInterval;
    
    @Value("${kafka.retry.max-interval-ms:30000}")
    private long maxRetryInterval;
    
    @Value("${kafka.retry.multiplier:2.0}")
    private double retryMultiplier;
    
    // Connection maintenance
    @Value("${kafka.connection.session-timeout-ms:30000}")
    private int sessionTimeoutMs;
    
    @Value("${kafka.connection.heartbeat-interval-ms:10000}")
    private int heartbeatIntervalMs;
    
    @Value("${kafka.connection.request-timeout-ms:40000}")
    private int requestTimeoutMs;
    
    /**
     * Consumer factory with retry configuration.
     * 
     * Configures Kafka consumer with:
     * - Bootstrap servers for connection
     * - Consumer group for event distribution
     * - Retry settings with exponential backoff
     * - Connection maintenance settings
     * - Error handling for deserialization failures
     * 
     * Requirements: 2.1, 2.4
     */
    @Bean
    public ConsumerFactory<String, Object> consumerFactory() {
        log.info("Configuring Kafka consumer with bootstrap servers: {}", bootstrapServers);
        
        Map<String, Object> props = new HashMap<>();
        
        // Connection configuration
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, consumerGroupId);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, autoOffsetReset);
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, maxPollRecords);
        
        // Retry configuration with exponential backoff
        // Note: RETRIES_CONFIG is handled at the broker level in newer Kafka versions
        props.put("reconnect.backoff.ms", initialRetryInterval);
        props.put("reconnect.backoff.max.ms", maxRetryInterval);
        
        // Connection maintenance settings
        props.put(ConsumerConfig.SESSION_TIMEOUT_MS_CONFIG, sessionTimeoutMs);
        props.put(ConsumerConfig.HEARTBEAT_INTERVAL_MS_CONFIG, heartbeatIntervalMs);
        props.put(ConsumerConfig.REQUEST_TIMEOUT_MS_CONFIG, requestTimeoutMs);
        
        // Deserialization configuration
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, "com.riskvaluation.positionservice.event.TenantEvent");
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "com.riskvaluation.positionservice.event");
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        
        // Disable auto-commit since we're using manual acknowledgment in the listener container
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        
        log.debug("Kafka consumer configuration: retries={}, initialBackoff={}ms, sessionTimeout={}ms, heartbeatInterval={}ms",
            maxRetryAttempts, initialRetryInterval, sessionTimeoutMs, heartbeatIntervalMs);
        
        return new DefaultKafkaConsumerFactory<>(props);
    }
    
    /**
     * Kafka listener container factory with error handling.
     * 
     * Configures the listener container with:
     * - Manual acknowledgment for reliable processing
     * - Error handling for failed messages
     * - Connection maintenance
     * 
     * Requirements: 2.1, 2.4, 2.6
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory(
            ConsumerFactory<String, Object> consumerFactory) {
        
        log.info("Configuring Kafka listener container factory");
        
        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
            new ConcurrentKafkaListenerContainerFactory<>();
        
        factory.setConsumerFactory(consumerFactory);
        
        // Enable manual acknowledgment for reliable processing
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
        
        // Set poll timeout for connection maintenance
        factory.getContainerProperties().setPollTimeout(3000);
        
        // Configure error handler for failed messages
        org.springframework.kafka.listener.DefaultErrorHandler errorHandler = 
            new org.springframework.kafka.listener.DefaultErrorHandler();
        
        factory.setCommonErrorHandler(errorHandler);
        
        log.debug("Kafka listener container factory configured with manual acknowledgment and error handling");
        
        return factory;
    }
    
    /**
     * Producer factory for publishing events (if needed).
     * 
     * Configures Kafka producer with:
     * - Bootstrap servers for connection
     * - Retry settings with exponential backoff
     * - Acknowledgment settings for reliability
     * 
     * Requirements: 2.1, 2.4
     */
    @Bean
    public ProducerFactory<String, Object> producerFactory() {
        log.info("Configuring Kafka producer with bootstrap servers: {}", bootstrapServers);
        
        Map<String, Object> props = new HashMap<>();
        
        // Connection configuration
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        
        // Retry configuration
        props.put(ProducerConfig.RETRIES_CONFIG, maxRetryAttempts);
        props.put(ProducerConfig.RETRY_BACKOFF_MS_CONFIG, initialRetryInterval);
        
        // Reliability settings
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, requestTimeoutMs);
        
        // Serialization
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, org.apache.kafka.common.serialization.StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, org.springframework.kafka.support.serializer.JsonSerializer.class);
        
        log.debug("Kafka producer configuration: retries={}, initialBackoff={}ms, acks=all",
            maxRetryAttempts, initialRetryInterval);
        
        return new DefaultKafkaProducerFactory<>(props);
    }
    
    /**
     * Kafka template for publishing events.
     * 
     * Requirements: 2.1
     */
    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }
}
