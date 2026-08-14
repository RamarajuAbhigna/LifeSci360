// Dashboard displaying registered clinical trial sites.
import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import { FiPlus, FiTrash2 } from 'react-icons/fi';
import { siteService } from '../../services/siteService';
import { extractErrorMessage } from '../../utils/errors';
import { SITE_STATUS_TONE } from '../../constants/protocol';
import StatusBadge from '../../components/ui/StatusBadge';
import HasRole from '../../components/security/HasRole';
import SiteFormModal from './components/SiteFormModal';
import DeleteSiteConfirmModal from './components/DeleteSiteConfirmModal';

export default function SitesDashboard() {
  const [sites, setSites] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [allocationStatus, setAllocationStatus] = useState('ACTIVE');

  const [formState, setFormState] = useState(null); // { site: null } = create, { site } = edit
  const [deletingSite, setDeletingSite] = useState(null);

  const loadSites = async (statusVal = allocationStatus) => {
    setLoading(true);
    setLoadError('');
    try {
      const data = await siteService.getAll(statusVal);
      setSites(data);
    } catch (err) {
      setLoadError(extractErrorMessage(err, 'Could not load sites.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadSites();
  }, [allocationStatus]);

  const handleSaved = (_saved, isEdit) => {
    setFormState(null);
    toast.success(`Site ${isEdit ? 'updated' : 'created'} successfully.`);
    loadSites();
  };

  const handleDeleted = (siteId) => {
    setDeletingSite(null);
    setSites((prev) => prev.filter((s) => s.siteId !== siteId));
    toast.success('Site deleted successfully.');
  };

  return (
    <div className="container py-5">
      <div className="d-flex align-items-center justify-content-between mb-4 flex-wrap gap-2">
        <div>
          <h1 className="h4 mb-1">Clinical Sites</h1>
          <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
            {sites.length} site allocation{sites.length === 1 ? '' : 's'}
          </p>
        </div>
        <div className="d-flex align-items-center gap-3">
          <div className="d-flex align-items-center gap-2">
            <label htmlFor="allocation-status-filter" className="small mb-0 text-nowrap" style={{ color: 'var(--lc-text-muted)' }}>
              Allocation Status:
            </label>
            <select
              id="allocation-status-filter"
              className="form-select form-select-sm rounded-2"
              style={{ width: '150px' }}
              value={allocationStatus}
              onChange={(e) => setAllocationStatus(e.target.value)}
            >
              <option value="ACTIVE">Active</option>
              <option value="COMPLETED">Completed</option>
              <option value="ALL">All</option>
            </select>
          </div>
          <HasRole roles={['ADMIN']}>
            <button
              type="button"
              className="btn btn-primary rounded-2 d-flex align-items-center gap-2"
              onClick={() => setFormState({ site: null })}
            >
              <FiPlus /> Register Site
            </button>
          </HasRole>
        </div>
      </div>

      <div className="glass-surface p-0">
        {loading ? (
          <div className="d-flex justify-content-center py-5">
            <div className="spinner-border text-primary" role="status">
              <span className="visually-hidden">Loading…</span>
            </div>
          </div>
        ) : loadError ? (
          <div className="alert alert-danger rounded-2 m-3 mb-0">{loadError}</div>
        ) : (
          <div className="table-responsive">
            <table className="divider-table mb-0">
              <thead>
                <tr>
                  <th>Site ID</th>
                  <th>Name</th>
                  <th>Location</th>
                  <th>Status</th>
                  <th>Investigator</th>
                  <th>Assigned Protocols</th>
                  <th className="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                {sites.map((site, idx) => (
                  <tr key={site.allocationId || `${site.siteId}-${idx}`}>
                    <td className="text-mono">{site.siteId}</td>
                    <td>{site.name}</td>
                    <td>{site.location}</td>
                    <td>
                      <StatusBadge status={site.status} tone={SITE_STATUS_TONE[site.status]} />
                    </td>
                    <td>{site.investigatorName || '—'}</td>
                    <td>
                      {site.assignedProtocols?.length
                        ? site.assignedProtocols.map((p) => p.title).join(', ')
                        : '—'}
                    </td>
                    <td>
                      <div className="d-flex justify-content-end gap-1">
                        <HasRole roles={['ADMIN', 'CLINICAL_TRIAL_MANAGER']}>
                          <button
                            type="button"
                            className="btn btn-sm rounded-2 d-flex align-items-center gap-1"
                            style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
                            title="Edit site"
                            onClick={() => setFormState({ site })}
                          >
                            Edit
                          </button>
                        </HasRole>
                        <HasRole roles={['ADMIN']}>
                          <button
                            type="button"
                            className="btn btn-sm rounded-2"
                            style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-danger)' }}
                            title="Delete site"
                            onClick={() => setDeletingSite(site)}
                          >
                            <FiTrash2 size={14} />
                          </button>
                        </HasRole>
                      </div>
                    </td>
                  </tr>
                ))}
                {!sites.length && (
                  <tr>
                    <td colSpan={7} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                      No sites registered yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <SiteFormModal
        open={!!formState}
        site={formState?.site}
        onClose={() => setFormState(null)}
        onSaved={handleSaved}
      />

      <DeleteSiteConfirmModal
        site={deletingSite}
        onClose={() => setDeletingSite(null)}
        onDeleted={handleDeleted}
      />
    </div>
  );
}

