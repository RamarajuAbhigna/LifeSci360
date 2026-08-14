// Directory page to display, register, search, and delete clinical trial patient records.
import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { toast } from 'react-toastify';
import { FiLock, FiPlus, FiSearch, FiTrash2, FiX } from 'react-icons/fi';
import { patientService } from '../../services/patientService';
import { extractErrorMessage } from '../../utils/errors';
import { useAuth } from '../../context/AuthContext';
import { userHasRole } from '../../utils/roles';
import {
  PATIENT_STATUS_OPTIONS,
  PATIENT_STATUS_TONE,
  PATIENT_SEARCH_ROLES,
  PATIENT_REGISTER_ROLES,
  PATIENT_DETAIL_ROLES,
  isMaskedPatient,
} from '../../constants/patient';
import StatusBadge from '../../components/ui/StatusBadge';
import HasRole from '../../components/security/HasRole';
import RegisterPatientModal from './components/RegisterPatientModal';

import Pagination from '../../components/ui/Pagination';

const EMPTY_FILTERS = { name: '', status: '' };

export default function PatientsDirectory() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const canSearch = userHasRole(user?.roleName, PATIENT_SEARCH_ROLES);
  const canViewDetail = userHasRole(user?.roleName, PATIENT_DETAIL_ROLES);

  const [patients, setPatients] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [protocolFilter, setProtocolFilter] = useState('');
  const [siteFilter, setSiteFilter] = useState('');
  const [patientIdFilter, setPatientIdFilter] = useState('');
  const [enrolledByFilter, setEnrolledByFilter] = useState('');
  const [registerOpen, setRegisterOpen] = useState(false);
  const [currentPage, setCurrentPage] = useState(1);

  const isRegulatoryOfficer = user?.roleName === 'ROLE_REGULATORY_OFFICER';
  const isAdmin = user?.roleName === 'ROLE_ADMIN';
  // Admins and Regulatory Officers receive a full patient list with masked PII;
  // they use client-side filtering only.
  const isClientSideOnly = isAdmin || isRegulatoryOfficer;

  const loadPatients = async (activeFilters) => {
    setLoading(true);
    setLoadError('');
    try {
      const data = canSearch ? await patientService.search(activeFilters) : await patientService.getAll();
      setPatients(data);
      setCurrentPage(1);
    } catch (err) {
      setLoadError(extractErrorMessage(err, 'Could not load patients.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    setCurrentPage(1);
  }, [filters, protocolFilter, siteFilter, patientIdFilter]);

  useEffect(() => {
    loadPatients(EMPTY_FILTERS);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const protocolOptions = useMemo(() => {
    const seen = new Map();
    patients.forEach((p) => {
      if (p.protocolId && !seen.has(p.protocolId)) seen.set(p.protocolId, p.protocolTitle);
    });
    return Array.from(seen, ([protocolId, title]) => ({ protocolId, title }));
  }, [patients]);

  const siteOptions = useMemo(() => {
    const seen = new Map();
    patients.forEach((p) => {
      if (p.siteId && !seen.has(p.siteId)) seen.set(p.siteId, p.siteName || p.siteId);
    });
    return Array.from(seen, ([siteId, siteName]) => ({ siteId, siteName }));
  }, [patients]);

  // Server already applies name/status filtering for search-capable roles;
  // Admin and Regulatory Officer use the full-list endpoint (no query params);
  // all protocol/site/patientId/enrolledBy filters are applied client-side.
  const visiblePatients = useMemo(
    () =>
      patients.filter((p) => {
        const matchesName = !filters.name || p.name?.toLowerCase().includes(filters.name.toLowerCase());
        const matchesStatus = !filters.status || p.enrollmentStatus === filters.status;
        const matchesProtocol = !protocolFilter || p.protocolId === protocolFilter;
        const matchesSite = !siteFilter || p.siteId === siteFilter;
        const matchesPatientId = !patientIdFilter || p.patientId?.toLowerCase().includes(patientIdFilter.toLowerCase());
        const matchesEnrolledBy = !enrolledByFilter || p.enrolledBy?.toLowerCase().includes(enrolledByFilter.toLowerCase());
        return matchesName && matchesStatus && matchesProtocol && matchesSite && matchesPatientId && matchesEnrolledBy;
      }),
    [patients, filters, protocolFilter, siteFilter, patientIdFilter, enrolledByFilter]
  );

  const handleFilterChange = (field) => (e) => setFilters((f) => ({ ...f, [field]: e.target.value }));

  const handleSearch = (e) => {
    e.preventDefault();
    if (canSearch) loadPatients(filters);
  };

  const handleClear = () => {
    setFilters(EMPTY_FILTERS);
    setProtocolFilter('');
    setSiteFilter('');
    setPatientIdFilter('');
    setEnrolledByFilter('');
    if (canSearch) loadPatients(EMPTY_FILTERS);
  };

  const handleRegistered = (created) => {
    setRegisterOpen(false);
    toast.success(`Patient ${created.patientId} registered successfully.`);
    navigate(`/patients/${created.patientId}`);
  };

  return (
    <div className="container py-5">
      <div className="d-flex align-items-center justify-content-between mb-4 flex-wrap gap-2">
        <div>
          <h1 className="h4 mb-1">Patients Directory</h1>
          <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
            {visiblePatients.length} patient{visiblePatients.length === 1 ? '' : 's'}
          </p>
        </div>
        <HasRole roles={PATIENT_REGISTER_ROLES}>
          <button
            type="button"
            className="btn btn-primary rounded-2 d-flex align-items-center gap-2"
            onClick={() => setRegisterOpen(true)}
          >
            <FiPlus /> Register Patient
          </button>
        </HasRole>
      </div>

      <form onSubmit={handleSearch} className="glass-surface p-3 mb-4">
        <div className="row g-2 align-items-end">
          {/* Admin: Patient ID filter (name is masked). RO: Patient ID filter. Others: Name server-side search. */}
          {isClientSideOnly ? (
            <div className="col-md-2">
              <label className="form-label small">Patient ID</label>
              <input
                className="form-control"
                value={patientIdFilter}
                onChange={(e) => setPatientIdFilter(e.target.value)}
                placeholder="Enter Patient ID"
              />
            </div>
          ) : (
            <div className="col-md-3">
              <label className="form-label small">Name</label>
              <input
                className="form-control"
                value={filters.name}
                onChange={handleFilterChange('name')}
                placeholder="Enter Patient Name"
              />
            </div>
          )}
          <div className="col-md-2">
            <label className="form-label small">Enrollment Status</label>
            <select className="form-select" value={filters.status} onChange={handleFilterChange('status')}>
              <option value="">All Statuses</option>
              {PATIENT_STATUS_OPTIONS.map((s) => (
                <option key={s} value={s}>
                  {s.replaceAll('_', ' ')}
                </option>
              ))}
            </select>
          </div>
          <div className="col-md-2">
            <label className="form-label small">Protocol</label>
            <select className="form-select" value={protocolFilter} onChange={(e) => setProtocolFilter(e.target.value)}>
              <option value="">All Protocols</option>
              {protocolOptions.map((p) => (
                <option key={p.protocolId} value={p.protocolId}>
                  {p.title || p.protocolId}
                </option>
              ))}
            </select>
          </div>
          {/* Admin sees Enrolled By filter; RO sees Site filter */}
          {isAdmin && (
            <div className="col-md-2">
              <label className="form-label small">Enrolled By</label>
              <input
                className="form-control"
                value={enrolledByFilter}
                onChange={(e) => setEnrolledByFilter(e.target.value)}
                placeholder="Enter Enroller ID"
              />
            </div>
          )}
          {isRegulatoryOfficer && siteOptions.length > 0 && (
            <div className="col-md-2">
              <label className="form-label small">Site</label>
              <select className="form-select" value={siteFilter} onChange={(e) => setSiteFilter(e.target.value)}>
                <option value="">All Sites</option>
                {siteOptions.map((s) => (
                  <option key={s.siteId} value={s.siteId}>
                    {s.siteName}
                  </option>
                ))}
              </select>
            </div>
          )}
          <div className="col-md-2 d-flex gap-2">
            {canSearch && (
              <button type="submit" className="btn btn-primary rounded-2 flex-grow-1 d-flex align-items-center justify-content-center gap-1">
                <FiSearch size={14} /> Search
              </button>
            )}
            <button
              type="button"
              className="btn btn-outline-secondary rounded-2"
              onClick={handleClear}
              title="Clear filters"
            >
              <FiX size={14} />
            </button>
          </div>
        </div>
        {isClientSideOnly && (
          <p className="small mb-0 mt-2" style={{ color: 'var(--lc-text-muted)' }}>
            Filters apply instantly to the full registry.
          </p>
        )}
      </form>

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
                  <th>Patient ID</th>
                  <th>Name</th>
                  <th>Gender</th>
                  <th>Phone</th>
                  <th>Status</th>
                  <th>Protocol</th>
                  <th>Enrolled By</th>
                </tr>
              </thead>
              <tbody>
                {visiblePatients.slice((currentPage - 1) * 10, currentPage * 10).map((patient) => (
                  <tr
                    key={patient.patientId}
                    onClick={canViewDetail ? () => navigate(`/patients/${patient.patientId}`) : undefined}
                    style={canViewDetail ? { cursor: 'pointer' } : undefined}
                  >
                    <td className="text-mono">{patient.patientId}</td>
                    <td>
                      {isMaskedPatient(patient) ? (
                        <span className="d-inline-flex align-items-center gap-1" style={{ color: 'var(--lc-text-muted)' }} title="Your role does not permit viewing identifying information">
                          <FiLock size={12} /> Masked
                        </span>
                      ) : (
                        patient.name
                      )}
                    </td>
                    <td>{patient.gender || '—'}</td>
                    <td className="text-mono">{patient.phoneNumber || '—'}</td>
                    <td>
                      <StatusBadge status={patient.enrollmentStatus} tone={PATIENT_STATUS_TONE[patient.enrollmentStatus]} />
                    </td>
                    <td>{patient.protocolTitle || '—'}</td>
                    <td className="text-mono">{patient.enrolledBy || '—'}</td>
                  </tr>
                ))}
                {!visiblePatients.length && (
                  <tr>
                    <td colSpan={7} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                      No patients match your filters.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
        <Pagination
          currentPage={currentPage}
          totalPages={Math.ceil(visiblePatients.length / 10)}
          onPageChange={setCurrentPage}
        />
      </div>

      <RegisterPatientModal
        open={registerOpen}
        onClose={() => setRegisterOpen(false)}
        onRegistered={handleRegistered}
      />
    </div>
  );
}

