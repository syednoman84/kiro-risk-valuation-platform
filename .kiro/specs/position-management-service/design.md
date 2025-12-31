# Design Document: Position Management Service

## Overview

The Position Management Service is a Spring Boot microservice that manages the complete lifecycle of loan position files. It provides REST APIs for uploading, validating, storing, retrieving, and deleting position files (ZIP archives containing CSV data). The service handles large-scale data processing with efficient storage mechanisms, comprehensive validation, and real-time progress tracking.

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    REST API Layer                            │
│  (PositionController - HTTP endpoints for CRUD operations)   │
└────────────────────┬────────────────────────────────────────┘
                     │
┌────────────────────▼────────────────────────────────────────┐
│                  Service Layer                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │ PositionService - Orchestrates business logic        │   │
│  │ ValidationService - Validates position files         │   │
│  │ ParsingService - Parses CSV files                    │   │
│  │ StorageService - Manages file storage                │   │
│  └──────────────────────────────────────────────────────┘   │
└────────────────────┬────────────────────────────────────────┘
                     │
┌────────────────────▼────────────────────────────────────────┐
│                Repository Layer                              │
│  ┌──────────────────────────────────────────────────────┐   │
│  │ PositionMetadataRepository - Metadata persistence    │   │
│  │ LoanRepository - Loan data persistence               │   │
│  │ PaymentScheduleRepository - Payment data persistence │   │
│  │ CustomFieldRepository - Custom field persistence     │   │
│  │ RateScheduleRepository - Rate schedule persistence   │   │
│  └──────────────────────────────────────────────────────┘   │
└────────────────────┬────────────────────────────────────────┘
                     │
┌────────────────────▼────────────────────────────────────────┐
│              Data Access Layer                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │ Database (PostgreSQL/MySQL)                          │   │
│  │ File Storage (Local/S3)                              │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

### Component Interactions

1. **REST API Layer** - Receives HTTP requests and delegates to services
2. **Service Layer** - Implements business logic and orchestrates operations
3. **Repository Layer** - Provides data access abstraction
4. **Data Access Layer** - Persists data to database and file storage

## Components and Interfaces

### 1. PositionController (REST API)

**Endpoints:**
- `POST /api/positions/upload` - Upload a new position file
- `GET /api/positions/{positionId}` - Retrieve position metadata
- `GET /api/positions` - List all positions with pagination and filtering
- `GET /api/positions/{positionId}/loans` - Retrieve loans with pagination
- `GET /api/positions/{positionId}/loans/{loanId}` - Retrieve specific loan with all related data
- `GET /api/positions/{positionId}/payment-schedules` - Retrieve payment schedules
- `GET /api/positions/{positionId}/custom-fields` - Retrieve custom fields
- `GET /api/positions/{positionId}/rate-schedules` - Retrieve rate schedules
- `PUT /api/positions/{positionId}` - Update position file
- `DELETE /api/positions/{positionId}` - Delete position file
- `GET /api/positions/search` - Search positions by name
- `POST /api/positions/{positionId}/mark-as-used` - Mark position file as used in model execution
- `POST /api/positions/{positionId}/mark-as-unused` - Mark position file as unused (when all executions are deleted)

**Request/Response Models:**
```
UploadPositionRequest {
  file: MultipartFile (ZIP archive)
  name: String
  positionDate: LocalDate
}

PositionMetadataResponse {
  positionId: UUID
  name: String
  uploadTimestamp: LocalDateTime
  fileSize: Long
  loanCount: Integer
  usedInExecution: Boolean
  validationStatus: ValidationStatus (VALID, INVALID, PARTIAL)
  uploadStatus: UploadStatus (IN_PROGRESS, COMPLETED, FAILED, PARTIAL_ERROR)
  uploadProgress: Integer (0-100)
  recordCounts: {
    loans: Integer
    paymentSchedules: Integer
    customFields: Integer
    rateSchedules: Integer
  }
  validationErrors: List<ValidationError>
}

LoanResponse {
  loanId: String
  positionDate: LocalDate
  currentLoanBalance: BigDecimal
  originalLoanBalance: BigDecimal
  term: Integer
  maturityDate: LocalDate
  interestRate: BigDecimal
  paymentSchedules: List<PaymentScheduleResponse>
  customFields: Map<String, String>
  rateSchedules: List<RateScheduleResponse>
}

ValidationError {
  rowNumber: Integer
  columnName: String
  errorMessage: String
  csvFile: String (loans, paymentschedule, customfields, rateschedule)
}

MarkAsUsedRequest {
  executionId: UUID
}

MarkAsUnusedRequest {
  executionId: UUID
}

MarkAsUsedResponse {
  positionId: UUID
  usedInExecution: Boolean
  message: String
}
```

### 2. PositionService

**Responsibilities:**
- Orchestrate upload, validation, parsing, and storage workflows
- Manage position file lifecycle
- Handle update and delete operations
- Track usage in model executions
- Manage upload status and progress tracking

