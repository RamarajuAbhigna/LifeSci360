// Modal form to edit protocol header parameters.
import { useEffect, useState } from 'react';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import { PHASE_OPTIONS } from '../../../constants/protocol';
import Modal from '../../../components/ui/Modal';

// Editable fields only (title/phase/dates/objective/criteria/studyCode).
// Status is immutable here (dedicated transition endpoint) and steps are
// intentionally omitted from the payload — the backend only replaces steps
// when the `steps` key is present, so leaving it out preserves them exactly
// as managed on the Steps tab.
export default function EditProtocolModal({ open, protocol, onClose, onUpdated }) {
  const [form, setForm] = useState(null);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open || !protocol) return;
    setForm({
      title: protocol.title || '',
      phase: protocol.phase || '',
      studyCode: protocol.studyCode || '',
      startDate: protocol.startDate || '',
      endDate: protocol.endDate || '',
      objective: protocol.objective || '',
      inclusionCriteria: protocol.inclusionCriteria || '',
      exclusionCriteria: protocol.exclusionCriteria || '',
    });
    setError('');
  }, [open, protocol]);

  const handleChange = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const payload = { ...form, startDate: form.startDate || null, endDate: form.endDate || null };
      const updated = await protocolService.update(protocol.protocolId, payload);
      onUpdated(updated);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not update protocol.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (!form) return null;

  const todayStr = new Date().toISOString().split('T')[0];
  const minStartDate = form.startDate && form.startDate < todayStr ? form.startDate : todayStr;
  const minEndDate = form.startDate 
    ? new Date(new Date(form.startDate).getTime() + 86400000).toISOString().split('T')[0] 
    : todayStr;

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Edit Protocol — ${protocol.protocolId}`}
      size="lg"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" form="edit-protocol-form" className="btn btn-primary rounded-2" disabled={submitting}>
            {submitting ? 'Saving…' : 'Save Changes'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="edit-protocol-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="row g-3">
          <div className="col-md-8">
            <label className="form-label small">Title <span className="required-asterisk">*</span></label>
            <input className="form-control" value={form.title} onChange={handleChange('title')} placeholder="Enter Protocol Title" required maxLength={200} />
          </div>
          <div className="col-md-4">
            <label className="form-label small">Phase <span className="required-asterisk">*</span></label>
            <select className="form-select" value={form.phase} onChange={handleChange('phase')} required>
              {PHASE_OPTIONS.map((p) => (
                <option key={p.value} value={p.value}>
                  {p.label}
                </option>
              ))}
            </select>
          </div>

          <div className="col-md-4">
            <label className="form-label small">Study Code <span className="required-asterisk">*</span></label>
            <input className="form-control" value={form.studyCode} onChange={handleChange('studyCode')} placeholder="Enter Study Code" required maxLength={50} />
          </div>
          <div className="col-md-4">
            <label className="form-label small">Start Date</label>
            <input type="date" className="form-control" value={form.startDate} onChange={handleChange('startDate')} min={minStartDate} />
          </div>
          <div className="col-md-4">
            <label className="form-label small">End Date</label>
            <input type="date" className="form-control" value={form.endDate} onChange={handleChange('endDate')} min={minEndDate} />
          </div>

          <div className="col-12">
            <label className="form-label small">Objective <span className="required-asterisk">*</span></label>
            <textarea className="form-control" rows={2} value={form.objective} onChange={handleChange('objective')} placeholder="To evaluate the safety and efficacy of…" required maxLength={2000} />
          </div>
          <div className="col-md-6">
            <label className="form-label small">Inclusion Criteria <span className="required-asterisk">*</span></label>
            <textarea
              className="form-control"
              rows={2}
              value={form.inclusionCriteria}
              onChange={handleChange('inclusionCriteria')}
              placeholder="Adults aged 18-65 with confirmed diagnosis of…"
              maxLength={2000}
              required
            />
          </div>
          <div className="col-md-6">
            <label className="form-label small">Exclusion Criteria <span className="required-asterisk">*</span></label>
            <textarea
              className="form-control"
              rows={2}
              value={form.exclusionCriteria}
              onChange={handleChange('exclusionCriteria')}
              placeholder="Pregnant or nursing patients, prior participation in…"
              maxLength={2000}
              required
            />
          </div>
        </div>
      </form>
    </Modal>
  );
}

