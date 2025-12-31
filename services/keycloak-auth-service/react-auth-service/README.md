# React Authentication Service

A comprehensive OAuth2 authentication service library for React applications using Keycloak as the identity provider.

## Features

- **OAuth2 Authorization Code Flow**: Secure user login with Keycloak
- **Token Management**: Automatic token refresh and expiration handling
- **Secure Token Storage**: httpOnly cookies and sessionStorage for token security
- **Authenticated HTTP Client**: Automatic Authorization and X-TENANT-ID header injection
- **React Hooks**: `useAuth` and `useRole` hooks for easy integration
- **Multi-tenant Support**: Tenant context extraction and propagation
- **Role-Based Access Control**: Built-in role checking utilities

## Installation

```bash
npm install @risk-valuation/react-auth-service
```

## Quick Start

### 1. Initialize AuthService

```typescript
import { AuthService } from '@risk-valuation/react-auth-service';

const authService = new AuthService({
  keycloakUrl: 'http://localhost:8180',
  realm: 'risk-valuation',
  clientId: 'risk-valuation-frontend',
  redirectUri: 'http://localhost:3000/callback',
});
```

### 2. Use useAuth Hook in Components

```typescript
import { useAuth } from '@risk-valuation/react-auth-service';

function Dashboard() {
  const { isAuthenticated, user, login, logout } = useAuth(authService);

  if (!isAuthenticated) {
    return <button onClick={login}>Login</button>;
  }

  return (
    <div>
      <h1>Welcome, {user?.username}</h1>
      <p>Tenant: {user?.tenantId}</p>
      <button onClick={logout}>Logout</button>
    </div>
  );
}
```

### 3. Use useRole Hook for Authorization

```typescript
import { useRole } from '@risk-valuation/react-auth-service';

function AdminPanel() {
  const { isAdmin, canExecuteModel } = useRole(authService);

  if (!isAdmin()) {
    return <div>Access Denied</div>;
  }

  return <div>Admin Panel</div>;
}
```

### 4. Make Authenticated API Calls

```typescript
import { AuthenticatedHttpClient } from '@risk-valuation/react-auth-service';

const httpClient = new AuthenticatedHttpClient(authService, 'http://localhost:8080/api');

// GET request
const response = await httpClient.get('/positions');

// POST request
const newPosition = await httpClient.post('/positions', {
  name: 'New Position',
  value: 1000,
});

// PUT request
const updated = await httpClient.put('/positions/123', {
  value: 2000,
});

// DELETE request
await httpClient.delete('/positions/123');
```

## API Reference

### AuthService

#### Constructor

```typescript
new AuthService(config: OAuth2Config)
```

**Config Options:**
- `keycloakUrl`: URL of Keycloak server
- `realm`: Keycloak realm name
- `clientId`: OAuth2 client ID
- `redirectUri`: Redirect URI after login
- `scope`: (Optional) OAuth2 scopes (default: "openid profile email")

#### Methods

- `login()`: Initiate OAuth2 login flow
- `logout()`: Logout user and clear tokens
- `handleCallback(code: string)`: Handle OAuth2 callback
- `refreshAccessToken()`: Manually refresh access token
- `getAccessToken()`: Get current access token
- `getTenantId()`: Get tenant ID from token
- `getUserRoles()`: Get user roles from token
- `isAuthenticated()`: Check if user is authenticated
- `getAuthState()`: Get current auth state
- `subscribe(listener)`: Subscribe to auth state changes

### TokenManager

Static utility class for token management.

#### Methods

- `storeTokens(accessToken, refreshToken)`: Store tokens securely
- `getAccessToken()`: Retrieve access token
- `getRefreshToken()`: Retrieve refresh token
- `clearTokens()`: Clear all stored tokens
- `isAccessTokenExpired()`: Check if token is expired
- `shouldRefreshToken()`: Check if token needs refresh
- `decodeToken(token)`: Decode JWT token
- `extractUserContext(token)`: Extract user context from token
- `getTenantId()`: Get tenant ID from stored token
- `getUserRoles()`: Get user roles from stored token
- `isValidToken(token)`: Validate token format

### AuthenticatedHttpClient

HTTP client that automatically includes authentication headers.

