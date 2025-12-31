# Position Management Service - API Reference

Complete API documentation for position file upload and management endpoints.

## Base URL

```
http://localhost:8080/api/positions
```

## Authentication

All endpoints require:
- **Authorization Header**: `Bearer <access_token>`
- **X-TENANT-ID Header**: `<tenant-uuid>`

### Getting Access Token

```http
POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

grant_type=password
client_id=position-service
client_secret=<client-secret>
username=<username>
password=<password>
```

**Response:**
```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cC...",
  "expires_in": 300,
  "refresh_expires_in": 1800,
  "token_type": "Bearer"
}
```

## Endpoints

### 1. Upload Position File

Upload a ZIP file containing CSV data for async processing.

```http
POST /upload
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
Content-Type: multipart/form-data

file: <zip-file>
name: <position-name>
positionDate: <date>
```

**Parameters:**
| Name | Type | Required | Description |
|------|------|----------|-------------|
| `file` | File | Yes | ZIP file containing CSV files |
| `name` | String | Yes | Position name (e.g., "Q4_2024_Position") |
| `positionDate` | Date | Yes | Position date (YYYY-MM-DD format) |

**Response (202 Accepted):**
```json
{
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "status": "IN_PROGRESS",
  "message": "Position file upload initiated successfully",
  "uploadProgress": 0
}
```

**Status Codes:**
- `202 Accepted` - Upload initiated successfully
- `400 Bad Request` - Missing or invalid parameters
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - Insufficient permissions (requires ANALYST or ADMIN role)
- `413 Payload Too Large` - File exceeds maximum size (100MB)
- `415 Unsupported Media Type` - File is not a ZIP archive

**Permissions Required:**
- `ANALYST` role
- `ADMIN` role

---

### 2. Get Position Metadata

Retrieve metadata and status for a specific position.

```http
GET /{positionId}
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |

**Response (200 OK):**
```json
{
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Q4_2024_Position_Data",
  "uploadTimestamp": "2024-12-23T10:30:00",
  "fileSize": 2048,
  "loanCount": 5,
  "uploadStatus": "COMPLETED",
  "uploadProgress": 100,
  "validationStatus": "VALID",
  "positionDate": "2024-12-31",
  "usedInExecution": false,
  "createdAt": "2024-12-23T10:30:00",
  "updatedAt": "2024-12-23T10:35:00"
}
```

**Upload Status Values:**
- `IN_PROGRESS` - File is being processed
- `COMPLETED` - Upload and processing completed successfully
- `FAILED` - Upload or processing failed
- `PARTIAL_ERROR` - Some data processed, some errors occurred

**Validation Status Values:**
- `VALID` - All data passed validation
- `INVALID` - Data failed validation
- `PARTIAL` - Some data valid, some invalid

**Status Codes:**
- `200 OK` - Position found
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant
- `404 Not Found` - Position not found

**Permissions Required:**
- `VIEWER` role
- `ANALYST` role
- `ADMIN` role

---

### 3. List All Positions

Retrieve paginated list of all positions for the tenant.

```http
GET /
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Query Parameters:**
| Name | Type | Default | Description |
|------|------|---------|-------------|
| `page` | Integer | 0 | Page number (0-indexed) |
| `size` | Integer | 20 | Items per page |
| `sort` | String | `uploadTimestamp,desc` | Sort field and direction |

**Example:**
```http
GET /?page=0&size=10&sort=uploadTimestamp,desc
```

**Response (200 OK):**
```json
{
  "content": [
    {
      "positionId": "550e8400-e29b-41d4-a716-446655440000",
      "name": "Q4_2024_Position_Data",
      "uploadTimestamp": "2024-12-23T10:30:00",
      "fileSize": 2048,
      "loanCount": 5,
      "uploadStatus": "COMPLETED",
      "uploadProgress": 100,
      "validationStatus": "VALID",
      "positionDate": "2024-12-31",
      "usedInExecution": false
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 10,
    "totalElements": 25,
    "totalPages": 3
  }
}
```

**Status Codes:**
- `200 OK` - Positions retrieved
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant

**Permissions Required:**
- `VIEWER` role
- `ANALYST` role
- `ADMIN` role

---

### 4. Get Loans from Position

Retrieve all loans from a specific position.

