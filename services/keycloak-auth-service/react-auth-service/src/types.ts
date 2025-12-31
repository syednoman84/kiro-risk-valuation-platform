/**
 * OAuth2 token response from Keycloak
 */
export interface TokenResponse {
  access_token: string;
  refresh_token: string;
  expires_in: number;
  token_type: string;
}

/**
 * Decoded JWT token claims
 */
export interface TokenClaims {
  sub: string;
  preferred_username: string;
  email: string;
  tenant_id: string;
  roles: string[];
  iat: number;
  exp: number;
  iss: string;
  aud: string;
}

/**
 * User context extracted from token
 */
export interface UserContext {
  userId: string;
  username: string;
  email: string;
  tenantId: string;
  roles: string[];
  tokenExpiry: number;
}

/**
 * Authentication state
 */
export interface AuthState {
  isAuthenticated: boolean;
  user: UserContext | null;
  accessToken: string | null;
  refreshToken: string | null;
  isLoading: boolean;
  error: string | null;
}

/**
 * OAuth2 configuration
 */
export interface OAuth2Config {
  keycloakUrl: string;
  realm: string;
  clientId: string;
  redirectUri: string;
  scope?: string;
}

/**
 * HTTP request options
 */
export interface HttpRequestOptions {
  headers?: Record<string, string>;
  params?: Record<string, any>;
  timeout?: number;
}

/**
 * HTTP response
 */
export interface HttpResponse<T = any> {
  data: T;
  status: number;
  headers: Record<string, string>;
}
