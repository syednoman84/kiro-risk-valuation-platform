# Position File Upload Testing Suite

Complete testing framework for position file upload functionality with async processing and proper authentication.

## Overview

This testing suite provides everything needed to test the position file upload feature of the Position Management Service:

- **Async Processing**: Upload returns immediately (202 Accepted) with progress tracking
- **Multi-Tenancy**: Automatic tenant isolation via X-TENANT-ID header
- **Authentication**: OAuth2 with Keycloak JWT tokens
- **Authorization**: Role-based access control (ANALYST, ADMIN, VIEWER)
- **Audit Trail**: Complete audit logging of all operations
- **Validation**: CSV data validation with error reporting
- **Data Retrieval**: Access to loans, payment schedules, rate schedules, and custom fields

## Files in This Suite

### Documentation

1. **POSITION_UPLOAD_QUICK_START.md** ⭐ START HERE
   - 5-minute quick start guide
   - Step-by-step setup instructions
   - Expected results and troubleshooting

2. **POSITION_FILE_UPLOAD_FLOW.md**
   - Detailed testing flow with all steps
   - Request/response examples
   - Error handling guide
   - Testing checklist

3. **POSITION_API_REFERENCE.md**
   - Complete API documentation
   - All endpoints with parameters
   - Response formats
   - Error codes and meanings

### Testing Tools

4. **Position_File_Upload_Testing.postman_collection.json**
   - Postman collection with 12 pre-configured requests
   - Automatic token and position ID management
   - Environment variables for easy configuration
   - Test scripts for validation

5. **generate_position_test_data.sh**
   - Bash script to generate test data
   - Creates sample CSV files
   - Packages into ZIP file
   - Executable: `./generate_position_test_data.sh`

## Quick Start

### 1. Generate Test Data
```bash
chmod +x generate_position_test_data.sh
./generate_position_test_data.sh . position_upload.zip
```

### 2. Import Postman Collection
- Open Postman
- Click Import → Upload Files
- Select `Position_File_Upload_Testing.postman_collection.json`

### 3. Configure Environment
Set these variables in Postman:
- `keycloak_host`: localhost
- `keycloak_port`: 8180
- `keycloak_client_secret`: <your-secret>
- `analyst_username`: <username>
- `analyst_password`: <password>
- `position_service_host`: localhost
- `position_service_port`: 8080
- `tenant_id`: <your-tenant-uuid>
- `position_file_path`: test-flows/position_upload.zip

### 4. Run Tests
Execute requests in order:
1. Get Access Token
2. Upload Position File
3. Check Upload Progress (poll until COMPLETED)
4. Get All Loans
5. Get Payment Schedules
6. Get Rate Schedules
7. Get Validation Errors
8. Get Position Audit Logs

## Test Data

The generated ZIP file contains:

### loans.csv
- 5 sample loans with realistic data
- Fields: loan_id, current_loan_balance, original_loan_balance, term, maturity_date, interest_rate

### payment_schedules.csv
- Payment schedule for each loan
- Fields: loan_id, start_date, end_date, interest_rate, frequency, payment_type, num_payments, amount

### rate_schedules.csv
- Interest rate schedule for each loan
- Fields: loan_id, term, initial_fixed_rate_period, initial_interest_rate, index, margin, rate_cap, adjustment_frequency

### custom_fields.csv
- Custom attributes for loans
- Fields: loan_id, field_name, field_value

## API Endpoints

### Upload
- `POST /api/positions/upload` - Upload position file (async)

### Retrieve
- `GET /api/positions` - List all positions
- `GET /api/positions/{positionId}` - Get position metadata
- `GET /api/positions/{positionId}/loans` - Get all loans
- `GET /api/positions/{positionId}/loans/{loanId}` - Get specific loan
- `GET /api/positions/{positionId}/payment-schedules` - Get payment schedules
- `GET /api/positions/{positionId}/rate-schedules` - Get rate schedules
- `GET /api/positions/{positionId}/custom-fields` - Get custom fields
- `GET /api/positions/{positionId}/validation-errors` - Get validation errors
- `GET /api/positions/{positionId}/audit-logs` - Get audit trail

### Manage
- `POST /api/positions/{positionId}/mark-as-used` - Mark as used
- `POST /api/positions/{positionId}/mark-as-unused` - Mark as unused
- `DELETE /api/positions/{positionId}` - Delete position

## Authentication Flow

```
1. Get Access Token from Keycloak
   POST /realms/risk-valuation/protocol/openid-connect/token
   
2. Use Token in Position Service Requests
   Authorization: Bearer <access_token>
   X-TENANT-ID: <tenant-id>
   
3. Token Expires After 5 Minutes
   Refresh or get new token as needed
```

