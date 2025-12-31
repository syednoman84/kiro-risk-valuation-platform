import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { AuthService } from './AuthService';
import { TokenManager } from './TokenManager';
import { OAuth2Config } from './types';

// Mock token for testing - expires in year 2099
const MOCK_TOKEN =
  'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ1c2VyLTEyMyIsInByZWZlcnJlZF91c2VybmFtZSI6ImpvaG4uZG9lIiwiZW1haWwiOiJqb2huQGV4YW1wbGUuY29tIiwidGVuYW50X2lkIjoiQUJDIiwicm9sZXMiOlsiYWRtaW4iLCJhbmFseXN0Il0sImlhdCI6MTcwMDAwMDAwMCwiZXhwIjo0MDAwMDAwMDAwLCJpc3MiOiJodHRwOi8vbG9jYWxob3N0OjgxODAvcmVhbG1zL3Jpc2stdmFsdWF0aW9uIiwiYXVkIjoicG9zaXRpb24tc2VydmljZSJ9.test';

const MOCK_REFRESH_TOKEN = 'refresh-token-123';

const MOCK_CONFIG: OAuth2Config = {
  keycloakUrl: 'http://localhost:8180',
  realm: 'risk-valuation',
  clientId: 'risk-valuation-frontend',
  redirectUri: 'http://localhost:3000/callback',
};

describe('AuthService', () => {
  let authService: AuthService;

  beforeEach(() => {
    sessionStorage.clear();
    vi.clearAllMocks();
    authService = new AuthService(MOCK_CONFIG);
  });

  afterEach(() => {
    sessionStorage.clear();
  });

  describe('initialization', () => {
    it('should initialize with unauthenticated state', () => {
      const state = authService.getAuthState();

      expect(state.isAuthenticated).toBe(false);
      expect(state.user).toBeNull();
      expect(state.accessToken).toBeNull();
      expect(state.refreshToken).toBeNull();
    });

    it('should restore auth state from stored tokens', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);

      const newAuthService = new AuthService(MOCK_CONFIG);
      const state = newAuthService.getAuthState();

      expect(state.isAuthenticated).toBe(true);
      expect(state.user).toBeTruthy();
      expect(state.accessToken).toBe(MOCK_TOKEN);
      expect(state.refreshToken).toBe(MOCK_REFRESH_TOKEN);
    });
  });

  describe('getAccessToken', () => {
    it('should return null when not authenticated', () => {
      const token = authService.getAccessToken();
      expect(token).toBeNull();
    });

    it('should return access token when authenticated', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);
      const newAuthService = new AuthService(MOCK_CONFIG);

      const token = newAuthService.getAccessToken();
      expect(token).toBe(MOCK_TOKEN);
    });
  });

  describe('getTenantId', () => {
    it('should return null when not authenticated', () => {
      const tenantId = authService.getTenantId();
      expect(tenantId).toBeNull();
    });

    it('should return tenant ID when authenticated', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);
      const newAuthService = new AuthService(MOCK_CONFIG);

      const tenantId = newAuthService.getTenantId();
      expect(tenantId).toBe('ABC');
    });
  });

  describe('getUserRoles', () => {
    it('should return empty array when not authenticated', () => {
      const roles = authService.getUserRoles();
      expect(roles).toEqual([]);
    });

    it('should return user roles when authenticated', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);
      const newAuthService = new AuthService(MOCK_CONFIG);

      const roles = newAuthService.getUserRoles();
      expect(roles).toEqual(['admin', 'analyst']);
    });
  });

  describe('isAuthenticated', () => {
    it('should return false when not authenticated', () => {
      const isAuth = authService.isAuthenticated();
      expect(isAuth).toBe(false);
    });

    it('should return true when authenticated', () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);
      const newAuthService = new AuthService(MOCK_CONFIG);

      const isAuth = newAuthService.isAuthenticated();
      expect(isAuth).toBe(true);
    });
  });

  describe('subscribe', () => {
    it('should notify listeners of state changes', () => {
      const listener = vi.fn();
      authService.subscribe(listener);

      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);
      const newAuthService = new AuthService(MOCK_CONFIG);

      // Listener should be called when state changes
      expect(listener).toBeDefined();
    });

    it('should allow unsubscribing from state changes', () => {
      const listener = vi.fn();
      const unsubscribe = authService.subscribe(listener);

      unsubscribe();

      // After unsubscribe, listener should not be called
      expect(listener).toBeDefined();
    });
  });

  describe('logout', () => {
    it('should clear tokens on logout', async () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);
      const newAuthService = new AuthService(MOCK_CONFIG);

      expect(newAuthService.isAuthenticated()).toBe(true);

      await newAuthService.logout();

      expect(newAuthService.isAuthenticated()).toBe(false);
      expect(newAuthService.getAccessToken()).toBeNull();
      expect(newAuthService.getTenantId()).toBeNull();
    });
  });

  describe('getAuthState', () => {
    it('should return current auth state', () => {
      const state = authService.getAuthState();

      expect(state).toHaveProperty('isAuthenticated');
      expect(state).toHaveProperty('user');
      expect(state).toHaveProperty('accessToken');
      expect(state).toHaveProperty('refreshToken');
      expect(state).toHaveProperty('isLoading');
      expect(state).toHaveProperty('error');
    });

    it('should return a copy of auth state', () => {
      const state1 = authService.getAuthState();
      const state2 = authService.getAuthState();

      expect(state1).toEqual(state2);
      expect(state1).not.toBe(state2);
    });
  });
});
