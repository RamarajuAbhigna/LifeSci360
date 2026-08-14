// Modal dialog showing biospecimen details, collections, and linked results.
import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import { FiPlus, FiFileText } from 'react-icons/fi';
import { sampleService } from '../../../services/sampleService';
import { labResultService } from '../../../services/labResultService';
import { extractErrorMessage } from '../../../utils/errors';
import { LAB_RESULT_RECORD_ROLES, LAB_RESULT_REVIEW_ROLES, LAB_RESULT_STATUS_TONE, LAB_RESULT_SEVERITY_TONE } from '../../../constants/labResult';
import { SAMPLE_STATUS_TONE } from '../../../constants/sample';
import Modal from '../../../components/ui/Modal';
import StatusBadge from '../../../components/ui/StatusBadge';
import HasRole from '../../../components/security/HasRole';
import RecordLabResultModal from '../../lab-results/components/RecordLabResultModal';
import ReviewLabResultModal from '../../lab-results/components/ReviewLabResultModal';
import { useAuth } from '../../../context/AuthContext';

export default function SampleDetailsModal({ open, sampleId, onClose }) {
  const { user } = useAuth();
  const [sample, setSample] = useState(null);
  const [labResults, setLabResults] = useState([]);
  const [loading, setLoading] = useState(false);
  const [resultsLoading, setResultsLoading] = useState(false);
  const [error, setError] = useState('');

  // Nested Modals state
  const [recordOpen, setRecordOpen] = useState(false);
  const [reviewOpen, setReviewOpen] = useState(false);
  const [selectedResult, setSelectedResult] = useState(null);

  const loadSampleDetails = async () => {
    if (!sampleId) return;
    setLoading(true);
    setError('');
    try {
      const data = await sampleService.getById(sampleId);
      setSample(data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch sample details.'));
    } finally {
      setLoading(false);
    }
  };

  const loadLabResults = async () => {
    if (!sampleId) return;
    setResultsLoading(true);
    try {
      const results = await labResultService.getBySample(sampleId);
      setLabResults(results);
    } catch (err) {
      console.error('Failed to load lab results for sample:', err);
    } finally {
      setResultsLoading(false);
    }
  };

  useEffect(() => {
    if (open && sampleId) {
      loadSampleDetails();
      loadLabResults();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, sampleId]);

  const handleRecordCreated = (created) => {
    setRecordOpen(false);
    toast.success(`Lab result ${created.resultId} recorded successfully.`);
    loadLabResults();
  };

  const handleReviewCompleted = (updated) => {
    setReviewOpen(false);
    toast.success(`Lab result ${updated.resultId} has been ${updated.status}.`);
    loadLabResults();
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Sample Details — ${sampleId}`}
      size="lg"
      footer={
        <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
          Close
        </button>
      }
    >
      {loading ? (
        <div className="d-flex justify-content-center py-5">
          <div className="spinner-border text-primary" role="status">
            <span className="visually-hidden">Loading…</span>
          </div>
        </div>
      ) : error ? (
        <div className="alert alert-danger rounded-2">{error}</div>
      ) : (
        <div>
          {/* Metadata Display */}
          <div className="row g-3 mb-4 p-3 glass-surface-alt">
            <div className="col-sm-4 col-md-3">
              <label className="text-muted small d-block">Sample ID</label>
              <span className="text-mono fw-semibold">{sample?.sampleId}</span>
            </div>
            <div className="col-sm-4 col-md-3">
              <label className="text-muted small d-block">Patient ID</label>
              <span className="text-mono fw-semibold">{sample?.patientId || <span className="text-muted fst-italic">Deleted Patient</span>}</span>
            </div>
            <div className="col-sm-4 col-md-3">
              <label className="text-muted small d-block">Protocol ID</label>
              <span className="text-mono fw-semibold">{sample?.protocolId}</span>
            </div>
            <div className="col-sm-4 col-md-3">
              <label className="text-muted small d-block">Type</label>
              <span className="fw-semibold" style={{ color: 'var(--lc-primary)' }}>{sample?.sampleType}</span>
            </div>
            <div className="col-sm-4 col-md-3">
              <label className="text-muted small d-block">Status</label>
              {sample?.status && (
                <StatusBadge status={sample.status} tone={SAMPLE_STATUS_TONE[sample.status]} className="py-0 px-2" />
              )}
            </div>
            <div className="col-sm-4 col-md-3">
              <label className="text-muted small d-block">Site Name</label>
              <span>{sample?.siteName || sample?.siteId || '—'}</span>
            </div>
            <div className="col-sm-4 col-md-3">
              <label className="text-muted small d-block">Collected Date</label>
              <span>{sample?.collectedDate || 'Pending'}</span>
            </div>
            <div className="col-sm-4 col-md-3">
              <label className="text-muted small d-block">Collected By</label>
              <span className="text-mono small">{sample?.collectedBy || '—'}</span>
            </div>
            <div className="col-sm-4 col-md-3">
              <label className="text-muted small d-block">Updated By</label>
              <span className="text-mono small">{sample?.updatedBy || '—'}</span>
            </div>
            <div className="col-12">
              <label className="text-muted small d-block">Tests Requested</label>
              <span className="small">{sample?.requestedTests || '—'}</span>
            </div>
          </div>

          {/* Nested Lab Results Section */}
          <div className="d-flex align-items-center justify-content-between mb-2">
            <h4 className="h6 mb-0 text-uppercase" style={{ letterSpacing: '0.05em', color: 'var(--lc-text-muted)' }}>
              Laboratory Test Results
            </h4>
            <HasRole roles={LAB_RESULT_RECORD_ROLES}>
              {sample?.status !== 'REQUESTED' && sample?.status !== 'REJECTED' && sample?.status !== 'DISPOSED' && (
                <button
                  type="button"
                  className="btn btn-xs btn-outline-primary rounded-2 d-flex align-items-center gap-1"
                  onClick={() => setRecordOpen(true)}
                >
                  <FiPlus size={12} /> Record Lab Result
                </button>
              )}
            </HasRole>
          </div>

          <div className="glass-surface p-0">
            {resultsLoading ? (
              <div className="d-flex justify-content-center py-4">
                <div className="spinner-border spinner-border-sm text-primary" role="status">
                  <span className="visually-hidden">Loading…</span>
                </div>
              </div>
            ) : labResults.length === 0 ? (
              <div className="text-center py-4 text-muted small">
                <FiFileText size={24} className="mb-2" style={{ color: 'var(--lc-text-muted)' }} />
                <div>No laboratory results recorded for this sample.</div>
              </div>
            ) : (
              <div className="table-responsive">
                <table className="divider-table mb-0" style={{ fontSize: '0.85rem' }}>
                   <thead>
                     <tr>
                       <th>Result ID</th>
                       <th>Test Type</th>
                       <th>Value</th>
                       <th>Date</th>
                       <th>Severity</th>
                       <th>Status</th>
                       {user?.roleName !== 'ROLE_ADMIN' && <th className="text-end">Actions</th>}
                     </tr>
                   </thead>
                  <tbody>
                    {labResults.map((res) => (
                      <tr key={res.resultId}>
                        <td className="text-mono small fw-semibold">{res.resultId}</td>
                        <td className="fw-semibold">{res.testType.replaceAll('_', ' ')}</td>
                        <td className="fw-bold">{res.resultValue}</td>
                        <td>{res.resultDate ? new Date(res.resultDate).toLocaleString() : '—'}</td>
                        <td>
                          <StatusBadge status={res.severity} tone={LAB_RESULT_SEVERITY_TONE[res.severity]} className="py-0 px-2" />
                        </td>
                         <td>
                           <StatusBadge status={res.status} tone={LAB_RESULT_STATUS_TONE[res.status]} className="py-0 px-2" />
                         </td>
                         {user?.roleName !== 'ROLE_ADMIN' && (
                         <td className="text-end">
                           {res.status === 'PENDING' && (
                             <HasRole roles={LAB_RESULT_REVIEW_ROLES}>
                               {res.protocolCreatedBy === user?.username && (
                                 <button
                                   type="button"
                                   className="btn btn-xs btn-outline-primary rounded-1 px-2 py-0.5"
                                   onClick={() => {
                                     setSelectedResult(res);
                                     setReviewOpen(true);
                                   }}
                                 >
                                   Review
                                 </button>
                               )}
                             </HasRole>
                           )}
                         </td>
                         )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Nested Modals */}
      <RecordLabResultModal
        open={recordOpen}
        preselectedSampleId={sampleId}
        onClose={() => setRecordOpen(false)}
        onCreated={handleRecordCreated}
      />

      <ReviewLabResultModal
        open={reviewOpen}
        result={selectedResult}
        onClose={() => setReviewOpen(false)}
        onReviewed={handleReviewCompleted}
      />
    </Modal>
  );
}

