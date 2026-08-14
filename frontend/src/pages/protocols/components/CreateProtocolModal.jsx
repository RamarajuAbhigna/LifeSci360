// Modal form to create a new clinical protocol draft.
import { useEffect, useState } from 'react';
import { FiPlus, FiTrash2 } from 'react-icons/fi';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import { PHASE_OPTIONS } from '../../../constants/protocol';
import Modal from '../../../components/ui/Modal';
import StepFields from './StepFields';

const EMPTY_FORM = {
  title: '',
  phase: '',
  studyCode: '',
  startDate: '',
  endDate: '',
  objective: '',
  inclusionCriteria: '',
  exclusionCriteria: '',
};

const blankStep = (stepNumber) => ({
  stepNumber,
  visitName: '',
  dayNumber: 0,
  description: '',
  testRequired: false,
  testName: '',
  sampleType: '',
  criteria: '',
});

export default function CreateProtocolModal({ open, onClose, onCreated }) {
  const [form, setForm] = useState(EMPTY_FORM);
  const [steps, setSteps] = useState([blankStep(1)]);
  const [error, setError] = useState('');
  const [duplicateWarning, setDuplicateWarning] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const todayStr = new Date().toISOString().split('T')[0];
  const minEndDate = form.startDate 
    ? new Date(new Date(form.startDate).getTime() + 86400000).toISOString().split('T')[0] 
    : todayStr;

  useEffect(() => {
    if (!open) return;
    setForm(EMPTY_FORM);
    setSteps([blankStep(1)]);
    setError('');
    setDuplicateWarning('');
  }, [open]);

  const handleChange = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));

  const addStep = () => setSteps((prev) => [...prev, blankStep(prev.length + 1)]);
  const removeStep = (index) => setSteps((prev) => prev.filter((_, i) => i !== index));
  const updateStep = (index, next) => setSteps((prev) => prev.map((s, i) => (i === index ? next : s)));

  const submit = async (ignoreDuplicateWarning) => {
    setError('');
    setDuplicateWarning('');
    if (!steps || steps.length === 0) {
      setError('At least one protocol step is required.');
      return;
    }
    setSubmitting(true);
    try {
      const payload = {
        ...form,
        startDate: form.startDate || null,
        endDate: form.endDate || null,
        steps,
      };
      const created = await protocolService.create(payload, ignoreDuplicateWarning);
      onCreated(created);
    } catch (err) {
      const data = err?.response?.data;
      if (data?.errors?.duplicate) {
        setDuplicateWarning(data.errors.duplicate);
      } else {
        setError(extractErrorMessage(err, 'Could not create protocol.'));
      }
    } finally {
      setSubmitting(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    submit(false);
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Create New Protocol"
      size="lg"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" form="create-protocol-form" className="btn btn-primary rounded-2" disabled={submitting}>
            {submitting ? 'Creating…' : 'Create Protocol'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="create-protocol-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        {duplicateWarning && (
          <div className="alert alert-warning rounded-2 py-2 small d-flex flex-column gap-2" role="alert">
            <span>{duplicateWarning}</span>
            <button
              type="button"
              className="btn btn-sm btn-outline-dark align-self-start"
              onClick={() => submit(true)}
              disabled={submitting}
            >
              Create anyway
            </button>
          </div>
        )}

        <div className="row g-3 mb-3">
          <div className="col-md-8">
            <label className="form-label small">Title <span className="required-asterisk">*</span></label>
            <input className="form-control" value={form.title} onChange={handleChange('title')} placeholder="Enter Protocol Title" required maxLength={200} />
          </div>
          <div className="col-md-4">
            <label className="form-label small">Phase <span className="required-asterisk">*</span></label>
            <select className="form-select" value={form.phase} onChange={handleChange('phase')} required>
              <option value="" disabled>
                Select…
              </option>
              {PHASE_OPTIONS.map((p) => (
                <option key={p.value} value={p.value}>
                  {p.label}
                </option>
              ))}
            </select>
          </div>

          <div className="col-md-4">
            <label className="form-label small">Study Code <span className="required-asterisk">*</span></label>
            <input
              className="form-control"
              value={form.studyCode}
              onChange={handleChange('studyCode')}
              placeholder="Enter Study Code"
              maxLength={50}
              required
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small">Start Date</label>
            <input type="date" className="form-control" value={form.startDate} onChange={handleChange('startDate')} min={todayStr} />
          </div>
          <div className="col-md-4">
            <label className="form-label small">End Date</label>
            <input type="date" className="form-control" value={form.endDate} onChange={handleChange('endDate')} min={minEndDate} />
          </div>

          <div className="col-12">
            <label className="form-label small">Objective <span className="required-asterisk">*</span></label>
            <textarea
              className="form-control"
              rows={2}
              value={form.objective}
              onChange={handleChange('objective')}
              placeholder="To evaluate the safety and efficacy of…"
              maxLength={2000}
              required
            />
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

        <hr style={{ borderColor: 'var(--lc-border)' }} />

        <div className="d-flex align-items-center justify-content-between mb-2">
          <h3 className="h6 mb-0">Workflow Steps</h3>
          <button type="button" className="btn btn-sm btn-outline-secondary rounded-2 d-flex align-items-center gap-1" onClick={addStep}>
            <FiPlus size={14} /> Add Step
          </button>
        </div>

        {steps.map((step, index) => (
          <div key={index} className="glass-surface-alt p-3 mb-3">
            <div className="d-flex justify-content-between align-items-center mb-2">
              <span className="small fw-semibold" style={{ color: 'var(--lc-text-muted)' }}>
                Step {index + 1}
              </span>
              {steps.length > 1 && (
                <button
                  type="button"
                  className="btn btn-sm rounded-2"
                  style={{ color: 'var(--lc-danger)' }}
                  onClick={() => removeStep(index)}
                >
                  <FiTrash2 size={14} />
                </button>
              )}
            </div>
            <StepFields value={step} onChange={(next) => updateStep(index, next)} idPrefix={`create-step-${index}`} />
          </div>
        ))}
      </form>
    </Modal>
  );
}

