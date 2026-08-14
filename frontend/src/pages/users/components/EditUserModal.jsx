// Modal dialog form to update user account details.
import { useEffect, useState } from 'react';
import { userService } from '../../../services/userService';
import { siteService } from '../../../services/siteService';
import { extractErrorMessage } from '../../../utils/errors';
import { ROLE_OPTIONS, ROLES_REQUIRING_HOME_SITE, USER_STATUS_OPTIONS } from '../../../constants/roles';
import { useAuth } from '../../../context/AuthContext';
import Modal from '../../../components/ui/Modal';

export default function EditUserModal({ user, onClose, onUpdated }) {
  const { user: currentUser } = useAuth();
  const [form, setForm] = useState(null);
  const [sites, setSites] = useState([]);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const isSelf = currentUser?.username === user?.username;
  const open = !!user;
  const requiresHomeSite = ROLES_REQUIRING_HOME_SITE.includes(form?.roleName);

  useEffect(() => {
    if (!user) return;
    setForm({
      email: user.email || '',
      phoneNumber: user.phoneNumber || '',
      firstName: user.firstName || '',
      lastName: user.lastName || '',
      status: user.status || 'ACTIVE',
      assignedHomeSiteId: user.assignedHomeSiteId || '',
      roleName: user.roleName || '',
    });
    setError('');
    // GET /api/sites returns one row per active allocation (a site with 2 investigators
    // appears twice) — dedupe by siteId so this dropdown lists distinct sites, not allocations.
    siteService.getAll()
      .then((data) => {
        const uniqueSites = Array.from(new Map(data.map((s) => [s.siteId, s])).values());
        setSites(uniqueSites);
      })
      .catch(() => setSites([]));
  }, [user]);

  const handleChange = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const payload = { ...form };
      if (!requiresHomeSite) payload.assignedHomeSiteId = null;
      const updated = await userService.update(user.id, payload);
      onUpdated(updated);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not update user.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (!form) return null;

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Edit User — ${user?.id}`}
      size="lg"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" form="edit-user-form" className="btn btn-primary rounded-2" disabled={submitting}>
            {submitting ? 'Saving…' : 'Save Changes'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="edit-user-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="row g-3">
          <div className="col-md-6">
            <label className="form-label small">Email</label>
            <input
              type="email"
              className="form-control"
              value={form.email}
              disabled
              title="Email cannot be changed after account creation"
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
            <label className="form-label small">First Name <span className="required-asterisk">*</span></label>
            <input className="form-control" value={form.firstName} onChange={handleChange('firstName')} placeholder="Enter First Name" required maxLength={50} />
          </div>
          <div className="col-md-6">
            <label className="form-label small">Last Name <span className="required-asterisk">*</span></label>
            <input className="form-control" value={form.lastName} onChange={handleChange('lastName')} placeholder="Enter Last Name" required maxLength={50} />
          </div>
          <div className="col-md-6">
            <label className="form-label small">Role</label>
            <select
              className="form-select"
              value={form.roleName}
              disabled
              title="Role cannot be changed after account creation"
            >
              {ROLE_OPTIONS.filter((r) => r.value !== 'ROLE_ADMIN' || form.roleName === 'ROLE_ADMIN').map((r) => (
                <option key={r.value} value={r.value}>
                  {r.label}
                </option>
              ))}
            </select>
          </div>
          <div className="col-md-6">
            <label className="form-label small">Status <span className="required-asterisk">*</span></label>
            <select className="form-select" value={form.status} onChange={handleChange('status')} required disabled={isSelf}>
              {USER_STATUS_OPTIONS.map((s) => (
                <option key={s.value} value={s.value}>
                  {s.label}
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
                <option value="" disabled>Select a site…</option>
                {sites.map((s) => (
                  <option key={s.siteId} value={s.siteId}>
                    {s.name} ({s.siteId})
                  </option>
                ))}
              </select>
            </div>
          )}
          <div className="col-12">
            <p className="small mb-0" style={{ color: 'var(--lc-text-muted)' }}>
              <strong>Note:</strong> Role and email address are locked after account creation and cannot be modified. Assigned home site, phone number, name, and status can be updated by Admin.
            </p>
          </div>
        </div>
      </form>
    </Modal>
  );
}

