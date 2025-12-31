import { useAuth } from './useAuth';
import { AuthService } from '../AuthService';

/**
 * useRole hook provides role checking utilities
 * Validates Requirements: 16.2, 16.3, 16.4
 */
export function useRole(authService: AuthService) {
  const { user } = useAuth(authService);

  /**
   * Check if user has a specific role
   * Validates Requirement 16.2: Utility to check user role
   */
  const hasRole = (role: string): boolean => {
    if (!user) {
      return false;
    }
    return user.roles.includes(role);
  };

  /**
   * Check if user has any of the specified roles
   */
  const hasAnyRole = (...roles: string[]): boolean => {
    if (!user) {
      return false;
    }
    return roles.some((role) => user.roles.includes(role));
  };

  /**
   * Check if user has all of the specified roles
   */
  const hasAllRoles = (...roles: string[]): boolean => {
    if (!user) {
      return false;
    }
    return roles.every((role) => user.roles.includes(role));
  };

  /**
   * Check if user is admin
   */
  const isAdmin = (): boolean => {
    return hasRole('admin');
  };

  /**
   * Check if user is analyst
   */
  const isAnalyst = (): boolean => {
    return hasRole('analyst');
  };

  /**
   * Check if user is viewer
   */
  const isViewer = (): boolean => {
    return hasRole('viewer');
  };

  /**
   * Check if user can execute model
   * Validates Requirement 16.2: Utility for specific permissions
   */
  const canExecuteModel = (): boolean => {
    return hasAnyRole('admin', 'analyst');
  };

  /**
   * Check if user can manage users
   * Validates Requirement 16.2: Utility for specific permissions
   */
  const canManageUsers = (): boolean => {
    return hasRole('admin');
  };

  return {
    hasRole,
    hasAnyRole,
    hasAllRoles,
    isAdmin,
    isAnalyst,
    isViewer,
    canExecuteModel,
    canManageUsers,
  };
}
