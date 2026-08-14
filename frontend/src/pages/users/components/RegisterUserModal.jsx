// Modal dialog form to register new user accounts.
import { useEffect, useState } from 'react';
import { userService } from '../../../services/userService';
import { siteService } from '../../../services/siteService';
import { extractErrorMessage } from '../../../utils/errors';
import { ROLE_OPTIONS, ROLES_REQUIRING_HOME_SITE } from '../../../constants/roles';
import Modal from '../../../components/ui/Modal';

const EMPTY_FORM = {
  username: '',
  email: '',
  firstName: '',
  lastName: '',
  roleName: '',
  phoneNumber: '',
  assignedHomeSiteId: '',
};

export default function RegisterUserModal({ open, onClose, onRegistered }) {
  const [form, setForm] = useState(EMPTY_FORM);
  const [sites, setSites] = useState([]);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const requiresHomeSite = ROLES_REQUIRING_HOME_SITE.includes(form.roleName);

  useEffect(() => {
    if (!open) {
      setForm(EMPTY_FORM);
      setError('');
      return;
    }
    // GET /api/sites returns one row per active allocation (a site with 2 investigators
    // appears twice) — dedupe by siteId so this dropdown lists distinct sites, not allocations.
    siteService.getAll()
      .then((data) => {
        const uniqueSites = Array.from(new Map(data.map((s) => [s.siteId, s])).values());
        setSites(uniqueSites);
      })
      .catch(() => setSites([]));
  }, [open]);

  const handleChange = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const payload = { ...form };
      if (!requiresHomeSite) delete payload.assignedHomeSiteId;
      const created = await userService.register(payload);
      onRegistered(created);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not register user.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Register New User"
      size="lg"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" form="register-user-form" className="btn btn-primary rounded-2" disabled={submitting}>
            {submitting ? 'Creating…' : 'Create User'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="register-user-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="row g-3">
          <div className="col-md-6">
            <label className="form-label small">Username <span className="required-asterisk">*</span></label>
            <input
              className="form-control"
              value={form.username}
              onChange={handleChange('username')}
              placeholder="Enter Username"
              required
              minLength={3}
              maxLength={50}
            />
          </div>
          <div className="col-md-6">
            <label className="form-label small">Email <span className="required-asterisk">*</span></label>
            <input
              type="email"
              className="form-control"
              value={form.email}
              onChange={handleChange('email')}
              placeholder="Enter Email Address"
              required
            />
          </div>
          <div className="col-md-6">
            <label className="form-label small">First Name <span className="required-asterisk">*</span></label>
            <input
              className="form-control"
              value={form.firstName}
              onChange={handleChange('firstName')}
              placeholder="Enter First Name"
              required
              maxLength={50}
            />
          </div>
          <div className="col-md-6">
            <label className="form-label small">Last Name <span className="required-asterisk">*</span></label>
            <input
              className="form-control"
              value={form.lastName}
              onChange={handleChange('lastName')}
              placeholder="Enter Last Name"
              required
              maxLength={50}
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
          <div className="col-md-6">
            <label className="form-label small">Role <span className="required-asterisk">*</span></label>
            <select className="form-select" value={form.roleName} onChange={handleChange('roleName')} required>
              <option value="" disabled>
                Select a role…
              </option>
              {ROLE_OPTIONS.filter((r) => r.value !== 'ROLE_ADMIN').map((r) => (
                <option key={r.value} value={r.value}>
                  {r.label}
                </option>
              ))}
            </select>
          </div>

          {requiresHomeSite && (
            <div className="col-12">
              <label className="form-label small">Assigned Home Site <span className="required-asterisk">*</span></label>
              <select
                className="form-select"
                value={form.assignedHomeSiteId}
                onChange={handleChange('assignedHomeSiteId')}
                required
              >
                <option value="" disabled>
                  Select a site…
                </option>
                {sites.map((s) => (
                  <option key={s.siteId} value={s.siteId}>
                    {s.name} ({s.siteId})
                  </option>
                ))}
              </select>
            </div>
          )}
        </div>

        <p className="small mt-3 mb-0" style={{ color: 'var(--lc-text-muted)' }}>
          A temporary password will be auto-generated and shown to you after this user is created.
        </p>
      </form>
    </Modal>
  );
}

