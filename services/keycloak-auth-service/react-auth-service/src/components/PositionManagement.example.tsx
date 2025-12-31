/**
 * PositionManagement Component Usage Example
 * 
 * This file demonstrates how to use the PositionManagement component
 * with role-based UI rendering for position management operations.
 * 
 * Validates Requirements: 10.1, 10.2, 10.3, 10.4
 */

import React from 'react';
import { PositionManagement } from './PositionManagement';
import { AuthService } from '../AuthService';

/**
 * Example 1: Basic Usage
 * 
 * Demonstrates how to use the PositionManagement component with
 * the useAuth hook to extract user roles and conditionally render UI.
 * 
 * Validates Requirement 10.1: Extract user roles from authentication context
 * Validates Requirement 10.2: Conditionally render buttons based on roles
 */
export function BasicPositionManagementExample() {
  const authService = new AuthService({
    keycloakUrl: 'http://localhost:8180',
    realm: 'risk-valuation',
    clientId: 'position-service',
    redirectUri: 'http://localhost:3000/callback',
  });

  const mockPositions = [
    { id: '1', name: 'Position 2024-01-15', date: '2024-01-15' },
    { id: '2', name: 'Position 2024-01-16', date: '2024-01-16' },
    { id: '3', name: 'Position 2024-01-17', date: '2024-01-17' },
  ];

  const handleUpload = async (file: File) => {
    console.log('Uploading file:', file.name);
    // Call API to upload position file
  };

  const handleEdit = async (positionId: string, data: any) => {
    console.log('Editing position:', positionId);
    // Call API to update position
  };

  const handleDelete = async (positionId: string) => {
    console.log('Deleting position:', positionId);
    // Call API to delete position
  };

  return (
    <PositionManagement
      authService={authService}
      onUpload={handleUpload}
      onEdit={handleEdit}
      onDelete={handleDelete}
      positions={mockPositions}
    />
  );
}

/**
 * Example 2: Role-Based Rendering
 * 
 * Demonstrates how the component automatically handles role-based
 * UI rendering based on the user's roles extracted from the OAuth2 token.
 * 
 * Validates Requirement 10.2: Conditionally render upload/edit/delete buttons
 * Validates Requirement 10.3: Show permission denied messages
 */
export function RoleBasedRenderingExample() {
  const authService = new AuthService({
    keycloakUrl: 'http://localhost:8180',
    realm: 'risk-valuation',
    clientId: 'position-service',
    redirectUri: 'http://localhost:3000/callback',
  });

  /**
   * For a user with 'viewer' role:
   * - Upload button: DISABLED (viewers cannot upload)
   * - Edit button: DISABLED (viewers cannot edit)
   * - Delete button: DISABLED (viewers cannot delete)
   * - Permission denied message shown for each action
   * 
   * For a user with 'analyst' role:
   * - Upload button: ENABLED (analysts can upload)
   * - Edit button: ENABLED (analysts can edit)
   * - Delete button: DISABLED (only admins can delete)
   * - Permission denied message shown for delete
   * 
   * For a user with 'admin' role:
   * - Upload button: ENABLED (admins can upload)
   * - Edit button: ENABLED (admins can edit)
   * - Delete button: ENABLED (admins can delete)
   * - No permission denied messages
   */

  return (
    <PositionManagement
      authService={authService}
      positions={[]}
    />
  );
}

/**
 * Example 3: Permission Summary
 * 
 * The component displays a permission summary showing what actions
 * the current user is allowed to perform based on their roles.
 * 
 * Validates Requirement 10.3: Show permission denied message
 * Validates Requirement 10.4: UI update on role change
 */
export function PermissionSummaryExample() {
  const authService = new AuthService({
    keycloakUrl: 'http://localhost:8180',
    realm: 'risk-valuation',
    clientId: 'position-service',
    redirectUri: 'http://localhost:3000/callback',
  });

  /**
   * The component displays:
   * 
   * Your Permissions
   * - Upload: ✓ Allowed (for analyst/admin)
   * - Edit: ✓ Allowed (for analyst/admin)
   * - Delete: ✗ Denied (only for admin)
   * 
   * Or for viewers:
   * 
   * Your Permissions
   * - Upload: ✗ Denied
   * - Edit: ✗ Denied
   * - Delete: ✗ Denied
   */

  return (
    <PositionManagement
      authService={authService}
      positions={[]}
    />
  );
}