**Upload Status Lifecycle:**
- `IN_PROGRESS` - Set when upload starts, updated with progress percentage
- `COMPLETED` - Set when all CSV files are successfully parsed and stored
- `PARTIAL_ERROR` - Set when upload completes but some records had validation errors
- `FAILED` - Set when upload fails due to critical validation errors

**Key Methods:**
```
uploadPosition(file: MultipartFile, name: String, positionDate: LocalDate): UploadPositionResponse
  // Returns immediately with position ID and IN_PROGRESS status
  // Enqueues file for async processing
getPositionMetadata(positionId: UUID): PositionMetadataResponse
listPositions(page: Integer, size: Integer, filters: FilterCriteria): Page<PositionMetadataResponse>
searchPositions(name: String, page: Integer, size: Integer): Page<PositionMetadataResponse>
  // Note: searchPositions returns ALL position files regardless of upload status
getLoans(positionId: UUID, page: Integer, size: Integer): Page<LoanResponse>
  // Note: Only available for position files with uploadStatus = COMPLETED or PARTIAL_ERROR
getLoan(positionId: UUID, loanId: String): LoanResponse
  // Note: Only available for position files with uploadStatus = COMPLETED or PARTIAL_ERROR
getPaymentSchedules(positionId: UUID, loanIds: List<String>): List<PaymentScheduleResponse>
getCustomFields(positionId: UUID, loanIds: List<String>): List<CustomFieldResponse>
getRateSchedules(positionId: UUID, loanIds: List<String>): List<RateScheduleResponse>
updatePosition(positionId: UUID, file: MultipartFile, updateType: UpdateType): UploadPositionResponse
  // Returns immediately with position ID and IN_PROGRESS status
  // Enqueues file for async processing
deletePosition(positionId: UUID): void
markAsUsedInExecution(positionId: UUID, executionId: UUID): MarkAsUsedResponse
  // Called by Model Execution Service when a model execution is created
markAsUnusedInExecution(positionId: UUID, executionId: UUID): MarkAsUsedResponse
  // Called by Model Execution Service when all executions using this position are deleted
canDeletePosition(positionId: UUID): Boolean
canUpdatePosition(positionId: UUID): Boolean
validatePositionForExecution(positionId: UUID): void
  // Throws exception if uploadStatus is IN_PROGRESS or FAILED
```

### 3. ValidationService

**Responsibilities:**
- Validate ZIP file structure
- Validate CSV file presence and format
- Validate column existence and data types
- Validate data integrity (uniqueness, numeric values, dates)
- Generate detailed validation error reports

**Key Methods:**
```
validateZipFile(file: MultipartFile): ValidationResult
validateRequiredCsvFiles(zipFile: ZipFile): ValidationResult
validateCsvColumns(csvFile: InputStream, fileName: String, requiredColumns: List<String>): ValidationResult
validateDataTypes(csvFile: InputStream, fileName: String, columnTypes: Map<String, DataType>): ValidationResult
validateLoanIdUniqueness(loans: List<LoanRecord>): ValidationResult
validateNumericFields(records: List<Record>, numericColumns: List<String>): ValidationResult
validateDateFields(records: List<Record>, dateColumns: List<String>): ValidationResult
```

### 4. ParsingService

**Responsibilities:**
- Parse CSV files from ZIP archive
- Extract data into structured objects
- Handle record-level errors gracefully
- Continue processing despite individual record failures

**Key Methods:**
```
parsePositionFile(zipFile: ZipFile): ParsedPositionData
parseLoans(csvInputStream: InputStream): List<LoanRecord>
parsePaymentSchedules(csvInputStream: InputStream): List<PaymentScheduleRecord>
parseCustomFields(csvInputStream: InputStream): List<CustomFieldRecord>
parseRateSchedules(csvInputStream: InputStream): List<RateScheduleRecord>
```

### 5. StorageService

**Responsibilities:**
- Store parsed data to database
- Store original ZIP file to file storage (if configured)
- Manage version history
- Handle concurrent uploads safely
- Support multiple storage backends (local filesystem, S3, etc.)

**Key Methods:**
```
storePositionMetadata(metadata: PositionMetadata): UUID
storeLoans(positionId: UUID, loans: List<LoanRecord>): void
storePaymentSchedules(positionId: UUID, schedules: List<PaymentScheduleRecord>): void
storeCustomFields(positionId: UUID, customFields: List<CustomFieldRecord>): void
storeRateSchedules(positionId: UUID, rateSchedules: List<RateScheduleRecord>): void
storeZipFile(positionId: UUID, file: MultipartFile): void  // Only called if storage.keepOriginalFiles is true
deletePositionData(positionId: UUID): void
updatePositionData(positionId: UUID, newData: ParsedPositionData): void
```

## Data Models

### Database Schema

