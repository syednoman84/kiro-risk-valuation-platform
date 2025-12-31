import axios, { AxiosInstance, AxiosRequestConfig, AxiosResponse } from 'axios';
import { AuthService } from './AuthService';
import { HttpRequestOptions, HttpResponse } from './types';

/**
 * AuthenticatedHttpClient makes API calls with automatic auth headers
 * Includes Authorization header with Bearer token and X-TENANT-ID header
 * Validates Requirements: 9.1, 9.2, 9.3, 9.4, 9.5
 */
export class AuthenticatedHttpClient {
  private httpClient: AxiosInstance;
  private authService: AuthService;
  private baseURL: string;

  constructor(authService: AuthService, baseURL: string) {
    this.authService = authService;
    this.baseURL = baseURL;

    this.httpClient = axios.create({
      baseURL,
      timeout: 10000,
    });

    // Add request interceptor to include auth headers
    this.httpClient.interceptors.request.use(
      (config) => this.addAuthHeaders(config),
      (error) => Promise.reject(error)
    );

    // Add response interceptor to handle token expiration
    this.httpClient.interceptors.response.use(
      (response) => response,
      (error) => this.handleResponseError(error)
    );
  }

  /**
   * Add authentication headers to request
   * Validates Requirements: 9.1, 9.2
   */
  private addAuthHeaders(config: AxiosRequestConfig): AxiosRequestConfig {
    const accessToken = this.authService.getAccessToken();
    const tenantId = this.authService.getTenantId();

    if (!config.headers) {
      config.headers = {};
    }

    // Add Authorization header with Bearer token
    // Validates Requirement 9.1: Include token in Authorization header
    if (accessToken) {
      config.headers.Authorization = `Bearer ${accessToken}`;
    }

    // Add X-TENANT-ID header
    // Validates Requirement 9.2: Include X-TENANT-ID header
    if (tenantId) {
      config.headers['X-TENANT-ID'] = tenantId;
    }

    return config;
  }

  /**
   * Handle response errors, including token refresh on 401
   * Validates Requirements: 9.4, 9.5
   */
  private async handleResponseError(error: any): Promise<any> {
    const originalRequest = error.config;

    // If 401 and not already retried, attempt token refresh
    // Validates Requirement 9.4: Attempt refresh on 401
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      try {
        // Refresh token
        await this.authService.refreshAccessToken();

        // Retry original request with new token
        // Validates Requirement 9.5: Retry with new token
        return this.httpClient(originalRequest);
      } catch (refreshError) {
        // Refresh failed, redirect to login
        return Promise.reject(refreshError);
      }
    }

    return Promise.reject(error);
  }

  /**
   * GET request
   */
  async get<T = any>(url: string, options?: HttpRequestOptions): Promise<HttpResponse<T>> {
    const response = await this.httpClient.get<T>(url, {
      params: options?.params,
      headers: options?.headers,
      timeout: options?.timeout,
    });

    return this.formatResponse(response);
  }

  /**
   * POST request
   */
  async post<T = any>(
    url: string,
    data?: any,
    options?: HttpRequestOptions
  ): Promise<HttpResponse<T>> {
    const response = await this.httpClient.post<T>(url, data, {
      params: options?.params,
      headers: options?.headers,
      timeout: options?.timeout,
    });

    return this.formatResponse(response);
  }

  /**
   * PUT request
   */
  async put<T = any>(
    url: string,
    data?: any,
    options?: HttpRequestOptions
  ): Promise<HttpResponse<T>> {
    const response = await this.httpClient.put<T>(url, data, {
      params: options?.params,
      headers: options?.headers,
      timeout: options?.timeout,
    });

    return this.formatResponse(response);
  }

  /**
   * DELETE request
   */
  async delete<T = any>(url: string, options?: HttpRequestOptions): Promise<HttpResponse<T>> {
    const response = await this.httpClient.delete<T>(url, {
      params: options?.params,
      headers: options?.headers,
      timeout: options?.timeout,
    });

    return this.formatResponse(response);
  }

  /**
   * PATCH request
   */
  async patch<T = any>(
    url: string,
    data?: any,
    options?: HttpRequestOptions
  ): Promise<HttpResponse<T>> {
    const response = await this.httpClient.patch<T>(url, data, {
      params: options?.params,
      headers: options?.headers,
      timeout: options?.timeout,
    });

    return this.formatResponse(response);
  }

  /**
   * Format axios response to HttpResponse
   */
  private formatResponse<T>(response: AxiosResponse<T>): HttpResponse<T> {
    return {
      data: response.data,
      status: response.status,
      headers: response.headers as Record<string, string>,
    };
  }
}
