# Position Upload Testing - Troubleshooting Guide

Common issues and solutions for position file upload testing.

## Authentication Issues

### 401 Unauthorized - Invalid Token

**Symptom:**
```json
{
  "error": "Unauthorized",
  "message": "Invalid or expired access token"
}
```

**Causes:**
- Token has expired (default: 5 minutes)
- Token is malformed
- Keycloak is not running
- Wrong client credentials

**Solutions:**
1. Get a new token:
   ```bash
   curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
     -d "grant_type=password" \
     -d "client_id=position-service" \
     -d "client_secret=<secret>" \
     -d "username=<username>" \
     -d "password=<password>"
   ```

2. Verify Keycloak is running:
   ```bash
   docker ps | grep keycloak
   ```

3. Check Keycloak logs:
   ```bash
   docker logs keycloak
   ```

4. Verify client credentials in Keycloak admin console:
   - Navigate to: http://localhost:8180/admin
   - Go to Clients → position-service
   - Check credentials tab

### 401 Unauthorized - Missing Token

**Symptom:**
```json
{
  "error": "Unauthorized",
  "message": "Missing authorization header"
}
```

**Causes:**
- Authorization header not included
- Header name is incorrect
- Token is empty

**Solutions:**
1. Verify header format in Postman:
   - Header name: `Authorization`
   - Header value: `Bearer <token>`

2. Check token is not empty:
   ```bash
   echo $access_token  # Should print token, not empty
   ```

3. Verify header is being sent:
   - In Postman, check "Headers" tab
   - Look for "Authorization" header

## Authorization Issues

### 403 Forbidden - Insufficient Permissions

**Symptom:**
```json
{
  "error": "Forbidden",
  "message": "User does not have required role"
}
```

**Causes:**
- User doesn't have ANALYST or ADMIN role
- User has VIEWER role (read-only)
- Role not assigned in Keycloak

**Solutions:**
1. Check user roles in Keycloak:
   - Navigate to: http://localhost:8180/admin
   - Go to Users → Select user
   - Check "Role Mappings" tab
   - Verify ANALYST or ADMIN role is assigned

2. Assign role to user:
   - In Keycloak admin console
   - Users → Select user
   - Role Mappings → Available Roles
   - Select ANALYST or ADMIN
   - Click "Add selected"

3. Verify token contains role:
   ```bash
   # Decode JWT token (use jwt.io or jq)
   echo $access_token | cut -d'.' -f2 | base64 -d | jq .
   # Look for "roles" field containing "ANALYST" or "ADMIN"
   ```

### 403 Forbidden - Missing Tenant Header

**Symptom:**
```json
{
  "error": "Forbidden",
  "message": "Missing or invalid tenant context"
}
```

**Causes:**
- X-TENANT-ID header not included
- Tenant ID is invalid UUID format
- User doesn't have access to tenant

**Solutions:**
1. Verify header is included in Postman:
   - Header name: `X-TENANT-ID`
   - Header value: `<tenant-uuid>`

2. Verify tenant ID format:
   - Should be valid UUID: `550e8400-e29b-41d4-a716-446655440000`
   - Not: `tenant-123` or `my-tenant`

3. Verify tenant exists:
   ```bash
   # Query tenant service
   curl -X GET http://localhost:8081/api/tenants/<tenant-id> \
     -H "Authorization: Bearer <token>"
   ```

4. Verify user has access to tenant:
   - Check tenant membership in tenant service
   - Verify tenant is activated

## File Upload Issues

### 400 Bad Request - Missing Parameters

**Symptom:**
```json
{
  "error": "Bad Request",
  "message": "Missing required parameter: positionDate"
}
```

**Causes:**
- Required parameter not included
- Parameter name is incorrect
- Parameter value is empty

**Solutions:**
1. Verify all required parameters in Postman:
   - `file` - ZIP file
   - `name` - Position name
   - `positionDate` - Date in YYYY-MM-DD format

2. Check parameter names:
   - Correct: `positionDate` (camelCase)
   - Incorrect: `position_date` or `PositionDate`

3. Verify parameter values:
   - `name` should not be empty
   - `positionDate` should be valid date

### 400 Bad Request - Invalid Date Format

**Symptom:**
```json
{
  "error": "Bad Request",
  "message": "Invalid date format. Expected: YYYY-MM-DD"
}
```

**Causes:**
- Date format is incorrect
- Date is invalid (e.g., 2024-13-01)

**Solutions:**
1. Use correct date format:
   - Correct: `2024-12-31`
   - Incorrect: `12/31/2024` or `2024-12-31T00:00:00`

2. Verify date is valid:
   - Month: 01-12
   - Day: 01-31 (depending on month)
   - Year: 4 digits

### 413 Payload Too Large

**Symptom:**
```json
{
  "error": "Payload Too Large",
  "message": "File size exceeds maximum allowed size of 100MB"
}
```

**Causes:**
- ZIP file is larger than 100MB
- File size limit is too small

