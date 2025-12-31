# Position File Upload Testing Flow

This guide walks through testing the position file upload functionality end-to-end, including authentication, file preparation, and async processing.

## Prerequisites

- Keycloak running and configured
- Position Management Service running
- Tenant already created and activated
- User with ANALYST or ADMIN role
- Postman or similar API testing tool

## Step 1: Obtain Access Token

### Request
```
POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

grant_type=password
client_id=position-service
client_secret=<your-client-secret>
username=<analyst-username>
password=<analyst-password>
```

### Response
```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cC...",
  "expires_in": 300,
  "refresh_expires_in": 1800,
  "token_type": "Bearer"
}
```

**Save the `access_token` for subsequent requests.**

## Step 2: Prepare Position File (ZIP with CSV)

Create a ZIP file containing CSV files with position data.

### Example CSV Structure

**loans.csv**
```csv
loan_id,current_loan_balance,original_loan_balance,term,maturity_date,interest_rate
LOAN001,250000.00,300000.00,360,2025-12-31,4.5
LOAN002,150000.00,200000.00,240,2026-06-30,5.0
LOAN003,500000.00,600000.00,420,2027-03-31,3.75
```

**payment_schedules.csv**
```csv
loan_id,start_date,end_date,interest_rate,frequency,payment_type,num_payments,amount
LOAN001,2023-01-01,2025-12-31,4.5,MONTHLY,PRINCIPAL_AND_INTEREST,360,1520.06
LOAN002,2023-06-01,2026-06-30,5.0,MONTHLY,PRINCIPAL_AND_INTEREST,240,930.51
LOAN003,2023-03-01,2027-03-31,3.75,MONTHLY,PRINCIPAL_AND_INTEREST,420,2839.33
```

**rate_schedules.csv**
```csv
loan_id,term,initial_fixed_rate_period,initial_interest_rate,index,margin,rate_cap,adjustment_frequency
LOAN001,360,60,4.5,SOFR,2.0,7.5,ANNUAL
LOAN002,240,48,5.0,PRIME,1.5,8.0,ANNUAL
LOAN003,420,84,3.75,LIBOR,2.5,6.5,SEMI_ANNUAL
```

### Create ZIP File

```bash
# Create a directory with CSV files
mkdir position_data
cp loans.csv position_data/
cp payment_schedules.csv position_data/
cp rate_schedules.csv position_data/

# Create ZIP file
zip -r position_upload.zip position_data/

# Verify ZIP contents
unzip -l position_upload.zip
```

## Step 3: Upload Position File

### Request
```
POST http://localhost:8080/api/positions/upload
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
Content-Type: multipart/form-data

file: position_upload.zip
name: Q4_2024_Position_Data
positionDate: 2024-12-31
```

### Response (202 Accepted)
```json
{
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "status": "IN_PROGRESS",
  "message": "Position file upload initiated successfully",
  "uploadProgress": 0
}
```

**Save the `positionId` for tracking progress.**

## Step 4: Monitor Upload Progress

### Request
```
GET http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

### Response
```json
{
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Q4_2024_Position_Data",
  "uploadTimestamp": "2024-12-23T10:30:00",
  "fileSize": 2048,
  "loanCount": 3,
  "uploadStatus": "IN_PROGRESS",
  "uploadProgress": 45,
  "validationStatus": "VALID",
  "positionDate": "2024-12-31",
  "usedInExecution": false
}
```

**Poll this endpoint until `uploadStatus` becomes `COMPLETED` or `FAILED`.**

## Step 5: Verify Upload Completion

### Request
```
GET http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

### Response (Completed)
```json
{
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Q4_2024_Position_Data",
  "uploadTimestamp": "2024-12-23T10:30:00",
  "fileSize": 2048,
  "loanCount": 3,
  "uploadStatus": "COMPLETED",
  "uploadProgress": 100,
  "validationStatus": "VALID",
  "positionDate": "2024-12-31",
  "usedInExecution": false
}
```

## Step 6: Retrieve Uploaded Data

