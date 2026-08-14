// Lab Technician dashboard showing assigned site stats and actions.
import { useEffect, useState } from 'react';
import { FiPackage, FiClock, FiCheckCircle, FiAlertCircle } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { sampleService } from '../../services/sampleService';
import { labResultService } from '../../services/labResultService';
import { SAMPLE_STATUS_TONE } from '../../constants/sample';
import StatTile from '../../components/ui/StatTile';
import StatusBadge from '../../components/ui/StatusBadge';

export default function LabTechnicianOverviewPage() {
  const { user } = useAuth();
  const [samples, setSamples] = useState([]);
  const [pendingResults, setPendingResults] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    setLoading(true);
    setLoadError('');
    Promise.all([
      sampleService.search().catch(() => []),
      labResultService.getByStatus('PENDING').catch(() => []),
    ])
      .then(([samplesData, pendingData]) => {
        setSamples(samplesData);
        setPendingResults(pendingData);
      })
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

  const actionableSamples = samples.filter((s) => ['REQUESTED', 'COLLECTED', 'PROCESSING'].includes(s.status));
  const analyzedSamples = samples.filter((s) => s.status === 'ANALYZED');

  return (
    <div className="container py-5">
      <div className="mb-4">
        <h1 className="h4 mb-1">Welcome, {user?.firstName}</h1>
        <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
          Lab Technician overview
        </p>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-6 col-lg-3">
          <StatTile icon={FiPackage} label="Total Samples" value={samples.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiClock} label="Needs Action" value={actionableSamples.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiCheckCircle} label="Analyzed" value={analyzedSamples.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiAlertCircle} label="Pending Lab Reviews" value={pendingResults.length} />
        </div>
      </div>

      <div className="row g-4">
        <div className="col-lg-12">
          <div className="glass-surface p-0">
            <div className="p-3" style={{ borderBottom: '1px solid var(--lc-border)' }}>
              <h2 className="h6 mb-0">Samples Needing Action</h2>
            </div>
            <div className="table-responsive">
              <table className="divider-table mb-0">
                <thead>
                  <tr>
                    <th>Sample ID</th>
                    <th>Patient ID</th>
                    <th>Sample Type</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {actionableSamples.slice(0, 10).map((s) => (
                    <tr key={s.sampleId}>
                      <td className="text-mono">{s.sampleId}</td>
                      <td className="text-mono">{s.patientId}</td>
                      <td>{s.sampleType}</td>
                      <td>
                        <StatusBadge status={s.status} tone={SAMPLE_STATUS_TONE[s.status]} />
                      </td>
                    </tr>
                  ))}
                  {!actionableSamples.length && (
                    <tr>
                      <td colSpan={4} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                        No samples currently need action.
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

