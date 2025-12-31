# Inter-Service Communication Client

A Spring Boot library for secure service-to-service communication using OAuth2 client credentials flow with Keycloak.

## Features

- **OAuth2 Client Credentials Flow**: Obtain service tokens from Keycloak for inter-service authentication
- **Token Caching**: Automatically caches tokens and refreshes them before expiration
- **Tenant Context Propagation**: Automatically includes X-TENANT-ID header in all requests
- **Retry Logic**: Implements exponential backoff retry strategy for resilient communication
- **Thread-Safe**: Uses locks to ensure thread-safe token management

## Requirements

- Java 17+
- Spring Boot 3.2.0+
- Keycloak instance running and accessible

## Installation

Add the following dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>com.riskvaluation</groupId>
    <artifactId>inter-service-client</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Configuration

Add the following properties to your `application.yml`:

```yaml
keycloak:
  server-url: http://localhost:8180
  realm: risk-valuation

service:
  registry: # Optional service registry URL
```

## Usage

### ServiceAuthClient

Obtain OAuth2 tokens for service-to-service communication:

```java
@Autowired
private ServiceAuthClient serviceAuthClient;

public void callAnotherService() {
    String token = serviceAuthClient.getServiceToken("position-service", "client-secret");
    // Use token in Authorization header
}
```

### ServiceHttpClient

Make authenticated calls to other services:

```java
@Autowired
private ServiceHttpClient serviceHttpClient;

public void callPositionService() {
    String tenantId = "ABC";
    
    // GET request
    PositionData data = serviceHttpClient.get(
        "position-service", 
        "/api/positions/123", 
        tenantId, 
        PositionData.class
    );
    
    // POST request
    PositionData newData = new PositionData();
    PositionData result = serviceHttpClient.post(
        "position-service", 
        "/api/positions", 
        tenantId, 
        newData, 
        PositionData.class
    );
}
```

### TenantContextPropagator

Manage tenant context propagation:

```java
@Autowired
private TenantContextPropagator tenantContextPropagator;

public void propagateTenant() {
    HttpHeaders headers = new HttpHeaders();
    
    // Add tenant context to headers
    tenantContextPropagator.propagateTenantContext(headers, "ABC");
    
    // Validate tenant ID
    if (tenantContextPropagator.isValidTenantId("ABC")) {
        // Process request
    }
}
```

## Retry Strategy

The library implements exponential backoff retry logic:

- **Max Retries**: 3 attempts
- **Initial Delay**: 100ms
- **Max Delay**: 5 seconds
- **Backoff Multiplier**: 2x

Retries are attempted for:
- Network errors (connection refused, timeouts)
- 5xx server errors

Retries are NOT attempted for:
- 4xx client errors
- Invalid credentials

## Error Handling

### ServiceAuthException

Thrown when OAuth2 token acquisition fails:

```java
try {
    String token = serviceAuthClient.getServiceToken(clientId, clientSecret);
} catch (ServiceAuthException e) {
    logger.error("Failed to obtain service token", e);
}
```

### ServiceCommunicationException

Thrown when inter-service communication fails:

```java
try {
    PositionData data = serviceHttpClient.get(
        "position-service", 
        "/api/positions/123", 
        tenantId, 
        PositionData.class
    );
} catch (ServiceCommunicationException e) {
    logger.error("Failed to call position service after {} retries", e.getRetryCount());
}
```

## Thread Safety

All components are thread-safe:

- `ServiceAuthClientImpl` uses `ReentrantReadWriteLock` for token caching
- `ServiceHttpClientImpl` is stateless and thread-safe
- `TenantContextPropagatorImpl` is stateless and thread-safe

## Testing

Run unit tests:

```bash
mvn test
```

Tests cover:
- Token acquisition and caching
- Token refresh logic
- Tenant context validation and propagation
- Retry logic with exponential backoff
- Error handling and exceptions

## Architecture

### Components

1. **ServiceAuthClient**: Interface for obtaining service tokens
2. **ServiceAuthClientImpl**: Implementation with token caching
3. **ServiceHttpClient**: Interface for making authenticated HTTP calls
4. **ServiceHttpClientImpl**: Implementation with retry logic
5. **TenantContextPropagator**: Interface for tenant context management
6. **TenantContextPropagatorImpl**: Implementation for X-TENANT-ID header handling
7. **RetryPolicy**: Exponential backoff retry strategy

### Token Flow

```
Service A
    ↓
ServiceAuthClient.getServiceToken(clientId, clientSecret)
    ↓
Keycloak (OAuth2 Token Endpoint)
    ↓
Access Token (cached)
    ↓
ServiceHttpClient.get/post/put/delete()
    ↓
Service B (with Authorization header + X-TENANT-ID)
```

## Validation

This library validates the following requirements:

- **Requirement 5.1**: Service obtains OAuth2 token using client credentials flow
- **Requirement 5.2**: Token includes calling service's client_id and client_secret
- **Requirement 5.3**: Token is included in Authorization header of inter-service requests
- **Requirement 5.4**: X-TENANT-ID header is propagated to maintain tenant context
- **Requirement 5.5**: Retry logic with exponential backoff is implemented

## License

Copyright (c) 2024 Risk Valuation Platform
