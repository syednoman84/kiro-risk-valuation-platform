# React Authentication Service - Usage Guide

This guide provides detailed examples of how to use the React Authentication Service in your application.

## Table of Contents

1. [Setup](#setup)
2. [User Authentication](#user-authentication)
3. [Making API Calls](#making-api-calls)
4. [Role-Based Access Control](#role-based-access-control)
5. [Multi-Tenant Support](#multi-tenant-support)
6. [Error Handling](#error-handling)
7. [Advanced Usage](#advanced-usage)

## Setup

### 1. Create AuthService Instance

Create a singleton instance of AuthService in your app:

```typescript
// src/services/auth.ts
import { AuthService } from '@risk-valuation/react-auth-service';

export const authService = new AuthService({
  keycloakUrl: process.env.REACT_APP_KEYCLOAK_URL || 'http://localhost:8180',
  realm: process.env.REACT_APP_KEYCLOAK_REALM || 'risk-valuation',
  clientId: process.env.REACT_APP_KEYCLOAK_CLIENT_ID || 'risk-valuation-frontend',
  redirectUri: `${window.location.origin}/callback`,
});
```

### 2. Create HTTP Client Instance

```typescript
// src/services/api.ts
import { AuthenticatedHttpClient } from '@risk-valuation/react-auth-service';
import { authService } from './auth';

export const apiClient = new AuthenticatedHttpClient(
  authService,
  process.env.REACT_APP_API_URL || 'http://localhost:8080/api'
);
```

### 3. Handle OAuth2 Callback

```typescript
// src/pages/Callback.tsx
import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { authService } from '../services/auth';

export function CallbackPage() {
  const navigate = useNavigate();

  useEffect(() => {
    const handleCallback = async () => {
      const params = new URLSearchParams(window.location.search);
      const code = params.get('code');

      if (code) {
        try {
          await authService.handleCallback(code);
          navigate('/dashboard');
        } catch (error) {
          console.error('Login failed:', error);
          navigate('/login');
        }
      }
    };

    handleCallback();
  }, [navigate]);

  return <div>Logging in...</div>;
}
```

## User Authentication

### Login

```typescript
// src/pages/Login.tsx
import { useAuth } from '@risk-valuation/react-auth-service';
import { authService } from '../services/auth';

export function LoginPage() {
  const { isAuthenticated, login } = useAuth(authService);

  if (isAuthenticated) {
    return <div>Already logged in</div>;
  }

  return (
    <div>
      <h1>Login</h1>
      <button onClick={login}>Login with Keycloak</button>
    </div>
  );
}
```

### Logout

```typescript
// src/components/UserMenu.tsx
import { useAuth } from '@risk-valuation/react-auth-service';
import { authService } from '../services/auth';

export function UserMenu() {
  const { user, logout } = useAuth(authService);

  return (
    <div>
      <span>Welcome, {user?.username}</span>
      <button onClick={logout}>Logout</button>
    </div>
  );
}
```

### Display User Information

```typescript
// src/components/UserProfile.tsx
import { useAuth } from '@risk-valuation/react-auth-service';
import { authService } from '../services/auth';

export function UserProfile() {
  const { user, isAuthenticated } = useAuth(authService);

  if (!isAuthenticated) {
    return <div>Not authenticated</div>;
  }

  return (
    <div>
      <h2>User Profile</h2>
      <p>Username: {user?.username}</p>
      <p>Email: {user?.email}</p>
      <p>Tenant: {user?.tenantId}</p>
      <p>Roles: {user?.roles.join(', ')}</p>
    </div>
  );
}
```

## Making API Calls

### GET Request

```typescript
// src/hooks/usePositions.ts
import { useEffect, useState } from 'react';
import { apiClient } from '../services/api';

export function usePositions() {
  const [positions, setPositions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    const fetchPositions = async () => {
      try {
        const response = await apiClient.get('/positions');
        setPositions(response.data);
      } catch (err) {
        setError(err);
      } finally {
        setLoading(false);
      }
    };

    fetchPositions();
  }, []);

  return { positions, loading, error };
}
```

### POST Request

```typescript
// src/hooks/useCreatePosition.ts
import { useState } from 'react';
import { apiClient } from '../services/api';

export function useCreatePosition() {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const createPosition = async (data: any) => {
    setLoading(true);
    try {
      const response = await apiClient.post('/positions', data);
      return response.data;
    } catch (err) {
      setError(err);
      throw err;
    } finally {
      setLoading(false);
    }
  };

  return { createPosition, loading, error };
}
```

### PUT Request

```typescript
// src/hooks/useUpdatePosition.ts
import { useState } from 'react';
import { apiClient } from '../services/api';

export function useUpdatePosition() {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const updatePosition = async (id: string, data: any) => {
    setLoading(true);
    try {
      const response = await apiClient.put(`/positions/${id}`, data);
      return response.data;
    } catch (err) {
      setError(err);
      throw err;
    } finally {
      setLoading(false);
    }
  };

  return { updatePosition, loading, error };
}
```

### DELETE Request

```typescript
// src/hooks/useDeletePosition.ts
import { useState } from 'react';
import { apiClient } from '../services/api';

export function useDeletePosition() {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const deletePosition = async (id: string) => {
    setLoading(true);
    try {
      await apiClient.delete(`/positions/${id}`);
    } catch (err) {
      setError(err);
      throw err;
    } finally {
      setLoading(false);
    }
  };

  return { deletePosition, loading, error };
}
```

## Role-Based Access Control

### Check Single Role

```typescript
// src/components/AdminPanel.tsx
import { useRole } from '@risk-valuation/react-auth-service';
import { authService } from '../services/auth';

export function AdminPanel() {
  const { isAdmin } = useRole(authService);

  if (!isAdmin()) {
    return <div>Access Denied</div>;
  }

  return <div>Admin Panel Content</div>;
}
```

### Check Multiple Roles

```typescript
// src/components/ModelExecutor.tsx
import { useRole } from '@risk-valuation/react-auth-service';
import { authService } from '../services/auth';

export function ModelExecutor() {
  const { hasAnyRole } = useRole(authService);

  if (!hasAnyRole('admin', 'analyst')) {
    return <div>Only admins and analysts can execute models</div>;
  }

  return <div>Model Execution Interface</div>;
}
```

### Conditional UI Rendering

```typescript
// src/components/Dashboard.tsx
import { useRole } from '@risk-valuation/react-auth-service';
import { authService } from '../services/auth';

export function Dashboard() {
  const { isAdmin, isAnalyst, canExecuteModel } = useRole(authService);

  return (
    <div>
      <h1>Dashboard</h1>

      {isAdmin() && (
        <section>
          <h2>Admin Section</h2>
          <button>Manage Users</button>
          <button>View Audit Logs</button>
        </section>
      )}

      {isAnalyst() && (
        <section>
          <h2>Analyst Section</h2>
          <button>Create Model</button>
        </section>
      )}

      {canExecuteModel() && (
        <section>
          <h2>Model Execution</h2>
          <button>Execute Model</button>
        </section>
      )}
    </div>
  );
}
```

## Multi-Tenant Support

### Access Tenant Context

```typescript
// src/hooks/useTenant.ts
import { useAuth } from '@risk-valuation/react-auth-service';
import { authService } from '../services/auth';

export function useTenant() {
  const { user } = useAuth(authService);

  return {
    tenantId: user?.tenantId,
    isTenantSet: !!user?.tenantId,
  };
}
```

### Use Tenant in API Calls

```typescript
// src/components/TenantAwareComponent.tsx
import { useTenant } from '../hooks/useTenant';
import { usePositions } from '../hooks/usePositions';

export function TenantAwareComponent() {
  const { tenantId, isTenantSet } = useTenant();
  const { positions, loading } = usePositions();

  if (!isTenantSet) {
    return <div>Tenant context not available</div>;
  }

  return (
    <div>
      <h2>Positions for Tenant: {tenantId}</h2>
      {loading ? <div>Loading...</div> : <PositionsList positions={positions} />}
    </div>
  );
}
```

## Error Handling

### Handle Authentication Errors

```typescript
// src/components/ProtectedRoute.tsx
import { useAuth } from '@risk-valuation/react-auth-service';
import { authService } from '../services/auth';

export function ProtectedRoute({ children }: any) {
  const { isAuthenticated, error, login } = useAuth(authService);

  if (error) {
    return (
      <div>
        <p>Authentication error: {error}</p>
        <button onClick={login}>Try Again</button>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <div>Loading...</div>;
  }

  return children;
}
```

### Handle API Errors

```typescript
// src/components/PositionsList.tsx
import { usePositions } from '../hooks/usePositions';

export function PositionsList() {
  const { positions, loading, error } = usePositions();

  if (loading) {
    return <div>Loading positions...</div>;
  }

  if (error) {
    return (
      <div>
        <p>Error loading positions: {error.message}</p>
        <button onClick={() => window.location.reload()}>Retry</button>
      </div>
    );
  }

  return (
    <ul>
      {positions.map((position) => (
        <li key={position.id}>{position.name}</li>
      ))}
    </ul>
  );
}
```

## Advanced Usage

### Subscribe to Auth State Changes

```typescript
// src/services/authStateListener.ts
import { authService } from './auth';

export function setupAuthStateListener() {
  const unsubscribe = authService.subscribe((state) => {
    console.log('Auth state changed:', state);

    if (!state.isAuthenticated) {
      // Redirect to login
      window.location.href = '/login';
    }
  });

  return unsubscribe;
}
```

### Manual Token Refresh

```typescript
// src/hooks/useManualTokenRefresh.ts
import { useState } from 'react';
import { authService } from '../services/auth';

export function useManualTokenRefresh() {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const refreshToken = async () => {
    setLoading(true);
    try {
      await authService.refreshAccessToken();
      setError(null);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  };

  return { refreshToken, loading, error };
}
```

### Custom HTTP Client Configuration

```typescript
// src/services/customApiClient.ts
import { AuthenticatedHttpClient } from '@risk-valuation/react-auth-service';
import { authService } from './auth';

export const apiClient = new AuthenticatedHttpClient(
  authService,
  process.env.REACT_APP_API_URL || 'http://localhost:8080/api'
);

// Make requests with custom options
export async function getPositionsWithTimeout() {
  return apiClient.get('/positions', {
    timeout: 30000, // 30 second timeout
  });
}
```

## Best Practices

1. **Create singleton instances** of AuthService and AuthenticatedHttpClient
2. **Use hooks** for accessing auth state in components
3. **Handle errors gracefully** with user-friendly messages
4. **Check roles before rendering** sensitive UI elements
5. **Use tenant context** in all API calls
6. **Implement protected routes** to guard authenticated pages
7. **Subscribe to auth state** for global state management
8. **Test authentication flows** thoroughly

## Troubleshooting

### Token Not Refreshing

- Check that refresh token is stored correctly
- Verify Keycloak is accessible
- Check browser console for errors

### X-TENANT-ID Header Not Included

- Verify tenant_id is in token claims
- Check that AuthService is initialized correctly
- Verify AuthenticatedHttpClient is using the same AuthService instance

### Role Checks Not Working

- Verify roles are in token claims
- Check that user is authenticated
- Verify role names match exactly (case-sensitive)

## Support

For issues or questions, refer to the main README.md or contact the development team.