**PositionMetadata Table**
```
position_id (UUID, PK)
name (VARCHAR)
upload_timestamp (TIMESTAMP)
file_size (BIGINT)
loan_count (INTEGER)
used_in_execution (BOOLEAN)
validation_status (ENUM: VALID, INVALID, PARTIAL)
upload_status (ENUM: IN_PROGRESS, COMPLETED, FAILED, PARTIAL_ERROR)
upload_progress (INTEGER, 0-100)
position_date (DATE)
created_at (TIMESTAMP)
updated_at (TIMESTAMP)
```

**Loan Table**
```
loan_id (VARCHAR, PK)
position_id (UUID, FK)
position_date (DATE)
current_loan_balance (DECIMAL)
original_loan_balance (DECIMAL)
term (INTEGER)
maturity_date (DATE)
interest_rate (DECIMAL)
created_at (TIMESTAMP)
```

**PaymentSchedule Table**
```
payment_schedule_id (UUID, PK)
loan_id (VARCHAR, FK)
position_id (UUID, FK)
position_date (DATE)
start_date (DATE)
end_date (DATE)
interest_rate (DECIMAL)
frequency (VARCHAR)
payment_type (VARCHAR)
num_payments (INTEGER)
amount (DECIMAL)
created_at (TIMESTAMP)
```

**CustomField Table**
```
custom_field_id (UUID, PK)
loan_id (VARCHAR, FK)
position_id (UUID, FK)
position_date (DATE)
field_name (VARCHAR)
field_value (TEXT)
created_at (TIMESTAMP)
```

**RateSchedule Table**
```
rate_schedule_id (UUID, PK)
loan_id (VARCHAR, FK)
position_id (UUID, FK)
position_date (DATE)
term (INTEGER)
initial_fixed_rate_period (INTEGER)
initial_interest_rate (DECIMAL)
index (VARCHAR)
margin (DECIMAL)
rate_cap (DECIMAL)
adjustment_frequency (VARCHAR)
created_at (TIMESTAMP)
```

**ValidationError Table**
```
validation_error_id (UUID, PK)
position_id (UUID, FK)
csv_file (VARCHAR)
row_number (INTEGER)
column_name (VARCHAR)
error_message (TEXT)
created_at (TIMESTAMP)
```

### Java Entity Classes

```java
@Entity
@Table(name = "position_metadata")
public class PositionMetadata {
    @Id
    private UUID positionId;
    private String name;
    private LocalDateTime uploadTimestamp;
    private Long fileSize;
    private Integer loanCount;
    private Boolean usedInExecution;
    @Enumerated(EnumType.STRING)
    private ValidationStatus validationStatus;
    @Enumerated(EnumType.STRING)
    private UploadStatus uploadStatus;
    private Integer uploadProgress;  // 0-100
    private LocalDate positionDate;
    
    @OneToMany(mappedBy = "positionId", cascade = CascadeType.ALL)
    private List<Loan> loans;
    
    @OneToMany(mappedBy = "positionId", cascade = CascadeType.ALL)
    private List<ValidationError> validationErrors;
}

public enum UploadStatus {
    IN_PROGRESS,      // Upload is currently happening
    COMPLETED,        // Upload finished successfully
    FAILED,           // Upload failed
    PARTIAL_ERROR     // Upload completed but some records had errors
}

@Entity
@Table(name = "loan")
public class Loan {
    @Id
    private String loanId;
    @ManyToOne
    @JoinColumn(name = "position_id")
    private PositionMetadata position;
    private LocalDate positionDate;
    private BigDecimal currentLoanBalance;
    private BigDecimal originalLoanBalance;
    private Integer term;
    private LocalDate maturityDate;
    private BigDecimal interestRate;
    
    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL)
    private List<PaymentSchedule> paymentSchedules;
    
    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL)
    private List<CustomField> customFields;
    
    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL)
    private List<RateSchedule> rateSchedules;
}

@Entity
@Table(name = "payment_schedule")
public class PaymentSchedule {
    @Id
    private UUID paymentScheduleId;
    @ManyToOne
    @JoinColumn(name = "loan_id")
    private Loan loan;
    private LocalDate positionDate;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal interestRate;
    private String frequency;
    private String paymentType;
    private Integer numPayments;
    private BigDecimal amount;
}

@Entity
@Table(name = "custom_field")
public class CustomField {
    @Id
    private UUID customFieldId;
    @ManyToOne
    @JoinColumn(name = "loan_id")
    private Loan loan;
    private LocalDate positionDate;
    private String fieldName;
    private String fieldValue;
}

@Entity
@Table(name = "rate_schedule")
public class RateSchedule {
    @Id
    private UUID rateScheduleId;
    @ManyToOne
    @JoinColumn(name = "loan_id")
    private Loan loan;
    private LocalDate positionDate;
    private Integer term;
    private Integer initialFixedRatePeriod;
    private BigDecimal initialInterestRate;
    private String index;
    private BigDecimal margin;
    private BigDecimal rateCap;
    private String adjustmentFrequency;
}

@Entity
@Table(name = "validation_error")
public class ValidationError {
    @Id
    private UUID validationErrorId;
    @ManyToOne
    @JoinColumn(name = "position_id")
    private PositionMetadata position;
    private String csvFile;
    private Integer rowNumber;
    private String columnName;
    private String errorMessage;
}
```

