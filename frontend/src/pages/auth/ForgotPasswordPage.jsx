// Multi-step password recovery flow page (email request, OTP verify, password reset).
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { toast } from 'react-toastify';
import { authService } from '../../services/authService';
import { extractErrorMessage } from '../../utils/errors';
import PasswordField from '../../components/ui/PasswordField';
import { useAuth } from '../../context/AuthContext';
import AuthLayout from './AuthLayout';
import { PASSWORD_POLICY_MESSAGE, isPasswordCompliant } from '../../utils/passwordPolicy';

const STEP_LABELS = ['Email', 'Verify OTP', 'New Password'];

export default function ForgotPasswordPage() {
  const { logout } = useAuth();
  const navigate = useNavigate();

  const [step, setStep] = useState(1);
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [devOtp, setDevOtp] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const requestOtp = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const data = await authService.forgotPassword(email);
      if (data.otp) {
        // Dev-mode only — the backend returns the OTP directly when no real
        // mail server is configured, so testers aren't blocked on email.
        setDevOtp(data.otp);
        setOtp(data.otp);
      }
      toast.success(data.message || 'OTP sent to your email.');
      setStep(2);
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not find an account with that email.'));
    } finally {
      setSubmitting(false);
    }
  };

  const verifyOtp = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await authService.verifyOtp(email, otp);
      setStep(3);
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid or expired OTP.'));
    } finally {
      setSubmitting(false);
    }
  };

  const resetPassword = async (e) => {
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
      await authService.resetPasswordWithOtp(email, otp, newPassword);
      toast.success('Password reset successfully. Please sign in.');
      await logout();
      navigate('/signin', { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not reset your password.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AuthLayout title="Reset Password" subtitle={STEP_LABELS[step - 1]}>
      <div className="auth-step-indicator">
        {STEP_LABELS.map((label, i) => (
          <span
            key={label}
            className={`step-dot ${i + 1 < step ? 'is-complete' : ''} ${i + 1 === step ? 'is-active' : ''}`}
          />
        ))}
      </div>

      {error && (
        <div className="alert alert-danger rounded-2 py-2 small" role="alert">
          {error}
        </div>
      )}

      {step === 1 && (
        <form onSubmit={requestOtp} noValidate>
          <div className="mb-4">
            <label htmlFor="fp-email" className="form-label small">
              Registered Email <span className="required-asterisk">*</span>
            </label>
            <input
              id="fp-email"
              type="email"
              className="form-control"
              placeholder="scientist.one@lifesci360.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              autoComplete="email"
              required
            />
          </div>
          <button type="submit" className="btn btn-primary w-100 rounded-2 py-2" disabled={submitting}>
            {submitting ? 'Sending…' : 'Send OTP'}
          </button>
        </form>
      )}

      {step === 2 && (
        <form onSubmit={verifyOtp} noValidate>
          {devOtp && (
            <div className="alert alert-info rounded-2 py-2 small" role="status">
              Dev mode: your OTP is <span className="text-mono fw-semibold">{devOtp}</span>
            </div>
          )}
          <div className="mb-4">
            <label htmlFor="fp-otp" className="form-label small">
              6-Digit OTP <span className="required-asterisk">*</span>
            </label>
            <input
              id="fp-otp"
              type="text"
              inputMode="numeric"
              maxLength={6}
              className="form-control text-mono"
              placeholder="482917"
              value={otp}
              onChange={(e) => setOtp(e.target.value.replace(/\D/g, ''))}
              required
            />
          </div>
          <button type="submit" className="btn btn-primary w-100 rounded-2 py-2 mb-2" disabled={submitting}>
            {submitting ? 'Verifying…' : 'Verify OTP'}
          </button>
          <button
            type="button"
            className="btn btn-link w-100 small"
            onClick={() => setStep(1)}
          >
            Use a different email
          </button>
        </form>
      )}

      {step === 3 && (
        <form onSubmit={resetPassword} noValidate>
          <div className="mb-3">
            <label htmlFor="fp-new-password" className="form-label small">
              New Password <span className="required-asterisk">*</span>
            </label>
            <PasswordField
              id="fp-new-password"
              placeholder="e.g. NewSecure@Pass25"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              autoComplete="new-password"
              minLength={8}
              required
            />
            <div className="form-text small">{PASSWORD_POLICY_MESSAGE}</div>
          </div>
          <div className="mb-4">
            <label htmlFor="fp-confirm-password" className="form-label small">
              Confirm New Password <span className="required-asterisk">*</span>
            </label>
            <PasswordField
              id="fp-confirm-password"
              placeholder="Re-enter your new password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              autoComplete="new-password"
              minLength={8}
              required
            />
          </div>
          <button type="submit" className="btn btn-primary w-100 rounded-2 py-2" disabled={submitting}>
            {submitting ? 'Resetting…' : 'Reset Password'}
          </button>
        </form>
      )}

      <div className="text-center mt-4">
        <Link to="/signin" className="small text-decoration-none">
          Back to Sign In
        </Link>
      </div>
    </AuthLayout>
  );
}

