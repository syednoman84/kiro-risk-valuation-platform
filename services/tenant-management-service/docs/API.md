# Tenant Management Service - API Documentation

## Overview

The Tenant Management Service provides REST APIs for managing tenants across the Risk Valuation platform. All endpoints require OAuth2 authentication via Keycloak.

## Base URL

```
http://localhost:8081/api
```

## Authentication

All requests must include an `Authorization` header with a valid OAuth2 bearer token:

```
Authorization: Bearer <access-token>
```

Tokens are obtained from Keycloak using the OAuth2 client credentials flow.

## Error Responses

All error responses follow this format:

```json
{
  "error": "Error Type",
  "message": "Descriptive error message",
  "timestamp": "2024-01-15T10:30:00Z",
  "path": "/api/tenants",
  "status": 400
}
```

### Common HTTP Status Codes

| Status | Meaning |
|--------|---------|
| 200 | OK - Request succeeded |
| 201 | Created - Resource created successfully |
| 204 | No Content - Request succeeded, no content to return |
| 400 | Bad Request - Invalid request data |
| 401 | Unauthorized - Missing or invalid token |
| 403 | Forbidden - Insufficient permissions |
| 404 | Not Found - Resource not found |
| 409 | Conflict - Resource already exists |
| 500 | Internal Server Error - Server error |

## Endpoints

### 1. Create Tenant

Creates a new tenant with a unique 3-letter ID and initializes its schema.

**Endpoint:** `POST /tenants`

**Required Role:** `TENANT_ADMIN`

**Request Body:**

```json
{
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "description": "Optional description"
}
```

**Request Parameters:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| tenantId | string | Yes | 3-letter unique identifier (uppercase) |
| name | string | Yes | Tenant name |
| description | string | No | Optional description |

**Response (201 Created):**

```json
{
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "schemaName": "tenant_abc",
  "isActive": true,
  "createdAt": "2024-01-15T10:30:00Z",
  "updatedAt": "2024-01-15T10:30:00Z",
  "description": "Optional description"
}
```

**Error Responses:**

| Status | Error | Message |
|--------|-------|---------|
| 400 | INVALID_TENANT_ID | Tenant ID must be exactly 3 letters |
| 409 | TENANT_ALREADY_EXISTS | Tenant with ID 'ABC' already exists |
| 403 | FORBIDDEN | Insufficient permissions for this operation |
| 500 | SCHEMA_ERROR | Failed to create schema for tenant |

**Example:**

```bash
curl -X POST http://localhost:8081/api/tenants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Acme Corporation",
    "description": "Test tenant"
  }'
```

---

### 2. Get Tenant

Retrieves tenant information by ID.

**Endpoint:** `GET /tenants/{id}`

**Required Role:** `ADMIN`, `ANALYST`, or `VIEWER`

**Path Parameters:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| id | string | Yes | Tenant ID (3 letters) |

**Response (200 OK):**

```json
{
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "schemaName": "tenant_abc",
  "isActive": true,
  "createdAt": "2024-01-15T10:30:00Z",
  "updatedAt": "2024-01-15T10:30:00Z",
  "description": "Test tenant"
}
```

**Error Responses:**

| Status | Error | Message |
|--------|-------|---------|
| 404 | TENANT_NOT_FOUND | Tenant 'ABC' not found |
| 403 | TENANT_INACTIVE | Tenant 'ABC' is inactive |

**Example:**

```bash
curl -X GET http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <token>"
```

---

### 3. Update Tenant

Updates tenant information such as name and description.

**Endpoint:** `PUT /tenants/{id}`

**Required Role:** `TENANT_ADMIN`

**Path Parameters:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| id | string | Yes | Tenant ID (3 letters) |

**Request Body:**

```json
{
  "tenantId": "ABC",
  "name": "Updated Name",
  "description": "Updated description"
}
```

**Response (200 OK):**

```json
{
  "tenantId": "ABC",
  "name": "Updated Name",
  "schemaName": "tenant_abc",
  "isActive": true,
  "createdAt": "2024-01-15T10:30:00Z",
  "updatedAt": "2024-01-15T11:00:00Z",
  "description": "Updated description"
}
```

**Error Responses:**

| Status | Error | Message |
|--------|-------|---------|
| 404 | TENANT_NOT_FOUND | Tenant 'ABC' not found |
| 400 | INVALID_REQUEST | Invalid request data |
| 403 | FORBIDDEN | Insufficient permissions |

**Example:**

```bash
curl -X PUT http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId": "ABC",
    "name": "Updated Name",
    "description": "Updated description"
  }'
```

---

### 4. Delete Tenant

Deletes a tenant and drops its schema.

**Endpoint:** `DELETE /tenants/{id}`

**Required Role:** `TENANT_ADMIN`

**Path Parameters:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| id | string | Yes | Tenant ID (3 letters) |

**Response (204 No Content):**

No response body.

**Error Responses:**

