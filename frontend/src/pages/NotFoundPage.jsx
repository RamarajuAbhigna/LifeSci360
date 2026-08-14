// Page view to display a 404 Route Not Found warning to the user.
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function NotFoundPage() {
  const { isAuthenticated } = useAuth();

  return (
    <div className="d-flex align-items-center justify-content-center vh-100 px-3 text-center" style={{ backgroundColor: 'var(--lc-bg)' }}>
      <div className="glass-card p-5" style={{ maxWidth: 480 }}>
        <h1 className="display-1 fw-bold text-primary mb-2">404</h1>
        <h2 className="h4 fw-semibold mb-3" style={{ color: 'var(--lc-heading)' }}>Page Not Found</h2>
        <p className="text-muted small mb-4">
          The page you are looking for might have been removed, had its name changed, or is temporarily unavailable.
        </p>
        <Link
          to={isAuthenticated ? '/dashboard' : '/'}
          className="btn btn-primary rounded-2 px-4 py-2"
        >
          {isAuthenticated ? 'Go to Dashboard' : 'Back to Home'}
        </Link>
      </div>
    </div>
  );
}
