// Dashboard list to search, filter, approve, and record laboratory test results.
import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import { FiPlus, FiSearch, FiRefreshCw, FiFileText } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { labResultService } from '../../services/labResultService';
import {
  LAB_RESULT_STATUS_OPTIONS,
  LAB_RESULT_SEVERITY_OPTIONS,
  LAB_RESULT_TEST_TYPES,
  LAB_RESULT_STATUS_TONE,
  LAB_RESULT_SEVERITY_TONE,
  LAB_RESULT_RECORD_ROLES,
  LAB_RESULT_REVIEW_ROLES
} from '../../constants/labResult';
import StatusBadge from '../../components/ui/StatusBadge';
import HasRole from '../../components/security/HasRole';
import RecordLabResultModal from './components/RecordLabResultModal';
import ReviewLabResultModal from './components/ReviewLabResultModal';
import LabResultDetailsModal from './components/LabResultDetailsModal';
import SampleDetailsModal from '../samples/components/SampleDetailsModal';
import Pagination from '../../components/ui/Pagination';

export default function LabResultsDashboard() {
  const { user } = useAuth();

  // Modals state
  const [recordOpen, setRecordOpen] = useState(false);
  const [reviewOpen, setReviewOpen] = useState(false);
  const [resultDetailsOpen, setResultDetailsOpen] = useState(false);
  const [sampleDetailsOpen, setSampleDetailsOpen] = useState(false);

  const [selectedResult, setSelectedResult] = useState(null);
  const [selectedResultId, setSelectedResultId] = useState(null);
  const [selectedSampleId, setSelectedSampleId] = useState(null);

  const canPerformActions = LAB_RESULT_REVIEW_ROLES?.some(
    (role) => user?.role === role || user?.roleName === role || user?.role === `ROLE_${role}` || user?.roleName === `ROLE_${role}`
  );

  // Data state
  const [results, setResults] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [currentPage, setCurrentPage] = useState(1);

  // Filters state
  const [filters, setFilters] = useState({
    status: '',
    severity: '',
    testType: '',
    patientId: '',
    protocolId: '',
    query: ''
  });

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      let data = [];
      if (filters.patientId.trim()) {
        data = await labResultService.getByPatient(filters.patientId.trim());
      } else if (filters.protocolId.trim()) {
        data = await labResultService.getByProtocol(filters.protocolId.trim());
      } else if (filters.status) {
        data = await labResultService.getByStatus(filters.status);
      } else {
        const [pending, approved, rejected] = await Promise.all([
          labResultService.getByStatus('PENDING').catch(() => []),
          labResultService.getByStatus('APPROVED').catch(() => []),
          labResultService.getByStatus('REJECTED').catch(() => [])
        ]);
        data = [...pending, ...approved, ...rejected];
      }
      data.sort((a, b) => b.resultId.localeCompare(a.resultId));
      setResults(data);
      setCurrentPage(1);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch lab results.'));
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
  }, [user, filters.status, filters.patientId, filters.protocolId]);

  const handleFilterChange = (key) => (e) => {
    setFilters((prev) => ({ ...prev, [key]: e.target.value }));
  };

  const clearFilters = () => {
    setFilters({
      status: '',
      severity: '',
      testType: '',
      patientId: '',
      protocolId: '',
      query: ''
    });
  };

  const filteredResults = results.filter((res) => {
    if (filters.severity && res.severity !== filters.severity) return false;
    if (filters.testType && res.testType !== filters.testType) return false;
    if (filters.query) {
      const q = filters.query.toLowerCase();
      const idMatch = res.resultId?.toLowerCase().includes(q);
      const sampleMatch = res.sampleId?.toLowerCase().includes(q);
      const valMatch = res.resultValue?.toLowerCase().includes(q);
      const remarksMatch = res.remarks?.toLowerCase().includes(q);
      return idMatch || sampleMatch || valMatch || remarksMatch;
    }
    return true;
  });

  return (
    <div className="container py-5">
      <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-4">
        <div>
          <h1 className="h3 mb-1">Laboratory Test Results</h1>
          <p className="text-muted small mb-0">Record clinical test findings, trigger safety approvals, and monitor safety alerts.</p>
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
          <HasRole roles={LAB_RESULT_RECORD_ROLES}>
            <button
              type="button"
              className="btn btn-sm btn-primary rounded-2 d-flex align-items-center gap-1"
              onClick={() => setRecordOpen(true)}
            >
              <FiPlus size={14} /> Record Lab Result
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
                placeholder="Result ID, Sample ID, value..."
              />
            </div>
          </div>
          <div className="col-md-2">
            <label className="form-label small">Status</label>
            <select className="form-select form-select-sm" value={filters.status} onChange={handleFilterChange('status')}>
              <option value="">All Statuses</option>
              {LAB_RESULT_STATUS_OPTIONS.map((s) => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
          </div>
          <div className="col-md-2">
            <label className="form-label small">Severity</label>
            <select className="form-select form-select-sm" value={filters.severity} onChange={handleFilterChange('severity')}>
              <option value="">All Severities</option>
              {LAB_RESULT_SEVERITY_OPTIONS.map((s) => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
          </div>
          <div className="col-md-2">
            <label className="form-label small">Test Type</label>
            <select className="form-select form-select-sm" value={filters.testType} onChange={handleFilterChange('testType')}>
              <option value="">All Types</option>
              {LAB_RESULT_TEST_TYPES.map((t) => (
                <option key={t} value={t}>{t.replaceAll('_', ' ')}</option>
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
              placeholder="e.g. SUBJ-0001"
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

      {/* Lab Results Table */}
      <div className="glass-surface p-0">
        {loading ? (
          <div className="d-flex justify-content-center py-5">
            <div className="spinner-border text-primary" role="status">
              <span className="visually-hidden">Loading…</span>
            </div>
          </div>
        ) : error ? (
          <div className="alert alert-danger rounded-2 m-3 mb-0">{error}</div>
        ) : filteredResults.length === 0 ? (
          <div className="text-center py-5">
            <FiFileText size={32} className="mb-2" style={{ color: 'var(--lc-text-muted)' }} />
            <p className="mb-0" style={{ color: 'var(--lc-text-muted)' }}>No laboratory results found.</p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="divider-table mb-0">
              <thead>
                <tr>
                  <th>Result ID</th>
                  <th>Sample ID</th>
                  <th>Test Type</th>
                  <th>Measured Value</th>
                  <th>Date</th>
                  <th>Severity</th>
                  <th>Status</th>
                  <th>Clinical Remarks</th>
                  {canPerformActions && <th className="text-end">Actions</th>}
                </tr>
              </thead>
              <tbody>
                {filteredResults.slice((currentPage - 1) * 10, currentPage * 10).map((res) => (
                  <tr key={res.resultId}>
                    {/* Clickable Result ID -> Opens LabResultDetailsModal */}
                    <td className="text-mono small fw-semibold">
                      <button
                        type="button"
                        className="btn btn-link text-decoration-none text-mono p-0 small fw-bold"
                        style={{ color: 'var(--lc-primary)' }}
                        onClick={() => {
                          setSelectedResultId(res.resultId);
                          setResultDetailsOpen(true);
                        }}
                      >
                        {res.resultId}
                      </button>
                    </td>

                    {/* Clickable Sample ID -> Opens SampleDetailsModal */}
                    <td>
                      <button
                        type="button"
                        className="btn btn-link text-decoration-none text-mono p-0 small fw-bold"
                        style={{ color: 'var(--lc-primary)' }}
                        onClick={() => {
                          setSelectedSampleId(res.sampleId);
                          setSampleDetailsOpen(true);
                        }}
                      >
                        {res.sampleId}
                      </button>
                    </td>
                    <td className="fw-semibold">{res.testName || res.testType?.replaceAll('_', ' ')}</td>
                    <td className="fw-bold">{res.resultValue}</td>
                    <td>{res.resultDate ? new Date(res.resultDate).toLocaleString() : '—'}</td>
                    <td>
                      <StatusBadge status={res.severity} tone={LAB_RESULT_SEVERITY_TONE[res.severity]} />
                    </td>
                    <td>
                      <StatusBadge status={res.status} tone={LAB_RESULT_STATUS_TONE[res.status]} />
                    </td>
                    <td className="small text-truncate" style={{ maxWidth: 200 }} title={res.remarks}>
                      {res.remarks || <span className="text-muted">—</span>}
                    </td>
                    {canPerformActions && (
                      <td className="text-end">
                        {res.status === 'PENDING' && (
                          <HasRole roles={LAB_RESULT_REVIEW_ROLES}>
                            {res.protocolCreatedBy === user?.username && (
                              <button
                                type="button"
                                className="btn btn-xs btn-outline-primary rounded-1 px-2 py-1"
                                onClick={() => {
                                  setSelectedResult(res);
                                  setReviewOpen(true);
                                }}
                              >
                                Review
                              </button>
                            )}
                          </HasRole>
                        )}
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
          totalPages={Math.ceil(filteredResults.length / 10) || 1}
          onPageChange={setCurrentPage}
        />
      </div>

      {/* Modals */}
      <RecordLabResultModal
        open={recordOpen}
        onClose={() => setRecordOpen(false)}
        onCreated={(created) => {
          setRecordOpen(false);
          toast.success(`Lab result ${created.resultId} recorded successfully.`);
          loadData();
        }}
      />
      <ReviewLabResultModal
        open={reviewOpen}
        result={selectedResult}
        onClose={() => setReviewOpen(false)}
        onReviewed={(updated) => {
          setReviewOpen(false);
          toast.success(`Lab result ${updated.resultId} has been ${updated.status}.`);
          loadData();
        }}
      />
      <LabResultDetailsModal
        open={resultDetailsOpen}
        resultId={selectedResultId}
        onClose={() => setResultDetailsOpen(false)}
      />
      <SampleDetailsModal
        open={sampleDetailsOpen}
        sampleId={selectedSampleId}
        onClose={() => setSampleDetailsOpen(false)}
      />
    </div>
  );
}