/**
 * Example 4: Dynamic Role Updates
 * 
 * When a user's role changes (e.g., promoted from viewer to analyst),
 * the component automatically updates the UI without requiring a page reload.
 * 
 * Validates Requirement 10.4: UI update on role change
 */
export function DynamicRoleUpdateExample() {
  const authService = new AuthService({
    keycloakUrl: 'http://localhost:8180',
    realm: 'risk-valuation',
    clientId: 'position-service',
    redirectUri: 'http://localhost:3000/callback',
  });

  /**
   * Scenario:
   * 1. User logs in with 'viewer' role
   *    - Upload button: DISABLED
   *    - Edit button: DISABLED
   *    - Delete button: DISABLED
   * 
   * 2. Admin promotes user to 'analyst' role
   * 3. Token is refreshed with new roles
   * 4. Component automatically updates:
   *    - Upload button: ENABLED
   *    - Edit button: ENABLED
   *    - Delete button: DISABLED
   * 
   * No page reload required!
   */

  return (
    <PositionManagement
      authService={authService}
      positions={[]}
    />
  );
}

/**
 * Example 5: Error Handling
 * 
 * The component handles errors gracefully and displays appropriate
 * error messages to the user.
 * 
 * Validates Requirement 10.3: Show permission denied message
 */
export function ErrorHandlingExample() {
  const authService = new AuthService({
    keycloakUrl: 'http://localhost:8180',
    realm: 'risk-valuation',
    clientId: 'position-service',
    redirectUri: 'http://localhost:3000/callback',
  });

  const handleUpload = async (file: File) => {
    // Simulate upload error
    throw new Error('Upload failed: File too large');
  };

  /**
   * When an error occurs:
   * - Error message is displayed: "Upload failed: File too large"
   * - User can retry the operation
   * - Component remains functional
   */

  return (
    <PositionManagement
      authService={authService}
      onUpload={handleUpload}
      positions={[]}
    />
  );
}

/**
 * Integration with React Application
 * 
 * Here's how to integrate the PositionManagement component
 * into a larger React application:
 */
export function AppIntegration() {
  const authService = new AuthService({
    keycloakUrl: 'http://localhost:8180',
    realm: 'risk-valuation',
    clientId: 'position-service',
    redirectUri: 'http://localhost:3000/callback',
  });

  return (
    <div className="app">
      <header>
        <h1>Risk Valuation Platform</h1>
      </header>
      <main>
        <PositionManagement
          authService={authService}
          positions={[]}
        />
      </main>
    </div>
  );
}

/**
 * CSS Styling Example
 * 
 * Here's some basic CSS to style the PositionManagement component:
 */
export const positionManagementStyles = `
.position-management {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
  font-family: Arial, sans-serif;
}

.position-management h1 {
  color: #333;
  margin-bottom: 20px;
}

.user-info {
  background-color: #f5f5f5;
  padding: 10px;
  border-radius: 4px;
  margin-bottom: 20px;
}

.error-message {
  background-color: #fee;
  color: #c33;
  padding: 10px;
  border-radius: 4px;
  margin-bottom: 20px;
  border-left: 4px solid #c33;
}

.upload-section,
.positions-section,
.permissions-summary {
  margin-bottom: 30px;
}

.upload-section h2,
.positions-section h2,
.permissions-summary h3 {
  color: #333;
  margin-bottom: 15px;
}

.upload-form {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}

.upload-form input {
  flex: 1;
  padding: 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
}

.upload-form button,
.positions-table button {
  padding: 8px 16px;
  background-color: #007bff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.upload-form button:disabled,
.positions-table button:disabled {
  background-color: #ccc;
  cursor: not-allowed;
}

.positions-table {
  width: 100%;
  border-collapse: collapse;
  margin-bottom: 20px;
}

.positions-table th,
.positions-table td {
  padding: 12px;
  text-align: left;
  border-bottom: 1px solid #ddd;
}

.positions-table th {
  background-color: #f5f5f5;
  font-weight: bold;
}

.positions-table .actions {
  display: flex;
  gap: 10px;
}

.permission-denied-message {
  background-color: #fff3cd;
  color: #856404;
  padding: 15px;
  border-radius: 4px;
  border-left: 4px solid #ffc107;
  margin-bottom: 20px;
}

.permissions-summary ul {
  list-style: none;
  padding: 0;
}

.permissions-summary li {
  padding: 8px;
  margin-bottom: 8px;
  background-color: #f5f5f5;
  border-radius: 4px;
}
`;
