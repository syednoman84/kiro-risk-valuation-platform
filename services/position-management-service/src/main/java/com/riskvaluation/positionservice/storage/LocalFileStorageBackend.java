package com.riskvaluation.positionservice.storage;

import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Local filesystem implementation of FileStorageBackend.
 * 
 * Stores files on the local filesystem at a configured base path.
 * Suitable for development and single-server deployments.
 */
@Slf4j
@RequiredArgsConstructor
public class LocalFileStorageBackend implements FileStorageBackend {

    private final String basePath;

    @Override
    public void storeFile(String positionId, MultipartFile file) throws StorageException {
        try {
            Path directory = Paths.get(basePath, positionId);
            Files.createDirectories(directory);

            Path filePath = directory.resolve(file.getOriginalFilename());
            file.transferTo(filePath.toFile());

            log.info("File stored locally for position {}: {}", positionId, filePath);
        } catch (IOException e) {
            log.error("Failed to store file locally for position {}", positionId, e);
            throw new StorageException("Failed to store file: " + e.getMessage(), e);
        }
    }

    @Override
    public InputStream retrieveFile(String positionId) throws StorageException {
        try {
            Path directory = Paths.get(basePath, positionId);
            File[] files = directory.toFile().listFiles();

            if (files == null || files.length == 0) {
                throw new StorageException("No files found for position: " + positionId);
            }

            // Return the first file found (typically the ZIP archive)
            return new FileInputStream(files[0]);
        } catch (IOException e) {
            log.error("Failed to retrieve file for position {}", positionId, e);
            throw new StorageException("Failed to retrieve file: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteFile(String positionId) throws StorageException {
        try {
            Path directory = Paths.get(basePath, positionId);
            if (Files.exists(directory)) {
                Files.walk(directory)
                    .sorted((a, b) -> b.compareTo(a))
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException e) {
                            log.warn("Failed to delete file: {}", path, e);
                        }
                    });
                log.info("Files deleted locally for position {}", positionId);
            }
        } catch (IOException e) {
            log.error("Failed to delete files for position {}", positionId, e);
            throw new StorageException("Failed to delete files: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean fileExists(String positionId) throws StorageException {
        try {
            Path directory = Paths.get(basePath, positionId);
            return Files.exists(directory) && Files.list(directory).findAny().isPresent();
        } catch (IOException e) {
            log.error("Failed to check file existence for position {}", positionId, e);
            throw new StorageException("Failed to check file existence: " + e.getMessage(), e);
        }
    }

    @Override
    public long getFileSize(String positionId) throws StorageException {
        try {
            Path directory = Paths.get(basePath, positionId);
            File[] files = directory.toFile().listFiles();

            if (files == null || files.length == 0) {
                throw new StorageException("No files found for position: " + positionId);
            }

            return files[0].length();
        } catch (Exception e) {
            log.error("Failed to get file size for position {}", positionId, e);
            throw new StorageException("Failed to get file size: " + e.getMessage(), e);
        }
    }

    @Override
    public String getBackendName() {
        return "local";
    }

    @Override
    public String storeTemporaryFile(String positionId, MultipartFile file) throws StorageException {
        try {
            Path tempDirectory = Paths.get(basePath, "temp", positionId);
            Files.createDirectories(tempDirectory);

            Path filePath = tempDirectory.resolve(file.getOriginalFilename());
            file.transferTo(filePath.toFile());

            log.info("Temporary file stored locally for position {}: {}", positionId, filePath);
            return filePath.toString();
        } catch (IOException e) {
            log.error("Failed to store temporary file for position {}", positionId, e);
            throw new StorageException("Failed to store temporary file: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteTemporaryFile(String filePath) throws StorageException {
        try {
            Path path = Paths.get(filePath);
            if (Files.exists(path)) {
                Files.delete(path);
                log.info("Temporary file deleted: {}", filePath);
            }
        } catch (IOException e) {
            log.error("Failed to delete temporary file: {}", filePath, e);
            throw new StorageException("Failed to delete temporary file: " + e.getMessage(), e);
        }
    }
}
