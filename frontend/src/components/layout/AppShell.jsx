// Shared UI component AppShell.
import { useState, useEffect, useRef } from 'react';
import { Outlet, useNavigate } from 'react-router-dom';
import { FiMenu, FiSettings, FiUser, FiKey } from 'react-icons/fi';
import Sidebar from './Sidebar';
import NotificationBell from './NotificationBell';
import { useAuth } from '../../context/AuthContext';
import Modal from '../ui/Modal';

// Shared authenticated-area layout: a persistent left sidebar on desktop
// that collapses into a slide-in drawer (behind a hamburger toggle) on
// mobile. Every protected page renders through this via nested routes.
export default function AppShell() {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const settingsRef = useRef(null);
  
  const { user } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    const handleOutsideClick = (e) => {
      if (settingsRef.current && !settingsRef.current.contains(e.target)) {
        setSettingsOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutsideClick);
    return () => document.removeEventListener('mousedown', handleOutsideClick);
  }, []);

  return (
    <div className="app-shell">
      <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />

      {sidebarOpen && (
        <div
          className="app-sidebar-backdrop d-lg-none"
          onClick={() => setSidebarOpen(false)}
          aria-hidden="true"
        />
      )}

      <div className="app-shell-main">
        <header className="app-shell-topbar d-flex align-items-center justify-content-between">
          <div className="d-flex align-items-center gap-2">
            <button
              type="button"
              className="btn btn-sm rounded-2 d-flex align-items-center justify-content-center d-lg-none"
              style={{ width: 38, height: 38, border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
              onClick={() => setSidebarOpen(true)}
              aria-label="Open menu"
            >
              <FiMenu size={18} />
            </button>
            <span className="fw-semibold text-truncate" style={{ color: 'var(--lc-heading)', fontSize: '0.95rem' }}>
              LifeSci360 Clinical Platform
            </span>
          </div>
          <div className="d-flex align-items-center gap-2">
            <NotificationBell />
            
            <div className="position-relative" ref={settingsRef}>
              <button
                type="button"
                className="btn rounded-2 d-flex align-items-center justify-content-center"
                style={{
                  width: 38,
                  height: 38,
                  border: '1px solid var(--lc-border)',
                  color: 'var(--lc-text)',
                  backgroundColor: settingsOpen ? 'var(--lc-glass-border)' : 'transparent',
                }}
                onClick={() => setSettingsOpen(!settingsOpen)}
                aria-label="Toggle settings"
                title="Settings"
              >
                <FiSettings size={18} />
              </button>

              {settingsOpen && (
                <div
                  className="glass-surface position-absolute end-0 mt-2 p-1"
                  style={{
                    width: 180,
                    zIndex: 1050,
                    boxShadow: '0 10px 25px rgba(0,0,0,0.5)',
                    border: '1px solid rgba(255,255,255,0.08)'
                  }}
                >
                  <button
                    type="button"
                    className="btn btn-link text-start w-100 px-3 py-2 d-flex align-items-center gap-2 text-decoration-none"
                    style={{ color: 'var(--lc-text)', fontSize: '0.85rem' }}
                    onClick={() => {
                      setProfileOpen(true);
                      setSettingsOpen(false);
                    }}
                  >
                    <FiUser size={14} /> My Profile
                  </button>
                  <button
                    type="button"
                    className="btn btn-link text-start w-100 px-3 py-2 d-flex align-items-center gap-2 text-decoration-none"
                    style={{ color: 'var(--lc-text)', fontSize: '0.85rem' }}
                    onClick={() => {
                      navigate('/change-password');
                      setSettingsOpen(false);
                    }}
                  >
                    <FiKey size={14} /> Change Password
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="app-shell-content">
          <Outlet />
        </main>
      </div>

      <Modal open={profileOpen} onClose={() => setProfileOpen(false)} title="My Profile" size="md">
        <div className="p-2">
          <div className="d-flex align-items-center gap-3 mb-4">
            <div
              className="rounded-circle d-flex align-items-center justify-content-center text-white fw-bold"
              style={{
                width: 64,
                height: 64,
                background: 'var(--lc-primary)',
                color: 'var(--lc-primary-contrast)',
                fontSize: '1.5rem',
              }}
            >
              {user?.firstName?.[0] || ''}{user?.lastName?.[0] || ''}
            </div>
            <div>
              <h4 className="h5 mb-1" style={{ color: 'var(--lc-heading)' }}>
                {user?.firstName} {user?.lastName}
              </h4>
              <p className="text-muted small mb-0">@{user?.username}</p>
            </div>
          </div>
          <div className="row g-3">
            <div className="col-sm-6">
              <label className="form-label text-muted small mb-1">Email</label>
              <div className="fw-medium">{user?.email || '—'}</div>
            </div>
            <div className="col-sm-6">
              <label className="form-label text-muted small mb-1">Phone Number</label>
              <div className="fw-medium">{user?.phoneNumber || '—'}</div>
            </div>
            <div className="col-sm-6">
              <label className="form-label text-muted small mb-1">Role</label>
              <div className="fw-medium">
                {user?.roleName ? user.roleName.replace('ROLE_', '').replaceAll('_', ' ') : '—'}
              </div>
            </div>
            <div className="col-sm-6">
              <label className="form-label text-muted small mb-1">Status</label>
              <div>
                <span
                  className="badge rounded-pill px-2 py-1 small"
                  style={{
                    border: '1px solid var(--lc-success)',
                    color: 'var(--lc-success)',
                    background: 'rgba(0,0,0,0)',
                  }}
                >
                  {user?.status || 'ACTIVE'}
                </span>
              </div>
            </div>
            {user?.assignedHomeSiteName && (
              <div className="col-12">
                <label className="form-label text-muted small mb-1">Assigned Home Site</label>
                <div className="fw-medium">
                  {user.assignedHomeSiteName} ({user.assignedHomeSiteId})
                </div>
              </div>
            )}
          </div>
        </div>
      </Modal>
    </div>
  );
}
