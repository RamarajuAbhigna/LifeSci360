// List of all biospecimen samples for a specific patient.
import { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { FiArrowLeft, FiLayers } from 'react-icons/fi';
import { sampleService } from '../../services/sampleService';
import { patientService } from '../../services/patientService';
import { extractErrorMessage } from '../../utils/errors';
import { SAMPLE_STATUS_TONE } from '../../constants/sample';
import StatusBadge from '../../components/ui/StatusBadge';
import Pagination from '../../components/ui/Pagination';
import SampleDetailsModal from '../samples/components/SampleDetailsModal';

export default function PatientSamplesPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [patient, setPatient] = useState(null);
  const [samples, setSamples] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [currentPage, setCurrentPage] = useState(1);

  // Modal State
  const [detailsOpen, setDetailsOpen] = useState(false);
  const [selectedSampleId, setSelectedSampleId] = useState(null);

  useEffect(() => {
    const loadData = async () => {
      setLoading(true);
      setLoadError('');
      try {
        const patientData = await patientService.getById(id);
        setPatient(patientData);
        const samplesData = await sampleService.getByPatient(id);
        setSamples(samplesData);
      } catch (err) {
        setLoadError(extractErrorMessage(err, 'Could not load patient samples.'));
      } finally {
        setLoading(false);
      }
    };
    loadData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  if (loading) {
    return (
      <div className="container py-5 d-flex justify-content-center">
        <div className="spinner-border text-primary" role="status">
          <span className="visually-hidden">Loading…</span>
        </div>
      </div>
    );
  }

  return (
    <div className="container py-5">
      <button
        type="button"
        className="btn btn-sm rounded-2 d-flex align-items-center gap-2 mb-3"
        style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
        onClick={() => navigate(`/patients/${id}`)}
      >
        <FiArrowLeft size={14} /> Back to Patient
      </button>

      <div className="mb-4">
        <div className="mb-2">
          <h1 className="h4 mb-1">Samples for Patient {patient?.patientId}</h1>
          <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
            {patient?.firstName} {patient?.lastName} • DOB: {patient?.dateOfBirth}
          </p>
        </div>
      </div>

      {/* Samples Table */}
      <div className="glass-surface p-0">
        {loadError ? (
          <div className="alert alert-danger rounded-2 m-3 mb-0">{loadError}</div>
        ) : samples.length === 0 ? (
          <div className="text-center py-5">
            <FiLayers size={32} className="mb-2" style={{ color: 'var(--lc-text-muted)' }} />
            <p className="mb-0" style={{ color: 'var(--lc-text-muted)' }}>
              No samples found for this patient.
            </p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="divider-table mb-0">
              <thead>
                <tr>
                  <th>Sample ID</th>
                  <th>Protocol ID</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Site Name</th>
                  <th>Tests Requested</th>
                  <th>Collected Date</th>
                  <th>Collected By</th>
                  <th>Updated By</th>
                </tr>
              </thead>
              <tbody>
                {samples.slice((currentPage - 1) * 10, currentPage * 10).map((sample) => (
                  <tr key={sample.sampleId}>
                    <td className="text-mono small fw-semibold">
                      <button
                        type="button"
                        className="btn btn-link text-decoration-none p-0 small fw-bold text-mono"
                        style={{ color: 'var(--lc-primary)' }}
                        onClick={() => {
                          setSelectedSampleId(sample.sampleId);
                          setDetailsOpen(true);
                        }}
                      >
                        {sample.sampleId}
                      </button>
                    </td>
                    <td className="text-mono small">
                      <Link
                        to={`/protocols/${sample.protocolId}`}
                        className="text-decoration-none fw-semibold"
                        style={{ color: 'var(--lc-primary)' }}
                      >
                        {sample.protocolId}
                      </Link>
                    </td>
                    <td className="fw-semibold" style={{ color: 'var(--lc-primary)' }}>
                      {sample.sampleType}
                    </td>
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
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {!loadError && samples.length > 0 && (
          <Pagination
            currentPage={currentPage}
            totalPages={Math.ceil(samples.length / 10)}
            onPageChange={setCurrentPage}
          />
        )}
      </div>

      <SampleDetailsModal
        open={detailsOpen}
        sampleId={selectedSampleId}
        onClose={() => setDetailsOpen(false)}
      />
    </div>
  );
}
