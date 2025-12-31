package com.riskvaluation.positionservice.config;

import com.riskvaluation.positionservice.storage.FileStorageBackend;
import com.riskvaluation.positionservice.storage.LocalFileStorageBackend;
import com.riskvaluation.positionservice.storage.NoOpFileStorageBackend;
import com.riskvaluation.positionservice.storage.S3FileStorageBackend;
import com.riskvaluation.positionservice.storage.AzureFileStorageBackend;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobContainerClientBuilder;

/**
 * Configuration for file storage backends.
 * 
 * Creates and configures the appropriate FileStorageBackend bean based on the
 * storage.backend property. Supports local filesystem, AWS S3, and Azure Blob Storage.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class FileStorageConfiguration {

    private final StorageConfiguration storageConfiguration;

    /**
     * Creates the FileStorageBackend bean based on the configured backend.
     * 
     * @return FileStorageBackend implementation
     */
    @Bean
    public FileStorageBackend fileStorageBackend() {
        storageConfiguration.validateBackend();

        if (storageConfiguration.isLocalBackend()) {
            log.info("Initializing local file storage backend at: {}", 
                storageConfiguration.getLocalBasePath());
            return new LocalFileStorageBackend(storageConfiguration.getLocalBasePath());
        } else if (storageConfiguration.isS3Backend()) {
            log.info("Initializing AWS S3 file storage backend for bucket: {}", 
                storageConfiguration.getS3Bucket());
            return createS3Backend();
        } else if (storageConfiguration.isAzureBackend()) {
            log.info("Initializing Azure Blob Storage backend for container: {}", 
                storageConfiguration.getAzureContainer());
            return createAzureBackend();
        } else {
            log.warn("Unknown storage backend: {}, using no-op backend", 
                storageConfiguration.getBackend());
            return new NoOpFileStorageBackend();
        }
    }

    /**
     * Creates and configures the S3 file storage backend.
     * 
     * @return S3FileStorageBackend instance
     */
    private FileStorageBackend createS3Backend() {
        try {
            S3Client s3Client = S3Client.builder()
                .region(Region.of(storageConfiguration.getS3Region()))
                .credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(
                        storageConfiguration.getS3AccessKey(),
                        storageConfiguration.getS3SecretKey()
                    )
                ))
                .build();

            return new S3FileStorageBackend(s3Client, storageConfiguration.getS3Bucket());
        } catch (Exception e) {
            log.error("Failed to initialize S3 backend, falling back to no-op", e);
            return new NoOpFileStorageBackend();
        }
    }

    /**
     * Creates and configures the Azure file storage backend.
     * 
     * @return AzureFileStorageBackend instance
     */
    private FileStorageBackend createAzureBackend() {
        try {
            BlobContainerClient containerClient = new BlobContainerClientBuilder()
                .connectionString(storageConfiguration.getAzureConnectionString())
                .containerName(storageConfiguration.getAzureContainer())
                .buildClient();

            return new AzureFileStorageBackend(containerClient);
        } catch (Exception e) {
            log.error("Failed to initialize Azure backend, falling back to no-op", e);
            return new NoOpFileStorageBackend();
        }
    }
}
