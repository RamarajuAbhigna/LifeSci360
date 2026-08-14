// Modal dialog form for recording a lab result linked to a sample.
import { useEffect, useState } from 'react';
import { useAuth } from '../../../context/AuthContext';
import { labResultService } from '../../../services/labResultService';
import { sampleService } from '../../../services/sampleService';
import { extractErrorMessage } from '../../../utils/errors';
import { LAB_RESULT_TEST_TYPES, LAB_RESULT_SEVERITY_OPTIONS } from '../../../constants/labResult';
import Modal from '../../../components/ui/Modal';

export default function RecordLabResultModal({ open, preselectedSampleId, onClose, onCreated }) {
  const { user } = useAuth(); // 👈 Grab current logged in user

  const [sampleId, setSampleId] = useState('');
  const [testType, setTestType] = useState('');
  const [customTestType, setCustomTestType] = useState('');
  const [resultValue, setResultValue] = useState('');
  const [severity, setSeverity] = useState('NORMAL');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [samples, setSamples] = useState([]);
  const [loadingSamples, setLoadingSamples] = useState(false);
  const [usedTestTypes, setUsedTestTypes] = useState([]);

  // Ensure "OTHER" option is present in test types dropdown list
  const testTypeOptions = LAB_RESULT_TEST_TYPES.includes('OTHER')
    ? LAB_RESULT_TEST_TYPES
    : [...LAB_RESULT_TEST_TYPES, 'OTHER'];

  useEffect(() => {
    if (!open) return;
    setSampleId(preselectedSampleId || '');
    setTestType('');
    setCustomTestType('');
    setResultValue('');
    setSeverity('NORMAL');
    setError('');

    const loadSamplesList = async () => {
      setLoadingSamples(true);
      try {
        const data = await sampleService.search();
        const validSamples = (data || []).filter(s => s.status !== 'REJECTED' && s.status !== 'DISPOSED');
        setSamples(validSamples);
      } catch (err) {
        console.error('Error fetching samples in RecordLabResultModal:', err);
      } finally {
        setLoadingSamples(false);
      }
    };
    loadSamplesList();
  }, [open, preselectedSampleId]);

  useEffect(() => {
    if (!sampleId) {
      setUsedTestTypes([]);
      return;
    }
    const fetchSampleDetails = async () => {
      try {
        const sample = await sampleService.getById(sampleId);
        if (sample) {
          if (sample.status === 'REJECTED' || sample.status === 'DISPOSED') {
            setError(`Cannot record lab result: Sample '${sample.sampleId}' has status ${sample.status}.`);
          }
          if (sample.requestedTests) {
            const normalizedRequested = sample.requestedTests.toUpperCase().replaceAll(' ', '_');
            const matched = testTypeOptions.find(t => t.toUpperCase() === normalizedRequested);
            if (matched) {
              setTestType(matched);
            } else {
              const matchedContains = testTypeOptions.find(t => normalizedRequested.includes(t.toUpperCase()) || t.toUpperCase().includes(normalizedRequested));
              if (matchedContains) {
                setTestType(matchedContains);
              }
            }
          }
        }
      } catch (err) {
        console.error('Error fetching sample details for test type auto-populate:', err);
      }
    };
    fetchSampleDetails();

    const fetchUsedTestTypes = async () => {
      try {
        const existingResults = await labResultService.getBySample(sampleId);
        setUsedTestTypes((existingResults || []).map((r) => r.testType?.toUpperCase()).filter(Boolean));
      } catch (err) {
        console.error('Error fetching existing lab results for duplicate test type check:', err);
        setUsedTestTypes([]);
      }
    };
    fetchUsedTestTypes();
  }, [sampleId]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!sampleId.trim()) {
      setError('Sample ID is required.');
      return;
    }
    if (!testType) {
      setError('Test Type is required.');
      return;
    }
    if (testType === 'OTHER' && !customTestType.trim()) {
      setError('Please enter the custom test type.');
      return;
    }

    const finalTestType = testType === 'OTHER'
      ? customTestType.trim().toUpperCase().replaceAll(' ', '_')
      : testType;

    if (usedTestTypes.includes(finalTestType.toUpperCase())) {
      setError(`A lab result for test type '${testType === 'OTHER' ? customTestType.trim() : testType.replaceAll('_', ' ')}' has already been added for this sample.`);
      return;
    }
    if (!resultValue.trim()) {
      setError('Result Value is required.');
      return;
    }
    if (!severity) {
      setError('Severity level is required.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        sampleId: sampleId.trim(),
        testType: finalTestType,
        testName: testType === 'OTHER' ? customTestType.trim() : undefined,
        resultValue: resultValue.trim(),
        severity,
        recordedBy: user?.username || user?.id || user?.name || undefined, // 👈 Added recordedBy to payload
      };
      const created = await labResultService.create(payload);
      onCreated(created);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not record laboratory result.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Record Laboratory Test Result"
      size="md"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button
            type="submit"
            form="record-lab-result-form"
            className="btn btn-primary rounded-2"
            disabled={submitting}
          >
            {submitting ? 'Recording…' : 'Record Result'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="record-lab-result-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}
        <div className="mb-3">
          <label className="form-label small">Sample <span className="required-asterisk">*</span></label>
          {preselectedSampleId ? (
            <input
              type="text"
              className="form-control"
              value={sampleId}
              disabled
            />
          ) : (
            <select
              className="form-select"
              value={sampleId}
              onChange={(e) => setSampleId(e.target.value)}
              required
              disabled={loadingSamples}
            >
              <option value="">-- Select Sample --</option>
              {samples.map((s) => (
                <option key={s.sampleId} value={s.sampleId}>
                  {s.sampleId} ({s.sampleType}) - {s.status}
                </option>
              ))}
            </select>
          )}
        </div>
        <div className="mb-3">
          <label className="form-label small">Test Type <span className="required-asterisk">*</span></label>
          <select
            className="form-select"
            value={testType}
            onChange={(e) => setTestType(e.target.value)}
            required
          >
            <option value="" disabled>-- Select Test Type --</option>
            {testTypeOptions.map((t) => (
              <option key={t} value={t} disabled={usedTestTypes.includes(t.toUpperCase())}>
                {t.replaceAll('_', ' ')}{usedTestTypes.includes(t.toUpperCase()) ? ' (already added)' : ''}
              </option>
            ))}
          </select>
        </div>

        {testType === 'OTHER' && (
          <div className="mb-3">
            <label className="form-label small">Specify Other Test Type <span className="required-asterisk">*</span></label>
            <input
              type="text"
              className="form-control"
              value={customTestType}
              onChange={(e) => setCustomTestType(e.target.value)}
              placeholder="Enter custom test name (e.g., ECG, Biomarker X)"
              required
            />
          </div>
        )}

        <div className="row mb-3">
          <div className="col-md-6">
            <label className="form-label small">Result Value (with units) <span className="required-asterisk">*</span></label>
            <input
              type="text"
              className="form-control"
              value={resultValue}
              onChange={(e) => setResultValue(e.target.value)}
              placeholder="e.g. 14.2 g/dL, 98 mg/dL"
              maxLength={100}
              required
            />
          </div>
          <div className="col-md-6">
            <label className="form-label small">Result Date</label>
            <input
              type="text"
              className="form-control"
              value={`${new Date().toLocaleString()} (set automatically)`}
              disabled
            />
          </div>
        </div>
        <div className="mb-3">
          <label className="form-label small">Severity Level <span className="required-asterisk">*</span></label>
          <select
            className="form-select"
            value={severity}
            onChange={(e) => setSeverity(e.target.value)}
            required
          >
            {LAB_RESULT_SEVERITY_OPTIONS.map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        </div>
      </form>
    </Modal>
  );
}
