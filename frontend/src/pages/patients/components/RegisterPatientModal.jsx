// Modal dialog form to enroll a new patient in a clinical trial.
import { useEffect, useState } from 'react';
import { patientService } from '../../../services/patientService';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import { GENDER_OPTIONS } from '../../../constants/patient';
import Modal from '../../../components/ui/Modal';

const EMPTY_FORM = {
  name: '',
  dateOfBirth: '',
  gender: '',
  contactInfo: '',
  phoneNumber: '',
  protocolId: '',
  enrollmentStatus: 'SCREENING',
};

// Investigator-only form. There is no investigatorId field on PatientDto —
// enrolledBy is derived server-side from the JWT — so only a Protocol picker
// is needed, populated from GET /api/protocols which the backend already
// scopes to protocols this investigator is allocated to.
export default function RegisterPatientModal({ open, onClose, onRegistered }) {
  const [form, setForm] = useState(EMPTY_FORM);
  const [protocols, setProtocols] = useState([]);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) {
      setForm(EMPTY_FORM);
      setError('');
      return;
    }
    protocolService
      .search({})
      .then((data) => setProtocols(data.filter((p) => p.status !== 'COMPLETED')))
      .catch(() => setProtocols([]));
  }, [open]);

  const handleChange = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const created = await patientService.register(form);
      onRegistered(created);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not register patient.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Register New Patient"
      size="lg"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" form="register-patient-form" className="btn btn-primary rounded-2" disabled={submitting}>
            {submitting ? 'Registering…' : 'Register Patient'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="register-patient-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="row g-3">
          <div className="col-md-8">
            <label className="form-label small">Full Name <span className="required-asterisk">*</span></label>
            <input className="form-control" value={form.name} onChange={handleChange('name')} placeholder="Enter Full Name" required maxLength={100} />
          </div>
          <div className="col-md-4">
            <label className="form-label small">Gender <span className="required-asterisk">*</span></label>
            <select className="form-select" value={form.gender} onChange={handleChange('gender')} required>
              <option value="" disabled>
                Select…
              </option>
              {GENDER_OPTIONS.map((g) => (
                <option key={g} value={g}>
                  {g.charAt(0) + g.slice(1).toLowerCase()}
                </option>
              ))}
            </select>
          </div>

          <div className="col-md-6">
            <label className="form-label small">Date of Birth <span className="required-asterisk">*</span></label>
            <input
              type="date"
              className="form-control"
              value={form.dateOfBirth}
              onChange={handleChange('dateOfBirth')}
              max={new Date(new Date().getTime() - 86400000).toISOString().split('T')[0]}
              required
            />
          </div>
          <div className="col-md-6">
            <label className="form-label small">Phone Number <span className="required-asterisk">*</span></label>
            <input
              className="form-control"
              value={form.phoneNumber}
              onChange={(e) => setForm((f) => ({ ...f, phoneNumber: e.target.value.replace(/[^0-9]/g, '').slice(0, 10) }))}
              placeholder="Enter Phone Number"
              pattern="^[6-9]\d{9}$"
              title="10-digit Indian mobile number starting with 6, 7, 8, or 9"
              maxLength={10}
              required
            />
          </div>

          <div className="col-12">
            <label className="form-label small">Contact Address</label>
            <input
              className="form-control"
              value={form.contactInfo}
              onChange={handleChange('contactInfo')}
              placeholder="Enter Full Address"
              maxLength={255}
            />
          </div>

          <div className="col-md-8">
            <label className="form-label small">Protocol <span className="required-asterisk">*</span></label>
            <select className="form-select" value={form.protocolId} onChange={handleChange('protocolId')} required>
              <option value="" disabled>
                Select a protocol…
              </option>
              {protocols.map((p) => (
                <option key={p.protocolId} value={p.protocolId}>
                  {p.title} ({p.protocolId})
                </option>
              ))}
            </select>
            {!protocols.length && (
              <p className="small mt-1 mb-0" style={{ color: 'var(--lc-text-muted)' }}>
                No protocols are currently allocated to you.
              </p>
            )}
          </div>
          <div className="col-md-4">
            <label className="form-label small">Initial Status</label>
            <select className="form-select" value={form.enrollmentStatus} onChange={handleChange('enrollmentStatus')} disabled>
              <option value="SCREENING">Screening</option>
            </select>
          </div>
        </div>
      </form>
    </Modal>
  );
}

