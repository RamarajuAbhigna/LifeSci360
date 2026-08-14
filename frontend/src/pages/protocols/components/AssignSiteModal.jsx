// Modal form to allocate a clinical site and investigator to a protocol.
import { useEffect, useState } from 'react';
import { siteService } from '../../../services/siteService';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import Modal from '../../../components/ui/Modal';

export default function AssignSiteModal({ open, protocol, onClose, onAssigned }) {
  const [allocations, setAllocations] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    setError('');
    setLoading(true);
    const assignedIds = new Set((protocol.sites || []).map((s) => s.allocationId));
    siteService
      .getAllocations({ status: 'ACTIVE' })
      .then((data) => {
        const available = data.filter((a) => !assignedIds.has(a.allocationId));
        setAllocations(available);
        setSelectedId(available[0]?.allocationId || '');
      })
      .catch((err) => setError(extractErrorMessage(err, 'Could not load available sites.')))
      .finally(() => setLoading(false));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!selectedId) return;
    setError('');
    setSubmitting(true);
    try {
      const updated = await protocolService.assignSite(protocol.protocolId, selectedId);
      onAssigned(updated);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not assign site to protocol.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Assign Site to Protocol"
      size="sm"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button
            type="submit"
            form="assign-site-form"
            className="btn btn-primary rounded-2"
            disabled={submitting || !selectedId}
          >
            {submitting ? 'Assigning…' : 'Assign Site'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="assign-site-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        {loading ? (
          <div className="d-flex justify-content-center py-3">
            <div className="spinner-border spinner-border-sm text-primary" role="status" />
          </div>
        ) : allocations.length ? (
          <div>
            <label className="form-label small">Available Site Allocations</label>
            <select className="form-select" value={selectedId} onChange={(e) => setSelectedId(e.target.value)}>
              {allocations.map((a) => (
                <option key={a.allocationId} value={a.allocationId}>
                  {a.siteName} ({a.siteId}) — {a.investigatorName}
                </option>
              ))}
            </select>
          </div>
        ) : (
          <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
            No active, unassigned site allocations available. Register a site and assign an
            investigator via the Users module first.
          </p>
        )}
      </form>
    </Modal>
  );
}

