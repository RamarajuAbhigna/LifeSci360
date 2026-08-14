// List of all laboratory results for a specific patient.
import { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { FiArrowLeft, FiFileText } from 'react-icons/fi';
import { labResultService } from '../../services/labResultService';
import { patientService } from '../../services/patientService';
import { extractErrorMessage } from '../../utils/errors';
import { LAB_RESULT_STATUS_TONE, LAB_RESULT_SEVERITY_TONE } from '../../constants/labResult';
import StatusBadge from '../../components/ui/StatusBadge';
import Pagination from '../../components/ui/Pagination';
import LabResultDetailsModal from '../lab-results/components/LabResultDetailsModal';
import SampleDetailsModal from '../samples/components/SampleDetailsModal';

export default function PatientLabResultsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [patient, setPatient] = useState(null);
  const [results, setResults] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [currentPage, setCurrentPage] = useState(1);

  // Modals State
  const [resultDetailsOpen, setResultDetailsOpen] = useState(false);
  const [sampleDetailsOpen, setSampleDetailsOpen] = useState(false);
  const [selectedResultId, setSelectedResultId] = useState(null);
  const [selectedSampleId, setSelectedSampleId] = useState(null);

  useEffect(() => {
    const loadData = async () => {
      setLoading(true);
      setLoadError('');
      try {
        const patientData = await patientService.getById(id);
        setPatient(patientData);
        const resultsData = await labResultService.getByPatient(id);
        setResults(resultsData);
      } catch (err) {
        setLoadError(extractErrorMessage(err, 'Could not load patient lab results.'));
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
          <h1 className="h4 mb-1">Lab Results for Patient {patient?.patientId}</h1>
          <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
            {patient?.firstName} {patient?.lastName} • DOB: {patient?.dateOfBirth}
          </p>
        </div>
      </div>

      {/* Lab Results Table */}
      <div className="glass-surface p-0">
        {loadError ? (
          <div className="alert alert-danger rounded-2 m-3 mb-0">{loadError}</div>
        ) : results.length === 0 ? (
          <div className="text-center py-5">
            <FiFileText size={32} className="mb-2" style={{ color: 'var(--lc-text-muted)' }} />
            <p className="mb-0" style={{ color: 'var(--lc-text-muted)' }}>
              No lab results found for this patient.
            </p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="divider-table mb-0">
              <thead>
                <tr>
                  <th>Result ID</th>
                  <th>Sample ID</th>
                  <th>Protocol ID</th>
                  <th>Test Type</th>
                  <th>Value</th>
                  <th>Date</th>
                  <th>Severity</th>
                  <th>Status</th>
                  <th>Remarks</th>
                </tr>
              </thead>
              <tbody>
                {results.slice((currentPage - 1) * 10, currentPage * 10).map((res) => (
                  <tr key={res.resultId}>
                    {/* Clickable Result ID -> Opens LabResultDetailsModal */}
                    <td className="text-mono small fw-semibold">
                      <button
                        type="button"
                        className="btn btn-link text-decoration-none p-0 small fw-bold text-mono"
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
                    <td className="text-mono small">
                      <button
                        type="button"
                        className="btn btn-link text-decoration-none p-0 small fw-bold text-mono"
                        style={{ color: 'var(--lc-primary)' }}
                        onClick={() => {
                          setSelectedSampleId(res.sampleId);
                          setSampleDetailsOpen(true);
                        }}
                      >
                        {res.sampleId}
                      </button>
                    </td>

                    <td className="text-mono small">
                      <Link
                        to={`/protocols/${res.protocolId}`}
                        className="text-decoration-none fw-semibold"
                        style={{ color: 'var(--lc-primary)' }}
                      >
                        {res.protocolId}
                      </Link>
                    </td>
                    <td className="fw-semibold">{res.testName || res.testType?.replaceAll('_', ' ')}</td>
                    <td className="fw-bold">{res.resultValue}</td>
                    <td className="small">{res.resultDate ? new Date(res.resultDate).toLocaleString() : '—'}</td>
                    <td>
                      <StatusBadge status={res.severity} tone={LAB_RESULT_SEVERITY_TONE[res.severity]} />
                    </td>
                    <td>
                      <StatusBadge status={res.status} tone={LAB_RESULT_STATUS_TONE[res.status]} />
                    </td>
                    <td className="small text-truncate" style={{ maxWidth: 150 }} title={res.remarks}>
                      {res.remarks || <span style={{ color: 'var(--lc-text-muted)' }}>—</span>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {!loadError && results.length > 0 && (
          <Pagination
            currentPage={currentPage}
            totalPages={Math.ceil(results.length / 10)}
            onPageChange={setCurrentPage}
          />
        )}
      </div>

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