### Get All Loans from Position
```
GET http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000/loans
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

### Get Specific Loan
```
GET http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000/loans/LOAN001
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

### Get Payment Schedules
```
GET http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000/payment-schedules
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

### Get Rate Schedules
```
GET http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000/rate-schedules
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

## Step 7: Check Validation Errors (if any)

### Request
```
GET http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000/validation-errors
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

### Response (if validation errors exist)
```json
[
  {
    "errorId": "550e8400-e29b-41d4-a716-446655440001",
    "positionId": "550e8400-e29b-41d4-a716-446655440000",
    "csvFile": "loans.csv",
    "rowNumber": 5,
    "columnName": "interest_rate",
    "errorMessage": "Invalid interest rate format",
    "errorType": "VALIDATION_ERROR"
  }
]
```

## Step 8: Audit Trail

### Get Position Audit Logs
```
GET http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000/audit-logs
Authorization: Bearer <access_token>
X-TENANT-ID: <tenant-id>
```

### Response
```json
[
  {
    "auditLogId": "550e8400-e29b-41d4-a716-446655440002",
    "positionId": "550e8400-e29b-41d4-a716-446655440000",
    "action": "UPLOAD",
    "userId": "user-123",
    "username": "analyst@example.com",
    "ipAddress": "192.168.1.100",
    "timestamp": "2024-12-23T10:30:00",
    "details": "Position file uploaded successfully"
  }
]
```

## Error Handling

### 400 Bad Request - Missing Parameters
```json
{
  "error": "Bad Request",
  "message": "Missing required parameter: positionDate"
}
```

### 401 Unauthorized - Invalid Token
```json
{
  "error": "Unauthorized",
  "message": "Invalid or expired access token"
}
```

### 403 Forbidden - Insufficient Permissions
```json
{
  "error": "Forbidden",
  "message": "User does not have ANALYST or ADMIN role"
}
```

### 413 Payload Too Large - File Size Exceeded
```json
{
  "error": "Payload Too Large",
  "message": "File size exceeds maximum allowed size of 100MB"
}
```

### 415 Unsupported Media Type - Invalid File Format
```json
{
  "error": "Unsupported Media Type",
  "message": "File must be a ZIP archive"
}
```

## Testing Checklist

- [ ] Token obtained successfully from Keycloak
- [ ] ZIP file created with valid CSV files
- [ ] Upload request returns 202 Accepted with position ID
- [ ] Upload progress can be monitored
- [ ] Upload completes successfully (status = COMPLETED)
- [ ] Loan data retrieved correctly
- [ ] Payment schedules retrieved correctly
- [ ] Rate schedules retrieved correctly
- [ ] Validation errors (if any) are properly reported
- [ ] Audit logs show upload action
- [ ] Tenant isolation verified (data only visible to correct tenant)
- [ ] Role-based access control verified (ANALYST can upload, VIEWER cannot)

## Performance Considerations

- **Async Processing**: Upload returns immediately (202 Accepted)
- **Progress Tracking**: Poll status endpoint to monitor progress
- **Batch Processing**: Service processes uploads in batches of 10
- **Thread Pool**: 5 concurrent upload processors
- **Retry Logic**: Failed uploads retry up to 3 times
- **Temp File Cleanup**: Automatic cleanup after processing

## Troubleshooting

### Upload Stuck in IN_PROGRESS
1. Check service logs for errors
2. Verify database connectivity
3. Check upload queue status in database
4. Restart upload processor if needed

### Validation Errors
1. Check CSV file format (headers, data types)
2. Verify date formats (YYYY-MM-DD)
3. Check decimal precision for numeric fields
4. Ensure no duplicate loan IDs

### Tenant Context Issues
1. Verify X-TENANT-ID header is present
2. Confirm tenant exists and is activated
3. Check tenant ID format (UUID)
4. Verify user has access to tenant

### Authentication Issues
1. Verify token is not expired
2. Check token contains required roles
3. Confirm Keycloak is running
4. Verify client credentials are correct
