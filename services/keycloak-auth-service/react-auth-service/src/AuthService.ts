import axios, { AxiosInstance } from 'axios';
import { TokenManager } from './TokenManager';
import { OAuth2Config, TokenResponse, UserContext, AuthState } from './types';

/**
 * AuthService handles OAuth2 authentication flows
 * Supports login, logout, and token refresh
 * Validates Requirements: 8.1-8.5, 9.1-9.5, 10.1-10.5, 11.1-11.5, 12.1-12.5
 */
export class AuthService {
  private config: OAuth2Config;
  private httpClient: AxiosInstance;
  private authState: AuthState;
  private refreshTimer: NodeJS.Timeout | null = null;
  private listeners: Set<(state: AuthState) => void> = new Set();

  constructor(config: OAuth2Config) {
    this.config = {
      scope: 'openid profile email',
      ...config,
    };

    this.httpClient = axios.create({
      baseURL: `${this.config.keycloakUrl}/realms/${this.config.realm}`,
      timeout: 10000,
    });

    this.authState = {
      isAuthenticated: false,
      user: null,
      accessToken: null,
      refreshToken: null,
      isLoading: false,
      error: null,
    };

    this.initializeFromStorage();
  }

  /**
   * Initialize auth state from stored tokens
   */
  private initializeFromStorage(): void {
    const accessToken = TokenManager.getAccessToken();
    const refreshToken = TokenManager.getRefreshToken();

    if (accessToken && TokenManager.isValidToken(accessToken)) {
      if (!TokenManager.isAccessTokenExpired()) {
        this.authState = {
          isAuthenticated: true,
          user: TokenManager.extractUserContext(accessToken),
          accessToken,
          refreshToken,
          isLoading: false,
          error: null,
        };
        this.scheduleTokenRefresh();
      } else if (refreshToken) {
        // Token expired but refresh token available
        this.refreshAccessToken().catch(() => {
          this.clearAuth();
        });
      } else {
        this.clearAuth();
      }
    }
  }

  /**
   * Initiate OAuth2 login flow
   * Validates Requirement 8.1: Redirect to Keycloak login
   */
  login(): void {
    const params = new URLSearchParams({
      client_id: this.config.clientId,
      redirect_uri: this.config.redirectUri,
      response_type: 'code',
      scope: this.config.scope || 'openid profile email',
      state: this.generateState(),
    });

    const loginUrl = `${this.config.keycloakUrl}/realms/${this.config.realm}/protocol/openid-connect/auth?${params.toString()}`;
    window.location.href = loginUrl;
  }

  /**
   * Handle OAuth2 authorization code callback
   * Validates Requirements: 8.2, 8.3
   */
  async handleCallback(code: string): Promise<void> {
    this.authState.isLoading = true;
    this.notifyListeners();

    try {
      const tokenResponse = await this.exchangeCodeForToken(code);
      this.setTokens(tokenResponse);
      this.authState.error = null;
    } catch (error) {
      this.authState.error = `Login failed: ${error}`;
      this.notifyListeners();
      throw error;
    }
  }

  /**
   * Exchange authorization code for tokens
   * Validates Requirement 8.3: Exchange code for tokens
   */
  private async exchangeCodeForToken(code: string): Promise<TokenResponse> {
    const response = await this.httpClient.post<TokenResponse>(
      '/protocol/openid-connect/token',
      new URLSearchParams({
        grant_type: 'authorization_code',
        client_id: this.config.clientId,
        code,
        redirect_uri: this.config.redirectUri,
      }),
      {
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
      }
    );

    return response.data;
  }

  /**
   * Set tokens and update auth state
   * Validates Requirements: 8.4, 9.1, 9.2
   */
  private setTokens(tokenResponse: TokenResponse): void {
    TokenManager.storeTokens(tokenResponse.access_token, tokenResponse.refresh_token);

    this.authState = {
      isAuthenticated: true,
      user: TokenManager.extractUserContext(tokenResponse.access_token),
      accessToken: tokenResponse.access_token,
      refreshToken: tokenResponse.refresh_token,
      isLoading: false,
      error: null,
    };

    this.scheduleTokenRefresh();
    this.notifyListeners();
  }

