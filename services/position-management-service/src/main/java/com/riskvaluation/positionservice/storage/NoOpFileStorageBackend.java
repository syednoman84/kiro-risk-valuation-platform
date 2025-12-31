package com.riskvaluation.positionservice.storage;

import org.springframework.web.multipart.MultipartFile;
import lombok.extern.slf4j.Slf4j;
import java.io.InputStream;

/**
 * No-operation implementation of FileStorageBackend.
 * 
 * Used when file storage is disabled. All operations are no-ops.
 * Useful for testing and scenarios where original files don't need to be stored.
 */
@Slf4j
public class NoOpFileStorageBackend implements FileStorageBackend {

    @Override
    public void storeFile(String positionId, MultipartFile file) throws StorageException {
        log.debug("No-op: File storage disabled for position {}", positionId);
    }

    @Override
    public InputStream retrieveFile(String positionId) throws StorageException {
        log.debug("No-op: File retrieval disabled for position {}", positionId);
        throw new StorageException("File storage is disabled");
    }

    @Override
    public void deleteFile(String positionId) throws StorageException {
        log.debug("No-op: File deletion disabled for position {}", positionId);
    }

    @Override
    public boolean fileExists(String positionId) throws StorageException {
        log.debug("No-op: File existence check disabled for position {}", positionId);
        return false;
    }

    @Override
    public long getFileSize(String positionId) throws StorageException {
        log.debug("No-op: File size check disabled for position {}", positionId);
        return 0;
    }

    @Override
    public String getBackendName() {
        return "noop";
    }

    @Override
    public String storeTemporaryFile(String positionId, MultipartFile file) throws StorageException {
        log.debug("No-op: Temporary file storage disabled for position {}", positionId);
        return "noop://" + positionId + "/" + file.getOriginalFilename();
    }

    @Override
    public void deleteTemporaryFile(String filePath) throws StorageException {
        log.debug("No-op: Temporary file deletion disabled for path {}", filePath);
    }
}
