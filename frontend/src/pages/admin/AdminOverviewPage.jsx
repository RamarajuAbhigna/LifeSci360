// Page view component for AdminOverviewPage.
import { useEffect, useState } from 'react';
import { FiUsers, FiMapPin, FiClipboard, FiActivity } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { userService } from '../../services/userService';
import { siteService } from '../../services/siteService';
import { protocolService } from '../../services/protocolService';
import { analyticsService } from '../../services/analyticsService';
import { PROTOCOL_STATUS_TONE } from '../../constants/protocol';
import { roleLabel } from '../../constants/roles';
import StatTile from '../../components/ui/StatTile';
import StatusBadge from '../../components/ui/StatusBadge';

export default function AdminOverviewPage() {
  const { user } = useAuth();
  const [users, setUsers] = useState([]);
  const [sites, setSites] = useState([]);
  const [protocols, setProtocols] = useState([]);
  const [studyProgress, setStudyProgress] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    setLoading(true);
    setLoadError('');
    Promise.all([
      userService.getAll().catch(() => []),
      siteService.getAll().catch(() => []),
      protocolService.search().catch(() => []),
      analyticsService.getDashboard().catch(() => null),
    ])
      .then(([usersData, sitesData, protocolsData, dashboard]) => {
        setUsers(usersData);
        setSites(sitesData);
        setProtocols(protocolsData);
        setStudyProgress(dashboard);
      })
      .catch((err) => setLoadError(extractErrorMessage(err, 'Could not load the admin overview.')))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="container py-5 d-flex justify-content-center">
        <div className="spinner-border text-primary" role="status">
          <span className="visually-hidden">Loading…</span>
        </div>
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="container py-5">
        <div className="alert alert-danger rounded-2">{loadError}</div>
      </div>
    );
  }

  const uniqueSites = Array.from(new Map(sites.map((s) => [s.siteId, s])).values());
  const roleCounts = users.reduce((acc, u) => {
    const label = roleLabel(u.roleName);
    acc[label] = (acc[label] || 0) + 1;
    return acc;
  }, {});

  return (
    <div className="container py-5">
      <div className="mb-4">
        <h1 className="h4 mb-1">Welcome, {user?.firstName}</h1>
        <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
          System-wide overview
        </p>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-6 col-lg-3">
          <StatTile icon={FiUsers} label="Total Users" value={users.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiMapPin} label="Total Sites" value={uniqueSites.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiClipboard} label="Total Protocols" value={protocols.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiActivity} label="Active Studies" value={studyProgress?.activeStudies || 0} />
        </div>
      </div>

      <div className="row g-4">
        <div className="col-lg-4">
          <div className="glass-card">
            <h2 className="h6 mb-3">Users by Role</h2>
            {Object.keys(roleCounts).length ? (
              <ul className="list-unstyled mb-0 d-flex flex-column gap-2">
                {Object.entries(roleCounts).map(([label, count]) => (
                  <li key={label} className="d-flex justify-content-between align-items-center">
                    <span>{label}</span>
                    <span className="text-mono small" style={{ color: 'var(--lc-text-muted)' }}>
                      {count}
                    </span>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
                No users found.
              </p>
            )}
          </div>
        </div>

        <div className="col-lg-8">
          <div className="glass-surface p-0">
            <div className="p-3" style={{ borderBottom: '1px solid var(--lc-border)' }}>
              <h2 className="h6 mb-0">All Protocols</h2>
            </div>
            <div className="table-responsive">
              <table className="divider-table mb-0">
                <thead>
                  <tr>
                    <th>Protocol ID</th>
                    <th>Title</th>
                    <th>Phase</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {protocols.slice(0, 10).map((p) => (
                    <tr key={p.protocolId}>
                      <td className="text-mono">{p.protocolId}</td>
                      <td>{p.title}</td>
                      <td>{p.phase}</td>
                      <td>
                        <StatusBadge status={p.status} tone={PROTOCOL_STATUS_TONE[p.status]} />
                      </td>
                    </tr>
                  ))}
                  {!protocols.length && (
                    <tr>
                      <td colSpan={4} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                        No protocols found.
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

