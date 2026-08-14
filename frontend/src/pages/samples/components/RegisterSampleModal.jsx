// Modal dialog form for registering a clinical trial biospecimen sample with auto-population of protocols.
import { useEffect, useState } from 'react';
import { sampleService } from '../../../services/sampleService';
import { patientService } from '../../../services/patientService';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import { SAMPLE_TYPE_OPTIONS } from '../../../constants/protocol';
import Modal from '../../../components/ui/Modal';

export default function RegisterSampleModal({ open, preselectedPatientId, preselectedProtocolId, onClose, onCreated }) {
  const [patientId, setPatientId] = useState('');
  const [protocolId, setProtocolId] = useState('');
  const [sampleType, setSampleType] = useState('');
  const [customType, setCustomType] = useState('');
  const [requestedTests, setRequestedTests] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [patients, setPatients] = useState([]);
  const [protocols, setProtocols] = useState([]);
  const [loadingLists, setLoadingLists] = useState(false);

  useEffect(() => {
    if (!open) return;
    setPatientId(preselectedPatientId || '');
    setProtocolId(preselectedProtocolId || '');
    setSampleType('');
    setCustomType('');
    setRequestedTests('');
    setError('');

    const loadDropdownData = async () => {
      setLoadingLists(true);
      try {
        let pList = [];
        try {
          pList = await patientService.search();
        } catch (e) {
          try {
            pList = await patientService.getAll();
          } catch (err) {
            pList = [];
          }
        }
        setPatients(pList);

        const prList = await protocolService.search({});
        setProtocols(prList.filter(p => p.status !== 'COMPLETED'));
      } catch (err) {
        console.error('Error fetching dropdown lists in RegisterSampleModal:', err);
      } finally {
        setLoadingLists(false);
      }
    };
    loadDropdownData();
  }, [open, preselectedPatientId, preselectedProtocolId]);

  const handlePatientChange = (selectedPatientId) => {
    setPatientId(selectedPatientId);
    const selectedPatient = patients.find(p => p.patientId === selectedPatientId);
    if (selectedPatient && selectedPatient.protocolId) {
      setProtocolId(selectedPatient.protocolId);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!patientId.trim()) {
      setError('Patient ID is required.');
      return;
    }
    if (!protocolId.trim()) {
      setError('Protocol ID is required.');
      return;
    }
    if (!sampleType) {
      setError('Sample type is required.');
      return;
    }
    if (sampleType === 'OTHER' && !customType.trim()) {
      setError('Custom sample type is required.');
      return;
    }
    if (!requestedTests.trim()) {
      setError('Requested tests are required.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        patientId: patientId.trim(),
        protocolId: protocolId.trim(),
        sampleType: sampleType === 'OTHER' ? customType.trim() : sampleType,
        requestedTests: requestedTests.trim(),
      };
      const created = await sampleService.register(payload);
      onCreated(created);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not register sample.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Register Biospecimen Sample"
      size="md"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button
            type="submit"
            form="register-sample-form"
            className="btn btn-primary rounded-2"
            disabled={submitting}
          >
            {submitting ? 'Registering…' : 'Register Sample'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="register-sample-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="mb-3">
          <label className="form-label small">Patient <span className="required-asterisk">*</span></label>
          {preselectedPatientId ? (
            <input
              type="text"
              className="form-control"
              value={patientId}
              disabled
            />
          ) : (
            <select
              className="form-select"
              value={patientId}
              onChange={(e) => handlePatientChange(e.target.value)}
              required
              disabled={loadingLists}
            >
              <option value="">-- Select Patient --</option>
              {patients.map((p) => (
                <option key={p.patientId} value={p.patientId}>
                  {p.name} ({p.patientId})
                </option>
              ))}
            </select>
          )}
        </div>

        <div className="mb-3">
          <label className="form-label small">Protocol <span className="required-asterisk">*</span></label>
          {preselectedProtocolId ? (
            <input
              type="text"
              className="form-control"
              value={protocolId}
              disabled
            />
          ) : (
            <select
              className="form-select"
              value={protocolId}
              onChange={(e) => setProtocolId(e.target.value)}
              required
              disabled={loadingLists}
            >
              <option value="">-- Select Protocol --</option>
              {protocols.map((pr) => (
                <option key={pr.protocolId} value={pr.protocolId}>
                  {pr.title} ({pr.protocolId})
                </option>
              ))}
            </select>
          )}
        </div>

        <div className="mb-3">
          <label className="form-label small">Sample Type <span className="required-asterisk">*</span></label>
          <select
            className="form-select"
            value={sampleType}
            onChange={(e) => setSampleType(e.target.value)}
            required
          >
            <option value="" disabled>-- Select Type --</option>
            {SAMPLE_TYPE_OPTIONS.map((t) => (
              <option key={t} value={t}>
                {t}
              </option>
            ))}
          </select>
        </div>

        {sampleType === 'OTHER' && (
          <div className="mb-3">
            <label className="form-label small">Custom Sample Type <span className="required-asterisk">*</span></label>
            <input
              type="text"
              className="form-control"
              value={customType}
              onChange={(e) => setCustomType(e.target.value)}
              placeholder="Enter Sample Type"
              required
            />
          </div>
        )}

        <div className="mb-3">
          <label className="form-label small">Requested Tests <span className="required-asterisk">*</span></label>
          <input
            type="text"
            className="form-control"
            value={requestedTests}
            onChange={(e) => setRequestedTests(e.target.value)}
            placeholder="Enter Requested Tests"
            required
          />
        </div>
      </form>
    </Modal>
  );
}
