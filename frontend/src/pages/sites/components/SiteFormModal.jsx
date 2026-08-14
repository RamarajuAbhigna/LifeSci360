// Modal dialog form to create or update clinical site records.
import { useEffect, useState } from 'react';
import { siteService } from '../../../services/siteService';
import { extractErrorMessage } from '../../../utils/errors';
import Modal from '../../../components/ui/Modal';
import { useAuth } from '../../../context/AuthContext';

const EMPTY_FORM = { name: '', location: '', status: 'ACTIVE' };

// Shared Create/Edit modal — SiteDto's investigatorId/protocolId fields are
// @JsonProperty(READ_ONLY) and confirmed (via live API test) to be silently
// dropped on write, so only name/location/status are actually editable here.
// Investigator assignment happens through the Users module instead.
export default function SiteFormModal({ open, site, onClose, onSaved }) {
  const { user } = useAuth();
  const [form, setForm] = useState(EMPTY_FORM);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const isEdit = !!site;
  const isCtm = user?.roleName === 'ROLE_CLINICAL_TRIAL_MANAGER';

  useEffect(() => {
    if (!open) return;
    setForm(site ? { name: site.name, location: site.location, status: site.status } : EMPTY_FORM);
    setError('');
  }, [open, site]);

  const handleChange = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const saved = isEdit
        ? await siteService.update(site.siteId, form)
        : await siteService.create(form);
      onSaved(saved, isEdit);
    } catch (err) {
      setError(extractErrorMessage(err, `Could not ${isEdit ? 'update' : 'create'} site.`));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={isEdit ? `Edit Site — ${site.siteId}` : 'Register New Site'}
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" form="site-form" className="btn btn-primary rounded-2" disabled={submitting}>
            {submitting ? 'Saving…' : isEdit ? 'Save Changes' : 'Create Site'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="site-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="mb-3">
          <label className="form-label small">Site Name <span className="required-asterisk">*</span></label>
          <input
            className="form-control"
            value={form.name}
            onChange={handleChange('name')}
            placeholder="Enter Site Name"
            readOnly={isEdit && isCtm}
            maxLength={150}
            required
          />
        </div>

        <div className="mb-3">
          <label className="form-label small">Location <span className="required-asterisk">*</span></label>
          <input
            className="form-control"
            value={form.location}
            onChange={handleChange('location')}
            placeholder="Enter Site Location"
            readOnly={isEdit && isCtm}
            maxLength={255}
            required
          />
        </div>

        <div className="mb-1">
          <label className="form-label small">Status <span className="required-asterisk">*</span></label>
          <select className="form-select" value={form.status} onChange={handleChange('status')} required>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>
        </div>
      </form>
    </Modal>
  );
}

