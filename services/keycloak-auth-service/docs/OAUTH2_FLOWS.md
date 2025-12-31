# OAuth2 Flows Documentation

## Overview

This document describes the OAuth2 flows used in the Risk Valuation Platform:

1. **Authorization Code Flow**: For user authentication in the React frontend
2. **Client Credentials Flow**: For service-to-service communication
3. **Token Refresh Flow**: For obtaining new access tokens

## 1. Authorization Code Flow (User Authentication)

### Purpose
Authenticate users through the React frontend and obtain access tokens for API calls.

### Flow Diagram

```
┌─────────────┐                                    ┌──────────────┐
│   React     │                                    │  Keycloak    │
│  Frontend   │                                    │              │
└──────┬──────┘                                    └──────┬───────┘
       │                                                   │
       │ 1. Redirect to login                             │
       ├──────────────────────────────────────────────────>
       │                                                   │
       │                                    2. User enters credentials
       │                                                   │
       │                                    3. Keycloak validates
       │                                                   │
       │ 4. Redirect with authorization code              │
       │<──────────────────────────────────────────────────┤
       │                                                   │
       │ 5. Exchange code for tokens                       │
       ├──────────────────────────────────────────────────>
       │                                                   │
       │ 6. Return access + refresh tokens                │
       │<──────────────────────────────────────────────────┤
       │                                                   │
       │ 7. Store tokens securely                         │
       │                                                   │
       │ 8. Redirect to dashboard                         │
       │                                                   │
```

### Step-by-Step Process

#### Step 1: Redirect to Login

The React frontend redirects unauthenticated users to Keycloak:

```
GET http://localhost:8180/realms/risk-valuation/protocol/openid-connect/auth?
  client_id=risk-valuation-frontend&
  response_type=code&
  redirect_uri=http://localhost:3000/callback&
  scope=openid%20profile%20email&
  state=<random_state>
```

**Parameters:**
- `client_id`: The frontend client ID
- `response_type`: Must be `code` for authorization code flow
- `redirect_uri`: Where Keycloak redirects after login
- `scope`: Requested scopes (openid, profile, email)
- `state`: Random value to prevent CSRF attacks

#### Step 2: User Login

User enters credentials in Keycloak login form.

#### Step 3: Authorization Code

Keycloak redirects back to the frontend with an authorization code:

```
GET http://localhost:3000/callback?
  code=<authorization_code>&
  state=<state>&
  session_state=<session_state>
```

#### Step 4: Exchange Code for Tokens

Frontend exchanges the authorization code for tokens:

```bash
POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

client_id=risk-valuation-frontend&
client_secret=frontend-secret&
code=<authorization_code>&
grant_type=authorization_code&
redirect_uri=http://localhost:3000/callback
```

**Response:**

```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expires_in": 300,
  "refresh_expires_in": 2592000,
  "refresh_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "token_type": "Bearer",
  "id_token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "not-before-policy": 0,
  "session_state": "session-state-value",
  "scope": "openid profile email"
}
```

#### Step 5: Store Tokens

Frontend stores tokens securely:
- **Access Token**: In httpOnly cookie or secure storage (NOT localStorage)
- **Refresh Token**: In httpOnly cookie or secure storage
- **ID Token**: Can be stored in localStorage (contains non-sensitive claims)

#### Step 6: Use Access Token

Frontend includes access token in API requests:

```bash
GET http://localhost:8080/api/positions
Authorization: Bearer <access_token>
X-TENANT-ID: ABC
```

## 2. Client Credentials Flow (Service-to-Service)

### Purpose
Authenticate microservices for inter-service communication.

### Flow Diagram

```
┌──────────────────┐                              ┌──────────────┐
│  Service A       │                              │  Keycloak    │
│  (e.g., Position │                              │              │
│   Service)       │                              │              │
└────────┬─────────┘                              └──────┬───────┘
         │                                                │
         │ 1. Request token                              │
         │ (client_id + client_secret)                   │
         ├───────────────────────────────────────────────>
         │                                                │
         │                                  2. Validate credentials
         │                                                │
         │ 3. Return access token                        │
         │<───────────────────────────────────────────────┤
         │                                                │
         │ 4. Call Service B with token                  │
         │                                                │
         │                                    ┌──────────────────┐
         │                                    │  Service B       │
         │                                    │  (e.g., Assumption
         │                                    │   Service)       │
         │                                    └────────┬─────────┘
         │                                            │
         ├────────────────────────────────────────────>
         │                                            │
         │                                  5. Validate token
         │                                            │
         │                                  6. Process request
         │                                            │
         │<────────────────────────────────────────────┤
         │                                            │
         │ 7. Return response                         │
         │                                            │
```

### Step-by-Step Process

