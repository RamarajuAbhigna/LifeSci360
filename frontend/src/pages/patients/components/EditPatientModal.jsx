// Modal dialog form to update patient demographic records.
import { useEffect, useState } from 'react';
import { patientService } from '../../../services/patientService';
import { extractErrorMessage } from '../../../utils/errors';
import { GENDER_OPTIONS } from '../../../constants/patient';
import Modal from '../../../components/ui/Modal';

// PUT /api/patients/{id} is a full profile replace — enrollmentStatus is
// carried through unchanged here (status changes go through the dedicated
// Change Status modal) so this form never accidentally resets it. protocolId
// is likewise carried through unchanged — protocol reassignment is not
// exposed as an editable option on this form.
export default function EditPatientModal({ open, patient, onClose, onUpdated }) {
  const [form, setForm] = useState(null);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open || !patient) return;
    setForm({
      name: patient.name,
      dateOfBirth: patient.dateOfBirth || '',
      gender: patient.gender || '',
      contactInfo: patient.contactInfo || '',
      phoneNumber: patient.phoneNumber || '',
      protocolId: patient.protocolId || '',
      enrollmentStatus: patient.enrollmentStatus,
    });
    setError('');
  }, [open, patient]);

  const handleChange = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const updated = await patientService.update(patient.patientId, form);
      onUpdated(updated);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not update patient.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (!form) return null;

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Edit Patient — ${patient.patientId}`}
      size="lg"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" form="edit-patient-form" className="btn btn-primary rounded-2" disabled={submitting}>
            {submitting ? 'Saving…' : 'Save Changes'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="edit-patient-form">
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
            <input className="form-control" value={form.contactInfo} onChange={handleChange('contactInfo')} placeholder="Enter Full Address" maxLength={255} />
          </div>
        </div>
      </form>
    </Modal>
  );
}

