// Page form allowing logged-in users to update their profile passwords.
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { toast } from 'react-toastify';
import { FiArrowLeft } from 'react-icons/fi';
import { authService } from '../../services/authService';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import PasswordField from '../../components/ui/PasswordField';
import AuthLayout from './AuthLayout';
import { PASSWORD_POLICY_MESSAGE, isPasswordCompliant } from '../../utils/passwordPolicy';

export default function ChangePasswordPage() {
  const { user, fetchProfile } = useAuth();
  const navigate = useNavigate();

  const [oldPassword, setOldPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!isPasswordCompliant(newPassword)) {
      setError(PASSWORD_POLICY_MESSAGE);
      return;
    }

    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setSubmitting(true);
    try {
      await authService.changePassword(oldPassword, newPassword);
      toast.success('Password changed successfully.');
      await fetchProfile();
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to change password.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      {!user?.passwordChangeRequired && (
        <button
          type="button"
          onClick={() => navigate('/dashboard')}
          className="btn btn-sm rounded-2 d-flex align-items-center justify-content-center"
          style={{
            position: 'absolute',
            top: '1.5rem',
            left: '1.5rem',
            width: '38px',
            height: '38px',
            border: '1px solid var(--lc-border)',
            color: 'var(--lc-text)',
            zIndex: 10,
          }}
          aria-label="Back to dashboard"
        >
          <FiArrowLeft size={18} />
        </button>
      )}

      <AuthLayout title="Change Password" subtitle="Set a new password for your account">
        <form onSubmit={handleSubmit} noValidate>
          {error && (
            <div className="alert alert-danger rounded-2 py-2 small" role="alert">
              {error}
            </div>
          )}

          <div className="mb-3">
            <label htmlFor="oldPassword" className="form-label small">
              Temporary / Current Password <span className="required-asterisk">*</span>
            </label>
            <PasswordField
              id="oldPassword"
              placeholder="Enter temporary password"
              value={oldPassword}
              onChange={(e) => setOldPassword(e.target.value)}
              required
            />
          </div>

          <div className="mb-3">
            <label htmlFor="newPassword" className="form-label small">
              New Password <span className="required-asterisk">*</span>
            </label>
            <PasswordField
              id="newPassword"
              placeholder="e.g. NewSecure@Pass25"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              required
            />
            <div className="form-text small">{PASSWORD_POLICY_MESSAGE}</div>
          </div>

          <div className="mb-4">
            <label htmlFor="confirmPassword" className="form-label small">
              Confirm New Password <span className="required-asterisk">*</span>
            </label>
            <PasswordField
              id="confirmPassword"
              placeholder="Re-enter new password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              required
            />
          </div>

          <div className="d-flex align-items-center gap-2">
            {!user?.passwordChangeRequired && (
              <button
                type="button"
                className="btn btn-outline-secondary w-100 rounded-2 py-2"
                onClick={() => navigate('/dashboard')}
              >
                Cancel
              </button>
            )}
            <button
              type="submit"
              className="btn btn-primary w-100 rounded-2 py-2"
              disabled={submitting}
            >
              {submitting ? 'Updating…' : 'Change Password'}
            </button>
          </div>
        </form>
      </AuthLayout>
    </>
  );
}

