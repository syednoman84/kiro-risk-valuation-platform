# Implementation Plan: Position Management Service

## Overview

This implementation plan breaks down the Position Management Service into manageable coding tasks. Each task builds incrementally on previous tasks, with property-based tests integrated throughout to validate correctness properties.

---

## Phase 0: Local Development Environment Setup

- [x] 0. Create Docker Compose configuration for local development
  - Create docker-compose.yml with PostgreSQL service
  - Configure PostgreSQL environment variables (user, password, database)
  - Add volume for data persistence
  - Add health checks
  - Create .env file with configuration
  - Document how to start/stop services
  - _Requirements: 1.1, 7.1_

## Phase 1: Project Setup and Core Infrastructure

- [x] 1. Set up Spring Boot project structure and dependencies
  - Create Maven/Gradle project with Spring Boot 3.x
  - Add dependencies: Spring Data JPA, PostgreSQL driver, OpenCSV, AWS SDK (optional), Azure SDK (optional)
  - Add async processing dependencies: Spring Task Scheduling, Message Queue (RabbitMQ/Kafka optional)
  - Configure application.yml with database, storage, and async settings
  - Set up logging configuration
  - _Requirements: 1.1, 7.1_

- [x] 2. Create database schema and entity classes
  - Create PositionMetadata entity with all fields (including uploadStatus, uploadProgress)
  - Create Loan entity with relationships
  - Create PaymentSchedule entity
  - Create CustomField entity
  - Create RateSchedule entity
  - Create ValidationError entity
  - Create PositionExecutionMapping entity
  - Create PositionAuditLog entity
  - Set up JPA repositories for all entities
  - _Requirements: 1.1, 2.1, 7.1_

- [ ]* 2.1 Write unit tests for entity relationships
  - Test entity mappings and cascading operations
  - Test repository CRUD operations
  - _Requirements: 1.1, 2.1_

- [x] 3. Create configuration classes and beans
  - Create StorageConfiguration bean for file storage backend selection
  - Create FileStorageBackend interface and implementations (Local, S3, Azure)
  - Create NoOpFileStorageBackend for when file storage is disabled
  - Create AuditLoggingService interface and implementation
  - Create UserContextExtractor for JWT/security context
  - _Requirements: 1.1, 7.1_

---

## Phase 2: Validation and Parsing Services

- [x] 4. Implement ValidationService
  - Implement validateZipFile() - Check if file is valid ZIP
  - Implement validateRequiredCsvFiles() - Check for required CSV files
  - Implement validateCsvColumns() - Check for required columns in each CSV
  - Implement validateDataTypes() - Validate column data types
  - Implement validateLoanIdUniqueness() - Check for duplicate loan IDs
  - Implement validateNumericFields() - Validate numeric values
  - Implement validateDateFields() - Validate date values
  - Create ValidationResult class to hold validation errors
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.12, 1.13_

- [ ]* 4.1 Write property test for ZIP file validation
  - **Property 1: Upload Validation Completeness**
  - **Validates: Requirements 1.1, 1.2, 1.11**
  - Generate valid and invalid ZIP files, verify validation behavior

- [ ]* 4.2 Write property test for CSV column validation
  - **Property 2: Validation Error Reporting**
  - **Validates: Requirements 1.14, 1.15**
  - Generate CSV files with missing columns, verify error reporting

- [ ]* 4.3 Write property test for loan ID uniqueness
  - **Property 3: Loan ID Uniqueness Enforcement**
  - **Validates: Requirement 1.16**
  - Generate loan data with and without duplicates, verify rejection

- [x] 5. Implement ParsingService
  - Implement parsePositionFile() - Main orchestration method
  - Implement parseLoans() - Parse loans.csv with error handling
  - Implement parsePaymentSchedules() - Parse paymentschedule.csv with error handling
  - Implement parseCustomFields() - Parse customfields.csv with error handling
  - Implement parseRateSchedules() - Parse rateschedule.csv with error handling
  - Create record-level error handling to continue on individual record failures
  - Create ParsedPositionData class to hold parsed data
  - _Requirements: 1.7, 1.8, 1.9, 1.10, 1.17_

- [ ]* 5.1 Write property test for record-level error handling
  - **Property 4: Record-Level Error Handling**
  - **Validates: Requirements 1.7, 1.8, 1.9, 1.10**
  - Generate CSV files with empty required columns, verify rejection of bad records and continuation

