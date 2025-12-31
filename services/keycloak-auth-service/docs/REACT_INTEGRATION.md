# React Frontend OAuth2 Integration Guide

## Overview

This guide explains how to integrate OAuth2 authentication with Keycloak in a React frontend application. The integration includes:

1. User login via Keycloak
2. Token management (access and refresh tokens)
3. Automatic token refresh
4. Authenticated API calls
5. Role-based UI rendering
6. Logout functionality

## Prerequisites

- React 16.8+ (with hooks support)
- Node.js 14+
- Keycloak running and accessible
- Frontend client configured in Keycloak
- `react-auth-service` library available

## Step 1: Install Dependencies

```bash
npm install axios
npm install jwt-decode
npm install react-router-dom
```

## Step 2: Create Auth Service

Create `src/services/AuthService.ts`:

```typescript
import axios, { AxiosInstance } from 'axios';
import jwtDecode from 'jwt-decode';

interface TokenResponse {
  access_token: string;
  refresh_token: string;
  expires_in: number;
  token_type: string;
}

interface DecodedToken {
  sub: string;
  preferred_username: string;
  email: string;
  tenant_id: string;
  roles: string[];
  exp: number;
  iat: number;
}

export class AuthService {
  private keycloakUrl = process.env.REACT_APP_KEYCLOAK_URL || 'http://localhost:8180';
  private realm = process.env.REACT_APP_KEYCLOAK_REALM || 'risk-valuation';
  private clientId = process.env.REACT_APP_KEYCLOAK_CLIENT_ID || 'risk-valuation-frontend';
  private clientSecret = process.env.REACT_APP_KEYCLOAK_CLIENT_SECRET || 'frontend-secret';
  private redirectUri = process.env.REACT_APP_REDIRECT_URI || 'http://localhost:3000/callback';

  private tokenEndpoint = `${this.keycloakUrl}/realms/${this.realm}/protocol/openid-connect/token`;
  private authEndpoint = `${this.keycloakUrl}/realms/${this.realm}/protocol/openid-connect/auth`;
  private logoutEndpoint = `${this.keycloakUrl}/realms/${this.realm}/protocol/openid-connect/logout`;

  private accessToken: string | null = null;
  private refreshToken: string | null = null;
  private decodedToken: DecodedToken | null = null;
  private refreshTimer: NodeJS.Timeout | null = null;

  constructor() {
    this.loadTokensFromStorage();
    if (this.accessToken) {
      this.scheduleTokenRefresh();
    }
  }

  /**
   * Redirect user to Keycloak login page
   */
  public login(): void {
    const state = this.generateRandomString(32);
    sessionStorage.setItem('oauth_state', state);

    const params = new URLSearchParams({
      client_id: this.clientId,
      response_type: 'code',
      redirect_uri: this.redirectUri,
      scope: 'openid profile email',
      state: state,
    });

    window.location.href = `${this.authEndpoint}?${params.toString()}`;
  }

  /**
   * Exchange authorization code for tokens
   */
  public async handleCallback(code: string, state: string): Promise<boolean> {
    const savedState = sessionStorage.getItem('oauth_state');
    if (savedState !== state) {
      console.error('State mismatch - possible CSRF attack');
      return false;
    }

    try {
      const response = await axios.post<TokenResponse>(
        this.tokenEndpoint,
        new URLSearchParams({
          client_id: this.clientId,
          client_secret: this.clientSecret,
          code: code,
          grant_type: 'authorization_code',
          redirect_uri: this.redirectUri,
        }),
        {
          headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
          },
        }
      );

      this.setTokens(response.data.access_token, response.data.refresh_token);
      this.scheduleTokenRefresh();
      return true;
    } catch (error) {
      console.error('Failed to exchange authorization code:', error);
      return false;
    }
  }

  /**
   * Refresh access token using refresh token
   */
  public async refreshAccessToken(): Promise<boolean> {
    if (!this.refreshToken) {
      console.warn('No refresh token available');
      return false;
    }

    try {
      const response = await axios.post<TokenResponse>(
        this.tokenEndpoint,
        new URLSearchParams({
          client_id: this.clientId,
          client_secret: this.clientSecret,
          grant_type: 'refresh_token',
          refresh_token: this.refreshToken,
        }),
        {
          headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
          },
        }
      );

      this.setTokens(response.data.access_token, response.data.refresh_token);
      this.scheduleTokenRefresh();
      return true;
    } catch (error) {
      console.error('Failed to refresh access token:', error);
      this.logout();
      return false;
    }
  }

  /**
   * Logout user
   */
  public logout(): void {
    this.clearTokens();
    this.clearRefreshTimer();

    const params = new URLSearchParams({
      redirect_uri: window.location.origin,
    });

    window.location.href = `${this.logoutEndpoint}?${params.toString()}`;
  }

  /**
   * Get current access token
   */
  public getAccessToken(): string | null {
    return this.accessToken;
  }

  /**
   * Get current refresh token
   */
  public getRefreshToken(): string | null {
    return this.refreshToken;
  }

  /**
   * Get decoded token
   */
  public getDecodedToken(): DecodedToken | null {
    return this.decodedToken;
  }

  /**
   * Get user ID
   */
  public getUserId(): string | null {
    return this.decodedToken?.sub || null;
  }

  /**
   * Get username
   */
  public getUsername(): string | null {
    return this.decodedToken?.preferred_username || null;
  }

  /**
   * Get user email
   */
  public getEmail(): string | null {
    return this.decodedToken?.email || null;
  }

  /**
   * Get tenant ID
   */
  public getTenantId(): string | null {
    return this.decodedToken?.tenant_id || null;
  }

  /**
   * Get user roles
   */
  public getRoles(): string[] {
    return this.decodedToken?.roles || [];
  }

  /**
   * Check if user has a specific role
   */
  public hasRole(role: string): boolean {
    return this.getRoles().includes(role);
  }

  /**
   * Check if user has any of the specified roles
   */
  public hasAnyRole(...roles: string[]): boolean {
    return roles.some(role => this.hasRole(role));
  }

  /**
   * Check if user has all of the specified roles
   */
  public hasAllRoles(...roles: string[]): boolean {
    return roles.every(role => this.hasRole(role));
  }

  /**
   * Check if user is authenticated
   */
  public isAuthenticated(): boolean {
    if (!this.accessToken) {
      return false;
    }

    // Check if token is expired
    if (this.decodedToken && this.decodedToken.exp) {
      const expirationTime = this.decodedToken.exp * 1000; // Convert to milliseconds
      return Date.now() < expirationTime;
    }

    return true;
  }

  /**
   * Get time until token expiration (in seconds)
   */
  public getTokenExpiresIn(): number {
    if (!this.decodedToken || !this.decodedToken.exp) {
      return 0;
    }

    const expirationTime = this.decodedToken.exp * 1000; // Convert to milliseconds
    return Math.floor((expirationTime - Date.now()) / 1000);
  }

  // Private methods

  private setTokens(accessToken: string, refreshToken: string): void {
    this.accessToken = accessToken;
    this.refreshToken = refreshToken;
    this.decodedToken = jwtDecode<DecodedToken>(accessToken);

    // Store tokens securely
    this.storeTokensSecurely(accessToken, refreshToken);
  }

  private storeTokensSecurely(accessToken: string, refreshToken: string): void {
    // Store in httpOnly cookies (requires backend support)
    // For now, store in sessionStorage (cleared when browser closes)
    sessionStorage.setItem('access_token', accessToken);
    sessionStorage.setItem('refresh_token', refreshToken);
  }

  private loadTokensFromStorage(): void {
    const accessToken = sessionStorage.getItem('access_token');
    const refreshToken = sessionStorage.getItem('refresh_token');

    if (accessToken && refreshToken) {
      try {
        this.decodedToken = jwtDecode<DecodedToken>(accessToken);
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
      } catch (error) {
        console.error('Failed to decode stored token:', error);
        this.clearTokens();
      }
    }
  }

  private clearTokens(): void {
    this.accessToken = null;
    this.refreshToken = null;
    this.decodedToken = null;
    sessionStorage.removeItem('access_token');
    sessionStorage.removeItem('refresh_token');
  }

  private scheduleTokenRefresh(): void {
    this.clearRefreshTimer();

    if (!this.decodedToken || !this.decodedToken.exp) {
      return;
    }

    // Refresh token 1 minute before expiration
    const expirationTime = this.decodedToken.exp * 1000; // Convert to milliseconds
    const refreshTime = expirationTime - 60 * 1000; // 1 minute before expiration
    const delayMs = Math.max(0, refreshTime - Date.now());

    this.refreshTimer = setTimeout(() => {
      this.refreshAccessToken();
    }, delayMs);
  }

  private clearRefreshTimer(): void {
    if (this.refreshTimer) {
      clearTimeout(this.refreshTimer);
      this.refreshTimer = null;
    }
  }

  private generateRandomString(length: number): string {
    const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789';
    let result = '';
    for (let i = 0; i < length; i++) {
      result += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    return result;
  }
}

export const authService = new AuthService();
```

