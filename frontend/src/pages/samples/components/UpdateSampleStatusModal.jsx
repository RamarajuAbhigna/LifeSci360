// Modal dialog form for updating a sample status.
import { useEffect, useState } from 'react';
import { sampleService } from '../../../services/sampleService';
import { extractErrorMessage } from '../../../utils/errors';
import { SAMPLE_STATUS_OPTIONS } from '../../../constants/sample';
import Modal from '../../../components/ui/Modal';

export default function UpdateSampleStatusModal({ open, sample, onClose, onUpdated }) {
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open || !sample) return;
    setStatus(sample.status || '');
    setError('');
  }, [open, sample]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!status) {
      setError('Please select a status.');
      return;
    }

    setSubmitting(true);
    try {
      const updated = await sampleService.updateStatus(sample.sampleId, status);
      onUpdated(updated);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not update sample status.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Update Status: ${sample?.sampleId}`}
      size="sm"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button
            type="submit"
            form="update-sample-status-form"
            className="btn btn-primary rounded-2"
            disabled={submitting}
          >
            {submitting ? 'Updating…' : 'Update Status'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="update-sample-status-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="mb-3">
          <label className="form-label small">Current Status</label>
          <div className="fw-semibold text-uppercase" style={{ color: 'var(--lc-primary)' }}>
            {sample?.status}
          </div>
        </div>

        <div className="mb-3">
          <label className="form-label small">New Status <span className="required-asterisk">*</span></label>
          <select
            className="form-select"
            value={status}
            onChange={(e) => setStatus(e.target.value)}
            required
          >
            <option value="" disabled>-- Select New Status --</option>
            {SAMPLE_STATUS_OPTIONS.map((s) => (
              <option key={s} value={s}>
                {s.replaceAll('_', ' ')}
              </option>
            ))}
          </select>
        </div>
      </form>
    </Modal>
  );
}

