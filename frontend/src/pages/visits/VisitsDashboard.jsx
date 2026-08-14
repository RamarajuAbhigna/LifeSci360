// Dashboard list to search, schedule, update, and delete patient visits.
import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import { FiPlus, FiSearch, FiCalendar, FiTrash2, FiRefreshCw, FiEye } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { userHasRole } from '../../utils/roles';
import { extractErrorMessage } from '../../utils/errors';
import { visitService } from '../../services/visitService';
import { patientService } from '../../services/patientService';
import { protocolService } from '../../services/protocolService';
import { VISIT_STATUS_OPTIONS, VISIT_STATUS_TONE, VISIT_SCHEDULE_ROLES, VISIT_UPDATE_ROLES, VISIT_DELETE_ROLES } from '../../constants/visit';
import StatusBadge from '../../components/ui/StatusBadge';
import HasRole from '../../components/security/HasRole';
import ScheduleVisitModal from './components/ScheduleVisitModal';
import UpdateVisitStatusModal from './components/UpdateVisitStatusModal';
import VisitDetailsModal from './components/VisitDetailsModal';
import Modal from '../../components/ui/Modal';
import Pagination from '../../components/ui/Pagination';

export default function VisitsDashboard() {
  const { user } = useAuth();
  
  // Modals state
  const [scheduleOpen, setScheduleOpen] = useState(false);
  const [statusOpen, setStatusOpen] = useState(false);
  const [selectedVisit, setSelectedVisit] = useState(null);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [visitToDelete, setVisitToDelete] = useState(null);
  const [viewOpen, setViewOpen] = useState(false);
  const [viewVisitId, setViewVisitId] = useState(null);
  
  // Data state
  const [visits, setVisits] = useState([]);
  const [protocols, setProtocols] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState('');
  const [currentPage, setCurrentPage] = useState(1);
  
  // Filters state
  const [filters, setFilters] = useState({
    status: '',
    protocolId: '',
    patientId: '',
    query: ''
  });

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      // 1. Load protocols for dropdown filter
      const protocolsData = await protocolService.search().catch(() => []);
      setProtocols(protocolsData);

      // 2. Fetch visits based on role access
      const userRole = user?.roleName;
      const isInvestigator = userHasRole(userRole, ['INVESTIGATOR']);

      if (isInvestigator) {
        // Investigators cannot call GET /api/visits.
        // Fallback: Fetch their patients first, then get visits for each patient.
        const patientsData = await patientService.search().catch(() => []);
        
        if (patientsData.length > 0) {
          const visitsPromises = patientsData.map(patient => 
            visitService.getByPatient(patient.patientId).catch(() => [])
          );
          const results = await Promise.all(visitsPromises);
          // Flatten the array of visits
          const allPatientVisits = results.flat();
          // Remove duplicates if any
          const uniqueVisits = allPatientVisits.filter((v, index, self) =>
            index === self.findIndex((t) => t.visitId === v.visitId)
          );
          setVisits(uniqueVisits);
        } else {
          setVisits([]);
        }
      } else {
        // ADMIN, CTM, RS, DM, RO can fetch all visits
        const allVisits = await visitService.getAll();
        setVisits(allVisits);
      }
      setCurrentPage(1);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to retrieve visits data.'));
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
  }, [user]);

  const handleDelete = async () => {
    if (!visitToDelete) return;
    setDeleteError('');
    setDeleting(true);
    try {
      await visitService.remove(visitToDelete.visitId);
      toast.success('Visit deleted successfully.');
      setVisits(prev => prev.filter(v => v.visitId !== visitToDelete.visitId));
      setDeleteOpen(false);
      setVisitToDelete(null);
    } catch (err) {
      setDeleteError(extractErrorMessage(err, 'Failed to delete visit.'));
    } finally {
      setDeleting(false);
    }
  };

  const handleFilterChange = (key) => (e) => {
    setFilters(prev => ({ ...prev, [key]: e.target.value }));
  };

  const clearFilters = () => {
    setFilters({
      status: '',
      protocolId: '',
      patientId: '',
      query: ''
    });
  };

  // Filtering Logic
  const filteredVisits = visits.filter(visit => {
    if (filters.status && visit.status !== filters.status) return false;
    if (filters.protocolId && visit.protocolId !== filters.protocolId) return false;
    if (filters.patientId && !visit.patientId?.toLowerCase().includes(filters.patientId.toLowerCase())) return false;
    
    if (filters.query) {
      const q = filters.query.toLowerCase();
      const nameMatch = visit.visitName?.toLowerCase().includes(q);
      const idMatch = visit.visitId?.toLowerCase().includes(q);
      const patientMatch = visit.patientId?.toLowerCase().includes(q);
      return nameMatch || idMatch || patientMatch;
    }
    
    return true;
  });

  return (
    <div className="container py-5">
      <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-4">
        <div>
          <h1 className="h3 mb-1">Clinical Visits</h1>
          <p className="text-muted small mb-0">Schedule, monitor, and update status of clinical subject visits.</p>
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
          
          <HasRole roles={VISIT_SCHEDULE_ROLES}>
            <button
              type="button"
              className="btn btn-sm btn-primary rounded-2 d-flex align-items-center gap-1"
              onClick={() => setScheduleOpen(true)}
            >
              <FiPlus size={14} /> Schedule Visit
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
                placeholder="Search by Visit Name, ID, or Patient ID"
              />
            </div>
          </div>
          <div className="col-md-2">
            <label className="form-label small">Status</label>
            <select className="form-select form-select-sm" value={filters.status} onChange={handleFilterChange('status')}>
              <option value="">All Statuses</option>
              {VISIT_STATUS_OPTIONS.map(s => (
                <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>
              ))}
            </select>
          </div>
          <div className="col-md-3">
            <label className="form-label small">Protocol</label>
            <select className="form-select form-select-sm" value={filters.protocolId} onChange={handleFilterChange('protocolId')}>
              <option value="">All Protocols</option>
              {protocols.map(p => (
                <option key={p.protocolId} value={p.protocolId}>{p.title}</option>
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
          <div className="col-md-2 d-flex gap-2">
            <button
              type="button"
              className="btn btn-sm btn-outline-secondary rounded-2 w-100"
              onClick={clearFilters}
            >
              Clear Filters
            </button>
          </div>
        </div>
      </div>

      {/* Visits Table */}
      <div className="glass-surface p-0">
        {loading ? (
          <div className="d-flex justify-content-center py-5">
            <div className="spinner-border text-primary" role="status">
              <span className="visually-hidden">Loading…</span>
            </div>
          </div>
        ) : error ? (
          <div className="alert alert-danger rounded-2 m-3 mb-0">{error}</div>
        ) : filteredVisits.length === 0 ? (
          <div className="text-center py-5">
            <FiCalendar size={32} className="mb-2" style={{ color: 'var(--lc-text-muted)' }} />
            <p className="mb-0" style={{ color: 'var(--lc-text-muted)' }}>No visits found.</p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="divider-table mb-0">
              <thead>
                <tr>
                  <th>Visit ID</th>
                  <th>Patient ID</th>
                  <th>Protocol ID</th>
                  <th>Visit Name</th>
                  <th>Scheduled Date</th>
                  <th>Status</th>
                  <th>Notes</th>
                  <th className="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredVisits.slice((currentPage - 1) * 10, currentPage * 10).map((visit) => (
                  <tr key={visit.visitId}>
                    <td className="text-mono small fw-semibold">{visit.visitId}</td>
                    <td className="text-mono small">{visit.patientId || <span className="text-muted fst-italic">Deleted Patient</span>}</td>
                    <td className="text-mono small">{visit.protocolId || '—'}</td>
                    <td>{visit.visitName}</td>
                    <td>{visit.visitDate}</td>
                    <td>
                      <StatusBadge status={visit.status} tone={VISIT_STATUS_TONE[visit.status]} />
                    </td>
                    <td className="small text-truncate" style={{ maxWidth: 200 }} title={visit.notes}>
                      {visit.notes || <span style={{ color: 'var(--lc-text-muted)' }}>&mdash;</span>}
                    </td>
                    <td className="text-end">
                      <div className="d-flex gap-1 justify-content-end">
                        <button
                          type="button"
                          className="btn btn-xs btn-outline-secondary rounded-1 px-2 py-1"
                          title="View visit details"
                          onClick={() => {
                            setViewVisitId(visit.visitId);
                            setViewOpen(true);
                          }}
                        >
                          <FiEye size={12} />
                        </button>
                        <HasRole roles={VISIT_UPDATE_ROLES}>
                          <button
                            type="button"
                            className="btn btn-xs btn-outline-primary rounded-1 px-2 py-1"
                            onClick={() => {
                              setSelectedVisit(visit);
                              setStatusOpen(true);
                            }}
                          >
                            Update Status
                          </button>
                        </HasRole>
                        {visit.status !== 'SCHEDULED' && (
                          <HasRole roles={VISIT_DELETE_ROLES}>
                            <button
                              type="button"
                              className="btn btn-xs btn-outline-danger rounded-1 px-2 py-1"
                              onClick={() => {
                                setVisitToDelete(visit);
                                setDeleteOpen(true);
                              }}
                            >
                              <FiTrash2 size={12} />
                            </button>
                          </HasRole>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <Pagination
          currentPage={currentPage}
          totalPages={Math.ceil(filteredVisits.length / 10)}
          onPageChange={setCurrentPage}
        />
      </div>

      {/* Modals */}
      <ScheduleVisitModal
        open={scheduleOpen}
        onClose={() => setScheduleOpen(false)}
        onCreated={(created) => {
          setScheduleOpen(false);
          toast.success(`Visit ${created.visitId} scheduled successfully.`);
          loadData();
        }}
      />

      <VisitDetailsModal
        open={viewOpen}
        visitId={viewVisitId}
        onClose={() => setViewOpen(false)}
      />

      <UpdateVisitStatusModal
        open={statusOpen}
        visit={selectedVisit}
        onClose={() => setStatusOpen(false)}
        onUpdated={(updated) => {
          setStatusOpen(false);
          toast.success(`Visit ${updated.visitId} status updated to ${updated.status}.`);
          loadData();
        }}
      />

      <Modal
        open={deleteOpen}
        onClose={() => setDeleteOpen(false)}
        title="Delete Visit"
        size="sm"
        footer={
          <>
            <button type="button" className="btn btn-outline-secondary rounded-2" onClick={() => setDeleteOpen(false)}>
              Cancel
            </button>
            <button type="button" className="btn btn-danger rounded-2" onClick={handleDelete} disabled={deleting}>
              {deleting ? 'Deleting…' : 'Delete Visit'}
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
          Are you sure you want to permanently delete visit <span className="text-mono">{visitToDelete?.visitId}</span>? This action cannot be undone.
        </p>
      </Modal>
    </div>
  );
}