## Step 3: Create Authenticated HTTP Client

Create `src/services/HttpClient.ts`:

```typescript
import axios, { AxiosInstance, AxiosRequestConfig } from 'axios';
import { authService } from './AuthService';

export class AuthenticatedHttpClient {
  private client: AxiosInstance;

  constructor() {
    this.client = axios.create({
      baseURL: process.env.REACT_APP_API_URL || 'http://localhost:8080',
      timeout: 10000,
    });

    // Add request interceptor to include auth headers
    this.client.interceptors.request.use(
      (config) => {
        const token = authService.getAccessToken();
        const tenantId = authService.getTenantId();

        if (token) {
          config.headers.Authorization = `Bearer ${token}`;
        }

        if (tenantId) {
          config.headers['X-TENANT-ID'] = tenantId;
        }

        return config;
      },
      (error) => Promise.reject(error)
    );

    // Add response interceptor to handle 401 errors
    this.client.interceptors.response.use(
      (response) => response,
      async (error) => {
        const originalRequest = error.config;

        if (error.response?.status === 401 && !originalRequest._retry) {
          originalRequest._retry = true;

          try {
            // Attempt to refresh token
            const refreshed = await authService.refreshAccessToken();
            if (refreshed) {
              // Retry original request with new token
              const token = authService.getAccessToken();
              originalRequest.headers.Authorization = `Bearer ${token}`;
              return this.client(originalRequest);
            }
          } catch (refreshError) {
            console.error('Token refresh failed:', refreshError);
            authService.logout();
            return Promise.reject(refreshError);
          }
        }

        return Promise.reject(error);
      }
    );
  }

  public async get<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
    const response = await this.client.get<T>(url, config);
    return response.data;
  }

  public async post<T>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
    const response = await this.client.post<T>(url, data, config);
    return response.data;
  }

  public async put<T>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
    const response = await this.client.put<T>(url, data, config);
    return response.data;
  }

  public async delete<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
    const response = await this.client.delete<T>(url, config);
    return response.data;
  }

  public async patch<T>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
    const response = await this.client.patch<T>(url, data, config);
    return response.data;
  }
}

export const httpClient = new AuthenticatedHttpClient();
```

