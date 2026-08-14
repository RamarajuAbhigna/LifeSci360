// Notification bell header component displaying real-time system alerts dropdown.
import { useEffect, useState, useRef } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { FiBell, FiCheck, FiTrash2, FiExternalLink, FiInfo, FiAlertTriangle, FiAlertOctagon } from 'react-icons/fi';
import { notificationService } from '../../services/notificationService';
import { extractErrorMessage } from '../../utils/errors';
import { useAuth } from '../../context/AuthContext';

export default function NotificationBell() {
  const { user } = useAuth();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [isOpen, setIsOpen] = useState(false);
  const dropdownRef = useRef(null);
  const navigate = useNavigate();

  const loadNotifications = async () => {
    try {
      // Fetch received user notifications (inbox mode)
      const data = await notificationService.getNotifications({ mode: 'inbox' });
      // Keep only recent 5 for the bell dropdown
      setNotifications(data.slice(0, 5));
      
      // Calculate unread count
      const unreads = data.filter((n) => n.status === 'UNREAD').length;
      setUnreadCount(unreads);
    } catch (err) {
      console.error('Failed to load notifications in header bell:', extractErrorMessage(err));
    }
  };

  useEffect(() => {
    if (user) {
      loadNotifications();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user]);

  useEffect(() => {
    if (!user) return;
    // Poll for notifications every 30 seconds
    const interval = setInterval(loadNotifications, 30000);
    return () => clearInterval(interval);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user]);

  // Handle outside click to close dropdown
  useEffect(() => {
    const handleOutsideClick = (e) => {
      if (dropdownRef.current && !dropdownRef.current.contains(e.target)) {
        setIsOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutsideClick);
    return () => document.removeEventListener('mousedown', handleOutsideClick);
  }, []);

  const handleToggle = () => {
    setIsOpen(!isOpen);
    if (!isOpen) {
      loadNotifications();
    }
  };

  const handleMarkAsRead = async (e, id) => {
    e.stopPropagation();
    try {
      await notificationService.markAsRead(id);
      loadNotifications();
    } catch (err) {
      console.error('Failed to mark notification as read:', err);
    }
  };

  const handleDelete = async (e, id) => {
    e.stopPropagation();
    try {
      await notificationService.delete(id);
      loadNotifications();
    } catch (err) {
      console.error('Failed to delete notification:', err);
    }
  };

  const getCategoryIcon = (category, priority) => {
    if (priority === 'CRITICAL' || category === 'SYSTEM' || category === 'COMPLIANCE') {
      return <FiAlertOctagon className="text-danger" size={14} />;
    }
    if (priority === 'HIGH' || category === 'LABORATORY' || category === 'SAMPLE') {
      return <FiAlertTriangle className="text-warning" size={14} />;
    }
    return <FiInfo className="text-info" size={14} />;
  };

  return (
    <div className="position-relative" ref={dropdownRef}>
      <button
        type="button"
        className="btn rounded-2 d-flex align-items-center justify-content-center position-relative"
        style={{
          width: 38,
          height: 38,
          border: '1px solid var(--lc-border)',
          color: 'var(--lc-text)',
          backgroundColor: isOpen ? 'var(--lc-glass-border)' : 'transparent',
        }}
        onClick={handleToggle}
        aria-label="Toggle notifications"
      >
        <FiBell size={18} />
        {unreadCount > 0 && (
          <span
            className="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger"
            style={{
              fontSize: '0.65rem',
              padding: '0.25em 0.5em',
              marginTop: '4px',
              marginLeft: '-4px',
              boxShadow: '0 0 6px rgba(220, 53, 69, 0.6)'
            }}
          >
            {unreadCount}
          </span>
        )}
      </button>

      {isOpen && (
        <div
          className="glass-surface position-absolute end-0 mt-2 p-0"
          style={{
            width: 320,
            zIndex: 1050,
            maxHeight: 400,
            overflowY: 'auto',
            boxShadow: '0 10px 25px rgba(0,0,0,0.5)',
            border: '1px solid rgba(255,255,255,0.08)'
          }}
        >
          <div className="px-3 py-2 border-bottom d-flex align-items-center justify-content-between" style={{ borderColor: 'var(--lc-border)' }}>
            <span className="fw-semibold small text-uppercase" style={{ letterSpacing: '0.05em', color: 'var(--lc-text-muted)' }}>
              Recent Alerts
            </span>
            {unreadCount > 0 && (
              <span className="badge rounded px-2 py-0.5" style={{ fontSize: '0.7rem', border: '1px solid var(--lc-primary)', color: 'var(--lc-primary)', background: 'transparent' }}>
                {unreadCount} new
              </span>
            )}
          </div>

          <div className="d-flex flex-column" style={{ maxHeight: 280, overflowY: 'auto' }}>
            {notifications.length === 0 ? (
              <div className="text-center py-4 text-muted small">No recent notifications</div>
            ) : (
              notifications.map((notif) => (
                <div
                  key={notif.notificationId}
                  className="p-3 d-flex gap-2 align-items-start border-bottom position-relative notification-item-hover"
                  style={{
                    borderColor: 'var(--lc-border)',
                    backgroundColor: notif.status === 'UNREAD' ? 'rgba(76, 215, 246, 0.03)' : 'transparent',
                    cursor: 'pointer'
                  }}
                  onClick={() => {
                    setIsOpen(false);
                    navigate('/notifications');
                  }}
                >
                  <div className="pt-0.5">{getCategoryIcon(notif.category, notif.priority)}</div>
                  <div className="flex-grow-1 min-w-0">
                    <p
                      className={`mb-0 small text-truncate-2 ${notif.status === 'UNREAD' ? 'fw-semibold' : ''}`}
                      style={{
                        lineHeight: 1.3,
                        fontSize: '0.825rem',
                        color: notif.status === 'UNREAD' ? 'var(--lc-text)' : 'var(--lc-text-muted)'
                      }}
                    >
                      {notif.title ? `${notif.title}: ` : ''}{notif.message}
                    </p>
                    <span className="text-muted text-mono text-uppercase" style={{ fontSize: '0.6rem' }}>
                      {notif.category} • {new Date(notif.createdDate).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                    </span>
                  </div>

                  <div className="d-flex gap-1 align-items-center">
                    {notif.status === 'UNREAD' && (
                      <button
                        type="button"
                        className="btn btn-link text-success p-0"
                        onClick={(e) => handleMarkAsRead(e, notif.notificationId)}
                        title="Mark as read"
                      >
                        <FiCheck size={14} />
                      </button>
                    )}
                    <button
                      type="button"
                      className="btn btn-link text-danger p-0"
                      onClick={(e) => handleDelete(e, notif.notificationId)}
                      title="Delete"
                    >
                      <FiTrash2 size={12} />
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>

          <div className="p-2 border-top text-center" style={{ borderColor: 'var(--lc-border)' }}>
            <Link
              to="/notifications"
              className="d-inline-flex align-items-center gap-1 text-decoration-none small"
              style={{ color: 'var(--lc-primary)', fontWeight: 500 }}
              onClick={() => setIsOpen(false)}
            >
              Notifications Center <FiExternalLink size={12} />
            </Link>
          </div>
        </div>
      )}
    </div>
  );
}

