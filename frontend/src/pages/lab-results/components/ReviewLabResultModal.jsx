// Modal dialog form for CTM or Research Scientist to review and approve lab results.
import { useEffect, useState } from 'react';
import { labResultService } from '../../../services/labResultService';
import { extractErrorMessage } from '../../../utils/errors';
import { LAB_RESULT_SEVERITY_OPTIONS, LAB_RESULT_STATUS_TONE } from '../../../constants/labResult';
import Modal from '../../../components/ui/Modal';
import StatusBadge from '../../../components/ui/StatusBadge';

export default function ReviewLabResultModal({ open, result, onClose, onReviewed }) {
  const [remarks, setRemarks] = useState('');
  const [severity, setSeverity] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open || !result) return;
    setRemarks(result.remarks || '');
    setSeverity(result.severity || '');
    setError('');
  }, [open, result]);

  const handleReview = async (status) => {
    setError('');

    if (!remarks.trim()) {
      setError('Comments / Clinical remarks are required for review.');
      return;
    }

    setSubmitting(true);
    try {
      const updated = await labResultService.review(result.resultId, {
        status,
        remarks: remarks.trim(),
        severity: severity || undefined
      });
      onReviewed(updated);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to submit lab result review.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Review Lab Result: ${result?.resultId}`}
      size="md"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button
            type="button"
            className="btn btn-danger rounded-2"
            onClick={() => handleReview('REJECTED')}
            disabled={submitting}
          >
            {submitting ? 'Submitting…' : 'Reject'}
          </button>
          <button
            type="button"
            className="btn btn-success rounded-2"
            onClick={() => handleReview('APPROVED')}
            disabled={submitting}
          >
            {submitting ? 'Submitting…' : 'Approve'}
          </button>
        </>
      }
    >
      <div className="mb-3">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="row g-3 mb-4">
          <div className="col-md-6">
            <label className="text-muted small d-block">Sample ID</label>
            <span className="text-mono fw-semibold">{result?.sampleId}</span>
          </div>
          <div className="col-md-6">
            <label className="text-muted small d-block">Test Type</label>
            <span className="fw-semibold" style={{ color: 'var(--lc-primary)' }}>
              {result?.testType?.replaceAll('_', ' ')}
            </span>
          </div>
          <div className="col-md-6">
            <label className="text-muted small d-block">Measured Value</label>
            <span className="fw-bold">{result?.resultValue}</span>
          </div>
          <div className="col-md-6">
            <label className="text-muted small d-block">Test Date</label>
            <span>{result?.resultDate ? new Date(result.resultDate).toLocaleString() : '—'}</span>
          </div>
          <div className="col-md-6">
            <label className="text-muted small d-block">Current Workflow Status</label>
            {result && <StatusBadge status={result.status} tone={LAB_RESULT_STATUS_TONE[result.status]} />}
          </div>
          <div className="col-md-6">
            <label className="text-muted small d-block">Original Severity</label>
            <span className="badge bg-secondary">{result?.severity}</span>
          </div>
        </div>

        <div className="mb-3">
          <label className="form-label small">Update Severity (Optional)</label>
          <select
            className="form-select"
            value={severity}
            onChange={(e) => setSeverity(e.target.value)}
          >
            {LAB_RESULT_SEVERITY_OPTIONS.map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        </div>

        <div className="mb-3">
          <label className="form-label small">Clinical Remarks / Reviewer Comments (Mandatory)</label>
          <textarea
            className="form-control"
            rows={3}
            value={remarks}
            onChange={(e) => setRemarks(e.target.value)}
            placeholder="Provide detail on why the result is approved or rejected..."
            required
          />
        </div>
      </div>
    </Modal>
  );
}