## Upload Processing Flow

```
1. Client uploads ZIP file
   POST /api/positions/upload
   Response: 202 Accepted with position ID
   
2. Service enqueues upload task
   Status: IN_PROGRESS
   Progress: 0%
   
3. Background processor extracts ZIP
   Parses CSV files
   Validates data
   
4. Data inserted into database
   Progress: 50% → 100%
   
5. Upload completes
   Status: COMPLETED
   Validation Status: VALID or PARTIAL
   
6. Client retrieves data
   GET /api/positions/{positionId}/loans
   GET /api/positions/{positionId}/payment-schedules
   etc.
```

## Expected Results

### Successful Upload
```
✓ Token obtained
✓ Upload initiated (202 Accepted)
✓ Progress: 0% → 100%
✓ Status: IN_PROGRESS → COMPLETED
✓ 5 loans retrieved
✓ 5 payment schedules retrieved
✓ 5 rate schedules retrieved
✓ No validation errors
✓ Audit log shows UPLOAD action
```

### Response Times
- Token request: ~100-200ms
- Upload request: ~50-100ms (returns immediately)
- Processing time: ~2-5 seconds (async)
- Data retrieval: ~50-100ms

## Troubleshooting

### 401 Unauthorized
- Verify credentials are correct
- Check token hasn't expired
- Confirm user has required role

### 403 Forbidden
- Verify user has ANALYST or ADMIN role
- Check X-TENANT-ID header is present
- Confirm user has access to tenant

### 400 Bad Request
- Verify ZIP file path is correct
- Check all required parameters
- Ensure date format is YYYY-MM-DD

### Upload Stuck in Progress
- Check service logs: `docker logs position-service`
- Verify database connectivity
- Check upload queue in database

### File Not Found
- Verify ZIP file exists
- Check file permissions
- Ensure path is correct

## Performance Metrics

With test data (5 loans):
- Upload time: ~1-2 seconds
- Processing time: ~2-5 seconds
- Total time to COMPLETED: ~5-10 seconds
- Data retrieval: ~50-100ms

## Testing Scenarios

### Basic Flow
1. Upload position file
2. Monitor progress
3. Retrieve loans
4. Verify data integrity

### Error Handling
1. Upload invalid ZIP file
2. Upload CSV with validation errors
3. Test with expired token
4. Test with insufficient permissions

### Tenant Isolation
1. Upload as tenant A
2. Verify data not visible to tenant B
3. Verify cross-tenant access blocked

### Role-Based Access
1. Upload as ANALYST (should succeed)
2. Upload as VIEWER (should fail)
3. Delete as ANALYST (should fail)
4. Delete as ADMIN (should succeed)

### Concurrent Uploads
1. Upload multiple files simultaneously
2. Monitor progress of each
3. Verify all complete successfully

## Integration Points

The position upload feature integrates with:

1. **Keycloak** - OAuth2 authentication and authorization
2. **PostgreSQL** - Multi-tenant data storage
3. **Kafka** - Tenant event consumption
4. **Audit Logging Service** - Cross-service audit trail
5. **File Storage** - Local filesystem or cloud storage

## Next Steps

After successful testing:

1. **Implement Position Execution** - Use positions in risk calculations
2. **Add Position Versioning** - Track position file versions
3. **Implement Position Comparison** - Compare positions over time
4. **Add Position Archival** - Archive old positions
5. **Implement Position Reprocessing** - Reprocess with different parameters

## Support

For issues or questions:

1. Check **POSITION_UPLOAD_QUICK_START.md** for quick answers
2. Review **POSITION_FILE_UPLOAD_FLOW.md** for detailed steps
3. Consult **POSITION_API_REFERENCE.md** for API details
4. Check service logs: `docker logs position-service`
5. Verify database: `psql -U postgres -d position_service`
6. Check Keycloak: `http://localhost:8180/admin`

## File Structure

```
test-flows/
├── README.md                                    # This file
├── POSITION_UPLOAD_QUICK_START.md              # Quick start guide
├── POSITION_FILE_UPLOAD_FLOW.md                # Detailed testing flow
├── POSITION_API_REFERENCE.md                   # API documentation
├── Position_File_Upload_Testing.postman_collection.json  # Postman collection
├── generate_position_test_data.sh              # Test data generator
└── position_upload.zip                         # Generated test data (after running script)
```

## Version History

- **v1.0** (2024-12-23) - Initial release
  - Basic upload functionality
  - Async processing with progress tracking
  - Multi-tenancy support
  - Role-based access control
  - Audit logging
  - Complete API documentation
  - Postman collection
  - Test data generator

## License

This testing suite is part of the Risk Valuation Platform and follows the same license terms.
