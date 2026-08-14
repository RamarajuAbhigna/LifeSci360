// Tab component displaying list of protocol workflow steps.
import { useState } from 'react';
import { toast } from 'react-toastify';
import { FiPlus, FiTrash2 } from 'react-icons/fi';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import { useAuth } from '../../../context/AuthContext';
import Modal from '../../../components/ui/Modal';
import StepFormModal from './StepFormModal';

export default function StepsTab({ protocol, onRefresh }) {
  const { user } = useAuth();
  const [formState, setFormState] = useState(null); // { step: null } = add, { step } = edit
  const [deletingStep, setDeletingStep] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState('');

  // Flexible check matching username OR full name
  const isCreator =
    user?.username === protocol.createdBy ||
    `${user?.firstName || ''} ${user?.lastName || ''}`.trim().toLowerCase() === (protocol.createdBy || '').toLowerCase() ||
    user?.name?.toLowerCase() === (protocol.createdBy || '').toLowerCase();

  const canModify = user?.roleName === 'ROLE_RESEARCH_SCIENTIST' && isCreator;
  const steps = [...(protocol.steps || [])].sort((a, b) => a.stepNumber - b.stepNumber);

  const handleSaved = () => {
    setFormState(null);
    toast.success('Step saved successfully.');
    onRefresh();
  };

  const handleDelete = async () => {
    setDeleteError('');
    setDeleting(true);
    try {
      await protocolService.deleteStep(protocol.protocolId, deletingStep.stepId);
      setDeletingStep(null);
      toast.success('Step deleted successfully.');
      onRefresh();
    } catch (err) {
      setDeleteError(extractErrorMessage(err, 'Could not delete this step.'));
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h2 className="h6 mb-0">Workflow Steps</h2>
        {canModify && (
          <button
            type="button"
            className="btn btn-primary btn-sm rounded-2 d-flex align-items-center gap-1"
            onClick={() => setFormState({ step: null })}
          >
            <FiPlus size={14} /> Add Step
          </button>
        )}
      </div>

      <div className="glass-surface p-0">
        <div className="table-responsive">
          <table className="divider-table mb-0">
            <thead>
              <tr>
                <th>#</th>
                <th>Visit Name</th>
                <th>Day</th>
                <th>Lab Test</th>
                <th>Sample Type</th>
                <th>Criteria</th>
                {canModify && <th className="text-end">Actions</th>}
              </tr>
            </thead>
            <tbody>
              {steps.map((step) => (
                <tr key={step.stepId}>
                  <td>{step.stepNumber}</td>
                  <td>{step.visitName}</td>
                  <td>{step.dayNumber}</td>
                  <td>{step.testRequired ? step.testName || 'Required' : '—'}</td>
                  <td>{step.sampleType || '—'}</td>
                  <td style={{ maxWidth: 260 }} className="text-truncate">
                    {step.criteria || '—'}
                  </td>
                  {canModify && (
                    <td>
                      <div className="d-flex justify-content-end gap-1">
                        <button
                          type="button"
                          className="btn btn-sm rounded-2 d-flex align-items-center gap-1"
                          style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
                          title="Edit step"
                          onClick={() => setFormState({ step })}
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm rounded-2"
                          style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-danger)' }}
                          title="Delete step"
                          onClick={() => setDeletingStep(step)}
                        >
                          <FiTrash2 size={14} />
                        </button>
                      </div>
                    </td>
                  )}
                </tr>
              ))}
              {!steps.length && (
                <tr>
                  <td colSpan={canModify ? 7 : 6} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                    No workflow steps defined yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <StepFormModal
        open={!!formState}
        protocolId={protocol.protocolId}
        step={formState?.step}
        onClose={() => setFormState(null)}
        onSaved={handleSaved}
      />

      <Modal
        open={!!deletingStep}
        onClose={() => setDeletingStep(null)}
        title="Delete Step"
        size="sm"
        footer={
          <>
            <button type="button" className="btn btn-outline-secondary rounded-2" onClick={() => setDeletingStep(null)}>
              Cancel
            </button>
            <button type="button" className="btn btn-danger rounded-2" onClick={handleDelete} disabled={deleting}>
              {deleting ? 'Deleting…' : 'Delete Step'}
            </button>
          </>
        }
      >
        {deleteError && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {deleteError}
          </div>
        )}
        <p className="mb-0">
          Delete step <span className="text-mono">{deletingStep?.stepId}</span> ({deletingStep?.visitName})?
        </p>
      </Modal>
    </div>
  );
}