  /**
   * Refresh access token using refresh token
   * Validates Requirements: 9.4, 9.5, 10.1
   */
  async refreshAccessToken(): Promise<string> {
    const refreshToken = TokenManager.getRefreshToken();
    if (!refreshToken) {
      throw new Error('No refresh token available');
    }

    try {
      const response = await this.httpClient.post<TokenResponse>(
        '/protocol/openid-connect/token',
        new URLSearchParams({
          grant_type: 'refresh_token',
          client_id: this.config.clientId,
          refresh_token: refreshToken,
        }),
        {
          headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
          },
        }
      );

      this.setTokens(response.data);
      return response.data.access_token;
    } catch (error) {
      this.clearAuth();
      throw new Error(`Token refresh failed: ${error}`);
    }
  }

  /**
   * Schedule automatic token refresh
   * Validates Requirement 10.1: Proactively refresh before expiration
   */
  private scheduleTokenRefresh(): void {
    if (this.refreshTimer) {
      clearTimeout(this.refreshTimer);
    }

    const expiryTime = this.authState.user?.tokenExpiry;
    if (!expiryTime) {
      return;
    }

    const now = Date.now();
    const timeUntilRefresh = expiryTime - now - 60000; // Refresh 1 minute before expiry

    if (timeUntilRefresh > 0) {
      this.refreshTimer = setTimeout(() => {
        this.refreshAccessToken().catch(() => {
          this.clearAuth();
        });
      }, timeUntilRefresh);
    }
  }

  /**
   * Logout user
   * Validates Requirement 10.5: Clear tokens and redirect to logout
   */
  async logout(): Promise<void> {
    const refreshToken = TokenManager.getRefreshToken();

    try {
      if (refreshToken) {
        await this.httpClient.post(
          '/protocol/openid-connect/logout',
          new URLSearchParams({
            client_id: this.config.clientId,
            refresh_token: refreshToken,
          }),
          {
            headers: {
              'Content-Type': 'application/x-www-form-urlencoded',
            },
          }
        );
      }
    } catch (error) {
      console.error('Logout request failed:', error);
    } finally {
      this.clearAuth();
    }
  }

  /**
   * Clear authentication state
   */
  private clearAuth(): void {
    TokenManager.clearTokens();
    if (this.refreshTimer) {
      clearTimeout(this.refreshTimer);
    }

    this.authState = {
      isAuthenticated: false,
      user: null,
      accessToken: null,
      refreshToken: null,
      isLoading: false,
      error: null,
    };

    this.notifyListeners();
  }

  /**
   * Get current auth state
   */
  getAuthState(): AuthState {
    return { ...this.authState };
  }

  /**
   * Get access token
   * Validates Requirement 9.1: Include token in Authorization header
   */
  getAccessToken(): string | null {
    return this.authState.accessToken;
  }

  /**
   * Get tenant ID
   * Validates Requirement 11.1: Extract tenant ID from token
   */
  getTenantId(): string | null {
    return this.authState.user?.tenantId || null;
  }

  /**
   * Get user roles
   * Validates Requirement 12.2: Provide access to user roles
   */
  getUserRoles(): string[] {
    return this.authState.user?.roles || [];
  }

  /**
   * Check if user is authenticated
   */
  isAuthenticated(): boolean {
    return this.authState.isAuthenticated;
  }

  /**
   * Subscribe to auth state changes
   * Validates Requirement 12.4: Notify components of state changes
   */
  subscribe(listener: (state: AuthState) => void): () => void {
    this.listeners.add(listener);
    return () => {
      this.listeners.delete(listener);
    };
  }

  /**
   * Notify all listeners of state changes
   */
  private notifyListeners(): void {
    this.listeners.forEach((listener) => {
      listener(this.getAuthState());
    });
  }

  /**
   * Generate random state for CSRF protection
   */
  private generateState(): string {
    return Math.random().toString(36).substring(2, 15);
  }
}
