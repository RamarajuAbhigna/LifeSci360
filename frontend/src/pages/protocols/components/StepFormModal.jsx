// Modal form to create or edit a protocol step parameter.
import { useEffect, useState } from 'react';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import Modal from '../../../components/ui/Modal';
import StepFields from './StepFields';

const blankStep = () => ({
  stepNumber: 1,
  visitName: '',
  dayNumber: 0,
  description: '',
  testRequired: false,
  testName: '',
  sampleType: '',
  criteria: '',
});

export default function StepFormModal({ open, protocolId, step, onClose, onSaved }) {
  const [form, setForm] = useState(blankStep());
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const isEdit = !!step;

  useEffect(() => {
    if (!open) return;
    setForm(step ? { ...step } : blankStep());
    setError('');
  }, [open, step]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      if (isEdit) {
        await protocolService.updateStep(protocolId, step.stepId, form);
      } else {
        await protocolService.addStep(protocolId, form);
      }
      onSaved();
    } catch (err) {
      setError(extractErrorMessage(err, `Could not ${isEdit ? 'update' : 'add'} step.`));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={isEdit ? `Edit Step — ${step.stepId}` : 'Add Workflow Step'}
      size="lg"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" form="step-form" className="btn btn-primary rounded-2" disabled={submitting}>
            {submitting ? 'Saving…' : isEdit ? 'Save Changes' : 'Add Step'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="step-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}
        <StepFields value={form} onChange={setForm} idPrefix="step-modal" />
      </form>
    </Modal>
  );
}