```http
GET /{positionId}/loans
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |

**Query Parameters:**
| Name | Type | Default | Description |
|------|------|---------|-------------|
| `page` | Integer | 0 | Page number |
| `size` | Integer | 100 | Items per page |

**Response (200 OK):**
```json
{
  "content": [
    {
      "loanId": "LOAN001",
      "positionId": "550e8400-e29b-41d4-a716-446655440000",
      "positionDate": "2024-12-31",
      "currentLoanBalance": 250000.00,
      "originalLoanBalance": 300000.00,
      "term": 360,
      "maturityDate": "2025-12-31",
      "interestRate": 4.5,
      "createdAt": "2024-12-23T10:35:00"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 100,
    "totalElements": 5,
    "totalPages": 1
  }
}
```

**Status Codes:**
- `200 OK` - Loans retrieved
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant
- `404 Not Found` - Position not found

**Permissions Required:**
- `VIEWER` role
- `ANALYST` role
- `ADMIN` role

---

### 5. Get Specific Loan

Retrieve details for a specific loan.

```http
GET /{positionId}/loans/{loanId}
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |
| `loanId` | String | Path | Yes | Loan ID |

**Response (200 OK):**
```json
{
  "loanId": "LOAN001",
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "positionDate": "2024-12-31",
  "currentLoanBalance": 250000.00,
  "originalLoanBalance": 300000.00,
  "term": 360,
  "maturityDate": "2025-12-31",
  "interestRate": 4.5,
  "createdAt": "2024-12-23T10:35:00"
}
```

**Status Codes:**
- `200 OK` - Loan found
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant
- `404 Not Found` - Position or loan not found

**Permissions Required:**
- `VIEWER` role
- `ANALYST` role
- `ADMIN` role

---

### 6. Get Payment Schedules

Retrieve payment schedules for a position.

```http
GET /{positionId}/payment-schedules
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |

**Query Parameters:**
| Name | Type | Default | Description |
|------|------|---------|-------------|
| `page` | Integer | 0 | Page number |
| `size` | Integer | 100 | Items per page |
| `loanId` | String | - | Filter by loan ID |

**Response (200 OK):**
```json
{
  "content": [
    {
      "paymentScheduleId": "550e8400-e29b-41d4-a716-446655440001",
      "loanId": "LOAN001",
      "positionId": "550e8400-e29b-41d4-a716-446655440000",
      "positionDate": "2024-12-31",
      "startDate": "2023-01-01",
      "endDate": "2025-12-31",
      "interestRate": 4.5,
      "frequency": "MONTHLY",
      "paymentType": "PRINCIPAL_AND_INTEREST",
      "numPayments": 360,
      "amount": 1520.06,
      "createdAt": "2024-12-23T10:35:00"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 100,
    "totalElements": 5,
    "totalPages": 1
  }
}
```

**Status Codes:**
- `200 OK` - Payment schedules retrieved
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant
- `404 Not Found` - Position not found

**Permissions Required:**
- `VIEWER` role
- `ANALYST` role
- `ADMIN` role

---

### 7. Get Rate Schedules

Retrieve interest rate schedules for a position.

```http
GET /{positionId}/rate-schedules
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |

**Query Parameters:**
| Name | Type | Default | Description |
|------|------|---------|-------------|
| `page` | Integer | 0 | Page number |
| `size` | Integer | 100 | Items per page |
| `loanId` | String | - | Filter by loan ID |

**Response (200 OK):**
```json
{
  "content": [
    {
      "rateScheduleId": "550e8400-e29b-41d4-a716-446655440002",
      "loanId": "LOAN001",
      "positionId": "550e8400-e29b-41d4-a716-446655440000",
      "positionDate": "2024-12-31",
      "term": 360,
      "initialFixedRatePeriod": 60,
      "initialInterestRate": 4.5,
      "index": "SOFR",
      "margin": 2.0,
      "rateCap": 7.5,
      "adjustmentFrequency": "ANNUAL",
      "createdAt": "2024-12-23T10:35:00"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 100,
    "totalElements": 5,
    "totalPages": 1
  }
}
```

**Status Codes:**
- `200 OK` - Rate schedules retrieved
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant
- `404 Not Found` - Position not found

**Permissions Required:**
- `VIEWER` role
- `ANALYST` role
- `ADMIN` role

---

### 8. Get Validation Errors

Retrieve validation errors from position upload.

```http
GET /{positionId}/validation-errors
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |

**Query Parameters:**
| Name | Type | Default | Description |
|------|------|---------|-------------|
| `page` | Integer | 0 | Page number |
| `size` | Integer | 100 | Items per page |
| `csvFile` | String | - | Filter by CSV file name |

**Response (200 OK):**
```json
{
  "content": [
    {
      "errorId": "550e8400-e29b-41d4-a716-446655440003",
      "positionId": "550e8400-e29b-41d4-a716-446655440000",
      "csvFile": "loans.csv",
      "rowNumber": 5,
      "columnName": "interest_rate",
      "errorMessage": "Invalid interest rate format",
      "errorType": "VALIDATION_ERROR",
      "createdAt": "2024-12-23T10:35:00"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 100,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

**Status Codes:**
- `200 OK` - Validation errors retrieved (empty if no errors)
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant
- `404 Not Found` - Position not found

**Permissions Required:**
- `VIEWER` role
- `ANALYST` role
- `ADMIN` role

---

### 9. Get Position Audit Logs

Retrieve audit trail for a position.

```http
GET /{positionId}/audit-logs
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |

**Query Parameters:**
| Name | Type | Default | Description |
|------|------|---------|-------------|
| `page` | Integer | 0 | Page number |
| `size` | Integer | 50 | Items per page |

**Response (200 OK):**
```json
{
  "content": [
    {
      "auditLogId": "550e8400-e29b-41d4-a716-446655440004",
      "positionId": "550e8400-e29b-41d4-a716-446655440000",
      "action": "UPLOAD",
      "userId": "user-123",
      "username": "analyst@example.com",
      "ipAddress": "192.168.1.100",
      "timestamp": "2024-12-23T10:30:00",
      "details": "Position file uploaded successfully"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 50,
    "totalElements": 1,
    "totalPages": 1
  }
}
```

**Audit Actions:**
- `UPLOAD` - Position file uploaded
- `UPDATE` - Position metadata updated
- `DELETE` - Position deleted
- `MARK_AS_USED` - Position marked as used in execution
- `MARK_AS_UNUSED` - Position marked as unused

**Status Codes:**
- `200 OK` - Audit logs retrieved
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant
- `404 Not Found` - Position not found

**Permissions Required:**
- `VIEWER` role
- `ANALYST` role
- `ADMIN` role

---

### 10. Mark Position as Used

Mark a position as used in an execution.

```http
POST /{positionId}/mark-as-used
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |

**Response (200 OK):**
```json
{
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "usedInExecution": true,
  "message": "Position marked as used successfully"
}
```

**Status Codes:**
- `200 OK` - Position marked as used
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant or insufficient permissions
- `404 Not Found` - Position not found

**Permissions Required:**
- `ANALYST` role
- `ADMIN` role

---

### 11. Mark Position as Unused

Mark a position as unused.

```http
POST /{positionId}/mark-as-unused
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |

**Response (200 OK):**
```json
{
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "usedInExecution": false,
  "message": "Position marked as unused successfully"
}
```

**Status Codes:**
- `200 OK` - Position marked as unused
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant or insufficient permissions
- `404 Not Found` - Position not found

**Permissions Required:**
- `ANALYST` role
- `ADMIN` role

---

### 12. Delete Position

Delete a position and all associated data.

```http
DELETE /{positionId}
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

**Parameters:**
| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| `positionId` | UUID | Path | Yes | Position ID |

**Response (204 No Content):**
```
(empty body)
```

**Status Codes:**
- `204 No Content` - Position deleted successfully
- `401 Unauthorized` - Invalid or expired token
- `403 Forbidden` - No access to this tenant or insufficient permissions
- `404 Not Found` - Position not found

**Permissions Required:**
- `ADMIN` role only

---

## Error Response Format

All error responses follow this format:

```json
{
  "error": "Error Type",
  "message": "Detailed error message",
  "timestamp": "2024-12-23T10:30:00",
  "path": "/api/positions/upload"
}
```

## Rate Limiting

- No explicit rate limiting configured
- Recommended: Implement rate limiting at API gateway level

## Pagination

List endpoints support pagination with these parameters:
- `page` - Zero-indexed page number
- `size` - Number of items per page (default: 20, max: 100)
- `sort` - Sort field and direction (e.g., `uploadTimestamp,desc`)

Response includes:
```json
{
  "content": [...],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "totalElements": 100,
    "totalPages": 5
  }
}
```

## CSV File Format

### loans.csv
```csv
loan_id,current_loan_balance,original_loan_balance,term,maturity_date,interest_rate
```

### payment_schedules.csv
```csv
loan_id,start_date,end_date,interest_rate,frequency,payment_type,num_payments,amount
```

### rate_schedules.csv
```csv
loan_id,term,initial_fixed_rate_period,initial_interest_rate,index,margin,rate_cap,adjustment_frequency
```

### custom_fields.csv (optional)
```csv
loan_id,field_name,field_value
```

## Async Processing

Upload endpoint returns immediately (202 Accepted) with position ID. Use the Get Position Metadata endpoint to monitor progress:

1. Poll `/api/positions/{positionId}` every 1-2 seconds
2. Check `uploadStatus` field:
   - `IN_PROGRESS` - Still processing
   - `COMPLETED` - Successfully processed
   - `FAILED` - Processing failed
3. Check `uploadProgress` field for percentage (0-100)

## Tenant Isolation

All endpoints enforce tenant isolation:
- Data is automatically scoped to the tenant in X-TENANT-ID header
- Users can only access data from their assigned tenant
- Cross-tenant access is blocked at the database level