## Correctness Properties

A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.

### Property 1: Upload Validation Completeness
*For any* position file upload, if the file passes all validations (ZIP structure, required CSV files, column existence, data types, uniqueness), then the system SHALL store the position file and return a valid position ID.
**Validates: Requirements 1.1, 1.2, 1.11**

### Property 2: Validation Error Reporting
*For any* position file with validation errors, the system SHALL store the file with error status and provide detailed error messages indicating which rows and columns have issues.
**Validates: Requirements 1.14, 1.15**

### Property 3: Loan ID Uniqueness Enforcement
*For any* position file, the LOANID column in loans.csv and customfields.csv SHALL not contain duplicate values. If duplicates are detected, the system SHALL reject the upload.
**Validates: Requirement 1.16**

### Property 4: Record-Level Error Handling
*For any* CSV file being parsed, if a record has empty required columns, the system SHALL reject that record, log the error with all empty column names, and continue processing subsequent records.
**Validates: Requirements 1.7, 1.8, 1.9, 1.10**

### Property 5: Metadata Accuracy
*For any* position file, the stored metadata (loan count, record counts per CSV file, file size) SHALL match the actual data in the position file.
**Validates: Requirements 2.1, 2.2, 2.5**

### Property 6: Data Retrieval Consistency
*For any* loan retrieved from a position file, all related data (payment schedules, custom fields, rate schedules) SHALL be returned consistently and completely.
**Validates: Requirement 3.2**

### Property 7: Deletion Prevents Retrieval
*For any* deleted position file, subsequent retrieval attempts SHALL return a 404 error and the position file SHALL not be accessible.
**Validates: Requirement 4.2**

### Property 8: Deletion Restriction for In-Use Files
*For any* position file that is marked as used in a model execution, the system SHALL prevent deletion and return an error.
**Validates: Requirement 4.3**

### Property 9: Update Validation Consistency
*For any* position file update, the new data SHALL be validated using the same validation rules as the initial upload.
**Validates: Requirement 6.2**

### Property 10: Metadata-Only Update Optimization
*For any* position file update where only the name and position date are changed, the system SHALL NOT re-parse CSV files or re-validate data.
**Validates: Requirements 6.4, 6.5**

### Property 11: Pagination Consistency
*For any* paginated query, the total number of items across all pages SHALL equal the total count, and no items SHALL be duplicated or missing across pages.
**Validates: Requirements 2.3, 3.1**

### Property 12: Filter Accuracy
*For any* filter applied to position files (by date range, name, loan count), the returned results SHALL only include position files that match all specified filter criteria.
**Validates: Requirement 2.4**

### Property 13: Search Functionality
*For any* search query by position file name, the system SHALL return only position files whose names contain the search term (case-insensitive).
**Validates: Requirement 2.6**

### Property 14: Concurrent Upload Safety
*For any* concurrent uploads, the system SHALL handle them without data corruption, loss, or interference between uploads.
**Validates: Requirement 5.5**

### Property 15: Performance Requirement - Large File Upload
*For any* position file containing 100,000 loans, the system SHALL complete upload, validation, and storage within 60 seconds.
**Validates: Requirement 5.1**

### Property 16: Performance Requirement - Query Response Time
*For any* query on a position file with up to 1 million loans, the system SHALL return results within 2 seconds.
**Validates: Requirement 5.3**

### Property 17: Upload Status Prevents In-Progress Access
*For any* position file with uploadStatus = IN_PROGRESS, attempts to retrieve loan data or execute models SHALL be rejected with an appropriate error message.
**Validates: Requirements 1.18, 3.1, 3.2**

### Property 18: Search Returns All Positions
*For any* search query by position file name, the system SHALL return all matching position files regardless of their uploadStatus (IN_PROGRESS, COMPLETED, FAILED, PARTIAL_ERROR).
**Validates: Requirement 2.6**

### Property 19: Audit Logging Completeness
*For any* action performed on a position file (upload, update, delete, mark as used/unused), the system SHALL create an audit log entry with user ID, username, timestamp, action details, IP address, and status.
**Validates: Requirement 7.5**

### Property 20: Audit Log Retrieval
*For any* position file, the system SHALL return all audit log entries associated with that position file when queried, including complete action history with user information and timestamps.
**Validates: Requirement 7.5**

## Error Handling

### Error Response Format

```json
{
  "errorCode": "VALIDATION_ERROR",
  "message": "Position file validation failed",
  "details": {
    "failedValidations": [
      {
        "type": "MISSING_CSV_FILE",
        "file": "loans.csv",
        "description": "Required CSV file is missing from ZIP archive"
      },
      {
        "type": "MISSING_COLUMN",
        "file": "loans.csv",
        "column": "LOANID",
        "description": "Required column LOANID is missing"
      },
      {
        "type": "INVALID_DATA_TYPE",
        "file": "loans.csv",
        "row": 5,
        "column": "CURRENTLOANBALANCE",
        "value": "abc",
        "expectedType": "NUMERIC",
        "description": "Value 'abc' is not a valid number"
      }
    ]
  },
  "timestamp": "2024-01-15T10:30:00Z",
  "requestId": "req-12345"
}
```

