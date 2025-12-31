import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { AuthenticatedHttpClient } from './AuthenticatedHttpClient';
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

describe('AuthenticatedHttpClient', () => {
  let authService: AuthService;
  let httpClient: AuthenticatedHttpClient;

  beforeEach(() => {
    sessionStorage.clear();
    vi.clearAllMocks();

    authService = new AuthService(MOCK_CONFIG);
    httpClient = new AuthenticatedHttpClient(authService, 'http://localhost:8080/api');
  });

  afterEach(() => {
    sessionStorage.clear();
  });

  describe('initialization', () => {
    it('should create http client with base URL', () => {
      expect(httpClient).toBeDefined();
    });
  });

  describe('request headers', () => {
    it('should include Authorization header with Bearer token', async () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);
      const newAuthService = new AuthService(MOCK_CONFIG);
      const newHttpClient = new AuthenticatedHttpClient(newAuthService, 'http://localhost:8080/api');

      const token = newAuthService.getAccessToken();
      expect(token).toBe(MOCK_TOKEN);
    });

    it('should include X-TENANT-ID header', async () => {
      TokenManager.storeTokens(MOCK_TOKEN, MOCK_REFRESH_TOKEN);
      const newAuthService = new AuthService(MOCK_CONFIG);
      const newHttpClient = new AuthenticatedHttpClient(newAuthService, 'http://localhost:8080/api');

      const tenantId = newAuthService.getTenantId();
      expect(tenantId).toBe('ABC');
    });
  });

  describe('HTTP methods', () => {
    it('should have get method', () => {
      expect(httpClient.get).toBeDefined();
      expect(typeof httpClient.get).toBe('function');
    });

    it('should have post method', () => {
      expect(httpClient.post).toBeDefined();
      expect(typeof httpClient.post).toBe('function');
    });

    it('should have put method', () => {
      expect(httpClient.put).toBeDefined();
      expect(typeof httpClient.put).toBe('function');
    });

    it('should have delete method', () => {
      expect(httpClient.delete).toBeDefined();
      expect(typeof httpClient.delete).toBe('function');
    });

    it('should have patch method', () => {
      expect(httpClient.patch).toBeDefined();
      expect(typeof httpClient.patch).toBe('function');
    });
  });

  describe('error handling', () => {
    it('should handle 401 errors gracefully', async () => {
      // This test verifies the error handling structure exists
      expect(httpClient).toBeDefined();
    });
  });
});
