package com.riskvaluation.positionservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import lombok.Data;

/**
 * Storage configuration for the Position Management Service.
 * 
 * Supports multiple storage backends: local filesystem, AWS S3, and Azure Blob Storage.
 * The active backend is determined by the storage.backend property.
 */
@Configuration
@Data
public class StorageConfiguration {

    @Value("${storage.backend:local}")
    private String backend;

    @Value("${storage.local.base-path:./data/positions}")
    private String localBasePath;

    @Value("${storage.local.keep-original-files:true}")
    private boolean keepOriginalFiles;

    @Value("${storage.s3.enabled:false}")
    private boolean s3Enabled;

    @Value("${storage.s3.bucket:position-files}")
    private String s3Bucket;

    @Value("${storage.s3.region:us-east-1}")
    private String s3Region;

    @Value("${storage.s3.access-key:}")
    private String s3AccessKey;

    @Value("${storage.s3.secret-key:}")
    private String s3SecretKey;

    @Value("${storage.azure.enabled:false}")
    private boolean azureEnabled;

    @Value("${storage.azure.container:position-files}")
    private String azureContainer;

    @Value("${storage.azure.connection-string:}")
    private String azureConnectionString;

    /**
     * Validates that the configured storage backend is valid.
     * 
     * @throws IllegalArgumentException if backend is not one of: local, s3, azure
     */
    public void validateBackend() {
        if (!backend.matches("^(local|s3|azure)$")) {
            throw new IllegalArgumentException(
                "Invalid storage backend: " + backend + 
                ". Must be one of: local, s3, azure"
            );
        }
    }

    /**
     * Checks if the configured backend is local filesystem storage.
     */
    public boolean isLocalBackend() {
        return "local".equalsIgnoreCase(backend);
    }

    /**
     * Checks if the configured backend is AWS S3 storage.
     */
    public boolean isS3Backend() {
        return "s3".equalsIgnoreCase(backend);
    }

    /**
     * Checks if the configured backend is Azure Blob Storage.
     */
    public boolean isAzureBackend() {
        return "azure".equalsIgnoreCase(backend);
    }
}