### Error Codes

- `INVALID_FILE_FORMAT` - File is not a ZIP archive
- `MISSING_CSV_FILE` - Required CSV file is missing
- `MISSING_COLUMN` - Required column is missing from CSV
- `INVALID_DATA_TYPE` - Data type validation failed
- `DUPLICATE_LOAN_ID` - Duplicate LOANID found
- `INVALID_NUMERIC_VALUE` - Numeric field contains non-numeric value
- `INVALID_DATE_VALUE` - Date field contains invalid date
- `POSITION_NOT_FOUND` - Position file not found
- `POSITION_IN_USE` - Position file is used in model execution
- `CONCURRENT_MODIFICATION` - Position file is being modified by another request
- `INTERNAL_ERROR` - Unexpected server error

## Testing Strategy

### Unit Testing

Unit tests verify specific examples and edge cases:
- CSV parsing with valid and invalid data
- Validation logic for each data type
- Metadata calculation accuracy
- Error message generation
- Pagination logic
- Filter application

### Property-Based Testing

Property-based tests verify universal properties that should hold across all inputs:
- Upload validation completeness (Property 1)
- Validation error reporting (Property 2)
- Loan ID uniqueness enforcement (Property 3)
- Record-level error handling (Property 4)
- Metadata accuracy (Property 5)
- Data retrieval consistency (Property 6)
- Deletion prevents retrieval (Property 7)
- Deletion restriction for in-use files (Property 8)
- Update validation consistency (Property 9)
- Metadata-only update optimization (Property 10)
- Pagination consistency (Property 11)
- Filter accuracy (Property 12)
- Search functionality (Property 13)
- Concurrent upload safety (Property 14)
- Performance requirements (Properties 15, 16)

**Testing Framework:** JUnit 5 with QuickTheories for property-based testing

**Configuration:** Each property-based test SHALL run a minimum of 100 iterations with randomly generated inputs

**Test Annotation Format:**
```java
@Test
@DisplayName("Property X: [Property Description]")
// **Feature: position-management-service, Property X: [Property Description]**
// **Validates: Requirements X.Y**
public void testPropertyX() {
    // Test implementation
}
```

## Audit Logging

### Audit Trail Requirements

The Position Management Service SHALL maintain a comprehensive audit trail of all actions performed on position files for compliance, troubleshooting, and accountability purposes.

**Audit Log Table:**
```
position_audit_log (
  audit_log_id (UUID, PK)
  position_id (UUID, FK)
  action (ENUM: UPLOAD, UPDATE, DELETE, MARK_AS_USED, MARK_AS_UNUSED)
  user_id (VARCHAR)  // User who performed the action
  username (VARCHAR) // Username for easy identification
  timestamp (TIMESTAMP)
  details (JSON)     // Action-specific details
  ip_address (VARCHAR) // IP address of the request
  status (ENUM: SUCCESS, FAILURE)
  error_message (TEXT) // If status is FAILURE
  created_at (TIMESTAMP)
)
```

**Audit Log Details by Action:**

1. **UPLOAD Action:**
   ```json
   {
     "fileName": "position_2024_01_15.zip",
     "fileSize": 52428800,
     "loanCount": 100000,
     "uploadDurationMs": 45000,
     "validationStatus": "COMPLETED",
     "recordCounts": {
       "loans": 100000,
       "paymentSchedules": 150000,
       "customFields": 100000,
       "rateSchedules": 100000
     }
   }
   ```

2. **UPDATE Action:**
   ```json
   {
     "updateType": "FULL_REPLACEMENT",
     "previousFileName": "position_2024_01_15.zip",
     "newFileName": "position_2024_01_16.zip",
     "fileSize": 52428800,
     "loanCount": 100000,
     "uploadDurationMs": 45000,
     "validationStatus": "COMPLETED"
   }
   ```

3. **DELETE Action:**
   ```json
   {
     "fileName": "position_2024_01_15.zip",
     "fileSize": 52428800,
     "loanCount": 100000,
     "reason": "User initiated deletion"
   }
   ```

4. **MARK_AS_USED Action:**
   ```json
   {
     "executionId": "exec-12345",
     "executionName": "Q1 2024 Valuation Run"
   }
   ```

5. **MARK_AS_UNUSED Action:**
   ```json
   {
     "executionId": "exec-12345",
     "executionName": "Q1 2024 Valuation Run"
   }
   ```

**Audit Logging Service:**

