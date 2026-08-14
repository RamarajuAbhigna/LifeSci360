// Research Scientist dashboard displaying oversight metrics and quick links.
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { FiClipboard, FiCheckCircle, FiClock, FiFolder, FiEye } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { protocolService } from '../../services/protocolService';
import { sampleService } from '../../services/sampleService';
import { labResultService } from '../../services/labResultService';
import { PROTOCOL_STATUS_TONE } from '../../constants/protocol';
import { LAB_RESULT_SEVERITY_TONE } from '../../constants/labResult';
import StatTile from '../../components/ui/StatTile';
import StatusBadge from '../../components/ui/StatusBadge';

export default function ResearchScientistOverviewPage() {
  const { user } = useAuth();
  const [myProtocols, setMyProtocols] = useState([]);
  const [samples, setSamples] = useState([]);
  const [pendingResults, setPendingResults] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  // Helper check matching creator by username OR full name
  const isCreator = (protocol) => {
    if (!user || !protocol?.createdBy) return false;
    const cb = protocol.createdBy.toLowerCase().trim();
    const username = (user.username || '').toLowerCase().trim();
    const fullName = `${user.firstName || ''} ${user.lastName || ''}`.trim().toLowerCase();
    const name = (user.name || '').toLowerCase().trim();
    return cb === username || cb === fullName || cb === name;
  };

  useEffect(() => {
    const loadDashboard = async () => {
      setLoading(true);
      setLoadError('');
      try {
        const [protocolsData, samplesData, pendingData] = await Promise.all([
          protocolService.search().catch(() => []),
          sampleService.search().catch(() => []),
          labResultService.getByStatus('PENDING').catch(() => []),
        ]);

        // Filter user protocols cleanly using flexible name matching
        const userProtocols = (protocolsData || []).filter(isCreator);
        setMyProtocols(userProtocols);
        setSamples(samplesData || []);
        setPendingResults(pendingData || []);
      } catch (err) {
        setLoadError(extractErrorMessage(err, 'Could not load your overview.'));
      } finally {
        setLoading(false);
      }
    };

    if (user) {
      loadDashboard();
    }
  }, [user]);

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

  const activeProtocols = myProtocols.filter((p) => p.status === 'ACTIVE');

  return (
    <div className="container py-5">
      <div className="mb-4">
        <h1 className="h4 mb-1">Welcome, {user?.firstName}</h1>
        <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
          Research Scientist overview
        </p>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-6 col-lg-3">
          <StatTile icon={FiFolder} label="My Protocols" value={myProtocols.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiClipboard} label="Active (Mine)" value={activeProtocols.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiClock} label="Pending Lab Reviews" value={pendingResults.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiCheckCircle} label="Total Samples" value={samples.length} />
        </div>
      </div>

      <div className="row g-4">
        {/* Left Column: Protocols List */}
        <div className="col-lg-5">
          <div className="glass-surface p-0">
            <div className="p-3 d-flex align-items-center justify-content-between" style={{ borderBottom: '1px solid var(--lc-border)' }}>
              <h2 className="h6 mb-0">My Protocols</h2>
              <Link to="/protocols" className="small text-decoration-none" style={{ color: 'var(--lc-primary)' }}>
                View All
              </Link>
            </div>
            <div className="table-responsive">
              <table className="divider-table mb-0">
                <thead>
                  <tr>
                    <th>Protocol ID</th>
                    <th>Title</th>
                    <th>Status</th>
                    <th className="text-end">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {myProtocols.slice(0, 10).map((p) => (
                    <tr key={p.protocolId}>
                      <td className="text-mono small fw-semibold">
                        <Link to={`/protocols/${p.protocolId}`} className="text-decoration-none" style={{ color: 'var(--lc-primary)' }}>
                          {p.protocolId}
                        </Link>
                      </td>
                      <td className="small text-truncate" style={{ maxWidth: 140 }} title={p.title}>
                        {p.title}
                      </td>
                      <td>
                        <StatusBadge status={p.status} tone={PROTOCOL_STATUS_TONE[p.status]} />
                      </td>
                      <td className="text-end">
                        <Link
                          to={`/protocols/${p.protocolId}`}
                          className="btn btn-xs btn-outline-primary rounded-1 px-2 py-0.5"
                        >
                          View
                        </Link>
                      </td>
                    </tr>
                  ))}
                  {!myProtocols.length && (
                    <tr>
                      <td colSpan={4} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                        No protocols created by you yet.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        {/* Right Column: Pending Reviews */}
        <div className="col-lg-7">
          <div className="glass-surface p-0">
            <div className="p-3 d-flex align-items-center justify-content-between" style={{ borderBottom: '1px solid var(--lc-border)' }}>
              <h2 className="h6 mb-0">Pending Lab Result Reviews</h2>
              <Link to="/lab-results" className="small text-decoration-none" style={{ color: 'var(--lc-primary)' }}>
                View All
              </Link>
            </div>
            <div className="table-responsive">
              <table className="divider-table mb-0">
                <thead>
                  <tr>
                    <th>Result ID</th>
                    <th>Sample ID</th>
                    <th>Test Type</th>
                    <th>Severity</th>
                    <th className="text-end">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {pendingResults.slice(0, 10).map((r) => (
                    <tr key={r.resultId}>
                      <td className="text-mono small fw-semibold">{r.resultId}</td>
                      <td className="text-mono small">{r.sampleId}</td>
                      <td className="small fw-semibold">{r.testName || r.testType?.replaceAll('_', ' ')}</td>
                      <td>
                        <StatusBadge status={r.severity} tone={LAB_RESULT_SEVERITY_TONE[r.severity]} />
                      </td>
                      <td className="text-end">
                        <Link to="/lab-results" className="btn btn-xs btn-outline-primary rounded-1 px-2 py-0.5">
                          Review
                        </Link>
                      </td>
                    </tr>
                  ))}
                  {!pendingResults.length && (
                    <tr>
                      <td colSpan={5} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                        No pending lab result reviews.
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