## Step 4: Create Auth Context

Create `src/context/AuthContext.tsx`:

```typescript
import React, { createContext, useContext, useEffect, useState } from 'react';
import { authService } from '../services/AuthService';

interface AuthContextType {
  isAuthenticated: boolean;
  isLoading: boolean;
  username: string | null;
  email: string | null;
  tenantId: string | null;
  roles: string[];
  login: () => void;
  logout: () => void;
  hasRole: (role: string) => boolean;
  hasAnyRole: (...roles: string[]) => boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [isAuthenticated, setIsAuthenticated] = useState(authService.isAuthenticated());
  const [isLoading, setIsLoading] = useState(true);
  const [username, setUsername] = useState(authService.getUsername());
  const [email, setEmail] = useState(authService.getEmail());
  const [tenantId, setTenantId] = useState(authService.getTenantId());
  const [roles, setRoles] = useState(authService.getRoles());

  useEffect(() => {
    // Check if we're in the callback flow
    const params = new URLSearchParams(window.location.search);
    const code = params.get('code');
    const state = params.get('state');

    if (code && state) {
      authService.handleCallback(code, state).then((success) => {
        if (success) {
          setIsAuthenticated(true);
          setUsername(authService.getUsername());
          setEmail(authService.getEmail());
          setTenantId(authService.getTenantId());
          setRoles(authService.getRoles());
          window.history.replaceState({}, document.title, window.location.pathname);
        }
        setIsLoading(false);
      });
    } else {
      setIsLoading(false);
    }
  }, []);

  const login = () => {
    authService.login();
  };

  const logout = () => {
    authService.logout();
    setIsAuthenticated(false);
    setUsername(null);
    setEmail(null);
    setTenantId(null);
    setRoles([]);
  };

  const hasRole = (role: string): boolean => {
    return authService.hasRole(role);
  };

  const hasAnyRole = (...rolesArray: string[]): boolean => {
    return authService.hasAnyRole(...rolesArray);
  };

  const value: AuthContextType = {
    isAuthenticated,
    isLoading,
    username,
    email,
    tenantId,
    roles,
    login,
    logout,
    hasRole,
    hasAnyRole,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = (): AuthContextType => {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
```