```java
public interface AuditLoggingService {
    void logUpload(UUID positionId, String userId, String username, 
                   String fileName, Long fileSize, Integer loanCount, 
                   Long uploadDurationMs, ValidationStatus validationStatus,
                   Map<String, Integer> recordCounts, String ipAddress);
    
    void logUpdate(UUID positionId, String userId, String username,
                   String previousFileName, String newFileName, Long fileSize,
                   Integer loanCount, Long uploadDurationMs, 
                   ValidationStatus validationStatus, String ipAddress);
    
    void logDelete(UUID positionId, String userId, String username,
                   String fileName, Long fileSize, Integer loanCount,
                   String reason, String ipAddress);
    
    void logMarkAsUsed(UUID positionId, String userId, String username,
                       UUID executionId, String executionName, String ipAddress);
    
    void logMarkAsUnused(UUID positionId, String userId, String username,
                         UUID executionId, String executionName, String ipAddress);
    
    void logFailure(UUID positionId, String userId, String username,
                    String action, String errorMessage, String ipAddress);
    
    Page<AuditLogResponse> getAuditLogs(UUID positionId, Integer page, Integer size);
    
    Page<AuditLogResponse> getAuditLogsByUser(String userId, Integer page, Integer size);
    
    Page<AuditLogResponse> getAuditLogsByDateRange(LocalDateTime startDate, 
                                                    LocalDateTime endDate, 
                                                    Integer page, Integer size);
}
```

**Audit Log Response Model:**

```java
AuditLogResponse {
  auditLogId: UUID
  positionId: UUID
  action: String (UPLOAD, UPDATE, DELETE, MARK_AS_USED, MARK_AS_UNUSED)
  userId: String
  username: String
  timestamp: LocalDateTime
  details: Map<String, Object>
  ipAddress: String
  status: String (SUCCESS, FAILURE)
  errorMessage: String
}
```

**REST Endpoints for Audit Logs:**

- `GET /api/positions/{positionId}/audit-logs` - Get audit logs for a specific position file
- `GET /api/audit-logs/user/{userId}` - Get all audit logs for a specific user
- `GET /api/audit-logs/date-range` - Get audit logs within a date range (query params: startDate, endDate)

**Integration Points:**

1. **User Context Extraction:**
   - Extract userId and username from JWT token or security context
   - Extract IP address from HTTP request headers

2. **Logging Interceptor:**
   - Create a Spring interceptor to capture user context and IP address
   - Pass context to service methods

3. **Async Logging:**
   - Use async/non-blocking logging to avoid performance impact
   - Log failures should not block main operations

**Retention Policy:**

- Audit logs SHALL be retained for a minimum of 2 years
- Configurable retention period via application properties
- Automatic cleanup of old logs via scheduled job

## Execution Tracking

### Tracking Position File Usage in Model Executions

The Position Management Service tracks which position files are currently being used in model executions to prevent deletion and updates while executions are in progress.

**Execution Tracking Table:**
```
position_execution_mapping (
  mapping_id (UUID, PK)
  position_id (UUID, FK)
  execution_id (UUID)  // Reference to Model Execution Service
  created_at (TIMESTAMP)
)
```

**Workflow:**

1. **When Model Execution is Created:**
   - Model Execution Service calls `POST /api/positions/{positionId}/mark-as-used`
   - Position Service stores the mapping between position and execution
   - Position Service sets `usedInExecution = true` if this is the first execution

2. **When Model Execution is Deleted:**
   - Model Execution Service calls `POST /api/positions/{positionId}/mark-as-unused`
   - Position Service removes the mapping
   - Position Service sets `usedInExecution = false` only if no other executions reference this position

3. **When Checking if Position Can Be Deleted/Updated:**
   - Check if any mappings exist for this position
   - If mappings exist, prevent deletion/update with error message

**Error Handling:**
- If position file is used in executions, return 409 Conflict error
- Error message: "Position file is currently used in one or more model executions. Please delete those executions first."

## Upload Status Management

### Upload Status Enum

```java
public enum UploadStatus {
    IN_PROGRESS,      // Upload is currently happening
    COMPLETED,        // Upload finished successfully
    FAILED,           // Upload failed due to critical validation errors
    PARTIAL_ERROR     // Upload completed but some records had validation errors
}
```

### Asynchronous Upload Architecture

**Upload Workflow:**

1. **User initiates upload** via `POST /api/positions/upload`
   - File is temporarily stored
   - PositionMetadata created with `uploadStatus = IN_PROGRESS` and `uploadProgress = 0`
   - Position ID returned immediately to user
   - Response includes position ID and upload status

2. **Background job processes upload** (via message queue or scheduled task)
   - Validates ZIP file structure
   - Parses CSV files
   - Validates data
   - Stores data to database
   - Updates `uploadProgress` (0-100%)
   - Updates `uploadStatus` to COMPLETED, PARTIAL_ERROR, or FAILED

3. **User polls for progress** via `GET /api/positions/{positionId}`
   - Returns current `uploadStatus` and `uploadProgress`
   - UI shows progress bar to user

**Upload Status Behavior:**

