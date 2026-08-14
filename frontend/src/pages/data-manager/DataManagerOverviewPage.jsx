// Data Manager dashboard offering data oversight metrics and shortcuts.
import { useEffect, useState } from 'react';
import { FiUsers, FiClipboard, FiPackage, FiTrendingUp } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { patientService } from '../../services/patientService';
import { protocolService } from '../../services/protocolService';
import { sampleService } from '../../services/sampleService';
import { analyticsService } from '../../services/analyticsService';
import { PATIENT_STATUS_TONE } from '../../constants/patient';
import StatTile from '../../components/ui/StatTile';
import StatusBadge from '../../components/ui/StatusBadge';

export default function DataManagerOverviewPage() {
  const { user } = useAuth();
  const [patients, setPatients] = useState([]);
  const [protocols, setProtocols] = useState([]);
  const [samples, setSamples] = useState([]);
  const [kpiSummary, setKpiSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    setLoading(true);
    setLoadError('');
    Promise.all([
      patientService.getAll().catch(() => []),
      protocolService.search().catch(() => []),
      sampleService.search().catch(() => []),
      analyticsService.getKPISummary().catch(() => null),
    ])
      .then(([patientsData, protocolsData, samplesData, kpis]) => {
        setPatients(patientsData);
        setProtocols(protocolsData);
        setSamples(samplesData);
        setKpiSummary(kpis);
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

  return (
    <div className="container py-5">
      <div className="mb-4">
        <h1 className="h4 mb-1">Welcome, {user?.firstName}</h1>
        <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
          Data Manager overview
        </p>
      </div>

      <div className="row g-3 mb-4">
        <div className="col-6 col-lg-3">
          <StatTile icon={FiUsers} label="Total Patients" value={patients.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiClipboard} label="Total Protocols" value={protocols.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiPackage} label="Total Samples" value={samples.length} />
        </div>
        <div className="col-6 col-lg-3">
          <StatTile icon={FiTrendingUp} label="Enrollment Rate" value={`${(kpiSummary?.enrollmentRate || 0).toFixed(1)}%`} />
        </div>
      </div>

      <div className="row g-4">
        <div className="col-lg-12">
          <div className="glass-surface p-0">
            <div className="p-3" style={{ borderBottom: '1px solid var(--lc-border)' }}>
              <h2 className="h6 mb-0">Patients</h2>
            </div>
            <div className="table-responsive">
              <table className="divider-table mb-0">
                <thead>
                  <tr>
                    <th>Patient ID</th>
                    <th>Name</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {patients.slice(0, 10).map((p) => (
                    <tr key={p.patientId}>
                      <td className="text-mono">{p.patientId}</td>
                      <td>{p.name}</td>
                      <td>
                        <StatusBadge status={p.enrollmentStatus} tone={PATIENT_STATUS_TONE[p.enrollmentStatus]} />
                      </td>
                    </tr>
                  ))}
                  {!patients.length && (
                    <tr>
                      <td colSpan={3} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                        No patients found.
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