| Status | Error | Message |
|--------|-------|---------|
| 404 | TENANT_NOT_FOUND | Tenant 'ABC' not found |
| 403 | FORBIDDEN | Insufficient permissions |
| 500 | SCHEMA_ERROR | Failed to drop schema |

**Example:**

```bash
curl -X DELETE http://localhost:8081/api/tenants/ABC \
  -H "Authorization: Bearer <token>"
```

---

### 5. List Tenants

Lists all tenants with pagination support.

**Endpoint:** `GET /tenants`

**Required Role:** `ADMIN`

**Query Parameters:**

| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| page | integer | 0 | Page number (0-indexed) |
| size | integer | 20 | Page size |
| sort | string | id,asc | Sort criteria |

**Response (200 OK):**

```json
{
  "content": [
    {
      "tenantId": "ABC",
      "name": "Acme Corporation",
      "schemaName": "tenant_abc",
      "isActive": true,
      "createdAt": "2024-01-15T10:30:00Z",
      "updatedAt": "2024-01-15T10:30:00Z",
      "description": "Test tenant"
    },
    {
      "tenantId": "XYZ",
      "name": "XYZ Inc",
      "schemaName": "tenant_xyz",
      "isActive": true,
      "createdAt": "2024-01-15T10:35:00Z",
      "updatedAt": "2024-01-15T10:35:00Z",
      "description": "Another tenant"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "sort": {
      "empty": false,
      "sorted": true,
      "unsorted": false
    },
    "offset": 0,
    "paged": true,
    "unpaged": false
  },
  "totalElements": 2,
  "totalPages": 1,
  "last": true,
  "size": 20,
  "number": 0,
  "sort": {
    "empty": false,
    "sorted": true,
    "unsorted": false
  },
  "numberOfElements": 2,
  "first": true,
  "empty": false
}
```

**Error Responses:**

| Status | Error | Message |
|--------|-------|---------|
| 403 | FORBIDDEN | Insufficient permissions |

**Example:**

```bash
curl -X GET "http://localhost:8081/api/tenants?page=0&size=20" \
  -H "Authorization: Bearer <token>"
```

---

### 6. Activate Tenant

Activates a tenant, allowing operations on it.

**Endpoint:** `POST /tenants/{id}/activate`

**Required Role:** `TENANT_ADMIN`

**Path Parameters:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| id | string | Yes | Tenant ID (3 letters) |

**Response (200 OK):**

```json
{
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "schemaName": "tenant_abc",
  "isActive": true,
  "createdAt": "2024-01-15T10:30:00Z",
  "updatedAt": "2024-01-15T11:00:00Z",
  "description": "Test tenant"
}
```

**Error Responses:**

| Status | Error | Message |
|--------|-------|---------|
| 404 | TENANT_NOT_FOUND | Tenant 'ABC' not found |
| 403 | FORBIDDEN | Insufficient permissions |

**Example:**

```bash
curl -X POST http://localhost:8081/api/tenants/ABC/activate \
  -H "Authorization: Bearer <token>"
```

---

### 7. Deactivate Tenant

Deactivates a tenant, preventing operations on it.

**Endpoint:** `POST /tenants/{id}/deactivate`

**Required Role:** `TENANT_ADMIN`

**Path Parameters:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| id | string | Yes | Tenant ID (3 letters) |

**Response (200 OK):**

```json
{
  "tenantId": "ABC",
  "name": "Acme Corporation",
  "schemaName": "tenant_abc",
  "isActive": false,
  "createdAt": "2024-01-15T10:30:00Z",
  "updatedAt": "2024-01-15T11:00:00Z",
  "description": "Test tenant"
}
```

**Error Responses:**

| Status | Error | Message |
|--------|-------|---------|
| 404 | TENANT_NOT_FOUND | Tenant 'ABC' not found |
| 403 | FORBIDDEN | Insufficient permissions |

**Example:**

```bash
curl -X POST http://localhost:8081/api/tenants/ABC/deactivate \
  -H "Authorization: Bearer <token>"
```

---

## Rate Limiting

The API does not currently implement rate limiting. This may be added in future versions.

## Pagination

List endpoints support pagination using the `page` and `size` query parameters:

- `page`: 0-indexed page number (default: 0)
- `size`: Number of items per page (default: 20, max: 100)

Example:

```bash
curl -X GET "http://localhost:8081/api/tenants?page=1&size=50" \
  -H "Authorization: Bearer <token>"
```

## Sorting

List endpoints support sorting using the `sort` query parameter:

```bash
curl -X GET "http://localhost:8081/api/tenants?sort=name,asc" \
  -H "Authorization: Bearer <token>"
```

## Timestamps

All timestamps are in ISO 8601 format with UTC timezone:

```
2024-01-15T10:30:00Z
```

## Next Steps

- Read [SETUP.md](SETUP.md) for setup instructions
- Read [ARCHITECTURE.md](ARCHITECTURE.md) for architecture overview
- Read [MIGRATION.md](MIGRATION.md) for migration guide
- Read [TROUBLESHOOTING.md](TROUBLESHOOTING.md) for common issues
