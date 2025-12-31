package com.riskvaluation.positionservice.storage;

import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import java.io.InputStream;

/**
 * Azure Blob Storage implementation of FileStorageBackend.
 * 
 * Stores files in Azure Blob Storage container. Suitable for Azure cloud deployments.
 */
@Slf4j
@RequiredArgsConstructor
public class AzureFileStorageBackend implements FileStorageBackend {

    private final BlobContainerClient containerClient;

    @Override
    public void storeFile(String positionId, MultipartFile file) throws StorageException {
        try {
            String blobName = positionId + "/" + file.getOriginalFilename();
            BlobClient blobClient = containerClient.getBlobClient(blobName);
            
            blobClient.upload(file.getInputStream(), file.getSize(), true);
            
            log.info("File stored in Azure for position {}: {}", positionId, blobName);
        } catch (Exception e) {
            log.error("Failed to store file in Azure for position {}", positionId, e);
            throw new StorageException("Failed to store file in Azure: " + e.getMessage(), e);
        }
    }

    @Override
    public InputStream retrieveFile(String positionId) throws StorageException {
        try {
            // List blobs in the position folder and get the first one
            String blobName = containerClient.listBlobs()
                .stream()
                .filter(blob -> blob.getName().startsWith(positionId + "/"))
                .map(blob -> blob.getName())
                .findFirst()
                .orElseThrow(() -> new StorageException("No files found for position: " + positionId));

            BlobClient blobClient = containerClient.getBlobClient(blobName);
            return blobClient.openInputStream();
        } catch (Exception e) {
            log.error("Failed to retrieve file from Azure for position {}", positionId, e);
            throw new StorageException("Failed to retrieve file from Azure: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteFile(String positionId) throws StorageException {
        try {
            containerClient.listBlobs()
                .stream()
                .filter(blob -> blob.getName().startsWith(positionId + "/"))
                .forEach(blob -> {
                    BlobClient blobClient = containerClient.getBlobClient(blob.getName());
                    blobClient.delete();
                });
            
            log.info("Files deleted from Azure for position {}", positionId);
        } catch (Exception e) {
            log.error("Failed to delete files from Azure for position {}", positionId, e);
            throw new StorageException("Failed to delete files from Azure: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean fileExists(String positionId) throws StorageException {
        try {
            return containerClient.listBlobs()
                .stream()
                .anyMatch(blob -> blob.getName().startsWith(positionId + "/"));
        } catch (Exception e) {
            log.error("Failed to check file existence in Azure for position {}", positionId, e);
            throw new StorageException("Failed to check file existence in Azure: " + e.getMessage(), e);
        }
    }

    @Override
    public long getFileSize(String positionId) throws StorageException {
        try {
            String blobName = containerClient.listBlobs()
                .stream()
                .filter(blob -> blob.getName().startsWith(positionId + "/"))
                .map(blob -> blob.getName())
                .findFirst()
                .orElseThrow(() -> new StorageException("No files found for position: " + positionId));

            BlobClient blobClient = containerClient.getBlobClient(blobName);
            return blobClient.getProperties().getBlobSize();
        } catch (Exception e) {
            log.error("Failed to get file size from Azure for position {}", positionId, e);
            throw new StorageException("Failed to get file size from Azure: " + e.getMessage(), e);
        }
    }

    @Override
    public String getBackendName() {
        return "azure";
    }

    @Override
    public String storeTemporaryFile(String positionId, MultipartFile file) throws StorageException {
        try {
            String blobName = "temp/" + positionId + "/" + file.getOriginalFilename();
            BlobClient blobClient = containerClient.getBlobClient(blobName);
            
            blobClient.upload(file.getInputStream(), file.getSize(), true);
            
            log.info("Temporary file stored in Azure for position {}: {}", positionId, blobName);
            return blobName;
        } catch (Exception e) {
            log.error("Failed to store temporary file in Azure for position {}", positionId, e);
            throw new StorageException("Failed to store temporary file in Azure: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteTemporaryFile(String filePath) throws StorageException {
        try {
            BlobClient blobClient = containerClient.getBlobClient(filePath);
            blobClient.delete();
            
            log.info("Temporary file deleted from Azure: {}", filePath);
        } catch (Exception e) {
            log.error("Failed to delete temporary file from Azure: {}", filePath, e);
            throw new StorageException("Failed to delete temporary file from Azure: " + e.getMessage(), e);
        }
    }
}
