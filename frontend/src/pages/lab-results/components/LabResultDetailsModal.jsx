// Modal dialog showing full details of a specific laboratory test result.
import { useEffect, useState } from 'react';
import { labResultService } from '../../../services/labResultService';
import { sampleService } from '../../../services/sampleService';
import { extractErrorMessage } from '../../../utils/errors';
import { LAB_RESULT_STATUS_TONE, LAB_RESULT_SEVERITY_TONE } from '../../../constants/labResult';
import Modal from '../../../components/ui/Modal';
import StatusBadge from '../../../components/ui/StatusBadge';

export default function LabResultDetailsModal({ open, resultId, onClose }) {
  const [result, setResult] = useState(null);
  const [sample, setSample] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!open || !resultId) return;

    const loadData = async () => {
      setLoading(true);
      setError('');
      try {
        const resultData = await labResultService.getById(resultId);
        setResult(resultData);

        if (resultData?.sampleId) {
          const sampleData = await sampleService.getById(resultData.sampleId);
          setSample(sampleData);
        }
      } catch (err) {
        setError(extractErrorMessage(err, 'Could not load lab result details.'));
      } finally {
        setLoading(false);
      }
    };

    loadData();
  }, [open, resultId]);

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Lab Result Details — ${resultId || ''}`}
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
      ) : result ? (
        <div>
          {/* Header Status Bar */}
          <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-3 pb-2 border-bottom">
            <div>
              <h5 className="h6 mb-1">{result.testName || result.testType?.replaceAll('_', ' ')}</h5>
              <p className="mb-0 small text-mono text-muted">Result ID: {result.resultId}</p>
            </div>
            <div className="d-flex gap-2">
              <StatusBadge status={result.severity} tone={LAB_RESULT_SEVERITY_TONE[result.severity]} />
              <StatusBadge status={result.status} tone={LAB_RESULT_STATUS_TONE[result.status]} />
            </div>
          </div>

          {/* Test Findings Section */}
          <div className="p-3 mb-4 rounded-2" style={{ background: 'var(--lc-surface-alt, rgba(0,0,0,0.02))', border: '1px solid var(--lc-border)' }}>
            <h6 className="text-uppercase small fw-bold mb-3" style={{ color: 'var(--lc-text-muted)', letterSpacing: '0.05em' }}>
              Test Findings
            </h6>
            <div className="row g-3">
              <div className="col-md-4">
                <label className="text-muted small d-block">Measured Value</label>
                <span className="fw-bold fs-5" style={{ color: 'var(--lc-primary)' }}>{result.resultValue}</span>
              </div>
              <div className="col-md-4">
                <label className="text-muted small d-block">Result Date</label>
                <span className="small">{result.resultDate ? new Date(result.resultDate).toLocaleString() : 'Pending'}</span>
              </div>
              <div className="col-md-4">
                <label className="text-muted small d-block">Recorded By</label>
                <span className="text-mono small fw-semibold">{result.recordedBy || '—'}</span>
              </div>
              <div className="col-12">
                <label className="text-muted small d-block">Clinical Remarks / Observations</label>
                <p className="small mb-0 p-2 rounded" style={{ background: 'var(--lc-bg)', border: '1px solid var(--lc-border)' }}>
                  {result.remarks || <span className="text-muted fst-italic">No remarks provided.</span>}
                </p>
              </div>
            </div>
          </div>

          {/* Associated Sample Metadata */}
          {sample && (
            <div className="p-3 rounded-2" style={{ border: '1px solid var(--lc-border)' }}>
              <h6 className="text-uppercase small fw-bold mb-3" style={{ color: 'var(--lc-text-muted)', letterSpacing: '0.05em' }}>
                Associated Specimen Metadata
              </h6>
              <div className="row g-3">
                <div className="col-md-3">
                  <label className="text-muted small d-block">Sample ID</label>
                  <span className="text-mono fw-semibold">{sample.sampleId}</span>
                </div>
                <div className="col-md-3">
                  <label className="text-muted small d-block">Patient ID</label>
                  <span className="text-mono small">{sample.patientId || <span className="text-muted fst-italic">Deleted</span>}</span>
                </div>
                <div className="col-md-3">
                  <label className="text-muted small d-block">Protocol ID</label>
                  <span className="text-mono small">{sample.protocolId}</span>
                </div>
                <div className="col-md-3">
                  <label className="text-muted small d-block">Sample Type</label>
                  <span className="fw-semibold" style={{ color: 'var(--lc-primary)' }}>{sample.sampleType}</span>
                </div>
              </div>
            </div>
          )}
        </div>
      ) : null}
    </Modal>
  );
}
