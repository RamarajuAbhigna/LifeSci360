// Investigator dashboard showing patient care stats and access scopes.
import { useEffect, useState } from 'react';
import { FiClipboard, FiMapPin, FiUserCheck, FiUsers } from 'react-icons/fi';
import { investigatorService } from '../../services/investigatorService';
import { extractErrorMessage } from '../../utils/errors';
import { useAuth } from '../../context/AuthContext';
import { PATIENT_STATUS_TONE } from '../../constants/patient';
import StatusBadge from '../../components/ui/StatusBadge';
import StatTile from '../../components/ui/StatTile';

// Backend placeholder sentinels returned when a collection is empty (see
// UserService.getInvestigatorOverview) — filtered out before display rather
// than rendered as if they were real rows.
const isPlaceholder = (id) => !id || id === 'N/A' || id.startsWith('No ');

export default function InvestigatorOverviewPage() {
  const { user } = useAuth();
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    if (!user?.id) return;
    setLoading(true);
    setLoadError('');
    investigatorService
      .getOverview(user.id)
      .then(setOverview)
      .catch((err) => setLoadError(extractErrorMessage(err, 'Could not load your overview.')))
      .finally(() => setLoading(false));
  }, [user?.id]);

  if (loading) {
    return (
      <div className="container py-5 d-flex justify-content-center">
        <div className="spinner-border text-primary" role="status">
          <span className="visually-hidden">Loading…</span>
        </div>
      </div>
    );
  }

  if (loadError || !overview) {
    return (
      <div className="container py-5">
        <div className="alert alert-danger rounded-2">{loadError || 'Overview not available.'}</div>
      </div>
    );
  }

  const protocols = (overview.protocols || []).filter((p) => !isPlaceholder(p.protocolId));
  const patients = (overview.patients || []).filter((p) => !isPlaceholder(p.patientId));
  const hasSite = overview.site && !isPlaceholder(overview.site.siteId);
  const activePatients = patients.filter((p) => ['ACTIVE', 'ENROLLED'].includes(p.enrollmentStatus));
  const totalVisits = patients.reduce((sum, p) => sum + (p.visits?.length || 0), 0);

  return (
    <div className="container py-5">
      <div className="mb-4">
        <h1 className="h4 mb-1">Welcome, {overview.investigatorName}</h1>
        <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
          {overview.investigatorId}
        </p>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-6 col-lg-3">
          <StatTile icon={FiClipboard} label="Assigned Protocols" value={protocols.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiUsers} label="Enrolled Patients" value={patients.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiUserCheck} label="Active / Enrolled" value={activePatients.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiMapPin} label="Scheduled Visits" value={totalVisits} />
        </div>
      </div>

      <div className="row g-4">
        <div className="col-lg-4">
          <div className="glass-card mb-4">
            <h2 className="h6 mb-3">Assigned Site</h2>
            {hasSite ? (
              <>
                <div className="fw-semibold">{overview.site.siteName}</div>
                <div className="text-mono small" style={{ color: 'var(--lc-text-muted)' }}>
                  {overview.site.siteId}
                </div>
              </>
            ) : (
              <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
                No site currently assigned.
              </p>
            )}
          </div>

          <div className="glass-card">
            <h2 className="h6 mb-3">Assigned Protocols</h2>
            {protocols.length ? (
              <ul className="list-unstyled mb-0 d-flex flex-column gap-2">
                {protocols.map((p) => (
                  <li key={p.protocolId} className="d-flex justify-content-between align-items-center">
                    <span>{p.title}</span>
                    <span className="text-mono small" style={{ color: 'var(--lc-text-muted)' }}>
                      {p.protocolId}
                    </span>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
                No protocols currently assigned.
              </p>
            )}
          </div>
        </div>

        <div className="col-lg-8">
          <div className="glass-surface p-0">
            <div className="p-3" style={{ borderBottom: '1px solid var(--lc-border)' }}>
              <h2 className="h6 mb-0">My Patients</h2>
            </div>
            <div className="table-responsive">
              <table className="divider-table mb-0">
                <thead>
                  <tr>
                    <th>Patient ID</th>
                    <th>Name</th>
                    <th>Status</th>
                    <th>Protocol</th>
                    <th>Visits</th>
                  </tr>
                </thead>
                <tbody>
                  {patients.map((p) => (
                    <tr key={p.patientId}>
                      <td className="text-mono">{p.patientId}</td>
                      <td>{p.name}</td>
                      <td>
                        <StatusBadge status={p.enrollmentStatus} tone={PATIENT_STATUS_TONE[p.enrollmentStatus]} />
                      </td>
                      <td>{p.protocolTitle || '—'}</td>
                      <td>{p.visits?.length ?? '—'}</td>
                    </tr>
                  ))}
                  {!patients.length && (
                    <tr>
                      <td colSpan={5} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                        No patients enrolled under your protocols yet.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