**During Upload (IN_PROGRESS):**
1. Status set to `IN_PROGRESS` immediately when upload starts
2. `uploadProgress` field updated as files are parsed (0-100%)
3. Status transitions to `COMPLETED`, `PARTIAL_ERROR`, or `FAILED` when upload finishes

**For Position Search/List:**
- `GET /api/positions/search` - Returns ALL position files regardless of upload status
- `GET /api/positions` - Returns ALL position files regardless of upload status
- UI can filter based on `uploadStatus` field if needed

**For Model Execution:**
- Model Execution Service calls `validatePositionForExecution(positionId)`
- Only allows execution on files with status `COMPLETED` or `PARTIAL_ERROR`
- Rejects execution with error if status is `IN_PROGRESS` or `FAILED`
- Error message: "Position file is still being uploaded. Please wait for upload to complete." (for IN_PROGRESS)
- Error message: "Position file upload failed. Please re-upload the file." (for FAILED)

**For Data Retrieval:**
- `GET /api/positions/{positionId}/loans` - Only available if uploadStatus is `COMPLETED` or `PARTIAL_ERROR`
- `GET /api/positions/{positionId}/loans/{loanId}` - Only available if uploadStatus is `COMPLETED` or `PARTIAL_ERROR`
- Returns 400 error if position file is still in progress

### Upload Processing Queue - Pluggable Architecture

The upload queue is designed to be pluggable, allowing easy switching between database-backed queue (local development) and message brokers (RabbitMQ/Kafka for production).

**Queue Provider Interface (Abstraction Layer):**

```java
public interface UploadQueueProvider {
    /**
     * Enqueue a position file for async processing
     */
    void enqueue(UploadQueueMessage message);
    
    /**
     * Dequeue and process pending uploads
     * Returns list of pending uploads to process
     */
    List<UploadQueueMessage> dequeue(int batchSize);
    
    /**
     * Mark message as processing
     */
    void markProcessing(UUID messageId);
    
    /**
     * Mark message as completed
     */
    void markCompleted(UUID messageId);
    
    /**
     * Mark message as failed
     */
    void markFailed(UUID messageId, String errorMessage);
}

public class UploadQueueMessage {
    private UUID messageId;
    private UUID positionId;
    private String filePath;
    private LocalDateTime createdAt;
    private Integer retryCount;
}
```

**Database-Backed Queue Implementation (Default):**

```
upload_queue (
  queue_id (UUID, PK)
  position_id (UUID, FK)
  file_path (VARCHAR)
  status (ENUM: PENDING, PROCESSING, COMPLETED, FAILED)
  retry_count (INTEGER)
  error_message (TEXT)
  created_at (TIMESTAMP)
  started_at (TIMESTAMP)
  completed_at (TIMESTAMP)
)
```

```java
@Component
public class DatabaseUploadQueueProvider implements UploadQueueProvider {
    // Implementation using Spring Data JPA
    // Queries upload_queue table for PENDING messages
    // Updates status as messages are processed
}
```

**RabbitMQ Implementation (Future):**

```java
@Component
@ConditionalOnProperty(name = "upload.queue.provider", havingValue = "rabbitmq")
public class RabbitMQUploadQueueProvider implements UploadQueueProvider {
    // Implementation using Spring AMQP
    // Publishes/consumes from RabbitMQ queue
}
```

**Kafka Implementation (Future):**

```java
@Component
@ConditionalOnProperty(name = "upload.queue.provider", havingValue = "kafka")
public class KafkaUploadQueueProvider implements UploadQueueProvider {
    // Implementation using Spring Kafka
    // Publishes/consumes from Kafka topic
}
```

**Configuration:**

```yaml
upload:
  queue:
    # Options: database, rabbitmq, kafka
    provider: database
    
    # Database queue settings
    database:
      batch-size: 10
      poll-interval-ms: 1000
      max-retries: 3
    
    # RabbitMQ settings (for future use)
    rabbitmq:
      queue-name: position-uploads
      exchange-name: position-service
    
    # Kafka settings (for future use)
    kafka:
      topic-name: position-uploads
      consumer-group: position-service
```

**Upload Processing Service:**

```java
public interface UploadProcessingService {
    /**
     * Enqueue a position file for async processing
     */
    void enqueueUpload(UUID positionId, String filePath);
    
    /**
     * Process a single upload from the queue
     * Called by background job/worker
     */
    void processUpload(UUID positionId, String filePath);
    
    /**
     * Update upload progress
     */
    void updateUploadProgress(UUID positionId, Integer progressPercentage);
    
    /**
     * Mark upload as completed
     */
    void markUploadCompleted(UUID positionId, UploadStatus status);
    
    /**
     * Mark upload as failed
     */
    void markUploadFailed(UUID positionId, String errorMessage);
}
```

**Background Job Configuration:**

