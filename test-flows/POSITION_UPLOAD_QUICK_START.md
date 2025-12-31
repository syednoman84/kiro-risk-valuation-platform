# Position File Upload - Quick Start Guide

Get up and running with position file upload testing in 5 minutes.

## Prerequisites

- Keycloak running on `localhost:8180`
- Position Management Service running on `localhost:8080`
- Tenant already created and activated
- User with ANALYST role created in Keycloak
- Postman installed

## Step 1: Generate Test Data (2 minutes)

```bash
# Make script executable
chmod +x test-flows/generate_position_test_data.sh

# Generate test ZIP file
./test-flows/generate_position_test_data.sh test-flows position_upload.zip
```

This creates a ZIP file with sample CSV data:
- `loans.csv` - 5 sample loans
- `payment_schedules.csv` - Payment schedules for each loan
- `rate_schedules.csv` - Interest rate schedules
- `custom_fields.csv` - Custom loan attributes

## Step 2: Import Postman Collection (1 minute)

1. Open Postman
2. Click "Import" → "Upload Files"
3. Select `test-flows/Position_File_Upload_Testing.postman_collection.json`
4. Click "Import"

## Step 3: Configure Environment Variables (1 minute)

In Postman, set these environment variables:

| Variable | Value | Example |
|----------|-------|---------|
| `keycloak_host` | Keycloak hostname | `localhost` |
| `keycloak_port` | Keycloak port | `8180` |
| `keycloak_client_secret` | Position service client secret | `your-secret-here` |
| `analyst_username` | Analyst user email | `analyst@example.com` |
| `analyst_password` | Analyst user password | `password123` |
| `position_service_host` | Position service hostname | `localhost` |
| `position_service_port` | Position service port | `8080` |
| `tenant_id` | Your tenant UUID | `550e8400-e29b-41d4-a716-446655440000` |
| `position_file_path` | Path to ZIP file | `test-flows/position_upload.zip` |

## Step 4: Run the Test Flow (1 minute)

Execute requests in order:

1. **Get Access Token** - Authenticates with Keycloak
   - Automatically saves token to environment
   - Status: 200 OK

2. **Upload Position File** - Initiates async upload
   - Returns 202 Accepted
   - Saves position ID to environment
   - Status: IN_PROGRESS

3. **Check Upload Progress** - Monitor processing
   - Poll until status = COMPLETED
   - Shows progress percentage
   - Status: 200 OK

4. **Get All Loans** - Retrieve uploaded data
   - Lists all loans from position
   - Status: 200 OK

5. **Get Specific Loan** - Retrieve single loan
   - Gets LOAN001 details
   - Status: 200 OK

6. **Get Payment Schedules** - Retrieve payment data
   - Lists all payment schedules
   - Status: 200 OK

7. **Get Rate Schedules** - Retrieve rate data
   - Lists all rate schedules
   - Status: 200 OK

8. **Get Validation Errors** - Check for errors
   - Empty if no validation errors
   - Status: 200 OK

9. **Get Position Audit Logs** - View audit trail
   - Shows upload action and user info
   - Status: 200 OK

## Expected Results

### Successful Upload Flow

```
1. Token obtained ✓
2. Upload initiated (202 Accepted) ✓
3. Progress: 0% → 50% → 100% ✓
4. Status: IN_PROGRESS → COMPLETED ✓
5. Loans retrieved: 5 loans ✓
6. Payment schedules retrieved: 5 schedules ✓
7. Rate schedules retrieved: 5 schedules ✓
8. No validation errors ✓
9. Audit log shows UPLOAD action ✓
```

### Response Examples

**Upload Response (202 Accepted)**
```json
{
  "positionId": "550e8400-e29b-41d4-a716-446655440000",
  "status": "IN_PROGRESS",
  "message": "Position file upload initiated successfully",
  "uploadProgress": 0
}
```

**Progress Response (200 OK)**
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
  "usedInExecution": false
}
```

**Loans Response (200 OK)**
```json
[
  {
    "loanId": "LOAN001",
    "positionId": "550e8400-e29b-41d4-a716-446655440000",
    "currentLoanBalance": 250000.00,
    "originalLoanBalance": 300000.00,
    "term": 360,
    "maturityDate": "2025-12-31",
    "interestRate": 4.5
  },
  ...
]
```

## Troubleshooting

### 401 Unauthorized
- Verify credentials are correct
- Check token hasn't expired
- Confirm user has ANALYST role

### 403 Forbidden
- Verify user has ANALYST or ADMIN role
- Check X-TENANT-ID header is present
- Confirm user has access to tenant

### 400 Bad Request
- Verify ZIP file path is correct
- Check all required parameters are provided
- Ensure date format is YYYY-MM-DD

### Upload Stuck in Progress
- Check service logs: `docker logs position-service`
- Verify database connectivity
- Check upload queue in database

### File Not Found
- Verify ZIP file exists at specified path
- Check file permissions
- Ensure path is absolute or relative to Postman working directory

## Next Steps

After successful upload testing:

1. **Test with Invalid Data** - Upload CSV with validation errors
2. **Test Role-Based Access** - Try with VIEWER role (should fail)
3. **Test Tenant Isolation** - Verify data only visible to correct tenant
4. **Test Concurrent Uploads** - Upload multiple files simultaneously
5. **Test Large Files** - Upload larger position files
6. **Test Error Handling** - Upload malformed ZIP files

## Performance Metrics

With test data (5 loans):
- Upload time: ~1-2 seconds
- Processing time: ~2-5 seconds
- Total time to COMPLETED: ~5-10 seconds

## File Structure

```
test-flows/
├── POSITION_FILE_UPLOAD_FLOW.md              # Detailed testing guide
├── POSITION_UPLOAD_QUICK_START.md            # This file
├── Position_File_Upload_Testing.postman_collection.json  # Postman collection
├── generate_position_test_data.sh            # Test data generator
└── position_upload.zip                       # Generated test data
```

## Support

For issues or questions:
1. Check the detailed guide: `POSITION_FILE_UPLOAD_FLOW.md`
2. Review service logs: `docker logs position-service`
3. Check database: `psql -U postgres -d position_service`
4. Verify Keycloak: `http://localhost:8180/admin`