- [ ]* 5.2 Write unit tests for CSV parsing
  - Test parsing of valid CSV files
  - Test parsing with various data types
  - Test handling of special characters and encoding
  - _Requirements: 1.7, 1.8, 1.9, 1.10_

---

## Phase 2.5: Asynchronous Upload Processing

- [x] 2.5 Create pluggable upload queue infrastructure
  - Create UploadQueueProvider interface (abstraction layer)
  - Create UploadQueueMessage class
  - Create DatabaseUploadQueueProvider implementation
    - Create UploadQueue entity for tracking pending uploads
    - Implement enqueue() - Add upload to database queue
    - Implement dequeue() - Fetch pending uploads from database
    - Implement markProcessing() - Update status to PROCESSING
    - Implement markCompleted() - Update status to COMPLETED
    - Implement markFailed() - Update status to FAILED with error message
  - Create configuration to select queue provider via application.yml
  - Add @ConditionalOnProperty annotations for future RabbitMQ/Kafka implementations
  - _Requirements: 1.1, 1.18_

- [ ]* 2.5.1 Create RabbitMQ queue provider stub (for future implementation)
  - Create RabbitMQUploadQueueProvider class with @ConditionalOnProperty
  - Add TODO comments for future implementation
  - Document how to enable RabbitMQ in application.yml
  - _Requirements: 1.1, 1.18_

- [ ]* 2.5.2 Create Kafka queue provider stub (for future implementation)
  - Create KafkaUploadQueueProvider class with @ConditionalOnProperty
  - Add TODO comments for future implementation
  - Document how to enable Kafka in application.yml
  - _Requirements: 1.1, 1.18_

- [x] 2.6 Create background job for upload processing
  - Create UploadProcessingConfiguration with ThreadPoolTaskExecutor
  - Create UploadProcessingJob with @Scheduled method
  - Implement job to fetch pending uploads from UploadQueueProvider
  - Process uploads and update status via UploadQueueProvider
  - Add error handling and retry logic
  - _Requirements: 1.1, 1.18_

- [ ]* 2.7 Write unit tests for upload queue
  - Test enqueue operations
  - Test queue processing
  - Test progress updates
  - Test database queue provider
  - _Requirements: 1.1, 1.18_

- [ ]* 2.8 Create optional docker-compose for RabbitMQ/Kafka (future reference)
  - Create docker-compose-rabbitmq.yml with RabbitMQ service
  - Create docker-compose-kafka.yml with Kafka service
  - Document how to use these for future migration
  - Add comments explaining when to use each
  - _Requirements: 1.1, 1.18_

## Phase 3: Storage and Metadata Management

- [x] 6. Implement StorageService
  - Implement storePositionMetadata() - Save metadata to database
  - Implement storeLoans() - Batch insert loans
  - Implement storePaymentSchedules() - Batch insert payment schedules
  - Implement storeCustomFields() - Batch insert custom fields
  - Implement storeRateSchedules() - Batch insert rate schedules
  - Implement storeZipFile() - Store original ZIP if configured
  - Implement deletePositionData() - Delete all data for a position
  - Implement updatePositionData() - Update position data
  - Add transaction management for data consistency
  - _Requirements: 1.1, 2.1, 6.2, 6.3_

- [ ]* 6.1 Write property test for metadata accuracy
  - **Property 5: Metadata Accuracy**
  - **Validates: Requirements 2.1, 2.2, 2.5**
  - Generate position files, verify stored metadata matches actual data

- [x] 7. Implement PositionService - Upload workflow (Async)
  - Implement uploadPosition() - Create metadata and enqueue for processing
  - Set uploadStatus to IN_PROGRESS immediately
  - Store file temporarily
  - Enqueue upload to UploadProcessingService
  - Return UploadPositionResponse with position ID and IN_PROGRESS status
  - Call AuditLoggingService to log the upload initiation
  - _Requirements: 1.1, 1.18, 7.5_

- [x] 7.1 Implement async upload processing workflow
  - Implement background processing of enqueued uploads
  - Call ValidationService for all validations
  - Call ParsingService to parse CSV files
  - Call StorageService to store data
  - Update uploadStatus to COMPLETED or PARTIAL_ERROR based on results
  - Handle upload failures and set uploadStatus to FAILED
  - Update uploadProgress during processing (0-100%)
  - Call AuditLoggingService to log completion/failure
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.11, 1.18, 7.5_

- [ ]* 7.2 Write property test for upload validation completeness
  - **Property 1: Upload Validation Completeness**
  - **Validates: Requirements 1.1, 1.2, 1.11**
  - Generate valid position files, verify they are stored and return valid ID

