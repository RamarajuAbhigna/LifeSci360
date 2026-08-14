// Modal dialog to confirm user deletion.
import { useState } from 'react';
import { userService } from '../../../services/userService';
import { extractErrorMessage } from '../../../utils/errors';
import Modal from '../../../components/ui/Modal';

export default function DeleteUserConfirmModal({ user, onClose, onDeleted }) {
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleConfirm = async () => {
    setError('');
    setSubmitting(true);
    try {
      await userService.remove(user.id);
      onDeleted(user.id);
    } catch (err) {
      // Backend returns 400 when the user is actively referenced by
      // protocols/patients/samples — surface that reason instead of retrying.
      setError(extractErrorMessage(err, 'Could not delete this user.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={!!user}
      onClose={onClose}
      title="Delete User"
      size="sm"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="button" className="btn btn-danger rounded-2" onClick={handleConfirm} disabled={submitting}>
            {submitting ? 'Deleting…' : 'Delete User'}
          </button>
        </>
      }
    >
      {error && (
        <div className="alert alert-danger rounded-2 py-2 small" role="alert">
          {error}
        </div>
      )}
      <p className="mb-0">
        Are you sure you want to delete <span className="text-mono">{user?.id}</span> (
        {user?.firstName} {user?.lastName})? This cannot be undone.
      </p>
    </Modal>
  );
}

