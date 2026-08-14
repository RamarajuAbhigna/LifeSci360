// Shared UI component PublicNavbar.
import { Link, useNavigate } from 'react-router-dom';
import { FiMoon, FiSun } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';

export default function PublicNavbar() {
  const { isAuthenticated } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();

  return (
    <nav className="navbar navbar-expand py-3 public-navbar">
      <div className="container d-flex align-items-center justify-content-between flex-nowrap">
        <Link
          to="/"
          className="navbar-brand fw-semibold fs-4 d-flex align-items-center gap-2 flex-shrink-0"
        >
          <span
            className="d-inline-flex align-items-center justify-content-center rounded-2 px-2 flex-shrink-0"
            style={{
              height: 34,
              minWidth: 34,
              background: 'var(--lc-primary)',
              color: 'var(--lc-primary-contrast)',
              fontFamily: 'var(--lc-font-heading)',
              fontWeight: 700,
              fontSize: '0.9rem',
              whiteSpace: 'nowrap',
            }}
          >
            L360
          </span>
          <span className="d-none d-sm-inline" style={{ color: 'var(--lc-heading)' }}>
            LifeSci360
          </span>
        </Link>

        <div className="d-flex align-items-center gap-2 flex-shrink-0">
          <button
            type="button"
            onClick={toggleTheme}
            className="btn btn-sm rounded-2 d-flex align-items-center justify-content-center flex-shrink-0"
            style={{ width: 38, height: 38, border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
            aria-label="Toggle theme"
            title={theme === 'army' ? 'Switch to Light theme' : 'Switch to Army theme'}
          >
            {theme === 'army' ? <FiSun /> : <FiMoon />}
          </button>

          <button
            type="button"
            className="btn btn-primary rounded-2 px-3 text-nowrap"
            onClick={() => navigate(isAuthenticated ? '/dashboard' : '/signin')}
          >
            {isAuthenticated ? (
              <>
                <span className="d-none d-sm-inline">Go to </span>Dashboard
              </>
            ) : (
              'Sign In'
            )}
          </button>
        </div>
      </div>
    </nav>
  );
}
