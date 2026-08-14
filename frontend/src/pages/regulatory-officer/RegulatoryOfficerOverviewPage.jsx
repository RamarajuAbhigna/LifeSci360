// Regulatory Officer dashboard displaying overview compliance metrics.
import { useEffect, useState } from 'react';
import { FiActivity, FiAlertCircle, FiFolderMinus, FiShield } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { complianceService } from '../../services/complianceService';
import { RISK_LEVEL_TONE } from '../../constants/compliance';
import StatTile from '../../components/ui/StatTile';
import StatusBadge from '../../components/ui/StatusBadge';

export default function RegulatoryOfficerOverviewPage() {
  const { user } = useAuth();
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    setLoading(true);
    setLoadError('');
    complianceService
      .getDashboard({ scope: 'GLOBAL' })
      .then(setDashboard)
      .catch((err) => setLoadError(extractErrorMessage(err, 'Could not load your overview.')))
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

  return (
    <div className="container py-5">
      <div className="mb-4">
        <h1 className="h4 mb-1">Welcome, {user?.firstName}</h1>
        <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
          Regulatory Officer overview
        </p>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-6 col-lg-3">
          <StatTile icon={FiShield} label="Compliance Score" value={`${dashboard?.overallComplianceScore || 0}%`} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiActivity} label="Active Studies" value={dashboard?.activeStudiesCount || 0} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiAlertCircle} label="Studies with Issues" value={dashboard?.studiesWithIssuesCount || 0} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiFolderMinus} label="Pending Filings" value={dashboard?.pendingRegulatoryActionsCount || 0} />
        </div>
      </div>

      <div className="row g-4">
        <div className="col-lg-4">
          <div className="glass-card">
            <h2 className="h6 mb-3">Compliance Domain Index</h2>
            <ul className="list-unstyled mb-0 d-flex flex-column gap-2">
              <li className="d-flex justify-content-between align-items-center">
                <span>Missing Protocol Docs</span>
                <span className="text-mono small">{dashboard?.protocolsMissingDocs || 0}</span>
              </li>
              <li className="d-flex justify-content-between align-items-center">
                <span>Missed Visits</span>
                <span className="text-mono small">{dashboard?.missedVisits || 0}</span>
              </li>
              <li className="d-flex justify-content-between align-items-center">
                <span>Critical Safety Alerts</span>
                <span className="text-mono small">{dashboard?.criticalLabResults || 0}</span>
              </li>
            </ul>
          </div>
        </div>

        <div className="col-lg-8">
          <div className="glass-surface p-0">
            <div className="p-3" style={{ borderBottom: '1px solid var(--lc-border)' }}>
              <h2 className="h6 mb-0">Identified Compliance Issues</h2>
            </div>
            <div className="table-responsive">
              <table className="divider-table mb-0">
                <thead>
                  <tr>
                    <th>Issue</th>
                    <th>Severity</th>
                  </tr>
                </thead>
                <tbody>
                  {(dashboard?.complianceIssues || []).slice(0, 10).map((issue, idx) => (
                    <tr key={idx}>
                      <td>{issue.issue}</td>
                      <td>
                        <StatusBadge status={issue.severity} tone={RISK_LEVEL_TONE[issue.severity]} />
                      </td>
                    </tr>
                  ))}
                  {!(dashboard?.complianceIssues || []).length && (
                    <tr>
                      <td colSpan={2} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                        No active compliance issues detected.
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