```java
@Configuration
@EnableScheduling
public class UploadProcessingConfiguration {
    
    @Bean
    public TaskExecutor uploadTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("upload-processor-");
        executor.initialize();
        return executor;
    }
    
    @Bean
    public UploadProcessingJob uploadProcessingJob(
            UploadProcessingService uploadProcessingService) {
        return new UploadProcessingJob(uploadProcessingService);
    }
}

@Component
public class UploadProcessingJob {
    
    private final UploadProcessingService uploadProcessingService;
    
    @Scheduled(fixedDelay = 1000)  // Process every 1 second
    public void processUploads() {
        // Fetch pending uploads from queue
        // Process each upload asynchronously
        // Update progress and status
    }
}
```

**Upload Response Model:**

```java
UploadPositionResponse {
  positionId: UUID
  uploadStatus: UploadStatus (IN_PROGRESS)
  uploadProgress: Integer (0)
  message: String ("Position file upload started. Check progress using position ID.")
  estimatedCompletionTime: LocalDateTime (optional)
}
```

## Configuration

### Application Configuration (application.yml or application.properties)

```yaml
position-service:
  storage:
    # Whether to keep original ZIP files after parsing
    keep-original-files: true
    
    # Storage backend type: LOCAL, S3, or AZURE_BLOB
    backend-type: LOCAL
    
    # Local filesystem storage configuration
    local:
      # Base directory for storing original ZIP files
      base-path: /data/position-files
      # Maximum file size in MB
      max-file-size: 500
    
    # AWS S3 storage configuration
    s3:
      bucket-name: position-files-bucket
      region: us-east-1
      # Optional: custom endpoint for S3-compatible services
      endpoint: null
      # Optional: access key (can also use IAM roles)
      access-key: ${AWS_ACCESS_KEY_ID}
      secret-key: ${AWS_SECRET_ACCESS_KEY}
    
    # Azure Blob Storage configuration
    azure:
      container-name: position-files
      account-name: ${AZURE_STORAGE_ACCOUNT}
      account-key: ${AZURE_STORAGE_KEY}
  
  # Performance and validation settings
  validation:
    # Maximum number of validation errors to report
    max-errors-to-report: 1000
    # Whether to continue processing after validation errors
    continue-on-error: true
  
  # Pagination defaults
  pagination:
    default-page-size: 20
    max-page-size: 100
```

### Storage Backend Interface

```java
public interface FileStorageBackend {
    /**
     * Store a file with the given position ID
     */
    void storeFile(UUID positionId, MultipartFile file) throws StorageException;
    
    /**
     * Retrieve a file by position ID
     */
    InputStream retrieveFile(UUID positionId) throws StorageException;
    
    /**
     * Delete a file by position ID
     */
    void deleteFile(UUID positionId) throws StorageException;
    
    /**
     * Check if a file exists
     */
    boolean fileExists(UUID positionId);
}

// Implementations
public class LocalFileStorageBackend implements FileStorageBackend {
    // Stores files in local filesystem at configured base-path
}

public class S3FileStorageBackend implements FileStorageBackend {
    // Stores files in AWS S3 bucket
}

public class AzureBlobStorageBackend implements FileStorageBackend {
    // Stores files in Azure Blob Storage
}
```

### Storage Configuration Bean

```java
@Configuration
public class StorageConfiguration {
    
    @Bean
    public FileStorageBackend fileStorageBackend(
            @Value("${position-service.storage.backend-type}") String backendType,
            @Value("${position-service.storage.keep-original-files}") boolean keepOriginalFiles,
            StorageProperties storageProperties) {
        
        if (!keepOriginalFiles) {
            return new NoOpFileStorageBackend(); // Does nothing
        }
        
        return switch(backendType.toUpperCase()) {
            case "LOCAL" -> new LocalFileStorageBackend(storageProperties.getLocal());
            case "S3" -> new S3FileStorageBackend(storageProperties.getS3());
            case "AZURE_BLOB" -> new AzureBlobStorageBackend(storageProperties.getAzure());
            default -> throw new IllegalArgumentException("Unknown storage backend: " + backendType);
        };
    }
}
```

## Implementation Considerations

### Technology Stack
- **Framework:** Spring Boot 3.x
- **Database:** PostgreSQL (with JPA/Hibernate)
- **File Storage:** Local filesystem, AWS S3, or Azure Blob Storage (configurable)
- **CSV Processing:** OpenCSV or Apache Commons CSV
- **ZIP Processing:** Java built-in ZipFile API
- **Testing:** JUnit 5, QuickTheories, Mockito
- **Build Tool:** Maven or Gradle

### Performance Optimizations
- Batch insert for large datasets
- Connection pooling for database
- Streaming CSV parsing to minimize memory usage
- Pagination for large result sets
- Indexing on frequently queried columns (positionId, loanId, uploadTimestamp)
- Caching for metadata queries

### Scalability Considerations
- Asynchronous file upload processing (future enhancement)
- Distributed file storage for large files
- Database sharding by position ID for very large datasets
- Message queue for async operations (future enhancement)

### Security Considerations
- Input validation for all user inputs
- File size limits for uploads
- Virus scanning for uploaded files (future enhancement)
- Access control and authentication (handled by API Gateway)
- Audit logging for all operations
