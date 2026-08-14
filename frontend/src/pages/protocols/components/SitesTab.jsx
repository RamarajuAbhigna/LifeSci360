// Tab component displaying assigned sites for the protocol.
import { useState } from 'react';
import { toast } from 'react-toastify';
import { FiPlus, FiXCircle } from 'react-icons/fi';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import HasRole from '../../../components/security/HasRole';
import Modal from '../../../components/ui/Modal';
import AssignSiteModal from './AssignSiteModal';

const ASSIGN_ROLES = ['ADMIN', 'CLINICAL_TRIAL_MANAGER'];

export default function SitesTab({ protocol, onRefresh }) {
  const [assignOpen, setAssignOpen] = useState(false);
  const [unassigningSite, setUnassigningSite] = useState(null);
  const [unassigning, setUnassigning] = useState(false);
  const [unassignError, setUnassignError] = useState('');

  const sites = protocol.sites || [];

  const handleAssigned = () => {
    setAssignOpen(false);
    toast.success('Site assigned to protocol successfully.');
    onRefresh();
  };

  const handleUnassign = async () => {
    setUnassignError('');
    setUnassigning(true);
    try {
      await protocolService.unassignSite(protocol.protocolId, unassigningSite.allocationId);
      setUnassigningSite(null);
      toast.success('Site unassigned successfully.');
      onRefresh();
    } catch (err) {
      setUnassignError(extractErrorMessage(err, 'Could not unassign this site.'));
    } finally {
      setUnassigning(false);
    }
  };

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h2 className="h6 mb-0">Assigned Sites</h2>
        <HasRole roles={ASSIGN_ROLES}>
          <button
            type="button"
            className="btn btn-primary btn-sm rounded-2 d-flex align-items-center gap-1"
            onClick={() => setAssignOpen(true)}
          >
            <FiPlus size={14} /> Assign Site
          </button>
        </HasRole>
      </div>

      <div className="glass-surface p-0">
        <div className="table-responsive">
          <table className="divider-table mb-0">
            <thead>
              <tr>
                <th>Site ID</th>
                <th>Name</th>
                <th>Location</th>
                <th>Investigator</th>
                <HasRole roles={ASSIGN_ROLES}>
                  <th className="text-end">Actions</th>
                </HasRole>
              </tr>
            </thead>
            <tbody>
              {sites.map((site) => (
                <tr key={site.allocationId}>
                  <td className="text-mono">{site.siteId}</td>
                  <td>{site.name}</td>
                  <td>{site.location}</td>
                  <td>{site.investigatorName || '—'}</td>
                  <HasRole roles={ASSIGN_ROLES}>
                    <td>
                      <div className="d-flex justify-content-end">
                        <button
                          type="button"
                          className="btn btn-sm rounded-2 d-flex align-items-center gap-1"
                          style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-danger)' }}
                          onClick={() => setUnassigningSite(site)}
                        >
                          <FiXCircle size={14} /> Unassign
                        </button>
                      </div>
                    </td>
                  </HasRole>
                </tr>
              ))}
              {!sites.length && (
                <tr>
                  <td colSpan={5} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                    No sites assigned to this protocol yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <AssignSiteModal
        open={assignOpen}
        protocol={protocol}
        onClose={() => setAssignOpen(false)}
        onAssigned={handleAssigned}
      />

      <Modal
        open={!!unassigningSite}
        onClose={() => setUnassigningSite(null)}
        title="Unassign Site"
        size="sm"
        footer={
          <>
            <button type="button" className="btn btn-outline-secondary rounded-2" onClick={() => setUnassigningSite(null)}>
              Cancel
            </button>
            <button type="button" className="btn btn-danger rounded-2" onClick={handleUnassign} disabled={unassigning}>
              {unassigning ? 'Unassigning…' : 'Unassign'}
            </button>
          </>
        }
      >
        {unassignError && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {unassignError}
          </div>
        )}
        <p className="mb-0">
          Unassign <span className="text-mono">{unassigningSite?.siteId}</span> ({unassigningSite?.name}) from this
          protocol?
        </p>
      </Modal>
    </div>
  );
}