## Step 5: Create Protected Route Component

Create `src/components/ProtectedRoute.tsx`:

```typescript
import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

interface ProtectedRouteProps {
  children: React.ReactNode;
  requiredRoles?: string[];
}

export const ProtectedRoute: React.FC<ProtectedRouteProps> = ({ 
  children, 
  requiredRoles 
}) => {
  const { isAuthenticated, isLoading, hasAnyRole } = useAuth();

  if (isLoading) {
    return <div>Loading...</div>;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (requiredRoles && requiredRoles.length > 0) {
    if (!hasAnyRole(...requiredRoles)) {
      return <Navigate to="/unauthorized" replace />;
    }
  }

  return <>{children}</>;
};
```

## Step 6: Create Login Page

Create `src/pages/LoginPage.tsx`:

```typescript
import React from 'react';
import { useAuth } from '../context/AuthContext';
import { Navigate } from 'react-router-dom';

export const LoginPage: React.FC = () => {
  const { isAuthenticated, login } = useAuth();

  if (isAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }

  return (
    <div style={{ textAlign: 'center', marginTop: '50px' }}>
      <h1>Risk Valuation Platform</h1>
      <p>Please log in to continue</p>
      <button onClick={login} style={{ padding: '10px 20px', fontSize: '16px' }}>
        Login with Keycloak
      </button>
    </div>
  );
};
```

## Step 7: Create Callback Page

Create `src/pages/CallbackPage.tsx`:

```typescript
import React from 'react';
import { useAuth } from '../context/AuthContext';
import { Navigate } from 'react-router-dom';

export const CallbackPage: React.FC = () => {
  const { isAuthenticated, isLoading } = useAuth();

  if (isLoading) {
    return <div>Processing login...</div>;
  }

  if (isAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }

  return <div>Login failed. Please try again.</div>;
};
```

## Step 8: Create Dashboard Component

Create `src/pages/DashboardPage.tsx`:

```typescript
import React from 'react';
import { useAuth } from '../context/AuthContext';

export const DashboardPage: React.FC = () => {
  const { username, email, tenantId, roles, logout } = useAuth();

  return (
    <div style={{ padding: '20px' }}>
      <h1>Dashboard</h1>
      <div>
        <p><strong>Username:</strong> {username}</p>
        <p><strong>Email:</strong> {email}</p>
        <p><strong>Tenant:</strong> {tenantId}</p>
        <p><strong>Roles:</strong> {roles.join(', ')}</p>
      </div>
      <button onClick={logout} style={{ padding: '10px 20px', fontSize: '16px' }}>
        Logout
      </button>
    </div>
  );
};
```

