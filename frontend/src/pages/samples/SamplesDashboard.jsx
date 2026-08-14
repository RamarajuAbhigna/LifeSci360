// Dashboard to search, filter, and track biospecimen samples.
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { toast } from 'react-toastify';
import { FiPlus, FiSearch, FiLayers, FiRefreshCw } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { sampleService } from '../../services/sampleService';
import { SAMPLE_STATUS_OPTIONS, SAMPLE_STATUS_TONE, SAMPLE_REGISTER_ROLES, SAMPLE_UPDATE_STATUS_ROLES } from '../../constants/sample';
import { SAMPLE_TYPE_OPTIONS } from '../../constants/protocol';
import StatusBadge from '../../components/ui/StatusBadge';
import HasRole from '../../components/security/HasRole';
import RegisterSampleModal from './components/RegisterSampleModal';
import UpdateSampleStatusModal from './components/UpdateSampleStatusModal';
import SampleDetailsModal from './components/SampleDetailsModal';
import Pagination from '../../components/ui/Pagination';

export default function SamplesDashboard() {
  const { user } = useAuth();

  // Modals state
  const [registerOpen, setRegisterOpen] = useState(false);
  const [statusOpen, setStatusOpen] = useState(false);
  const [detailsOpen, setDetailsOpen] = useState(false);
  const [selectedSample, setSelectedSample] = useState(null);
  const [selectedSampleId, setSelectedSampleId] = useState(null);

  // Data state
  const [samples, setSamples] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [currentPage, setCurrentPage] = useState(1);

  const userRole = user?.role || user?.roleName || '';
  const showActions = SAMPLE_UPDATE_STATUS_ROLES?.some(
    (role) => userRole === role || userRole === `ROLE_${role}` || `ROLE_${userRole}` === role
  );

  // Filters state
  const [filters, setFilters] = useState({
    status: '',
    sampleType: '',
    patientId: '',
    query: ''
  });

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await sampleService.search({
        sampleType: filters.sampleType || null,
        status: filters.status || null
      });
      setSamples(data || []);
      setCurrentPage(1);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch samples.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    setCurrentPage(1);
  }, [filters]);

  useEffect(() => {
    if (user) {
      loadData();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user, filters.sampleType, filters.status]);

  const handleFilterChange = (key) => (e) => {
    setFilters(prev => ({ ...prev, [key]: e.target.value }));
  };

  const clearFilters = () => {
    setFilters({
      status: '',
      sampleType: '',
      patientId: '',
      query: ''
    });
  };

  const filteredSamples = samples.filter(sample => {
    if (filters.patientId && !sample.patientId?.toLowerCase().includes(filters.patientId.toLowerCase())) return false;
    if (filters.query) {
      const q = filters.query.toLowerCase();
      const idMatch = sample.sampleId?.toLowerCase().includes(q);
      const patientMatch = sample.patientId?.toLowerCase().includes(q);
      const protocolMatch = sample.protocolId?.toLowerCase().includes(q);
      const testMatch = sample.requestedTests?.toLowerCase().includes(q);
      return idMatch || patientMatch || protocolMatch || testMatch;
    }
    return true;
  });

  return (
    <div className="container py-5">
      <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-4">
        <div>
          <h1 className="h3 mb-1">Biospecimen Samples</h1>
          <p className="text-muted small mb-0">Register, track, and update processing statuses of biological specimens.</p>
        </div>
        <div className="d-flex gap-2">
          <button
            type="button"
            className="btn btn-sm rounded-2 d-flex align-items-center gap-1"
            style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
            onClick={loadData}
            title="Refresh list"
          >
            <FiRefreshCw size={14} /> Refresh
          </button>
          <HasRole roles={SAMPLE_REGISTER_ROLES}>
            <button
              type="button"
              className="btn btn-sm btn-primary rounded-2 d-flex align-items-center gap-1"
              onClick={() => setRegisterOpen(true)}
            >
              <FiPlus size={14} /> Register Sample
            </button>
          </HasRole>
        </div>
      </div>

      {/* Filters Card */}
      <div className="glass-surface p-3 mb-4">
        <div className="row g-2 align-items-end">
          <div className="col-md-3">
            <label className="form-label small">Search</label>
            <div className="input-group input-group-sm">
              <span className="input-group-text bg-transparent border-end-0" style={{ borderColor: 'var(--lc-border)' }}>
                <FiSearch size={14} style={{ color: 'var(--lc-text-muted)' }} />
              </span>
              <input
                type="text"
                className="form-control border-start-0 ps-0"
                style={{ borderColor: 'var(--lc-border)' }}
                value={filters.query}
                onChange={handleFilterChange('query')}
                placeholder="Search by Sample ID, Protocol, or Tests"
              />
            </div>
          </div>
          <div className="col-md-2.5 col-md-3">
            <label className="form-label small">Sample Type</label>
            <select className="form-select form-select-sm" value={filters.sampleType} onChange={handleFilterChange('sampleType')}>
              <option value="">All Types</option>
              {SAMPLE_TYPE_OPTIONS.map(t => (
                <option key={t} value={t}>{t}</option>
              ))}
            </select>
          </div>
          <div className="col-md-2.5 col-md-3">
            <label className="form-label small">Status</label>
            <select className="form-select form-select-sm" value={filters.status} onChange={handleFilterChange('status')}>
              <option value="">All Statuses</option>
              {SAMPLE_STATUS_OPTIONS.map(s => (
                <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>
              ))}
            </select>
          </div>
          <div className="col-md-2">
            <label className="form-label small">Patient ID</label>
            <input
              type="text"
              className="form-control form-control-sm"
              value={filters.patientId}
              onChange={handleFilterChange('patientId')}
              placeholder="Search by Patient ID"
            />
          </div>
          <div className="col-md-1 flex-grow-1">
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

      {/* Samples Table */}
      <div className="glass-surface p-0">
        {loading ? (
          <div className="d-flex justify-content-center py-5">
            <div className="spinner-border text-primary" role="status">
              <span className="visually-hidden">Loading…</span>
            </div>
          </div>
        ) : error ? (
          <div className="alert alert-danger rounded-2 m-3 mb-0">{error}</div>
        ) : filteredSamples.length === 0 ? (
          <div className="text-center py-5">
            <FiLayers size={32} className="mb-2" style={{ color: 'var(--lc-text-muted)' }} />
            <p className="mb-0" style={{ color: 'var(--lc-text-muted)' }}>No samples found.</p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="divider-table mb-0">
              <thead>
                <tr>
                  <th>Sample ID</th>
                  <th>Patient ID</th>
                  <th>Protocol ID</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Site Name</th>
                  <th>Tests Requested</th>
                  <th>Collected Date</th>
                  <th>Collected By</th>
                  <th>Updated By</th>
                  {showActions && <th className="text-end">Actions</th>}
                </tr>
              </thead>
              <tbody>
                {filteredSamples.slice((currentPage - 1) * 10, currentPage * 10).map((sample) => (
                  <tr key={sample.sampleId}>
                    <td className="text-mono small fw-semibold">
                      {/* 💡 Replaced Link with Button to open SampleDetailsModal */}
                      <button
                        type="button"
                        className="btn btn-link text-decoration-none text-mono p-0 small fw-bold"
                        style={{ color: 'var(--lc-primary)' }}
                        onClick={() => {
                          setSelectedSampleId(sample.sampleId);
                          setDetailsOpen(true);
                        }}
                      >
                        {sample.sampleId}
                      </button>
                    </td>
                    <td className="text-mono small">{sample.patientId || <span className="text-muted fst-italic">Deleted Patient</span>}</td>
                    <td className="text-mono small">
                      <Link
                        to={`/protocols/${sample.protocolId}`}
                        className="text-decoration-none fw-semibold"
                        style={{ color: 'var(--lc-primary)' }}
                      >
                        {sample.protocolId}
                      </Link>
                    </td>
                    <td className="fw-semibold" style={{ color: 'var(--lc-primary)' }}>{sample.sampleType}</td>
                    <td>
                      <StatusBadge status={sample.status} tone={SAMPLE_STATUS_TONE[sample.status]} />
                    </td>
                    <td className="small">{sample.siteName || sample.siteId || '—'}</td>
                    <td className="small text-truncate" style={{ maxWidth: 180 }} title={sample.requestedTests}>
                      {sample.requestedTests || <span style={{ color: 'var(--lc-text-muted)' }}>&mdash;</span>}
                    </td>
                    <td>{sample.collectedDate || <span style={{ color: 'var(--lc-text-muted)' }}>Pending</span>}</td>
                    <td className="text-mono small">{sample.collectedBy || '—'}</td>
                    <td className="text-mono small">{sample.updatedBy || '—'}</td>
                    {showActions && (
                      <td className="text-end">
                        <HasRole roles={SAMPLE_UPDATE_STATUS_ROLES}>
                          <button
                            type="button"
                            className="btn btn-xs btn-outline-primary rounded-1 px-2 py-1"
                            onClick={() => {
                              setSelectedSample(sample);
                              setStatusOpen(true);
                            }}
                          >
                            Update Status
                          </button>
                        </HasRole>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <Pagination
          currentPage={currentPage}
          totalPages={Math.ceil(filteredSamples.length / 10) || 1}
          onPageChange={setCurrentPage}
        />
      </div>

      {/* Modals */}
      <RegisterSampleModal
        open={registerOpen}
        onClose={() => setRegisterOpen(false)}
        onCreated={(created) => {
          setRegisterOpen(false);
          toast.success(`Sample ${created.sampleId} registered successfully.`);
          loadData();
        }}
      />
      <UpdateSampleStatusModal
        open={statusOpen}
        sample={selectedSample}
        onClose={() => setStatusOpen(false)}
        onUpdated={(updated) => {
          setStatusOpen(false);
          toast.success(`Sample ${updated.sampleId} status updated to ${updated.status}.`);
          loadData();
        }}
      />
      <SampleDetailsModal
        open={detailsOpen}
        sampleId={selectedSampleId}
        onClose={() => setDetailsOpen(false)}
      />
    </div>
  );
}
