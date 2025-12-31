# Troubleshooting Guide

## Common Issues and Solutions

### Authentication Issues

#### 401 Unauthorized - Missing Token

**Symptom**: All requests return 401 Unauthorized

**Causes**:
- Missing Authorization header
- Token not included in request
- Token format incorrect

**Solution**:
```bash
# Verify token is included
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"

# Check token format
# Should be: Authorization: Bearer eyJhbGc...
# Not: Authorization: eyJhbGc...
```

#### 401 Unauthorized - Invalid Token

**Symptom**: Valid-looking token returns 401

**Causes**:
- Token signature invalid
- Token issued by different issuer
- Token corrupted

**Solution**:
```bash
# Decode token at https://jwt.io
# Verify:
# 1. Signature is valid
# 2. Issuer matches Keycloak realm
# 3. Audience includes position-service

# Check Keycloak is running
curl http://localhost:8180/realms/risk-valuation

# Verify public keys are accessible
curl http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs
```

#### 401 Unauthorized - Expired Token

**Symptom**: Token worked before but now returns 401

**Causes**:
- Token has expired
- Token expiration time is in the past

**Solution**:
```bash
# Get new token
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=<user>&password=<password>"

# Use new token in request
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <new_token>" \
  -H "X-TENANT-ID: ABC"
```

### Authorization Issues

#### 403 Forbidden - Insufficient Permissions

**Symptom**: Request returns 403 Forbidden

**Causes**:
- User lacks required role
- Role not assigned in Keycloak
- Role not included in token

**Solution**:
```bash
# 1. Check user roles in Keycloak
# Realm: risk-valuation
#   → Users
#     → Select user
#       → Role Mappings
#         → Verify required role is assigned

# 2. Verify role is in token
# Decode token at https://jwt.io
# Check "roles" claim includes required role

# 3. Refresh token after role assignment
# Log out and log back in, or use refresh token

# 4. Test with different user
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password&client_id=position-service&client_secret=<secret>&username=admin_user&password=<password>"
```

#### 403 Forbidden - Tenant Mismatch

**Symptom**: Request returns 403 with "Tenant ID mismatch"

**Causes**:
- X-TENANT-ID header doesn't match token claim
- User trying to access different tenant's data

**Solution**:
```bash
# 1. Verify X-TENANT-ID matches token
# Decode token at https://jwt.io
# Check "tenant_id" claim

# 2. Use correct tenant ID in header
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"  # Must match token's tenant_id

# 3. Check user's tenant assignment in Keycloak
# Realm: risk-valuation
#   → Users
#     → Select user
#       → Attributes
#         → tenant_id: ABC
```

### Tenant Context Issues

#### 400 Bad Request - Missing X-TENANT-ID Header

**Symptom**: Request returns 400 Bad Request

**Causes**:
- X-TENANT-ID header not included
- Header name is incorrect

**Solution**:
```bash
# Always include X-TENANT-ID header
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"  # Required header

# Verify header name is exact (case-sensitive)
# Correct: X-TENANT-ID
# Incorrect: x-tenant-id, X-Tenant-ID, X-tenant-id
```

#### 400 Bad Request - Invalid Tenant ID Format

**Symptom**: Request returns 400 with "Invalid tenant ID format"

**Causes**:
- Tenant ID not exactly 3 uppercase letters
- Tenant ID contains lowercase letters
- Tenant ID contains numbers or special characters

**Solution**:
```bash
# Tenant ID must be exactly 3 uppercase letters
# Valid: ABC, XYZ, DEF
# Invalid: ABCD, ab, ABC1, ABC-

# Use correct format
curl -X GET http://localhost:8080/api/positions \
  -H "Authorization: Bearer <token>" \
  -H "X-TENANT-ID: ABC"
```

### Token Validation Issues

#### Token Not Validating Against Keycloak

**Symptom**: Service can't validate tokens, logs show "Unable to validate token"

**Causes**:
- Keycloak not running
- Keycloak URL incorrect
- Network connectivity issue
- Public key endpoint not accessible

**Solution**:
```bash
# 1. Verify Keycloak is running
curl http://localhost:8180/realms/risk-valuation

# 2. Check public key endpoint
curl http://localhost:8180/realms/risk-valuation/protocol/openid-connect/certs

# 3. Verify application.yml configuration
# Check:
# spring.security.oauth2.resourceserver.jwt.issuer-uri
# spring.security.oauth2.resourceserver.jwt.jwk-set-uri

# 4. Check service logs
tail -f logs/position-service.log | grep -i "token\|keycloak"

# 5. Test connectivity from service container
docker exec position-service curl http://keycloak:8180/realms/risk-valuation
```

### Role Mapping Issues

#### Roles Not Appearing in Token

**Symptom**: Token doesn't include roles claim

**Causes**:
- Role mapper not configured in Keycloak
- "Add to access token" not enabled
- Token needs refresh