---

## Phase 4: Data Retrieval and Querying

- [x] 8. Implement PositionService - Retrieval methods
  - Implement getPositionMetadata() - Retrieve position metadata
  - Implement listPositions() - List all positions with pagination
  - Implement searchPositions() - Search by name (returns all regardless of status)
  - Implement getLoans() - Get loans with pagination (check uploadStatus)
  - Implement getLoan() - Get specific loan with all related data (check uploadStatus)
  - Implement getPaymentSchedules() - Get payment schedules for loans
  - Implement getCustomFields() - Get custom fields for loans
  - Implement getRateSchedules() - Get rate schedules for loans
  - Add filtering and sorting support
  - _Requirements: 2.2, 2.3, 2.4, 2.6, 3.1, 3.2, 3.3, 3.4, 3.5, 3.6_

- [ ]* 8.1 Write property test for data retrieval consistency
  - **Property 6: Data Retrieval Consistency**
  - **Validates: Requirement 3.2**
  - Retrieve loans and verify all related data is returned completely

- [ ]* 8.2 Write property test for pagination consistency
  - **Property 11: Pagination Consistency**
  - **Validates: Requirements 2.3, 3.1**
  - Generate large datasets, verify pagination returns correct subsets without duplication

- [ ]* 8.3 Write property test for filter accuracy
  - **Property 12: Filter Accuracy**
  - **Validates: Requirement 2.4**
  - Apply filters, verify only matching position files are returned

- [ ]* 8.4 Write property test for search functionality
  - **Property 13: Search Returns All Positions**
  - **Validates: Requirement 2.6**
  - Search by name, verify all matching files returned regardless of uploadStatus

---

## Phase 5: Update and Delete Operations

- [x] 9. Implement PositionService - Update operations
  - Implement updatePosition() - Main update orchestration
  - Check canUpdatePosition() - Verify position is not in use
  - Implement metadata-only update optimization (skip parsing if only name/date changed)
    - Update metadata directly without async processing
    - Return success response immediately
  - Implement full update with async processing
    - Set uploadStatus to IN_PROGRESS
    - Enqueue for async processing
    - Return UploadPositionResponse with IN_PROGRESS status
  - Async processing: Delete previous data and store new data
  - Update uploadStatus to COMPLETED, PARTIAL_ERROR, or FAILED
  - Call AuditLoggingService to log the update
  - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.5, 7.5_

- [ ]* 9.1 Write property test for update validation consistency
  - **Property 9: Update Validation Consistency**
  - **Validates: Requirement 6.2**
  - Update files with valid and invalid data, verify validation is applied consistently

- [ ]* 9.2 Write property test for metadata-only update optimization
  - **Property 10: Metadata-Only Update Optimization**
  - **Validates: Requirements 6.4, 6.5**
  - Update only name/date, verify CSV parsing is skipped

- [x] 10. Implement PositionService - Delete operations
  - Implement deletePosition() - Main delete orchestration
  - Check canDeletePosition() - Verify position is not in use
  - Call StorageService to delete all data
  - Delete original ZIP file if stored
  - Call AuditLoggingService to log the deletion
  - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5, 7.5_

- [ ]* 10.1 Write property test for deletion prevents retrieval
  - **Property 7: Deletion Prevents Retrieval**
  - **Validates: Requirement 4.2**
  - Delete position file, verify subsequent retrieval returns 404

- [ ]* 10.2 Write property test for deletion restriction
  - **Property 8: Deletion Restriction for In-Use Files**
  - **Validates: Requirement 4.3**
  - Mark file as in-use, verify deletion is prevented

---

## Phase 6: Execution Tracking and Status Management

- [x] 11. Implement execution tracking methods
  - Implement markAsUsedInExecution() - Track execution usage
  - Implement markAsUnusedInExecution() - Remove execution tracking
  - Implement canDeletePosition() - Check if position is in use
  - Implement canUpdatePosition() - Check if position is in use
  - Implement validatePositionForExecution() - Validate position is ready for execution
  - Create and manage PositionExecutionMapping records
  - _Requirements: 4.3, 6.1_

- [ ]* 11.1 Write property test for upload status prevents access
  - **Property 17: Upload Status Prevents In-Progress Access**
  - **Validates: Requirements 1.18, 3.1, 3.2**
  - Try to access IN_PROGRESS position, verify rejection with error

---

