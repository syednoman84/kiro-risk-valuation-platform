package com.riskvaluation.tenantservice.config;

import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin;

/**
 * Kafka topic configuration for tenant events.
 * Defines all topics used by the event-driven tenant provisioning system.
 */
@Configuration
public class KafkaTopicConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${app.kafka.topics.tenant-created}")
    private String tenantCreatedTopic;

    @Value("${app.kafka.topics.tenant-updated}")
    private String tenantUpdatedTopic;

    @Value("${app.kafka.topics.tenant-deleted}")
    private String tenantDeletedTopic;

    @Value("${app.kafka.topics.tenant-activated}")
    private String tenantActivatedTopic;

    @Value("${app.kafka.topics.tenant-deactivated}")
    private String tenantDeactivatedTopic;

    @Value("${app.kafka.topics.dlq}")
    private String dlqTopic;

    @Bean
    public KafkaAdmin kafkaAdmin() {
        return new KafkaAdmin(adminConfigs());
    }

    private java.util.Map<String, Object> adminConfigs() {
        java.util.Map<String, Object> configs = new java.util.HashMap<>();
        configs.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        return configs;
    }

    @Bean
    public NewTopic tenantCreatedTopic() {
        return new NewTopic(tenantCreatedTopic, 3, (short) 1)
                .configs(java.util.Map.of(
                        "retention.ms", "604800000", // 7 days
                        "compression.type", "snappy"
                ));
    }

    @Bean
    public NewTopic tenantUpdatedTopic() {
        return new NewTopic(tenantUpdatedTopic, 3, (short) 1)
                .configs(java.util.Map.of(
                        "retention.ms", "604800000",
                        "compression.type", "snappy"
                ));
    }

    @Bean
    public NewTopic tenantDeletedTopic() {
        return new NewTopic(tenantDeletedTopic, 3, (short) 1)
                .configs(java.util.Map.of(
                        "retention.ms", "604800000",
                        "compression.type", "snappy"
                ));
    }

    @Bean
    public NewTopic tenantActivatedTopic() {
        return new NewTopic(tenantActivatedTopic, 3, (short) 1)
                .configs(java.util.Map.of(
                        "retention.ms", "604800000",
                        "compression.type", "snappy"
                ));
    }

    @Bean
    public NewTopic tenantDeactivatedTopic() {
        return new NewTopic(tenantDeactivatedTopic, 3, (short) 1)
                .configs(java.util.Map.of(
                        "retention.ms", "604800000",
                        "compression.type", "snappy"
                ));
    }

    @Bean
    public NewTopic dlqTopic() {
        return new NewTopic(dlqTopic, 1, (short) 1)
                .configs(java.util.Map.of(
                        "retention.ms", "2592000000" // 30 days
                ));
    }
}