#### Step 1: Request Token

Service A requests a token from Keycloak:

```bash
POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

client_id=position-service&
client_secret=position-service-secret&
grant_type=client_credentials
```

**Parameters:**
- `client_id`: Service's client ID
- `client_secret`: Service's client secret
- `grant_type`: Must be `client_credentials`

#### Step 2: Validate Credentials

Keycloak validates the client credentials.

#### Step 3: Return Token

Keycloak returns an access token:

```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expires_in": 300,
  "refresh_expires_in": 0,
  "token_type": "Bearer",
  "not-before-policy": 0,
  "scope": "profile email"
}
```

#### Step 4: Call Service B

Service A calls Service B with the token:

```bash
GET http://assumption-service:8080/api/assumptions
Authorization: Bearer <access_token>
X-TENANT-ID: ABC
```

#### Step 5: Validate Token

Service B validates the token with Keycloak's public key.

#### Step 6: Process Request

Service B processes the request and returns the response.

## 3. Token Refresh Flow

### Purpose
Obtain a new access token when the current one expires.

### Flow Diagram

```
┌─────────────┐                                    ┌──────────────┐
│   React     │                                    │  Keycloak    │
│  Frontend   │                                    │              │
└──────┬──────┘                                    └──────┬───────┘
       │                                                   │
       │ 1. Access token expired                         │
       │                                                   │
       │ 2. Request new token with refresh token         │
       ├──────────────────────────────────────────────────>
       │                                                   │
       │                                    3. Validate refresh token
       │                                                   │
       │ 4. Return new access token                       │
       │<──────────────────────────────────────────────────┤
       │                                                   │
       │ 5. Store new access token                        │
       │                                                   │
       │ 6. Retry original request                        │
       │                                                   │
```

### Step-by-Step Process

#### Step 1: Detect Expired Token

Frontend detects that the access token is expired or about to expire.

#### Step 2: Request New Token

Frontend sends the refresh token to Keycloak:

```bash
POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

client_id=risk-valuation-frontend&
client_secret=frontend-secret&
grant_type=refresh_token&
refresh_token=<refresh_token>
```

**Parameters:**
- `client_id`: Frontend client ID
- `client_secret`: Frontend client secret
- `grant_type`: Must be `refresh_token`
- `refresh_token`: The refresh token from the previous login

#### Step 3: Validate Refresh Token

Keycloak validates the refresh token.

#### Step 4: Return New Token

Keycloak returns a new access token:

```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expires_in": 300,
  "refresh_expires_in": 2592000,
  "refresh_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "token_type": "Bearer",
  "id_token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "not-before-policy": 0,
  "session_state": "session-state-value",
  "scope": "openid profile email"
}
```

#### Step 5: Store New Token

Frontend stores the new access token.

#### Step 6: Retry Request

Frontend retries the original request with the new token.

## Token Expiration and Refresh Strategy

### Access Token Expiration

- **Lifespan**: 300 seconds (5 minutes)
- **Strategy**: Frontend should proactively refresh before expiration
- **Fallback**: If request fails with 401, attempt refresh and retry

### Refresh Token Expiration

- **Lifespan**: 2592000 seconds (30 days)
- **Strategy**: If refresh token is expired, redirect to login
- **Idle Timeout**: 2592000 seconds (30 days)

### Recommended Frontend Implementation

```typescript
// Check if token is about to expire (within 1 minute)
if (tokenExpiresIn < 60) {
  // Proactively refresh
  await refreshToken();
}

// On API request failure with 401
if (response.status === 401) {
  // Attempt to refresh
  const refreshed = await refreshToken();
  if (refreshed) {
    // Retry original request
    return retryRequest();
  } else {
    // Redirect to login
    redirectToLogin();
  }
}
```

## Logout Flow

### Purpose
Clear tokens and end the user session.

### Process

1. Frontend clears stored tokens
2. Frontend redirects to Keycloak logout endpoint:

```
GET http://localhost:8180/realms/risk-valuation/protocol/openid-connect/logout?
  redirect_uri=http://localhost:3000
```

3. Keycloak clears the session
4. Keycloak redirects to the specified redirect_uri

## Security Considerations

### Authorization Code Flow

- Always use HTTPS in production
- Use the `state` parameter to prevent CSRF attacks
- Store tokens in httpOnly cookies (not accessible to JavaScript)
- Implement token refresh before expiration
- Validate token signature on the backend

### Client Credentials Flow

- Keep client secrets secure (use environment variables)
- Rotate secrets regularly
- Monitor token usage for anomalies
- Implement rate limiting on token endpoint

### General

- Always validate tokens on the backend
- Extract tenant ID from token claims
- Enforce RBAC based on token roles
- Log all authentication events for audit
