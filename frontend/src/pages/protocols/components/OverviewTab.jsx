// Tab component inside protocol details showing protocol metadata summaries.

import { useState } from 'react';

import { useNavigate } from 'react-router-dom';

import { toast } from 'react-toastify';

import { FiTrash2 } from 'react-icons/fi';

import { protocolService } from '../../../services/protocolService';

import { extractErrorMessage } from '../../../utils/errors';

import { PROTOCOL_STATUS_TRANSITIONS, phaseLabel } from '../../../constants/protocol';

import { useAuth } from '../../../context/AuthContext';

import HasRole from '../../../components/security/HasRole';

import Modal from '../../../components/ui/Modal';

import EditProtocolModal from './EditProtocolModal';

const TRANSITION_LABEL = {

  ACTIVE: 'Reactivate',

  COMPLETED: 'Mark Completed',

  SUSPENDED: 'Suspend',

};

function Field({ label, value }) {

  return (
<div className="mb-3">
<div

        className="small text-uppercase"

        style={{ color: 'var(--lc-text-muted)', letterSpacing: '0.04em', fontSize: '0.7rem' }}
>

        {label}
</div>
<div>{value || <span style={{ color: 'var(--lc-text-muted)' }}>&mdash;</span>}</div>
</div>

  );

}

export default function OverviewTab({ protocol, onUpdated }) {

  const { user, isCreator } = useAuth();

  const navigate = useNavigate();

  const [editOpen, setEditOpen] = useState(false);

  const [deleteOpen, setDeleteOpen] = useState(false);

  const [transitioning, setTransitioning] = useState(false);

  const [deleteError, setDeleteError] = useState('');

  const [deleting, setDeleting] = useState(false);

  const canModify = user?.roleName === 'ROLE_RESEARCH_SCIENTIST' && isCreator(protocol.createdBy);

  const nextStatuses = PROTOCOL_STATUS_TRANSITIONS[protocol.status] || [];

  const handleTransition = async (status) => {

    setTransitioning(true);

    try {

      const updated = await protocolService.transitionStatus(protocol.protocolId, status);

      onUpdated(updated);

      toast.success(`Protocol transitioned to ${status}.`);

    } catch (err) {

      toast.error(extractErrorMessage(err, 'Could not transition protocol status.'));

    } finally {

      setTransitioning(false);

    }

  };

  const handleDelete = async () => {

    setDeleteError('');

    setDeleting(true);

    try {

      await protocolService.remove(protocol.protocolId);

      toast.success('Protocol deleted successfully.');

      navigate('/protocols');

    } catch (err) {

      setDeleteError(extractErrorMessage(err, 'Could not delete this protocol.'));

    } finally {

      setDeleting(false);

    }

  };

  return (
<div className="row g-4">
<div className="col-lg-8">
<div className="glass-card">
<div className="d-flex justify-content-between align-items-start mb-3">
<h2 className="h6 mb-0">Protocol Details</h2>

            {canModify && (
<button

                type="button"

                className="btn btn-sm rounded-2 d-flex align-items-center gap-1"

                style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}

                onClick={() => setEditOpen(true)}
>

                Edit
</button>

            )}
</div>
<div className="row">
<div className="col-md-6">
<Field label="Phase" value={phaseLabel(protocol.phase)} />
</div>
<div className="col-md-6">
<Field label="Study Code" value={protocol.studyCode} />
</div>
<div className="col-md-6">
<Field label="Start Date" value={protocol.startDate} />
</div>
<div className="col-md-6">
<Field label="End Date" value={protocol.endDate} />
</div>
<div className="col-12">
<Field label="Objective" value={protocol.objective} />
</div>
<div className="col-md-6">
<Field label="Inclusion Criteria" value={protocol.inclusionCriteria} />
</div>
<div className="col-md-6">
<Field label="Exclusion Criteria" value={protocol.exclusionCriteria} />
</div>
<div className="col-md-6">
<Field label="Created By" value={protocol.createdBy} />
</div>
<div className="col-md-6">
<Field label="Created At" value={protocol.createdAt} />
</div>
</div>
</div>
</div>

      <div className="col-lg-4">
<HasRole roles={['ADMIN', 'CLINICAL_TRIAL_MANAGER']}>
<div className="glass-card mb-4">
<h2 className="h6 mb-3">Status Transition</h2>

            {nextStatuses.length ? (
<div className="d-flex flex-column gap-2">

                {nextStatuses.map((status) => (
<button

                    key={status}

                    type="button"

                    className="btn btn-sm rounded-2"

                    style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}

                    disabled={transitioning}

                    onClick={() => handleTransition(status)}
>

                    {TRANSITION_LABEL[status]}
</button>

                ))}
</div>

            ) : (
<p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>

                COMPLETED is a terminal status — no further transitions available.
</p>

            )}
</div>
<div className="glass-card">
<h2 className="h6 mb-2">Danger Zone</h2>
<p className="small mb-3" style={{ color: 'var(--lc-text-muted)' }}>

              {protocol.status === 'ACTIVE'

                ? 'Active protocols cannot be deleted. Suspend or complete it first.'

                : 'Permanently delete this protocol. This cannot be undone.'}
</p>
<button

              type="button"

              className="btn btn-sm btn-outline-danger rounded-2 d-flex align-items-center gap-1"

              disabled={protocol.status === 'ACTIVE'}

              onClick={() => setDeleteOpen(true)}
>
<FiTrash2 size={13} /> Delete Protocol
</button>
</div>
</HasRole>
</div>

      <EditProtocolModal

        open={editOpen}

        protocol={protocol}

        onClose={() => setEditOpen(false)}

        onUpdated={(updated) => {

          onUpdated(updated);

          setEditOpen(false);

          toast.success('Protocol updated successfully.');

        }}

      />

      <Modal

        open={deleteOpen}

        onClose={() => setDeleteOpen(false)}

        title="Delete Protocol"

        size="sm"

        footer={
<>
<button type="button" className="btn btn-outline-secondary rounded-2" onClick={() => setDeleteOpen(false)}>

              Cancel
</button>
<button type="button" className="btn btn-danger rounded-2" onClick={handleDelete} disabled={deleting}>

              {deleting ? 'Deleting…' : 'Delete Protocol'}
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

          Are you sure you want to delete <span className="text-mono">{protocol.protocolId}</span> ({protocol.title})?

          This cannot be undone.
</p>
</Modal>
</div>

  );

}