## Phase 7: REST API Controllers

- [x] 12. Implement PositionController - Upload and metadata endpoints
  - Implement POST /api/positions/upload - Async upload position file
    - Accept file, name, positionDate
    - Create metadata with IN_PROGRESS status
    - Enqueue for async processing
    - Return UploadPositionResponse with position ID immediately
  - Implement GET /api/positions/{positionId} - Get position metadata (includes uploadStatus and uploadProgress)
  - Implement GET /api/positions - List positions with pagination
  - Implement GET /api/positions/search - Search positions by name
  - Add request validation and error handling
  - Extract user context from security context
  - _Requirements: 1.1, 2.2, 2.3, 2.4, 2.6, 7.1_

- [ ]* 12.1 Write unit tests for upload endpoint
  - Test successful upload initiation (returns immediately)
  - Test invalid file format
  - Test missing CSV files
  - Test metadata creation with IN_PROGRESS status
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6_

- [x] 13. Implement PositionController - Data retrieval endpoints
  - Implement GET /api/positions/{positionId}/loans - Get loans with pagination
  - Implement GET /api/positions/{positionId}/loans/{loanId} - Get specific loan
  - Implement GET /api/positions/{positionId}/payment-schedules - Get payment schedules
  - Implement GET /api/positions/{positionId}/custom-fields - Get custom fields
  - Implement GET /api/positions/{positionId}/rate-schedules - Get rate schedules
  - Add uploadStatus validation before returning data
  - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6_

- [ ]* 13.1 Write unit tests for data retrieval endpoints
  - Test successful retrieval
  - Test pagination
  - Test filtering
  - Test 404 errors for missing data
  - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6_

- [x] 14. Implement PositionController - Update and delete endpoints
  - Implement PUT /api/positions/{positionId} - Update position file
  - Implement DELETE /api/positions/{positionId} - Delete position file
  - Add validation for in-use positions
  - Add error handling for concurrent modifications
  - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.5, 4.1, 4.2, 4.3, 4.4, 4.5_

- [ ]* 14.1 Write unit tests for update/delete endpoints
  - Test successful update
  - Test update restrictions
  - Test successful deletion
  - Test deletion restrictions
  - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.5, 4.1, 4.2, 4.3, 4.4, 4.5_

- [x] 15. Implement PositionController - Execution tracking endpoints
  - Implement POST /api/positions/{positionId}/mark-as-used - Mark as used
  - Implement POST /api/positions/{positionId}/mark-as-unused - Mark as unused
  - Add validation and error handling
  - _Requirements: 4.3, 6.1_

---

## Phase 8: Audit Logging

- [x] 16. Implement AuditLoggingService
  - Implement logUpload() - Log upload actions
  - Implement logUpdate() - Log update actions
  - Implement logDelete() - Log delete actions
  - Implement logMarkAsUsed() - Log execution tracking
  - Implement logMarkAsUnused() - Log execution untracking
  - Implement logFailure() - Log failed operations
  - Implement getAuditLogs() - Retrieve audit logs for position
  - Implement getAuditLogsByUser() - Retrieve audit logs by user
  - Implement getAuditLogsByDateRange() - Retrieve audit logs by date range
  - Use async logging to avoid performance impact
  - _Requirements: 7.5_

- [ ]* 16.1 Write property test for audit logging completeness
  - **Property 19: Audit Logging Completeness**
  - **Validates: Requirement 7.5**
  - Perform actions, verify audit logs are created with all required information

- [ ]* 16.2 Write property test for audit log retrieval
  - **Property 20: Audit Log Retrieval**
  - **Validates: Requirement 7.5**
  - Retrieve audit logs, verify complete action history is returned

- [x] 17. Implement audit logging endpoints
  - Implement GET /api/positions/{positionId}/audit-logs - Get position audit logs
  - Implement GET /api/audit-logs/user/{userId} - Get user audit logs
  - Implement GET /api/audit-logs/date-range - Get audit logs by date range
  - Add pagination support
  - _Requirements: 7.5_

---

## Phase 9: Error Handling and Validation

- [x] 18. Implement comprehensive error handling
  - Create custom exception classes (ValidationException, PositionNotFoundException, etc.)
  - Implement global exception handler with @ControllerAdvice
  - Create structured error response format
  - Map exceptions to appropriate HTTP status codes
  - Include detailed error messages and error codes
  - _Requirements: 7.1, 7.2, 7.3, 7.4, 7.5_

