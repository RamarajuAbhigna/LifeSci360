// Page dashboard displaying system audit log trails for oversight users.
import { useEffect, useState } from 'react';
import { FiRefreshCw, FiLayers } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { complianceService } from '../../services/complianceService';
import StatusBadge from '../../components/ui/StatusBadge';
import Pagination from '../../components/ui/Pagination';

const PAGE_SIZE = 20;

export default function AuditLogsPage() {
  const { user } = useAuth();
  const [logs, setLogs] = useState([]);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [expandedLogId, setExpandedLogId] = useState(null);
  const [currentPage, setCurrentPage] = useState(1);

  // Filters state
  const [filters, setFilters] = useState({
    user: '',
    role: '',
    module: '',
    actionType: '',
    startDate: '',
    endDate: '',
  });

  // Filtering and pagination both happen in the database — this component only
  // ever asks for the page it needs, never the full audit log table.
  const loadLogs = async (pageToLoad = currentPage, filtersToUse = filters) => {
    setLoading(true);
    setError('');
    try {
      const apiFilters = { page: pageToLoad - 1, size: PAGE_SIZE };
      if (filtersToUse.user.trim()) apiFilters.user = filtersToUse.user.trim();
      if (filtersToUse.role.trim()) apiFilters.role = filtersToUse.role.trim();
      if (filtersToUse.module.trim()) apiFilters.module = filtersToUse.module.trim();
      if (filtersToUse.actionType.trim()) apiFilters.actionType = filtersToUse.actionType.trim();

      // Convert dates to ISO String if provided
      if (filtersToUse.startDate) apiFilters.startDate = new Date(filtersToUse.startDate).toISOString();
      if (filtersToUse.endDate) apiFilters.endDate = new Date(filtersToUse.endDate).toISOString();

      const data = await complianceService.getAuditLogs(apiFilters);
      setLogs(data.content || []);
      setTotalPages(data.totalPages || 0);
      setCurrentPage(pageToLoad);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to retrieve system audit logs.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (user) {
      loadLogs(1);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user]);

  const handleFilterChange = (key) => (e) => {
    setFilters((prev) => ({ ...prev, [key]: e.target.value }));
  };

  const clearFilters = () => {
    const emptyFilters = {
      user: '',
      role: '',
      module: '',
      actionType: '',
      startDate: '',
      endDate: '',
    };
    setFilters(emptyFilters);
    loadLogs(1, emptyFilters);
  };

  const getActionTone = (action) => {
    if (!action) return 'neutral';
    const act = action.toUpperCase();
    if (act.includes('CREATE')) return 'success';
    if (act.includes('UPDATE')) return 'primary';
    if (act.includes('DELETE')) return 'danger';
    if (act.includes('LOGIN') || act.includes('AUTH')) return 'info';
    return 'neutral';
  };

  const getCurrentDateTimeLocal = () => {
    const now = new Date();
    const offset = now.getTimezoneOffset();
    const localNow = new Date(now.getTime() - offset * 60 * 1000);
    return localNow.toISOString().slice(0, 16);
  };
  const maxDateTime = getCurrentDateTimeLocal();

  return (
    <div className="container py-5">
      <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-4">
        <div>
          <h1 className="h3 mb-1">System Audit Trail</h1>
          <p className="text-muted small mb-0">Chronological activity log monitoring login events, clinical changes, and regulatory compliance.</p>
        </div>
        <button
          type="button"
          className="btn btn-sm rounded-2 d-flex align-items-center gap-1"
          style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
          onClick={() => loadLogs(currentPage)}
        >
          <FiRefreshCw size={14} /> Refresh
        </button>
      </div>

      {/* Audit Log Filters */}
      <div className="glass-surface p-3 mb-4">
        <div className="row g-2 align-items-end">
          <div className="col-md-2">
            <label className="form-label small">User Name</label>
            <input
              type="text"
              className="form-control form-control-sm"
              value={filters.user}
              onChange={handleFilterChange('user')}
              placeholder="e.g. sci_0001"
            />
          </div>

          <div className="col-md-2">
            <label className="form-label small">Role</label>
            <select className="form-select form-select-sm" value={filters.role} onChange={handleFilterChange('role')}>
              <option value="">All Roles</option>
              <option value="ADMIN">ADMIN</option>
              <option value="CLINICAL_TRIAL_MANAGER">CLINICAL_TRIAL_MANAGER</option>
              <option value="RESEARCH_SCIENTIST">RESEARCH_SCIENTIST</option>
              <option value="INVESTIGATOR">INVESTIGATOR</option>
              <option value="LAB_TECHNICIAN">LAB_TECHNICIAN</option>
              <option value="DATA_MANAGER">DATA_MANAGER</option>
              <option value="REGULATORY_OFFICER">REGULATORY_OFFICER</option>
            </select>
          </div>

          <div className="col-md-2">
            <label className="form-label small">Action Type</label>
            <select className="form-select form-select-sm" value={filters.actionType} onChange={handleFilterChange('actionType')}>
              <option value="">All Actions</option>
              <option value="USER_LOGIN">USER_LOGIN</option>
              <option value="USER_LOGOUT">USER_LOGOUT</option>
              <option value="CREATE_PATIENT">CREATE_PATIENT</option>
              <option value="UPDATE_PATIENT">UPDATE_PATIENT</option>
              <option value="CREATE_SAMPLE">CREATE_SAMPLE</option>
              <option value="UPDATE_SAMPLE">UPDATE_SAMPLE</option>
              <option value="CREATE_LAB_RESULT">CREATE_LAB_RESULT</option>
              <option value="REVIEW_LAB_RESULT">REVIEW_LAB_RESULT</option>
              <option value="CREATE_PROTOCOL">CREATE_PROTOCOL</option>
              <option value="UPDATE_PROTOCOL">UPDATE_PROTOCOL</option>
            </select>
          </div>

          <div className="col-md-2">
            <label className="form-label small">Start Time</label>
            <input
              type="datetime-local"
              className="form-control form-control-sm"
              value={filters.startDate}
              onChange={handleFilterChange('startDate')}
              max={maxDateTime}
            />
          </div>

          <div className="col-md-2">
            <label className="form-label small">End Time</label>
            <input
              type="datetime-local"
              className="form-control form-control-sm"
              value={filters.endDate}
              onChange={handleFilterChange('endDate')}
              min={filters.startDate || undefined}
              max={maxDateTime}
            />
          </div>

          <div className="col-md-1">
            <button
              type="button"
              className="btn btn-sm btn-primary rounded-2 w-100"
              onClick={() => loadLogs(1)}
            >
              Search
            </button>
          </div>

          <div className="col-md-1">
            <button
              type="button"
              className="btn btn-sm btn-outline-secondary rounded-2 w-100"
              onClick={clearFilters}
            >
              Clear
            </button>
          </div>
        </div>
      </div>

      {/* Logs Table */}
      <div className="glass-surface p-0">
        {loading ? (
          <div className="d-flex justify-content-center py-5">
            <div className="spinner-border text-primary" role="status">
              <span className="visually-hidden">Loading…</span>
            </div>
          </div>
        ) : error ? (
          <div className="alert alert-danger rounded-2 m-3 mb-0">{error}</div>
        ) : logs.length === 0 ? (
          <div className="text-center py-5">
            <FiLayers size={32} className="mb-2" style={{ color: 'var(--lc-text-muted)' }} />
            <p className="mb-0" style={{ color: 'var(--lc-text-muted)' }}>No audit logs found matching the filters.</p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="divider-table mb-0">
              <thead>
                <tr>
                  <th style={{ width: 120 }}>Log ID</th>
                  <th>Action</th>
                  <th>Performed By</th>
                  <th>Role</th>
                  <th>Timestamp</th>
                  <th>Summary Details</th>
                </tr>
              </thead>
              <tbody>
                {logs.map((log) => {
                  const isExpanded = expandedLogId === log.id;
                  return (
                    <tr
                      key={log.id}
                      onClick={() => setExpandedLogId(isExpanded ? null : log.id)}
                      style={{ cursor: 'pointer', transition: 'background-color 0.2s' }}
                      className="hover-row"
                    >
                      <td className="text-mono small fw-semibold">{log.id}</td>
                      <td>
                        <StatusBadge status={log.action} tone={getActionTone(log.action)} />
                      </td>
                      <td className="small fw-semibold">{log.performedBy || 'System'}</td>
                      <td className="small">{(log.performedByRole || '').replace('ROLE_', '') || '—'}</td>
                      <td className="text-mono small">{new Date(log.performedAt).toLocaleString()}</td>
                      <td className="small">
                        <div className={isExpanded ? '' : 'text-truncate'} style={{ maxWidth: 400 }}>
                          {log.details}
                        </div>
                        {isExpanded && (
                          <div className="mt-2 p-2 rounded text-mono" style={{ backgroundColor: 'var(--lc-border)', fontSize: '0.75rem', color: 'var(--lc-text-muted)' }}>
                            Raw Audit Log Context:
                            <pre className="mb-0 mt-1 text-wrap" style={{ color: 'var(--lc-text)' }}>
                              {JSON.stringify(log, null, 2)}
                            </pre>
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
        <Pagination
          currentPage={currentPage}
          totalPages={totalPages}
          onPageChange={(page) => loadLogs(page)}
        />
      </div>
    </div>
  );
}

