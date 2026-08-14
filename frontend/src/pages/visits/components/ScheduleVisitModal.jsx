// Modal dialog form to schedule a clinical trial patient visit.
import { useEffect, useState } from 'react';
import { visitService } from '../../../services/visitService';
import { patientService } from '../../../services/patientService';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import Modal from '../../../components/ui/Modal';

export default function ScheduleVisitModal({ open, preselectedPatientId, onClose, onCreated }) {
  const [patientId, setPatientId] = useState('');
  const [visitName, setVisitName] = useState('');
  const [visitDate, setVisitDate] = useState('');
  const [notes, setNotes] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const [patients, setPatients] = useState([]);
  const [loadingPatients, setLoadingPatients] = useState(false);
  const [selectedProtocol, setSelectedProtocol] = useState(null);

  useEffect(() => {
    const fetchProtocolForPatient = async () => {
      if (!patientId) {
        setSelectedProtocol(null);
        return;
      }
      try {
        let selectedPatient = patients.find(p => p.patientId === patientId);
        if (!selectedPatient) {
          selectedPatient = await patientService.getById(patientId);
        }
        if (selectedPatient && selectedPatient.protocolId) {
          const prot = await protocolService.getById(selectedPatient.protocolId);
          setSelectedProtocol(prot);
        } else {
          setSelectedProtocol(null);
        }
      } catch (err) {
        console.error('Error fetching protocol for patient:', err);
        setSelectedProtocol(null);
      }
    };
    fetchProtocolForPatient();
  }, [patientId, patients]);

  useEffect(() => {
    if (!open) return;
    setPatientId(preselectedPatientId || '');
    setVisitName('');
    setVisitDate('');
    setNotes('');
    setError('');

    const loadPatients = async () => {
      setLoadingPatients(true);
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
      } catch (err) {
        console.error('Error fetching patients in ScheduleVisitModal:', err);
      } finally {
        setLoadingPatients(false);
      }
    };
    loadPatients();
  }, [open, preselectedPatientId]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    
    if (!patientId.trim()) {
      setError('Patient ID is required');
      return;
    }
    if (!visitName.trim()) {
      setError('Visit name is required');
      return;
    }
    if (!visitDate) {
      setError('Visit date is required');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        patientId: patientId.trim(),
        visitName: visitName.trim(),
        visitDate,
        notes: notes.trim() || null,
        status: 'SCHEDULED'
      };
      const created = await visitService.schedule(payload);
      onCreated(created);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not schedule visit.'));
    } finally {
      setSubmitting(false);
    }
  };

  const todayStr = new Date().toISOString().split('T')[0];
  let minDate = todayStr;
  if (selectedProtocol?.startDate && selectedProtocol.startDate > minDate) {
    minDate = selectedProtocol.startDate;
  }

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Schedule Patient Visit"
      size="md"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button
            type="submit"
            form="schedule-visit-form"
            className="btn btn-primary rounded-2"
            disabled={submitting}
          >
            {submitting ? 'Scheduling…' : 'Schedule Visit'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="schedule-visit-form">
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
              onChange={(e) => setPatientId(e.target.value)}
              required
              disabled={loadingPatients}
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
          <label className="form-label small">Visit Name <span className="required-asterisk">*</span></label>
          <input
            type="text"
            className="form-control"
            value={visitName}
            onChange={(e) => setVisitName(e.target.value)}
            placeholder="Enter Visit Name"
            maxLength={150}
            required
          />
        </div>
        <div className="mb-3">
          <label className="form-label small">Visit Date <span className="required-asterisk">*</span></label>
          <input
            type="date"
            className="form-control"
            value={visitDate}
            onChange={(e) => setVisitDate(e.target.value)}
            min={minDate}
            max={selectedProtocol?.endDate || undefined}
            required
          />
        </div>
        <div className="mb-3">
          <label className="form-label small">Clinical Notes / Comments</label>
          <textarea
            className="form-control"
            rows="3"
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="Enter Visit Notes (Optional)"
            maxLength={1000}
          />
        </div>
      </form>
    </Modal>
  );
}

