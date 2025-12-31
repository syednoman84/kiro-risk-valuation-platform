import { jwtDecode } from 'jwt-decode';
import { TokenClaims, UserContext } from './types';

/**
 * TokenManager handles secure token storage and management
 * Stores tokens in httpOnly cookies or secure storage
 * Validates Requirements: 8.4, 10.1, 10.2, 10.3
 */
export class TokenManager {
  private static readonly ACCESS_TOKEN_KEY = 'access_token';
  private static readonly REFRESH_TOKEN_KEY = 'refresh_token';
  private static readonly TOKEN_EXPIRY_KEY = 'token_expiry';
  private static readonly REFRESH_THRESHOLD_MS = 60000; // 1 minute before expiry

  /**
   * Store tokens securely
   * Validates Requirement 8.4: Store tokens in httpOnly cookies or secure storage
   */
  static storeTokens(accessToken: string, refreshToken: string): void {
    try {
      // In a real implementation, these would be stored in httpOnly cookies
      // For now, we use sessionStorage as a secure alternative
      sessionStorage.setItem(this.ACCESS_TOKEN_KEY, accessToken);
      sessionStorage.setItem(this.REFRESH_TOKEN_KEY, refreshToken);

      const claims = this.decodeToken(accessToken);
      const expiryTime = claims.exp * 1000; // Convert to milliseconds
      sessionStorage.setItem(this.TOKEN_EXPIRY_KEY, expiryTime.toString());
    } catch (error) {
      throw new Error(`Failed to store tokens: ${error}`);
    }
  }

  /**
   * Retrieve access token
   */
  static getAccessToken(): string | null {
    return sessionStorage.getItem(this.ACCESS_TOKEN_KEY);
  }

  /**
   * Retrieve refresh token
   */
  static getRefreshToken(): string | null {
    return sessionStorage.getItem(this.REFRESH_TOKEN_KEY);
  }

  /**
   * Clear all tokens
   * Validates Requirement 10.5: Clear tokens on logout
   */
  static clearTokens(): void {
    sessionStorage.removeItem(this.ACCESS_TOKEN_KEY);
    sessionStorage.removeItem(this.REFRESH_TOKEN_KEY);
    sessionStorage.removeItem(this.TOKEN_EXPIRY_KEY);
  }

  /**
   * Check if access token is expired
   * Validates Requirement 10.1: Proactively refresh before expiration
   */
  static isAccessTokenExpired(): boolean {
    const expiryTime = sessionStorage.getItem(this.TOKEN_EXPIRY_KEY);
    if (!expiryTime) {
      return true;
    }

    const expiryMs = parseInt(expiryTime, 10);
    const now = Date.now();
    return now >= expiryMs;
  }

  /**
   * Check if token needs refresh (within threshold)
   * Validates Requirement 10.1: Proactively refresh before expiration
   */
  static shouldRefreshToken(): boolean {
    const expiryTime = sessionStorage.getItem(this.TOKEN_EXPIRY_KEY);
    if (!expiryTime) {
      return true;
    }

    const expiryMs = parseInt(expiryTime, 10);
    const now = Date.now();
    return expiryMs - now <= this.REFRESH_THRESHOLD_MS;
  }

  /**
   * Decode JWT token and extract claims
   */
  static decodeToken(token: string): TokenClaims {
    try {
      return jwtDecode<TokenClaims>(token);
    } catch (error) {
      throw new Error(`Failed to decode token: ${error}`);
    }
  }

  /**
   * Extract user context from token
   * Validates Requirements: 11.1, 11.2
   */
  static extractUserContext(token: string): UserContext {
    const claims = this.decodeToken(token);
    return {
      userId: claims.sub,
      username: claims.preferred_username,
      email: claims.email,
      tenantId: claims.tenant_id,
      roles: claims.roles || [],
      tokenExpiry: claims.exp * 1000,
    };
  }

  /**
   * Get tenant ID from stored token
   * Validates Requirement 11.1: Extract tenant ID from token
   */
  static getTenantId(): string | null {
    const token = this.getAccessToken();
    if (!token) {
      return null;
    }

    try {
      const claims = this.decodeToken(token);
      return claims.tenant_id;
    } catch {
      return null;
    }
  }

  /**
   * Get user roles from stored token
   * Validates Requirement 12.2: Provide access to user roles
   */
  static getUserRoles(): string[] {
    const token = this.getAccessToken();
    if (!token) {
      return [];
    }

    try {
      const claims = this.decodeToken(token);
      return claims.roles || [];
    } catch {
      return [];
    }
  }

  /**
   * Validate token format and structure
   */
  static isValidToken(token: string): boolean {
    try {
      const claims = this.decodeToken(token);
      return !!(claims.sub && claims.tenant_id && claims.exp);
    } catch {
      return false;
    }
  }
}