**Solutions:**
1. Check file size:
   ```bash
   ls -lh position_upload.zip
   ```

2. Reduce file size:
   - Remove unnecessary CSV files
   - Reduce number of loans
   - Compress CSV files better

3. Increase file size limit (if needed):
   - Edit `application.yml`
   - Set `spring.servlet.multipart.max-file-size: 200MB`
   - Restart service

### 415 Unsupported Media Type

**Symptom:**
```json
{
  "error": "Unsupported Media Type",
  "message": "File must be a ZIP archive"
}
```

**Causes:**
- File is not a ZIP archive
- File extension is wrong
- File is corrupted

**Solutions:**
1. Verify file is ZIP:
   ```bash
   file position_upload.zip
   # Should output: Zip archive data
   ```

2. Verify ZIP contents:
   ```bash
   unzip -l position_upload.zip
   # Should show CSV files inside
   ```

3. Recreate ZIP file:
   ```bash
   ./generate_position_test_data.sh . position_upload.zip
   ```

## Upload Processing Issues

### Upload Stuck in IN_PROGRESS

**Symptom:**
- Upload status remains `IN_PROGRESS` for more than 30 seconds
- Progress doesn't increase

**Causes:**
- Upload processor is not running
- Database connection issue
- File parsing error
- Queue is full

**Solutions:**
1. Check service is running:
   ```bash
   docker ps | grep position-service
   ```

2. Check service logs:
   ```bash
   docker logs position-service
   # Look for errors or exceptions
   ```

3. Check database connectivity:
   ```bash
   docker exec position-service psql -U postgres -d position_service -c "SELECT 1"
   ```

4. Check upload queue:
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "SELECT * FROM upload_queue WHERE status = 'PENDING' LIMIT 5"
   ```

5. Restart upload processor:
   ```bash
   docker restart position-service
   ```

### Upload Status is FAILED

**Symptom:**
```json
{
  "uploadStatus": "FAILED",
  "uploadProgress": 25,
  "validationStatus": "INVALID"
}
```

**Causes:**
- CSV file format error
- Data validation error
- Database error
- File parsing error

**Solutions:**
1. Check validation errors:
   ```bash
   curl -X GET http://localhost:8080/api/positions/<position-id>/validation-errors \
     -H "Authorization: Bearer <token>" \
     -H "X-TENANT-ID: <tenant-id>"
   ```

2. Review error details:
   - Check `csvFile` - which file has error
   - Check `rowNumber` - which row
   - Check `columnName` - which column
   - Check `errorMessage` - what's wrong

3. Fix CSV file:
   - Verify data types match schema
   - Check date formats (YYYY-MM-DD)
   - Verify decimal precision
   - Remove special characters

4. Check service logs:
   ```bash
   docker logs position-service | grep -i error
   ```

### Upload Status is PARTIAL_ERROR

**Symptom:**
```json
{
  "uploadStatus": "PARTIAL_ERROR",
  "uploadProgress": 100,
  "validationStatus": "PARTIAL",
  "loanCount": 3
}
```

**Causes:**
- Some rows have validation errors
- Some data was inserted, some failed
- Partial data is usable

**Solutions:**
1. Check validation errors:
   ```bash
   curl -X GET http://localhost:8080/api/positions/<position-id>/validation-errors \
     -H "Authorization: Bearer <token>" \
     -H "X-TENANT-ID: <tenant-id>"
   ```

2. Review which rows failed
3. Fix those specific rows
4. Reupload corrected file

## Data Retrieval Issues

### 404 Not Found - Position Not Found

**Symptom:**
```json
{
  "error": "Not Found",
  "message": "Position not found"
}
```

**Causes:**
- Position ID is incorrect
- Position was deleted
- Position belongs to different tenant
- Position doesn't exist

**Solutions:**
1. Verify position ID:
   ```bash
   # List all positions
   curl -X GET http://localhost:8080/api/positions \
     -H "Authorization: Bearer <token>" \
     -H "X-TENANT-ID: <tenant-id>"
   ```

2. Check position ID format:
   - Should be valid UUID
   - Not empty or null

3. Verify position exists:
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "SELECT * FROM position_metadata WHERE position_id = '<id>'"
   ```

### 404 Not Found - Loan Not Found

**Symptom:**
```json
{
  "error": "Not Found",
  "message": "Loan not found"
}
```

**Causes:**
- Loan ID is incorrect
- Loan doesn't exist in position
- Loan was deleted

**Solutions:**
1. List loans in position:
   ```bash
   curl -X GET http://localhost:8080/api/positions/<position-id>/loans \
     -H "Authorization: Bearer <token>" \
     -H "X-TENANT-ID: <tenant-id>"
   ```

2. Verify loan ID matches exactly:
   - Loan IDs are case-sensitive
   - Check for leading/trailing spaces

