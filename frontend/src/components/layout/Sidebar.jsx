// Sidebar layout component displaying primary navigation sidebar links based on user role authorization.
import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { FiGrid, FiClipboard, FiMapPin, FiUsers, FiHeart, FiMoon, FiSun, FiLogOut, FiX, FiCalendar, FiLayers, FiFileText, FiBell, FiShield, FiKey, FiTrendingUp, FiArchive } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../context/ThemeContext';
import { userHasRole } from '../../utils/roles';
import { SITES_VIEW_ROLES } from '../../constants/protocol';
import { PATIENT_DIRECTORY_ROLES } from '../../constants/patient';
import { VISIT_VIEW_ROLES } from '../../constants/visit';
import { SAMPLE_VIEW_ROLES } from '../../constants/sample';
import { LAB_RESULT_VIEW_ROLES } from '../../constants/labResult';
import { COMPLIANCE_VIEW_ROLES, AUDIT_LOG_VIEW_ROLES } from '../../constants/compliance';
import { ANALYTICS_VIEW_ROLES } from '../../constants/analytics';
import LogoutConfirmModal from '../ui/LogoutConfirmModal';

const NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard', icon: FiGrid },
  { to: '/protocols', label: 'Protocols', icon: FiClipboard },
  { to: '/sites', label: 'Sites', icon: FiMapPin, roles: SITES_VIEW_ROLES },
  { to: '/patients', label: 'Patients', icon: FiHeart, roles: PATIENT_DIRECTORY_ROLES },
  { to: '/visits', label: 'Visits', icon: FiCalendar, roles: VISIT_VIEW_ROLES },
  { to: '/samples', label: 'Samples', icon: FiLayers, roles: SAMPLE_VIEW_ROLES },
  { to: '/lab-results', label: 'Lab Results', icon: FiFileText, roles: LAB_RESULT_VIEW_ROLES },
  { to: '/compliance', label: 'Compliance', icon: FiShield, roles: COMPLIANCE_VIEW_ROLES },
  { to: '/audit-logs', label: 'Audit Trail', icon: FiKey, roles: AUDIT_LOG_VIEW_ROLES },
  { to: '/analytics', label: 'Analytics', icon: FiTrendingUp, roles: ANALYTICS_VIEW_ROLES },
  { to: '/notifications', label: 'Notifications', icon: FiBell },
  { to: '/admin/users', label: 'Users', icon: FiUsers, roles: ['ADMIN'] },
  { to: '/admin/deleted-records', label: 'Deleted Records', icon: FiArchive, roles: ['ADMIN'] },
];

export default function Sidebar({ open, onClose }) {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();

  // State to control the custom logout confirmation modal
  const [logoutModalOpen, setLogoutModalOpen] = useState(false);

  const handleConfirmLogout = async () => {
    setLogoutModalOpen(false);
    await logout();
    navigate('/signin', { replace: true });
  };

  const visibleItems = NAV_ITEMS.filter((item) => userHasRole(user?.roleName, item.roles || []));

  return (
    <>
      <aside className={`app-sidebar ${open ? 'is-open' : ''}`}>
        <div className="d-flex align-items-center justify-content-between px-3 py-3 app-sidebar-brand">
          <Link to="/dashboard" className="d-flex align-items-center gap-2 text-decoration-none">
            <span
              className="d-inline-flex align-items-center justify-content-center rounded-2 px-2 flex-shrink-0"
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
          <button type="button" className="btn-close-custom d-lg-none" onClick={onClose} aria-label="Close menu">
            <FiX size={18} />
          </button>
        </div>

        <nav className="app-sidebar-nav px-2">
          {visibleItems.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              onClick={onClose}
              className={({ isActive }) => `app-sidebar-link ${isActive ? 'is-active' : ''}`}
            >
              <Icon size={17} />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="app-sidebar-footer px-3 py-3">
          <button
            type="button"
            onClick={toggleTheme}
            className="btn btn-sm rounded-2 w-100 d-flex align-items-center justify-content-center gap-2 mb-3"
            style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
          >
            {theme === 'army' ? <FiSun /> : <FiMoon />}
            <span>{theme === 'army' ? 'Light theme' : 'Dark theme'}</span>
          </button>

          <div className="d-flex align-items-center gap-2">
            <div className="flex-grow-1 text-truncate">
              <div className="small fw-semibold text-truncate" style={{ color: 'var(--lc-text)', lineHeight: 1.2 }}>
                {user?.firstName} {user?.lastName}
              </div>
              <div className="text-mono" style={{ fontSize: '0.7rem', color: 'var(--lc-text-muted)' }}>
                {user?.id}
              </div>
            </div>
            <button
              type="button"
              className="btn btn-sm rounded-2 d-flex align-items-center justify-content-center flex-shrink-0"
              style={{ width: 34, height: 34, border: '1px solid var(--lc-border)', color: 'var(--lc-danger)' }}
              onClick={() => setLogoutModalOpen(true)}
              aria-label="Logout"
              title="Logout"
            >
              <FiLogOut size={16} />
            </button>
          </div>
        </div>
      </aside>

      {/* Logout Confirmation Modal */}
      <LogoutConfirmModal
        open={logoutModalOpen}
        onClose={() => setLogoutModalOpen(false)}
        onConfirm={handleConfirmLogout}
      />
    </>
  );
}