**Solution**:
```bash
# 1. Configure role mapper in Keycloak
# Realm: risk-valuation
#   → Clients
#     → position-service
#       → Mappers
#         → Create Mapper
#           Name: roles
#           Mapper Type: User Client Role
#           Token Claim Name: roles
#           Add to access token: ON

# 2. Refresh token
# Log out and log back in

# 3. Verify roles in token
# Decode token at https://jwt.io
# Check "roles" claim
```

#### Tenant ID Not Appearing in Token

**Symptom**: Token doesn't include tenant_id claim

**Causes**:
- Tenant ID mapper not configured
- User doesn't have tenant_id attribute
- Token needs refresh

**Solution**:
```bash
# 1. Add tenant_id attribute to user
# Realm: risk-valuation
#   → Users
#     → Select user
#       → Attributes
#         → Add attribute
#           Key: tenant_id
#           Value: ABC

# 2. Configure tenant_id mapper
# Realm: risk-valuation
#   → Clients
#     → position-service
#       → Mappers
#         → Create Mapper
#           Name: tenant_id
#           Mapper Type: User Attribute
#           User Attribute: tenant_id
#           Token Claim Name: tenant_id
#           Add to access token: ON

# 3. Refresh token
# Log out and log back in

# 4. Verify tenant_id in token
# Decode token at https://jwt.io
# Check "tenant_id" claim
```

### Database Issues

#### Queries Returning Empty Results

**Symptom**: Positions exist but queries return empty list

**Causes**:
- Tenant schema doesn't exist
- Data in wrong schema
- Tenant context not set correctly
- Query filtering by wrong tenant

**Solution**:
```bash
# 1. Verify tenant schema exists
psql -U postgres -d position_db -c "\dn tenant_*"

# 2. Check data in tenant schema
psql -U postgres -d position_db -c "SELECT * FROM tenant_abc.position_metadata;"

# 3. Verify tenant context is set
# Check application logs for TenantContext

# 4. Test with direct SQL
psql -U postgres -d position_db -c "SET search_path TO tenant_abc; SELECT * FROM position_metadata;"
```

#### Schema Routing Not Working

**Symptom**: Queries fail with "schema not found"

**Causes**:
- SchemaPerTenantIdentifierResolver not configured
- Tenant context not being set
- Hibernate multi-tenant configuration missing

**Solution**:
```bash
# 1. Verify Hibernate configuration in application.yml
# Check:
# spring.jpa.properties.hibernate.multi_tenant: SCHEMA
# spring.jpa.properties.hibernate.multi_tenant_connection_provider
# spring.jpa.properties.hibernate.multi_tenant_identifier_resolver

# 2. Check SchemaPerTenantIdentifierResolver is a @Component
# Verify it's being instantiated

# 3. Verify TenantContext is being set
# Check TenantContextFilter is in filter chain

# 4. Enable Hibernate debug logging
logging:
  level:
    org.hibernate.engine.transaction.internal.TransactionImpl: DEBUG
```

### Audit Logging Issues

#### Audit Logs Not Being Created

**Symptom**: Operations complete but no audit logs appear

**Causes**:
- Audit logging service not running
- @Audited annotation missing
- AuditLoggingInterceptor not configured
- Audit logging disabled

**Solution**:
```bash
# 1. Verify audit logging service is running
curl http://localhost:8081/actuator/health

# 2. Check @Audited annotations are present
# Verify methods have @Audited("OPERATION_TYPE")

# 3. Verify AuditLoggingInterceptor is configured
# Check it's a @Component
# Check @Around advice is correct

# 4. Check audit logging is enabled
# Verify in application.yml:
# audit-logging:
#   enabled: true

# 5. Check logs for errors
tail -f logs/position-service.log | grep -i "audit"
```

#### Audit Log Queries Returning Empty

**Symptom**: Audit logs exist but queries return nothing

**Causes**:
- Querying wrong tenant
- Date range doesn't include logs
- Indexes not used

**Solution**:
```bash
# 1. Query all logs without filters
curl -X GET "http://localhost:8080/api/audit-logs" \
  -H "Authorization: Bearer <admin_token>" \
  -H "X-TENANT-ID: ABC"

# 2. Check logs exist in database
psql -U postgres -d position_db -c "SELECT COUNT(*) FROM audit_logs WHERE tenant_id = 'ABC';"

# 3. Verify date range
psql -U postgres -d position_db -c "SELECT MIN(timestamp), MAX(timestamp) FROM audit_logs WHERE tenant_id = 'ABC';"

# 4. Check indexes
psql -U postgres -d position_db -c "\d audit_logs"
```

### Inter-Service Communication Issues

#### Inter-Service Calls Failing

**Symptom**: Requests to other services fail with timeout or connection error

**Causes**:
- Other service not running
- Network connectivity issue
- Service token acquisition failed
- Retry logic exhausted

**Solution**:
```bash
# 1. Verify other service is running
curl http://localhost:8081/actuator/health

# 2. Check network connectivity
docker exec position-service ping other-service

# 3. Verify service token acquisition
# Check logs for token endpoint errors
tail -f logs/position-service.log | grep -i "token\|auth"

# 4. Check retry configuration
# Verify in application.yml:
# inter-service:
#   retry:
#     max-attempts: 3
#     backoff-multiplier: 2

# 5. Check inter-service client configuration
# Verify client credentials are correct
```

