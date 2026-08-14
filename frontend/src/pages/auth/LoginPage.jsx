// Primary login page form to authenticate users into the application.
import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { FiArrowLeft } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import PasswordField from '../../components/ui/PasswordField';
import AuthLayout from './AuthLayout';

export default function LoginPage() {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  useEffect(() => {
    if (isAuthenticated) {
      const redirectTo = location.state?.from?.pathname || '/dashboard';
      navigate(redirectTo, { replace: true });
    }
  }, [isAuthenticated, navigate, location]);

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const loggedInUser = await login(username, password);
      if (loggedInUser?.passwordChangeRequired) {
        navigate('/change-password', { replace: true });
      } else {
        const redirectTo = location.state?.from?.pathname || '/dashboard';
        navigate(redirectTo, { replace: true });
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid username/email or password.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <button
        type="button"
        onClick={() => navigate('/')}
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
        aria-label="Back to home"
      >
        <FiArrowLeft size={18} />
      </button>

      <AuthLayout title="Sign In" subtitle="Access your LifeSci360 workspace">
        <form onSubmit={handleSubmit} noValidate>
          {error && (
            <div className="alert alert-danger rounded-2 py-2 small" role="alert">
              {error}
            </div>
          )}

          <div className="mb-3">
            <label htmlFor="username" className="form-label small">
              Username or Email <span className="required-asterisk">*</span>
            </label>
            <input
              id="username"
              type="text"
              className="form-control"
              placeholder="john.doe or john.doe@lifesci360.com"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              autoComplete="username"
              required
            />
          </div>

          <div className="mb-2">
            <label htmlFor="password" className="form-label small">
              Password <span className="required-asterisk">*</span>
            </label>
            <PasswordField
              id="password"
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="current-password"
              required
            />
          </div>

          <div className="d-flex justify-content-end mb-4">
            <Link to="/forgot-password" className="small text-decoration-none">
              Forgot password?
            </Link>
          </div>

          <button
            type="submit"
            className="btn btn-primary w-100 rounded-2 py-2"
            disabled={submitting}
          >
            {submitting ? 'Signing in…' : 'Sign In'}
          </button>

          <div className="text-center mt-3">
            <Link to="/" className="small text-decoration-none">
              Back to Home Page
            </Link>
          </div>
        </form>
      </AuthLayout>
    </>
  );
}
