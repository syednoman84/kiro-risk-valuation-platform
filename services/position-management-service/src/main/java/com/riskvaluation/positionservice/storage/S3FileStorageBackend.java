package com.riskvaluation.positionservice.storage;

import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.core.sync.RequestBody;
import java.io.IOException;
import java.io.InputStream;

/**
 * AWS S3 implementation of FileStorageBackend.
 * 
 * Stores files in AWS S3 bucket. Suitable for cloud deployments and scalable storage.
 */
@Slf4j
@RequiredArgsConstructor
public class S3FileStorageBackend implements FileStorageBackend {

    private final S3Client s3Client;
    private final String bucket;

    @Override
    public void storeFile(String positionId, MultipartFile file) throws StorageException {
        try {
            String key = positionId + "/" + file.getOriginalFilename();
            
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(
                file.getInputStream(), file.getSize()));

            log.info("File stored in S3 for position {}: s3://{}/{}", positionId, bucket, key);
        } catch (IOException e) {
            log.error("Failed to store file in S3 for position {}", positionId, e);
            throw new StorageException("Failed to store file in S3: " + e.getMessage(), e);
        }
    }

    @Override
    public InputStream retrieveFile(String positionId) throws StorageException {
        try {
            // List objects in the position folder and get the first one
            String key = positionId + "/";
            
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

            return s3Client.getObject(getObjectRequest);
        } catch (Exception e) {
            log.error("Failed to retrieve file from S3 for position {}", positionId, e);
            throw new StorageException("Failed to retrieve file from S3: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteFile(String positionId) throws StorageException {
        try {
            String key = positionId + "/";
            
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

            s3Client.deleteObject(deleteObjectRequest);
            log.info("File deleted from S3 for position {}", positionId);
        } catch (Exception e) {
            log.error("Failed to delete file from S3 for position {}", positionId, e);
            throw new StorageException("Failed to delete file from S3: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean fileExists(String positionId) throws StorageException {
        try {
            String key = positionId + "/";
            
            HeadObjectRequest headObjectRequest = HeadObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

            s3Client.headObject(headObjectRequest);
            return true;
        } catch (Exception e) {
            log.debug("File does not exist in S3 for position {}", positionId);
            return false;
        }
    }

    @Override
    public long getFileSize(String positionId) throws StorageException {
        try {
            String key = positionId + "/";
            
            HeadObjectRequest headObjectRequest = HeadObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

            HeadObjectResponse response = s3Client.headObject(headObjectRequest);
            return response.contentLength();
        } catch (Exception e) {
            log.error("Failed to get file size from S3 for position {}", positionId, e);
            throw new StorageException("Failed to get file size from S3: " + e.getMessage(), e);
        }
    }

    @Override
    public String getBackendName() {
        return "s3";
    }

    @Override
    public String storeTemporaryFile(String positionId, MultipartFile file) throws StorageException {
        try {
            String key = "temp/" + positionId + "/" + file.getOriginalFilename();
            
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(
                file.getInputStream(), file.getSize()));

            log.info("Temporary file stored in S3 for position {}: s3://{}/{}", positionId, bucket, key);
            return "s3://" + bucket + "/" + key;
        } catch (IOException e) {
            log.error("Failed to store temporary file in S3 for position {}", positionId, e);
            throw new StorageException("Failed to store temporary file in S3: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteTemporaryFile(String filePath) throws StorageException {
        try {
            // Extract bucket and key from S3 path (s3://bucket/key)
            String[] parts = filePath.replace("s3://", "").split("/", 2);
            if (parts.length != 2) {
                throw new StorageException("Invalid S3 path: " + filePath);
            }
            
            String key = parts[1];
            
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

            s3Client.deleteObject(deleteObjectRequest);
            log.info("Temporary file deleted from S3: {}", filePath);
        } catch (Exception e) {
            log.error("Failed to delete temporary file from S3: {}", filePath, e);
            throw new StorageException("Failed to delete temporary file from S3: " + e.getMessage(), e);
        }
    }
}
