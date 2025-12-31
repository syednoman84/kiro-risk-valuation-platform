import { useEffect, useState } from 'react';
import { AuthService } from '../AuthService';
import { AuthState } from '../types';

/**
 * useAuth hook provides access to authentication state and methods
 * Validates Requirements: 12.1, 12.2, 12.4
 */
export function useAuth(authService: AuthService) {
  const [authState, setAuthState] = useState<AuthState>(authService.getAuthState());

  useEffect(() => {
    // Subscribe to auth state changes
    // Validates Requirement 12.4: Notify components of state changes
    const unsubscribe = authService.subscribe((newState) => {
      setAuthState(newState);
    });

    return () => {
      unsubscribe();
    };
  }, [authService]);

  return {
    // State
    isAuthenticated: authState.isAuthenticated,
    user: authState.user,
    isLoading: authState.isLoading,
    error: authState.error,

    // Methods
    login: () => authService.login(),
    logout: () => authService.logout(),
    getTenantId: () => authService.getTenantId(),
    getUserRoles: () => authService.getUserRoles(),
    getAccessToken: () => authService.getAccessToken(),
  };
}