3. Check database:
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "SELECT * FROM loan WHERE loan_id = '<id>'"
   ```

## Tenant Isolation Issues

### Data Visible to Wrong Tenant

**Symptom:**
- Position uploaded by tenant A is visible to tenant B
- Data is not properly isolated

**Causes:**
- Tenant context not properly set
- Database schema not properly isolated
- Query not filtering by tenant

**Solutions:**
1. Verify tenant context:
   - Check X-TENANT-ID header is correct
   - Verify tenant ID is UUID format

2. Check database schema:
   ```bash
   # List schemas
   docker exec position-service psql -U postgres -d position_service \
     -c "\dn"
   # Should see schema for each tenant
   ```

3. Verify data is in correct schema:
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "SELECT * FROM position_metadata" \
     -v schema=<tenant-id>
   ```

## Performance Issues

### Slow Upload Processing

**Symptom:**
- Upload takes more than 30 seconds
- Progress is very slow

**Causes:**
- Large file size
- Slow database
- Limited CPU/memory
- Network issues

**Solutions:**
1. Check file size:
   ```bash
   ls -lh position_upload.zip
   ```

2. Check service resources:
   ```bash
   docker stats position-service
   # Check CPU and memory usage
   ```

3. Check database performance:
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "SELECT * FROM pg_stat_statements ORDER BY mean_time DESC LIMIT 5"
   ```

4. Increase thread pool size:
   - Edit `application.yml`
   - Set `async.thread-pool-size: 10`
   - Restart service

### Slow Data Retrieval

**Symptom:**
- Getting loans takes more than 1 second
- Pagination is slow

**Causes:**
- Large number of loans
- Missing database indexes
- Slow network

**Solutions:**
1. Check number of loans:
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "SELECT COUNT(*) FROM loan"
   ```

2. Verify indexes exist:
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "\d loan"
   # Should show indexes on position_id, loan_id
   ```

3. Use pagination:
   ```bash
   # Get first 100 loans
   curl -X GET "http://localhost:8080/api/positions/<id>/loans?page=0&size=100"
   ```

## Database Issues

### Database Connection Error

**Symptom:**
```
Connection refused
Database connection timeout
```

**Causes:**
- PostgreSQL not running
- Wrong connection string
- Firewall blocking connection

**Solutions:**
1. Check PostgreSQL is running:
   ```bash
   docker ps | grep postgres
   ```

2. Verify connection string:
   - Check `application.yml`
   - Verify host, port, database name

3. Test connection:
   ```bash
   docker exec position-service psql -U postgres -d position_service -c "SELECT 1"
   ```

### Database Schema Not Found

**Symptom:**
```
Schema does not exist
Relation not found
```

**Causes:**
- Tenant schema not created
- Tenant event not processed
- Database initialization failed

**Solutions:**
1. Verify tenant schema exists:
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "\dn" | grep <tenant-id>
   ```

2. Check tenant creation event:
   - Verify tenant was created in tenant service
   - Check Kafka topic for tenant.created event

3. Manually create schema:
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "CREATE SCHEMA IF NOT EXISTS <tenant-id>"
   ```

## Postman Issues

### Variables Not Saving

**Symptom:**
- Environment variables are empty
- Token not being saved

**Causes:**
- Test script not running
- Variable name is incorrect
- Postman not configured correctly

**Solutions:**
1. Verify test script is enabled:
   - In Postman, go to request
   - Click "Tests" tab
   - Verify script is there

2. Check variable names:
   - Should match exactly: `access_token`, `position_id`
   - Case-sensitive

3. Run request manually:
   - Click "Send"
   - Check response
   - Manually set variables if needed

### File Upload Not Working

**Symptom:**
- File parameter shows as empty
- Upload fails with "file is empty"

**Causes:**
- File path is incorrect
- File doesn't exist
- File permissions issue

**Solutions:**
1. Verify file path:
   - Use absolute path: `/full/path/to/position_upload.zip`
   - Or relative to Postman working directory

2. Check file exists:
   ```bash
   ls -l test-flows/position_upload.zip
   ```

3. Check file permissions:
   ```bash
   chmod 644 test-flows/position_upload.zip
   ```

## Getting Help

If you can't resolve the issue:

1. **Check logs:**
   ```bash
   docker logs position-service
   docker logs keycloak
   docker logs postgres
   ```

2. **Check database:**
   ```bash
   docker exec position-service psql -U postgres -d position_service \
     -c "SELECT * FROM position_metadata LIMIT 5"
   ```

3. **Check Keycloak:**
   - Navigate to: http://localhost:8180/admin
   - Check user roles and permissions
   - Check client configuration

4. **Review documentation:**
   - POSITION_UPLOAD_QUICK_START.md
   - POSITION_FILE_UPLOAD_FLOW.md
   - POSITION_API_REFERENCE.md

5. **Enable debug logging:**
   - Edit `application.yml`
   - Set `logging.level.com.riskvaluation: DEBUG`
   - Restart service
   - Check logs for detailed information
