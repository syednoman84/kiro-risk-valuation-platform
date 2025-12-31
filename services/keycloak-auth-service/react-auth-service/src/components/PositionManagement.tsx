import React, { useState } from 'react';
import { useAuth } from '../hooks/useAuth';
import { useRole } from '../hooks/useRole';
import { AuthService } from '../AuthService';

/**
 * PositionManagement Component
 * Provides role-based UI rendering for position management operations
 * Validates Requirements: 10.1, 10.2, 10.3, 10.4
 */
interface PositionManagementProps {
  authService: AuthService;
  onUpload?: (file: File) => Promise<void>;
  onEdit?: (positionId: string, data: any) => Promise<void>;
  onDelete?: (positionId: string) => Promise<void>;
  positions?: Array<{ id: string; name: string; date: string }>;
}

export function PositionManagement({
  authService,
  onUpload,
  onEdit,
  onDelete,
  positions = [],
}: PositionManagementProps) {
  const auth = useAuth(authService);
  const role = useRole(authService);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [selectedPosition, setSelectedPosition] = useState<string | null>(null);

  /**
   * Validates Requirement 10.1: Extract user roles from authentication context
   */
  const userRoles = auth.user?.roles || [];

  /**
   * Validates Requirement 10.2: Conditionally render upload button based on analyst/admin role
   */
  const canUpload = role.hasAnyRole('analyst', 'admin');

  /**
   * Validates Requirement 10.2: Conditionally render edit button based on analyst/admin role
   */
  const canEdit = role.hasAnyRole('analyst', 'admin');

  /**
   * Validates Requirement 10.2: Conditionally render delete button based on admin role
   */
  const canDelete = role.isAdmin();

  /**
   * Handle file upload
   * Validates Requirement 10.2: Upload button functionality
   */
  const handleUpload = async () => {
    if (!selectedFile) {
      setError('Please select a file');
      return;
    }

    if (!canUpload) {
      setError('You do not have permission to upload positions');
      return;
    }

    try {
      setError(null);
      if (onUpload) {
        await onUpload(selectedFile);
      }
      setSelectedFile(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Upload failed');
    }
  };

  /**
   * Handle position edit
   * Validates Requirement 10.2: Edit button functionality
   */
  const handleEdit = async (positionId: string) => {
    if (!canEdit) {
      setError('You do not have permission to edit positions');
      return;
    }

    try {
      setError(null);
      if (onEdit) {
        await onEdit(positionId, {});
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Edit failed');
    }
  };

  /**
   * Handle position delete
   * Validates Requirement 10.2: Delete button functionality
   */
  const handleDelete = async (positionId: string) => {
    if (!canDelete) {
      setError('You do not have permission to delete positions');
      return;
    }

    try {
      setError(null);
      if (onDelete) {
        await onDelete(positionId);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Delete failed');
    }
  };

  /**
   * Validates Requirement 10.3: Show permission denied message for unauthorized actions
   */
  const renderPermissionDenied = (action: string) => (
    <div className="permission-denied-message" role="alert">
      <p>You do not have permission to {action} positions.</p>
      <p>Required role: {action === 'delete' ? 'Admin' : 'Analyst or Admin'}</p>
    </div>
  );

  return (
    <div className="position-management">
      <h1>Position Management</h1>

      {/* Display user roles - Validates Requirement 10.1 */}
      <div className="user-info">
        <p>
          <strong>Your Roles:</strong> {userRoles.length > 0 ? userRoles.join(', ') : 'No roles assigned'}
        </p>
      </div>

      {/* Error message display - Validates Requirement 10.3 */}
      {error && (
        <div className="error-message" role="alert">
          {error}
        </div>
      )}

      {/* Upload Section - Validates Requirement 10.2 */}
      <section className="upload-section">
        <h2>Upload Position File</h2>
        {canUpload ? (
          <div className="upload-form">
            <input
              type="file"
              accept=".zip"
              onChange={(e) => setSelectedFile(e.target.files?.[0] || null)}
              disabled={!canUpload}
            />
            <button onClick={handleUpload} disabled={!selectedFile || !canUpload}>
              Upload
            </button>
          </div>
        ) : (
          renderPermissionDenied('upload')
        )}
      </section>

      {/* Positions List - Validates Requirement 10.2, 10.3 */}
      <section className="positions-section">
        <h2>Positions</h2>
        {positions.length === 0 ? (
          <p>No positions available</p>
        ) : (
          <table className="positions-table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Date</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {positions.map((position) => (
                <tr key={position.id}>
                  <td>{position.name}</td>
                  <td>{position.date}</td>
                  <td className="actions">
                    {/* Edit Button - Validates Requirement 10.2, 10.3 */}
                    <button
                      onClick={() => handleEdit(position.id)}
                      disabled={!canEdit}
                      title={canEdit ? 'Edit position' : 'You do not have permission to edit'}
                    >
                      Edit
                    </button>

                    {/* Delete Button - Validates Requirement 10.2, 10.3 */}
                    <button
                      onClick={() => handleDelete(position.id)}
                      disabled={!canDelete}
                      title={canDelete ? 'Delete position' : 'Only admins can delete positions'}
                    >
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      {/* Permission Summary - Validates Requirement 10.3 */}
      <section className="permissions-summary">
        <h3>Your Permissions</h3>
        <ul>
          <li>
            <strong>Upload:</strong> {canUpload ? '✓ Allowed' : '✗ Denied'}
          </li>
          <li>
            <strong>Edit:</strong> {canEdit ? '✓ Allowed' : '✗ Denied'}
          </li>
          <li>
            <strong>Delete:</strong> {canDelete ? '✓ Allowed' : '✗ Denied'}
          </li>
        </ul>
      </section>
    </div>
  );
}
