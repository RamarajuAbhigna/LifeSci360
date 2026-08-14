// Shared visual layout card wrapper for authentication pages.
import { Link } from 'react-router-dom';
import { FiMoon, FiSun } from 'react-icons/fi';
import { useTheme } from '../../context/ThemeContext';
import './AuthLayout.css';

export default function AuthLayout({ title, subtitle, children }) {
  const { theme, toggleTheme } = useTheme();

  return (
    <div className="auth-shell d-flex align-items-center justify-content-center px-3">
      <button
        type="button"
        onClick={toggleTheme}
        className="btn btn-sm rounded-2 d-flex align-items-center justify-content-center auth-theme-toggle"
        style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
        aria-label="Toggle theme"
      >
        {theme === 'army' ? <FiSun /> : <FiMoon />}
      </button>

      <div className="glass-card auth-card">
        <div className="text-center mb-4">
          <Link to="/" className="d-inline-flex align-items-center gap-2 text-decoration-none mb-3">
            <span
              className="d-inline-flex align-items-center justify-content-center rounded-2 px-2"
              style={{
                height: 32,
                background: 'var(--lc-primary)',
                color: 'var(--lc-primary-contrast)',
                fontFamily: 'var(--lc-font-heading)',
                fontWeight: 700,
                fontSize: '0.85rem',
              }}
            >
              L360
            </span>
            <span className="fw-semibold" style={{ color: 'var(--lc-heading)' }}>
              LifeSci360
            </span>
          </Link>
          <h1 className="h4 mb-1">{title}</h1>
          {subtitle && (
            <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
              {subtitle}
            </p>
          )}
        </div>
        {children}
      </div>
    </div>
  );
}
