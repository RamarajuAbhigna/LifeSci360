// Modal dialog form to update visit scheduled date or record termination.
import { useEffect, useState } from 'react';
import { visitService } from '../../../services/visitService';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import { VISIT_STATUS_OPTIONS } from '../../../constants/visit';
import Modal from '../../../components/ui/Modal';

export default function UpdateVisitStatusModal({ open, visit, onClose, onUpdated }) {
  const [status, setStatus] = useState('');
  const [notes, setNotes] = useState('');
  const [rescheduleDate, setRescheduleDate] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const isFutureVisit = visit?.visitDate ? visit.visitDate > new Date().toISOString().slice(0, 10) : false;
  const [selectedProtocol, setSelectedProtocol] = useState(null);

  useEffect(() => {
    if (!open || !visit || !visit.protocolId) {
      setSelectedProtocol(null);
      return;
    }
    protocolService.getById(visit.protocolId)
      .then(setSelectedProtocol)
      .catch(err => console.error('Error fetching protocol in UpdateVisitStatusModal:', err));
  }, [open, visit]);

  useEffect(() => {
    if (!open || !visit) return;
    setStatus(visit.status || '');
    setNotes(visit.notes || '');
    setRescheduleDate('');
    setError('');
  }, [open, visit]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!status) {
      setError('Please select a status.');
      return;
    }

    if (status === 'RESCHEDULED' && !rescheduleDate) {
      setError('Please specify the new rescheduling date.');
      return;
    }

    if ((status === 'COMPLETED' || status === 'MISSED') && isFutureVisit) {
      setError(`Visit cannot be marked as ${status} before its scheduled date (${visit.visitDate}).`);
      return;
    }

    setSubmitting(true);
    try {
      const updated = await visitService.updateStatus(
        visit.visitId,
        status,
        notes.trim() || null,
        status === 'RESCHEDULED' ? rescheduleDate : null
      );
      onUpdated(updated);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not update visit status.'));
    } finally {
      setSubmitting(false);
    }
  };

  const todayStr = new Date().toISOString().split('T')[0];
  let minDate = todayStr;
  if (selectedProtocol?.startDate && selectedProtocol.startDate > minDate) {
    minDate = selectedProtocol.startDate;
  }

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Update Status: ${visit?.visitName || 'Visit'}`}
      size="md"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button
            type="submit"
            form="update-visit-status-form"
            className="btn btn-primary rounded-2"
            disabled={submitting}
          >
            {submitting ? 'Updating…' : 'Update Status'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="update-visit-status-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="mb-3">
          <label className="form-label small">Current Status</label>
          <div className="fw-semibold text-uppercase" style={{ color: 'var(--lc-primary)' }}>
            {visit?.status}
          </div>
        </div>

        <div className="mb-3">
          <label className="form-label small">New Status <span className="required-asterisk">*</span></label>
          <select
            className="form-select"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              if (e.target.value !== 'RESCHEDULED') {
                setRescheduleDate('');
              }
            }}
            required
          >
            <option value="" disabled>-- Select New Status --</option>
            {VISIT_STATUS_OPTIONS.map((s) => (
              <option key={s} value={s} disabled={isFutureVisit && (s === 'COMPLETED' || s === 'MISSED')}>
                {s.replaceAll('_', ' ')}
              </option>
            ))}
          </select>
          {isFutureVisit && (
            <div className="form-text">
              This visit is scheduled for {visit.visitDate}. Completed/Missed can only be set on or after that date.
            </div>
          )}
        </div>

        {status === 'RESCHEDULED' && (
          <div className="mb-3">
            <label className="form-label small">New Scheduled Date <span className="required-asterisk">*</span></label>
            <input
              type="date"
              className="form-control"
              value={rescheduleDate}
              onChange={(e) => setRescheduleDate(e.target.value)}
              min={minDate}
              max={selectedProtocol?.endDate || undefined}
              required
            />
          </div>
        )}

        <div className="mb-3">
          <label className="form-label small">Clinical Notes / Comments</label>
          <textarea
            className="form-control"
            rows="3"
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="Enter Visit Notes (Optional)"
          />
        </div>
      </form>
    </Modal>
  );
}

