package com.riskvaluation.positionservice.storage;

import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;

/**
 * Interface for file storage backends.
 * 
 * Provides abstraction for different storage implementations (local filesystem, S3, Azure).
 * Allows the application to switch between storage backends without code changes.
 */
public interface FileStorageBackend {

    /**
     * Stores a file to the backend storage.
     * 
     * @param positionId The position file ID
     * @param file The file to store
     * @throws StorageException if storage operation fails
     */
    void storeFile(String positionId, MultipartFile file) throws StorageException;

    /**
     * Retrieves a file from the backend storage.
     * 
     * @param positionId The position file ID
     * @return InputStream for reading the file
     * @throws StorageException if retrieval operation fails
     */
    InputStream retrieveFile(String positionId) throws StorageException;

    /**
     * Deletes a file from the backend storage.
     * 
     * @param positionId The position file ID
     * @throws StorageException if deletion operation fails
     */
    void deleteFile(String positionId) throws StorageException;

    /**
     * Checks if a file exists in the backend storage.
     * 
     * @param positionId The position file ID
     * @return true if file exists, false otherwise
     * @throws StorageException if check operation fails
     */
    boolean fileExists(String positionId) throws StorageException;

    /**
     * Gets the size of a stored file in bytes.
     * 
     * @param positionId The position file ID
     * @return File size in bytes
     * @throws StorageException if operation fails
     */
    long getFileSize(String positionId) throws StorageException;

    /**
     * Gets the name of this storage backend.
     * 
     * @return Backend name (e.g., "local", "s3", "azure")
     */
    String getBackendName();

    /**
     * Stores a file temporarily during upload processing.
     * 
     * @param positionId The position file ID
     * @param file The file to store temporarily
     * @return The path where the file was stored
     * @throws StorageException if storage operation fails
     */
    String storeTemporaryFile(String positionId, MultipartFile file) throws StorageException;

    /**
     * Deletes a temporary file after processing.
     * 
     * @param filePath The path of the temporary file to delete
     * @throws StorageException if deletion operation fails
     */
    void deleteTemporaryFile(String filePath) throws StorageException;
}
