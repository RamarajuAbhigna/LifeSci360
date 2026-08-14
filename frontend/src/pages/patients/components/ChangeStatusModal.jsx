// Modal dialog form to update patient status.
import { useEffect, useState } from 'react';
import { useAuth } from '../../../context/AuthContext';
import { patientService } from '../../../services/patientService';
import { extractErrorMessage } from '../../../utils/errors';
import { PATIENT_STATUS_OPTIONS } from '../../../constants/patient';
import Modal from '../../../components/ui/Modal';

// PatientService enforces a real transition matrix server-side
// (SCREENING -> ENROLLED/SCREEN_FAILED, ENROLLED -> ACTIVE, ACTIVE ->
// COMPLETED/WITHDRAWN); picking an invalid next status surfaces as a normal
// inline 400 error here. Investigators see every status at all times instead
// of only the next valid ones, per product requirement — the backend still
// rejects anything that isn't a legal transition.
export default function ChangeStatusModal({ open, patient, onClose, onUpdated }) {
  const { user } = useAuth();
  const isInvestigator = user?.roleName === 'ROLE_INVESTIGATOR';
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open || !patient) return;
    setStatus(patient.enrollmentStatus);
    setError('');
  }, [open, patient]);

  const currentStatus = patient?.enrollmentStatus;
  const isTerminal = ['SCREEN_FAILED', 'COMPLETED', 'WITHDRAWN'].includes(currentStatus);

  const getAllowedOptions = (current) => {
    switch (current) {
      case 'SCREENING':
        return ['SCREENING', 'ENROLLED', 'SCREEN_FAILED'];
      case 'ENROLLED':
        return ['ENROLLED', 'ACTIVE'];
      case 'ACTIVE':
        return ['ACTIVE', 'COMPLETED', 'WITHDRAWN'];
      case 'SCREEN_FAILED':
        return ['SCREEN_FAILED'];
      case 'COMPLETED':
        return ['COMPLETED'];
      case 'WITHDRAWN':
        return ['WITHDRAWN'];
      default:
        return PATIENT_STATUS_OPTIONS;
    }
  };

  const allowedOptions = isInvestigator ? PATIENT_STATUS_OPTIONS : getAllowedOptions(currentStatus);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (isTerminal) {
      setError('Patient is in a terminal state. No further status changes allowed.');
      return;
    }

    setSubmitting(true);
    try {
      const updated = await patientService.updateStatus(patient.patientId, status);
      onUpdated(updated);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not update enrollment status.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Change Enrollment Status"
      size="sm"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button
            type="submit"
            form="change-status-form"
            className="btn btn-primary rounded-2"
            disabled={submitting || status === currentStatus || isTerminal}
          >
            {submitting ? 'Updating…' : 'Update Status'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="change-status-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}
        {isTerminal && (
          <div className="alert alert-warning rounded-2 py-2 small" role="alert">
            This patient is in a terminal status ({currentStatus}). No further transitions are allowed.
          </div>
        )}
        <label className="form-label small">New Status</label>
        <select
          className="form-select"
          value={status}
          onChange={(e) => setStatus(e.target.value)}
          disabled={isTerminal}
        >
          {allowedOptions.map((s) => (
            <option key={s} value={s}>
              {s.replaceAll('_', ' ')}
            </option>
          ))}
        </select>
      </form>
    </Modal>
  );
}