## Step 9: Setup Environment Variables

Create `.env`:

```
REACT_APP_KEYCLOAK_URL=http://localhost:8180
REACT_APP_KEYCLOAK_REALM=risk-valuation
REACT_APP_KEYCLOAK_CLIENT_ID=risk-valuation-frontend
REACT_APP_KEYCLOAK_CLIENT_SECRET=frontend-secret
REACT_APP_REDIRECT_URI=http://localhost:3000/callback
REACT_APP_API_URL=http://localhost:8080
```

## Step 10: Setup App Router

Update `src/App.tsx`:

```typescript
import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ProtectedRoute } from './components/ProtectedRoute';
import { LoginPage } from './pages/LoginPage';
import { CallbackPage } from './pages/CallbackPage';
import { DashboardPage } from './pages/DashboardPage';

const AppRoutes: React.FC = () => {
  const { isLoading } = useAuth();

  if (isLoading) {
    return <div>Loading...</div>;
  }

  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/callback" element={<CallbackPage />} />
      <Route
        path="/dashboard"
        element={
          <ProtectedRoute>
            <DashboardPage />
          </ProtectedRoute>
        }
      />
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
};

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;
```

## Step 11: Test the Integration

### Start the React app:
```bash
npm start
```

### Test login flow:
1. Navigate to http://localhost:3000
2. Click "Login with Keycloak"
3. Enter credentials (e.g., admin/admin_password)
4. Should redirect to dashboard with user info

### Test API calls:
```typescript
import { httpClient } from './services/HttpClient';

// Make authenticated API call
const positions = await httpClient.get('/api/positions');
```

### Test role-based rendering:
```typescript
import { useAuth } from './context/AuthContext';

export const AdminPanel: React.FC = () => {
  const { hasRole } = useAuth();

  if (!hasRole('admin')) {
    return <div>You do not have permission to access this page</div>;
  }

  return <div>Admin Panel</div>;
};
```

## Troubleshooting

### Login redirects to Keycloak but doesn't return

**Check:**
- Redirect URI in Keycloak matches `REACT_APP_REDIRECT_URI`
- Keycloak is accessible from browser
- CORS is configured correctly

**Solution:**
```bash
# Verify Keycloak is accessible
curl http://localhost:8180/realms/risk-valuation/.well-known/openid-configuration
```

### Token not included in API requests

**Check:**
- Token is stored in sessionStorage
- AuthenticatedHttpClient is used for API calls
- Authorization header is set correctly

**Solution:**
```typescript
// Check token is stored
console.log(authService.getAccessToken());

// Check interceptor is working
console.log(httpClient);
```

### Token refresh fails

**Check:**
- Refresh token is valid
- Keycloak token endpoint is accessible
- Client credentials are correct

**Solution:**
```bash
# Test token refresh manually
curl -X POST http://localhost:8180/realms/risk-valuation/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=risk-valuation-frontend" \
  -d "client_secret=frontend-secret" \
  -d "grant_type=refresh_token" \
  -d "refresh_token=<refresh_token>"
```

## Best Practices

1. **Store tokens securely**: Use httpOnly cookies or secure storage
2. **Refresh proactively**: Refresh token before expiration
3. **Handle errors gracefully**: Show appropriate error messages
4. **Log out on token expiration**: Redirect to login if refresh fails
5. **Validate on backend**: Always validate tokens on the backend
6. **Use HTTPS in production**: Ensure secure communication
7. **Implement CSRF protection**: Use state parameter in OAuth2 flow
8. **Monitor token usage**: Log authentication events for audit

## References

- [OAuth2 Authorization Code Flow](https://tools.ietf.org/html/rfc6749#section-1.3.1)
- [OpenID Connect](https://openid.net/specs/openid-connect-core-1_0.html)
- [JWT Specification](https://tools.ietf.org/html/rfc7519)
- [Keycloak Documentation](https://www.keycloak.org/documentation)

</content>