#### Constructor

```typescript
new AuthenticatedHttpClient(authService: AuthService, baseURL: string)
```

#### Methods

- `get<T>(url, options?)`: GET request
- `post<T>(url, data?, options?)`: POST request
- `put<T>(url, data?, options?)`: PUT request
- `delete<T>(url, options?)`: DELETE request
- `patch<T>(url, data?, options?)`: PATCH request

All methods return `Promise<HttpResponse<T>>` with `data`, `status`, and `headers`.

### useAuth Hook

```typescript
const {
  isAuthenticated,
  user,
  isLoading,
  error,
  login,
  logout,
  getTenantId,
  getUserRoles,
  getAccessToken,
} = useAuth(authService);
```

### useRole Hook

```typescript
const {
  hasRole,
  hasAnyRole,
  hasAllRoles,
  isAdmin,
  isAnalyst,
  isViewer,
  canExecuteModel,
  canManageUsers,
} = useRole(authService);
```

## OAuth2 Flows

### Authorization Code Flow (User Login)

1. User clicks "Login" button
2. User is redirected to Keycloak login page
3. User enters credentials
4. Keycloak redirects back to app with authorization code
5. App exchanges code for access and refresh tokens
6. User is logged in and can access protected resources

### Token Refresh Flow

1. Access token is about to expire
2. AuthService automatically refreshes token using refresh token
3. New access token is obtained
4. Subsequent requests use new token

### Service-to-Service Flow

For inter-service communication, use the inter-service-client library:

```typescript
import { ServiceAuthClient } from '@risk-valuation/inter-service-client';

const authClient = new ServiceAuthClient(keycloakUrl, realm);
const token = await authClient.getServiceToken(clientId, clientSecret);
```

## Multi-Tenant Support

The service automatically extracts and propagates tenant context:

```typescript
// Get tenant ID
const tenantId = authService.getTenantId();

// Tenant ID is automatically included in X-TENANT-ID header
const response = await httpClient.get('/positions');
// Header: X-TENANT-ID: ABC
```

## Role-Based Access Control

Check user roles before rendering components:

```typescript
function ModelExecutionButton() {
  const { canExecuteModel } = useRole(authService);

  if (!canExecuteModel()) {
    return <div>You don't have permission to execute models</div>;
  }

  return <button>Execute Model</button>;
}
```

## Token Storage Security

Tokens are stored in `sessionStorage` which is:
- Cleared when the browser tab is closed
- Not accessible to other tabs
- Protected from XSS attacks (compared to localStorage)

For production, consider using httpOnly cookies via a backend proxy.

## Error Handling

The service handles common authentication errors:

- **401 Unauthorized**: Token is invalid or expired
- **403 Forbidden**: User lacks required permissions
- **400 Bad Request**: Missing or invalid tenant context

Example error handling:

```typescript
function App() {
  const { error, login } = useAuth(authService);

  if (error) {
    return (
      <div>
        <p>Authentication error: {error}</p>
        <button onClick={login}>Try Again</button>
      </div>
    );
  }

  return <Dashboard />;
}
```

## Configuration Examples

### Development

```typescript
const authService = new AuthService({
  keycloakUrl: 'http://localhost:8180',
  realm: 'risk-valuation',
  clientId: 'risk-valuation-frontend',
  redirectUri: 'http://localhost:3000/callback',
});
```

### Production

```typescript
const authService = new AuthService({
  keycloakUrl: 'https://auth.example.com',
  realm: 'risk-valuation',
  clientId: 'risk-valuation-frontend',
  redirectUri: 'https://app.example.com/callback',
});
```

## Testing

Run tests with:

```bash
npm run test:run
```

Tests cover:
- Token storage and retrieval
- Token validation and expiration
- Authentication state management
- HTTP client header injection
- Role checking utilities

## Requirements Validation

This library validates the following requirements:

- **8.1-8.5**: User login and token management
- **9.1-9.5**: Authenticated API calls with headers
- **10.1-10.5**: Token refresh and expiration handling
- **11.1-11.5**: Tenant context extraction and propagation
- **12.1-12.5**: React hooks and state management
- **16.2-16.4**: Role-based UI rendering

## License

MIT