#### X-TENANT-ID Not Propagated to Other Services

**Symptom**: Other services receive requests without X-TENANT-ID header

**Causes**:
- InterServicePositionClient not setting header
- Header being stripped by proxy
- Tenant context not available

**Solution**:
```bash
# 1. Verify InterServicePositionClient sets header
# Check code includes:
# headers.set("X-TENANT-ID", tenantId);

# 2. Check tenant context is available
# Verify TenantContext.getTenantId() returns value

# 3. Enable request logging
# Add logging interceptor to RestTemplate

# 4. Check proxy configuration
# Verify proxy doesn't strip headers
```

### Configuration Issues

#### Service Won't Start

**Symptom**: Service fails to start with configuration error

**Causes**:
- Missing required properties
- Invalid property values
- Keycloak not accessible
- Database not accessible

**Solution**:
```bash
# 1. Check required properties are set
# Verify in application.yml:
# spring.security.oauth2.resourceserver.jwt.issuer-uri
# spring.security.oauth2.resourceserver.jwt.jwk-set-uri
# spring.datasource.url
# spring.datasource.username
# spring.datasource.password

# 2. Check property values are correct
# Verify URLs are accessible
# Verify credentials are correct

# 3. Check Keycloak is running
curl http://localhost:8180/realms/risk-valuation

# 4. Check database is running
psql -U postgres -d position_db -c "SELECT 1;"

# 5. Check logs for detailed error
tail -f logs/position-service.log
```

#### Properties Not Being Loaded

**Symptom**: Service uses default values instead of configured values

**Causes**:
- application.yml not in correct location
- Property name incorrect
- Environment variables not set
- Profile not active

**Solution**:
```bash
# 1. Verify application.yml location
# Should be: src/main/resources/application.yml

# 2. Check property names are correct
# Use exact names from documentation

# 3. Verify environment variables are set
echo $KEYCLOAK_CLIENT_SECRET
echo $SPRING_DATASOURCE_PASSWORD

# 4. Check active profile
# Verify in application.yml:
# spring.profiles.active: dev

# 5. Check for typos in property names
# Common mistakes:
# - Missing underscores
# - Wrong case
# - Extra spaces
```

### Performance Issues

#### Slow Token Validation

**Symptom**: Requests are slow, token validation takes long time

**Causes**:
- Keycloak not responding quickly
- Network latency
- Public key caching not working
- Too many requests

**Solution**:
```bash
# 1. Check Keycloak performance
curl -w "@curl-format.txt" -o /dev/null -s http://localhost:8180/realms/risk-valuation

# 2. Verify public key caching is enabled
# Check in application.yml:
# spring.security.oauth2.resourceserver.jwt.jwk-set-uri-timeout: 5m

# 3. Check network latency
ping localhost:8180

# 4. Monitor request rate
# Check if too many concurrent requests

# 5. Enable caching
# Configure Spring Security to cache public keys
```

#### Slow Database Queries

**Symptom**: Position queries are slow

**Causes**:
- Missing indexes
- Large result sets
- Inefficient queries
- Tenant schema not optimized

**Solution**:
```bash
# 1. Check indexes exist
psql -U postgres -d position_db -c "\d tenant_abc.position_metadata"

# 2. Analyze query performance
psql -U postgres -d position_db -c "EXPLAIN ANALYZE SELECT * FROM tenant_abc.position_metadata WHERE id = 'xxx';"

# 3. Check table statistics
psql -U postgres -d position_db -c "ANALYZE tenant_abc.position_metadata;"

# 4. Limit result sets
# Use pagination in queries

# 5. Add indexes if needed
psql -U postgres -d position_db -c "CREATE INDEX idx_position_date ON tenant_abc.position_metadata(position_date);"
```

## Getting Help

### Enable Debug Logging

```yaml
logging:
  level:
    root: INFO
    org.springframework.security: DEBUG
    com.riskvaluation.positionservice: DEBUG
    org.hibernate: DEBUG
```

### Collect Diagnostic Information

```bash
# Service logs
tail -f logs/position-service.log > diagnostic.log

# Keycloak logs
docker logs keycloak >> diagnostic.log

# Database logs
docker logs postgres >> diagnostic.log

# System information
uname -a >> diagnostic.log
java -version >> diagnostic.log
```

### Contact Support

When reporting issues, include:
1. Error message and stack trace
2. Request details (method, URL, headers)
3. Token claims (decoded from https://jwt.io)
4. Service logs with debug enabled
5. Steps to reproduce

## See Also

- [Keycloak Integration](KEYCLOAK_INTEGRATION.md)
- [RBAC Guide](RBAC_GUIDE.md)
- [Tenant Isolation](TENANT_ISOLATION.md)
- [Audit Logging](AUDIT_LOGGING_GUIDE.md)