- [ ]* 18.1 Write unit tests for error handling
  - Test various error scenarios
  - Verify error response format
  - Verify HTTP status codes
  - _Requirements: 7.1, 7.2, 7.3, 7.4, 7.5_

---

## Phase 10: Performance and Concurrency

- [x] 19. Implement performance optimizations
  - Add database indexing on frequently queried columns (positionId, loanId, uploadTimestamp)
  - Implement batch operations for large inserts
  - Add connection pooling configuration
  - Implement pagination for large result sets
  - Add caching for metadata queries (optional)
  - _Requirements: 5.1, 5.2, 5.3, 5.4_

- [ ]* 19.1 Write property test for concurrent upload safety
  - **Property 14: Concurrent Upload Safety**
  - **Validates: Requirement 5.5**
  - Perform concurrent uploads, verify no data corruption or loss

- [ ]* 19.2 Write property test for large file upload performance
  - **Property 15: Performance Requirement - Large File Upload**
  - **Validates: Requirement 5.1**
  - Upload 100,000 loan file, verify completion within 60 seconds

- [ ]* 19.3 Write property test for query response time
  - **Property 16: Performance Requirement - Query Response Time**
  - **Validates: Requirement 5.3**
  - Query large dataset (1M loans), verify response within 2 seconds

---

## Phase 11: Integration and Testing

- [x] 20. Checkpoint - Ensure all tests pass
  - Run all unit tests
  - Run all property-based tests
  - Verify code coverage
  - Ask the user if questions arise

- [ ]* 20.1 Write integration tests
  - Test complete upload workflow
  - Test complete retrieval workflow
  - Test complete update workflow
  - Test complete delete workflow
  - Test concurrent operations
  - _Requirements: 1.1, 2.1, 3.1, 4.1, 6.1_

- [x] 21. Final Checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise

---

## Asynchronous Upload Architecture Notes

### Upload Processing Flow

1. **User initiates upload** → `POST /api/positions/upload`
   - File stored temporarily
   - PositionMetadata created with `uploadStatus = IN_PROGRESS`
   - Position ID returned immediately
   - Upload enqueued for background processing

2. **Background job processes upload** (runs every 1 second)
   - Fetches pending uploads from UploadQueueProvider
   - Validates ZIP and CSV files
   - Parses CSV data
   - Stores to database
   - Updates `uploadProgress` (0-100%)
   - Updates `uploadStatus` to COMPLETED/PARTIAL_ERROR/FAILED

3. **User polls for progress** → `GET /api/positions/{positionId}`
   - Returns current `uploadStatus` and `uploadProgress`
   - UI shows progress bar

### Pluggable Queue Architecture

The upload queue uses a provider pattern to support multiple backends:

**Local Development (Default):**
```yaml
upload:
  queue:
    provider: database
```
- Uses database-backed queue (UploadQueue table)
- No external dependencies
- Perfect for local testing

**Production (Future):**
```yaml
upload:
  queue:
    provider: rabbitmq  # or kafka
```
- Switch to RabbitMQ or Kafka
- No code changes needed
- Just change configuration and enable provider

### Docker Compose Setup

**Start local environment:**
```bash
docker-compose up -d
```

**Services:**
- PostgreSQL on localhost:5432
- Spring Boot app on localhost:8080

**Stop services:**
```bash
docker-compose down
```

**View logs:**
```bash
docker-compose logs -f position-service
```

**Future: Add RabbitMQ/Kafka:**
```bash
docker-compose -f docker-compose.yml -f docker-compose-rabbitmq.yml up -d
# or
docker-compose -f docker-compose.yml -f docker-compose-kafka.yml up -d
```

### Implementation Considerations

- Use ThreadPoolTaskExecutor with configurable pool size (default: 5-10 threads)
- Implement retry logic for failed uploads (configurable max retries)
- Store temporary files in configurable location
- Clean up temporary files after processing
- Use database transactions for data consistency
- Implement proper error handling and logging
- UploadQueueProvider abstraction allows easy migration to RabbitMQ/Kafka later
- Use @ConditionalOnProperty for provider selection

## General Notes

- All property-based tests should run a minimum of 100 iterations
- Use QuickTheories for property-based testing in Java
- Implement proper transaction management for data consistency
- Use async logging to avoid performance impact on main operations
- Implement proper error handling and validation at all layers
- Follow Spring Boot best practices and conventions
- Use dependency injection for all services
- Implement proper logging throughout the application
- For async upload, ensure thread safety and proper resource cleanup
