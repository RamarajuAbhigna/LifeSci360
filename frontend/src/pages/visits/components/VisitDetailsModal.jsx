// Modal dialog showing scheduled visit details.
import { useEffect, useState } from 'react';
import { visitService } from '../../../services/visitService';
import { extractErrorMessage } from '../../../utils/errors';
import { VISIT_STATUS_TONE } from '../../../constants/visit';
import StatusBadge from '../../../components/ui/StatusBadge';
import Modal from '../../../components/ui/Modal';

export default function VisitDetailsModal({ open, visitId, onClose }) {
  const [visit, setVisit] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!open || !visitId) return;
    setLoading(true);
    setError('');
    setVisit(null);
    visitService
      .getById(visitId)
      .then(setVisit)
      .catch((err) => setError(extractErrorMessage(err, 'Failed to load visit details.')))
      .finally(() => setLoading(false));
  }, [open, visitId]);

  return (
    <Modal open={open} onClose={onClose} title="Visit Details" size="md">
      {loading && (
        <div className="d-flex justify-content-center py-4">
          <div className="spinner-border text-primary" role="status">
            <span className="visually-hidden">Loading…</span>
          </div>
        </div>
      )}
      {error && (
        <div className="alert alert-danger rounded-2 py-2 small" role="alert">
          {error}
        </div>
      )}
      {visit && !loading && (
        <dl className="row mb-0 small">
          <dt className="col-5">Visit ID</dt>
          <dd className="col-7 text-mono">{visit.visitId}</dd>

          <dt className="col-5">Patient ID</dt>
          <dd className="col-7 text-mono">{visit.patientId || <span className="text-muted fst-italic">Deleted Patient</span>}</dd>

          <dt className="col-5">Protocol ID</dt>
          <dd className="col-7 text-mono">{visit.protocolId || '—'}</dd>

          <dt className="col-5">Visit Name</dt>
          <dd className="col-7">{visit.visitName}</dd>

          <dt className="col-5">Scheduled Date</dt>
          <dd className="col-7">{visit.visitDate}</dd>

          <dt className="col-5">Status</dt>
          <dd className="col-7">
            <StatusBadge status={visit.status} tone={VISIT_STATUS_TONE[visit.status]} />
          </dd>

          <dt className="col-5">Notes</dt>
          <dd className="col-7">{visit.notes || <span style={{ color: 'var(--lc-text-muted)' }}>&mdash;</span>}</dd>
        </dl>
      )}
    </Modal>
  );
}

