// Modal dialog to confirm site removal.
import { useState } from 'react';
import { siteService } from '../../../services/siteService';
import { extractErrorMessage } from '../../../utils/errors';
import Modal from '../../../components/ui/Modal';

export default function DeleteSiteConfirmModal({ site, onClose, onDeleted }) {
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleConfirm = async () => {
    setError('');
    setSubmitting(true);
    try {
      await siteService.remove(site.siteId);
      onDeleted(site.siteId);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not delete this site.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={!!site}
      onClose={onClose}
      title="Delete Site"
      size="sm"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="button" className="btn btn-danger rounded-2" onClick={handleConfirm} disabled={submitting}>
            {submitting ? 'Deleting…' : 'Delete Site'}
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
        Are you sure you want to delete <span className="text-mono">{site?.siteId}</span> (
        {site?.name})? This permanently removes the site and its investigator allocations.
      </p>
    </Modal>
  );
}

