import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { TokenManager } from './TokenManager';

// Mock token for testing - expires in year 2099
const MOCK_TOKEN =
  'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ1c2VyLTEyMyIsInByZWZlcnJlZF91c2VybmFtZSI6ImpvaG4uZG9lIiwiZW1haWwiOiJqb2huQGV4YW1wbGUuY29tIiwidGVuYW50X2lkIjoiQUJDIiwicm9sZXMiOlsiYWRtaW4iLCJhbmFseXN0Il0sImlhdCI6MTcwMDAwMDAwMCwiZXhwIjo0MDAwMDAwMDAwLCJpc3MiOiJodHRwOi8vbG9jYWxob3N0OjgxODAvcmVhbG1zL3Jpc2stdmFsdWF0aW9uIiwiYXVkIjoicG9zaXRpb24tc2VydmljZSJ9.test';

const MOCK_REFRESH_TOKEN = 'refresh-token-123';

describe('TokenManager', () => {
  beforeEach(() => {
    sessionStorage.clear();
    vi.clearAllMocks();
  });

  afterEach(() => {
    sessionStorage.clear();
  });

  describe('storeTokens', () => {
    it('should store access and refresh tokens in sessionStorage', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);

      expect(sessionStorage.getItem('access_token')).toBe(MOCK_TOKEN);
      expect(sessionStorage.getItem('refresh_token')).toBe(MOCK_REFRESH_TOKEN);
    });

    it('should store token expiry time', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);

      const expiryTime = sessionStorage.getItem('token_expiry');
      expect(expiryTime).toBeTruthy();
      expect(parseInt(expiryTime!, 10)).toBeGreaterThan(0);
    });

    it('should throw error if token is invalid', () => {
      expect(() => {
        TokenManager.storeTokens('invalid-token', MOCK_REFRESH_TOKEN);
      }).toThrow();
    });
  });

  describe('getAccessToken', () => {
    it('should return stored access token', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);

      const token = TokenManager.getAccessToken();
      expect(token).toBe(MOCK_TOKEN);
    });

    it('should return null if no token stored', () => {
      const token = TokenManager.getAccessToken();
      expect(token).toBeNull();
    });
  });

  describe('getRefreshToken', () => {
    it('should return stored refresh token', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);

      const token = TokenManager.getRefreshToken();
      expect(token).toBe(MOCK_REFRESH_TOKEN);
    });

    it('should return null if no refresh token stored', () => {
      const token = TokenManager.getRefreshToken();
      expect(token).toBeNull();
    });
  });

  describe('clearTokens', () => {
    it('should clear all stored tokens', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);
      TokenManager.clearTokens();

      expect(sessionStorage.getItem('access_token')).toBeNull();
      expect(sessionStorage.getItem('refresh_token')).toBeNull();
      expect(sessionStorage.getItem('token_expiry')).toBeNull();
    });
  });

  describe('isAccessTokenExpired', () => {
    it('should return true if no token stored', () => {
      const isExpired = TokenManager.isAccessTokenExpired();
      expect(isExpired).toBe(true);
    });

    it('should return false if token is not expired', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);

      const isExpired = TokenManager.isAccessTokenExpired();
      expect(isExpired).toBe(false);
    });
  });

  describe('shouldRefreshToken', () => {
    it('should return true if no token stored', () => {
      const shouldRefresh = TokenManager.shouldRefreshToken();
      expect(shouldRefresh).toBe(true);
    });

    it('should return false if token does not need refresh', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);

      const shouldRefresh = TokenManager.shouldRefreshToken();
      expect(shouldRefresh).toBe(false);
    });
  });

  describe('decodeToken', () => {
    it('should decode valid token and extract claims', () => {
      const claims = TokenManager.decodeToken(MOCK_TOKEN);

      expect(claims.sub).toBe('user-123');
      expect(claims.preferred_username).toBe('john.doe');
      expect(claims.email).toBe('john@example.com');
      expect(claims.tenant_id).toBe('ABC');
      expect(claims.roles).toEqual(['admin', 'analyst']);
    });

    it('should throw error for invalid token', () => {
      expect(() => {
        TokenManager.decodeToken('invalid-token');
      }).toThrow();
    });
  });

  describe('extractUserContext', () => {
    it('should extract user context from token', () => {
      const userContext = TokenManager.extractUserContext(MOCK_TOKEN);

      expect(userContext.userId).toBe('user-123');
      expect(userContext.username).toBe('john.doe');
      expect(userContext.email).toBe('john@example.com');
      expect(userContext.tenantId).toBe('ABC');
      expect(userContext.roles).toEqual(['admin', 'analyst']);
      expect(userContext.tokenExpiry).toBeGreaterThan(0);
    });
  });

  describe('getTenantId', () => {
    it('should return tenant ID from stored token', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);

      const tenantId = TokenManager.getTenantId();
      expect(tenantId).toBe('ABC');
    });

    it('should return null if no token stored', () => {
      const tenantId = TokenManager.getTenantId();
      expect(tenantId).toBeNull();
    });
  });

  describe('getUserRoles', () => {
    it('should return user roles from stored token', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);

      const roles = TokenManager.getUserRoles();
      expect(roles).toEqual(['admin', 'analyst']);
    });

    it('should return empty array if no token stored', () => {
      const roles = TokenManager.getUserRoles();
      expect(roles).toEqual([]);
    });
  });

  describe('isValidToken', () => {
    it('should return true for valid token', () => {
      const isValid = TokenManager.isValidToken(MOCK_TOKEN);
      expect(isValid).toBe(true);
    });

    it('should return false for invalid token', () => {
      const isValid = TokenManager.isValidToken('invalid-token');
      expect(isValid).toBe(false);
    });
  });
});
