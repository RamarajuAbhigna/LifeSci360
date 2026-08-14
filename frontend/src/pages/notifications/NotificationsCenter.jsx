import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import {
  FiBell,
  FiTrash2,
  FiCheck,
  FiMail,
  FiRefreshCw,
  FiAlertTriangle,
  FiAlertOctagon,
  FiInfo,
  FiPlus,
  FiX,
  FiSearch,
  FiArrowLeft,
  FiUser,
  FiUsers,
  FiMapPin,
  FiEye,
  FiClock,
  FiPlusCircle
} from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { notificationService } from '../../services/notificationService';
import { userService } from '../../services/userService';
import { siteService } from '../../services/siteService';
import StatusBadge from '../../components/ui/StatusBadge';
import Pagination from '../../components/ui/Pagination';

const SEND_NOTIFICATION_ROLES = ['ROLE_ADMIN', 'ROLE_CLINICAL_TRIAL_MANAGER'];

// Static System Roles List for Compose Dropdown
const SYSTEM_ROLES = [
  { value: 'ROLE_ADMIN', label: 'Administrator' },
  { value: 'ROLE_CLINICAL_TRIAL_MANAGER', label: 'Clinical Trial Manager' },
  { value: 'ROLE_DATA_MANAGER', label: 'Data Manager' },
  { value: 'ROLE_INVESTIGATOR', label: 'Investigator' },
  { value: 'ROLE_LAB_TECHNICIAN', label: 'Lab Technician' },
  { value: 'ROLE_REGULATORY_OFFICER', label: 'Regulatory Officer' },
  { value: 'ROLE_RESEARCH_SCIENTIST', label: 'Research Scientist' }
];

export default function NotificationsCenter() {
  const { user: currentUser } = useAuth();
  const userRole = currentUser?.roleName || '';
  const canCompose = SEND_NOTIFICATION_ROLES.includes(userRole);

  // Screen State: 'inbox' | 'outbox' | 'compose' | 'details'
  const [activeTab, setActiveTab] = useState('inbox');
  const [selectedNotification, setSelectedNotification] = useState(null);
  const [detailsBackTab, setDetailsBackTab] = useState('inbox');

  // Loading States
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  
  // Lists
  const [notifications, setNotifications] = useState([]);
  const [allUsers, setAllUsers] = useState([]);
  const [allSites, setAllSites] = useState([]);

  // Pagination
  const [currentPage, setCurrentPage] = useState(1);
  const itemsPerPage = 10;

  // Search & Filter States
  const [searchText, setSearchText] = useState('');
  const [priorityFilter, setPriorityFilter] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState(''); // 'READ' or 'UNREAD' or ''

  // Date Filter (Outbox Only)
  const [dateFilter, setDateFilter] = useState('');

  // Compose Form States
  const [composeTitle, setComposeTitle] = useState('');
  const [composeMessage, setComposeMessage] = useState('');
  const [composePriority, setComposePriority] = useState('MEDIUM');
  const [composeCategory, setComposeCategory] = useState('GENERAL');
  
  // Compose Multi-select Recipients Selection States
  const [selectedUsers, setSelectedUsers] = useState([]);
  const [selectedRoles, setSelectedRoles] = useState([]);
  const [selectedSites, setSelectedSites] = useState([]);

  // Search filter inputs for Compose dropdown panels
  const [userSearchText, setUserSearchText] = useState('');
  const [siteSearchText, setSiteSearchText] = useState('');
  const [roleSearchText, setRoleSearchText] = useState('');

  const [showConfirmSend, setShowConfirmSend] = useState(false);
  const [sending, setSending] = useState(false);

  // Fetch Received (Inbox) or Sent (Outbox) Notifications
  const loadNotifications = async () => {
    setLoading(true);
    setError('');
    try {
      const modeParam = activeTab === 'outbox' ? 'outbox' : 'inbox';
      const statusParam = activeTab === 'inbox' ? (statusFilter || null) : null;
      
      const data = await notificationService.getNotifications({
        mode: modeParam,
        status: statusParam,
        category: categoryFilter || null,
        priority: priorityFilter || null,
        search: searchText || null
      });

      setNotifications(data);
      setCurrentPage(1);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch notifications.'));
    } finally {
      setLoading(false);
    }
  };

  // Run on Tab Change or Filter Change
  useEffect(() => {
    if (currentUser && (activeTab === 'inbox' || activeTab === 'outbox')) {
      loadNotifications();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [currentUser, activeTab, statusFilter, categoryFilter, priorityFilter]);

  // Load support metadata for Compose panel
  useEffect(() => {
    if (activeTab === 'compose' && canCompose) {
      userService.getAll().then(setAllUsers).catch(() => setAllUsers([]));
      // siteService.getAll() returns one row per allocation — deduplicate by siteId
      siteService.getAll().then((rows) => {
        const seen = new Set();
        const unique = rows.filter((s) => {
          if (!s.siteId || seen.has(s.siteId)) return false;
          seen.add(s.siteId);
          return true;
        });
        setAllSites(unique);
      }).catch(() => setAllSites([]));
    }
  }, [activeTab, canCompose]);

  // Clean filters when switching tabs
  const handleTabChange = (tab) => {
    setActiveTab(tab);
    setSearchText('');
    setPriorityFilter('');
    setCategoryFilter('');
    setStatusFilter('');
    setDateFilter('');
    setSelectedNotification(null);
  };

  // Inbox Actions
  const handleMarkAsRead = async (e, id) => {
    e.stopPropagation(); // Avoid opening details page
    try {
      await notificationService.markAsRead(id);
      toast.success('Notification marked as read.');
      loadNotifications();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to mark as read.'));
    }
  };

  const handleMarkAsUnread = async (e, id) => {
    e.stopPropagation();
    try {
      await notificationService.markAsUnread(id);
      toast.success('Notification marked as unread.');
      loadNotifications();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to mark as unread.'));
    }
  };

  const handleDelete = async (e, id) => {
    e.stopPropagation();
    if (!window.confirm('Are you sure you want to delete this notification?')) return;
    try {
      await notificationService.delete(id);
      toast.success('Notification deleted.');
      loadNotifications();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to delete notification.'));
    }
  };

  const handleMarkAllAsRead = async () => {
    try {
      await notificationService.markAllAsRead();
      toast.success('All notifications marked as read.');
      loadNotifications();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to clear unread counts.'));
    }
  };

  // Details Viewer Setup
  const openDetails = async (notif) => {
    setSelectedNotification(notif);
    setDetailsBackTab(activeTab);
    setActiveTab('details');
    
    if (activeTab === 'inbox' && notif.status === 'UNREAD') {
      try {
        await notificationService.markAsRead(notif.notificationId);
        loadNotifications();
      } catch (err) {
        console.error('Failed to auto-mark as read', err);
      }
    }
  };

  // Compose Helper: Resolve unique users count
  const getUniqueRecipients = () => {
    const uniqueIds = new Set();
    const recipientList = [];

    // 1. Individual users
    selectedUsers.forEach((u) => {
      if (u && u.id && !uniqueIds.has(u.id)) {
        uniqueIds.add(u.id);
        recipientList.push(u);
      }
    });

    // 2. Roles matching
    if (selectedRoles.length > 0) {
      allUsers.forEach((u) => {
        const uRole = u.roleName || (u.role && (u.role.name || u.role.name?.name || u.role));
        if (uRole && selectedRoles.includes(String(uRole)) && !uniqueIds.has(u.id)) {
          uniqueIds.add(u.id);
          recipientList.push(u);
        }
      });
    }

    // 3. Sites matching — UserDto.assignedHomeSiteId is the correct field
    if (selectedSites.length > 0) {
      const siteIds = selectedSites.map((s) => s.siteId);
      allUsers.forEach((u) => {
        const uSiteId = u.assignedHomeSiteId;
        if (uSiteId && siteIds.includes(uSiteId) && !uniqueIds.has(u.id)) {
          uniqueIds.add(u.id);
          recipientList.push(u);
        }
      });
    }

    return recipientList;
  };

  const handleSendNotification = async () => {
    if (!composeTitle.trim()) {
      toast.warning('Title is required.');
      return;
    }
    if (!composeMessage.trim()) {
      toast.warning('Message is required.');
      return;
    }

    const uniqueRecipients = getUniqueRecipients();
    if (uniqueRecipients.length === 0) {
      toast.warning('Notification must target at least one active recipient.');
      return;
    }

    setSending(true);
    try {
      const payload = {
        title: composeTitle.trim(),
        message: composeMessage.trim(),
        priority: composePriority,
        category: composeCategory,
        targetUserIds: selectedUsers.map((u) => u.id),
        targetRoles: selectedRoles,
        targetSiteIds: selectedSites.map((s) => s.siteId)
      };

      await notificationService.create(payload);
      toast.success('Notification broadcasted successfully.');
      
      // Clear Form state
      setComposeTitle('');
      setComposeMessage('');
      setComposePriority('MEDIUM');
      setComposeCategory('GENERAL');
      setSelectedUsers([]);
      setSelectedRoles([]);
      setSelectedSites([]);
      setShowConfirmSend(false);
      
      // Return to Outbox
      handleTabChange('outbox');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to send notification.'));
    } finally {
      setSending(false);
    }
  };

  // Helper formatting styles
  const getPriorityBadgeTone = (priority) => {
    switch (priority) {
      case 'CRITICAL':
        return 'danger';
      case 'HIGH':
        return 'warning';
      case 'MEDIUM':
        return 'info';
      default:
        return 'success';
    }
  };

  const getCategoryBadgeTone = (category) => {
    switch (category) {
      case 'SYSTEM':
      case 'COMPLIANCE':
        return 'danger';
      case 'LABORATORY':
      case 'SAMPLE':
        return 'warning';
      case 'PATIENT':
      case 'VISIT':
        return 'info';
      default:
        return 'secondary';
    }
  };

  const getPriorityColor = (priority) => {
    switch (priority) {
      case 'CRITICAL':
        return 'var(--lc-danger)';
      case 'HIGH':
        return 'var(--lc-warning)';
      case 'MEDIUM':
        return 'var(--lc-primary)';
      default:
        return 'var(--lc-success)';
    }
  };

  // Local Search Filters
  const displayedNotifications = notifications.filter((n) => {
    // Local date filter for Outbox
    if (activeTab === 'outbox' && dateFilter) {
      const sentDate = new Date(n.createdDate).toISOString().slice(0, 10);
      if (sentDate !== dateFilter) return false;
    }
    // Local search filter as fallback if search bar not triggered
    if (searchText) {
      const searchLower = searchText.toLowerCase();
      const titleMatch = n.title && n.title.toLowerCase().includes(searchLower);
      const msgMatch = n.message && n.message.toLowerCase().includes(searchLower);
      const senderMatch = n.senderUsername && n.senderUsername.toLowerCase().includes(searchLower);
      return titleMatch || msgMatch || senderMatch;
    }
    return true;
  });

  const paginatedNotifications = displayedNotifications.slice(
    (currentPage - 1) * itemsPerPage,
    currentPage * itemsPerPage
  );

  return (
    <div className="container py-5">
      {/* -------------------- BREADCRUMB / HEADER -------------------- */}
      <div className="mb-4">
        <nav aria-label="breadcrumb" className="small mb-2">
          <ol className="breadcrumb mb-0">
            <li className="breadcrumb-item"><a href="/" className="text-decoration-none" style={{ color: 'var(--lc-primary)' }}>Dashboard</a></li>
            <li className="breadcrumb-item active" aria-current="page">Notifications Center</li>
          </ol>
        </nav>
        <div className="d-flex align-items-center justify-content-between flex-wrap gap-3">
          <div>
            <h1 className="h3 fw-bold mb-1">Notifications Center</h1>
            <p className="text-muted small mb-0">Monitor logs, protocol changes, and patient status updates.</p>
          </div>
          {(activeTab === 'inbox' || activeTab === 'outbox') && (
            <div className="d-flex gap-2">
              <button
                type="button"
                className="btn btn-sm d-flex align-items-center gap-1 bg-transparent border rounded-2"
                style={{ borderColor: 'var(--lc-border)', color: 'var(--lc-text)' }}
                onClick={loadNotifications}
                title="Refresh notification feed"
              >
                <FiRefreshCw className={loading ? 'spin' : ''} size={14} /> Refresh
              </button>
              {canCompose && activeTab === 'outbox' && (
                <button
                  type="button"
                  className="btn btn-sm btn-primary rounded-2 d-flex align-items-center gap-1"
                  onClick={() => setActiveTab('compose')}
                >
                  <FiPlusCircle size={14} /> Compose Notification
                </button>
              )}
            </div>
          )}
        </div>
      </div>

      {/* -------------------- INBOX / OUTBOX TAB BUTTONS -------------------- */}
      {(activeTab === 'inbox' || activeTab === 'outbox') && canCompose && (
        <ul className="nav nav-tabs mb-4" style={{ borderColor: 'var(--lc-border)' }}>
          <li className="nav-item">
            <button
              className={`nav-link fw-semibold px-4 ${activeTab === 'inbox' ? 'active' : ''}`}
              style={{
                color: activeTab === 'inbox' ? 'var(--lc-primary)' : 'var(--lc-text-muted)',
                backgroundColor: activeTab === 'inbox' ? 'rgba(76, 215, 246, 0.05)' : 'transparent',
                borderColor: activeTab === 'inbox' ? 'var(--lc-border) var(--lc-border) transparent var(--lc-border)' : 'transparent'
              }}
              onClick={() => handleTabChange('inbox')}
            >
              Inbox (Received)
            </button>
          </li>
          <li className="nav-item">
            <button
              className={`nav-link fw-semibold px-4 ${activeTab === 'outbox' ? 'active' : ''}`}
              style={{
                color: activeTab === 'outbox' ? 'var(--lc-primary)' : 'var(--lc-text-muted)',
                backgroundColor: activeTab === 'outbox' ? 'rgba(76, 215, 246, 0.05)' : 'transparent',
                borderColor: activeTab === 'outbox' ? 'var(--lc-border) var(--lc-border) transparent var(--lc-border)' : 'transparent'
              }}
              onClick={() => handleTabChange('outbox')}
            >
              Outbox (Sent Log)
            </button>
          </li>
        </ul>
      )}

      {/* -------------------- SCREEN 1 & 2: FEED LIST VIEW -------------------- */}
      {(activeTab === 'inbox' || activeTab === 'outbox') && (
        <div className="row g-4">
          {/* Filters Sidebar */}
          <div className="col-lg-3">
            <div className="glass-card p-4">
              <h5 className="h6 fw-bold mb-3 border-bottom pb-2" style={{ borderColor: 'var(--lc-border)' }}>Search & Filters</h5>

              {/* Text Search */}
              <div className="mb-3">
                <label className="form-label small text-muted mb-1">Search Keywords</label>
                <div className="input-group input-group-sm">
                  <span className="input-group-text bg-transparent border-end-0" style={{ borderColor: 'var(--lc-border)' }}>
                    <FiSearch size={12} className="text-muted" />
                  </span>
                  <input
                    type="text"
                    className="form-control border-start-0"
                    placeholder="e.g. Protocol, urgent..."
                    style={{ borderColor: 'var(--lc-border)' }}
                    value={searchText}
                    onChange={(e) => setSearchText(e.target.value)}
                  />
                </div>
              </div>

              {/* Priority Filter */}
              <div className="mb-3">
                <label className="form-label small text-muted mb-1">Priority</label>
                <select
                  className="form-select form-select-sm"
                  style={{ borderColor: 'var(--lc-border)' }}
                  value={priorityFilter}
                  onChange={(e) => setPriorityFilter(e.target.value)}
                >
                  <option value="">All Priorities</option>
                  <option value="LOW">Low</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HIGH">High</option>
                  <option value="CRITICAL">Critical</option>
                </select>
              </div>

              {/* Category Filter */}
              <div className="mb-3">
                <label className="form-label small text-muted mb-1">Category</label>
                <select
                  className="form-select form-select-sm"
                  style={{ borderColor: 'var(--lc-border)' }}
                  value={categoryFilter}
                  onChange={(e) => setCategoryFilter(e.target.value)}
                >
                  <option value="">All Categories</option>
                  <option value="GENERAL">General</option>
                  <option value="PROTOCOL">Protocol</option>
                  <option value="PATIENT">Patient</option>
                  <option value="LABORATORY">Laboratory</option>
                  <option value="SAMPLE">Sample</option>
                  <option value="VISIT">Visit</option>
                  <option value="COMPLIANCE">Compliance</option>
                  <option value="SYSTEM">System</option>
                </select>
              </div>

              {/* Read/Unread Filter (Inbox Only) */}
              {activeTab === 'inbox' && (
                <div className="mb-3">
                  <label className="form-label small text-muted mb-1">Read Status</label>
                  <div className="d-flex flex-column gap-2 mt-1">
                    <button
                      type="button"
                      className={`btn btn-sm text-start rounded-2 px-3 py-2 ${statusFilter === '' ? 'btn-primary' : 'btn-outline-secondary'}`}
                      onClick={() => setStatusFilter('')}
                    >
                      All Messages
                    </button>
                    <button
                      type="button"
                      className={`btn btn-sm text-start rounded-2 px-3 py-2 ${statusFilter === 'UNREAD' ? 'btn-primary' : 'btn-outline-secondary'}`}
                      onClick={() => setStatusFilter('UNREAD')}
                    >
                      Unread
                    </button>
                    <button
                      type="button"
                      className={`btn btn-sm text-start rounded-2 px-3 py-2 ${statusFilter === 'READ' ? 'btn-primary' : 'btn-outline-secondary'}`}
                      onClick={() => setStatusFilter('READ')}
                    >
                      Read
                    </button>
                  </div>
                </div>
              )}

              {/* Date Filter (Outbox Only) */}
              {activeTab === 'outbox' && (
                <div className="mb-3">
                  <label className="form-label small text-muted mb-1">Sent Date</label>
                  <input
                    type="date"
                    className="form-control form-control-sm"
                    style={{ borderColor: 'var(--lc-border)' }}
                    value={dateFilter}
                    onChange={(e) => setDateFilter(e.target.value)}
                    max={new Date().toISOString().split('T')[0]}
                  />
                </div>
              )}

              {/* Bulk Action (Inbox Only) */}
              {activeTab === 'inbox' && (
                <button
                  type="button"
                  className="btn btn-sm btn-outline-primary rounded-2 w-100 mt-2 py-2"
                  onClick={handleMarkAllAsRead}
                >
                  Mark All as Read
                </button>
              )}
            </div>
          </div>

          {/* List Content */}
          <div className="col-lg-9">
            <div className="glass-surface p-0 overflow-hidden">
              {loading ? (
                <div className="text-center py-5">
                  <div className="spinner-border text-primary" role="status">
                    <span className="visually-hidden">Loading...</span>
                  </div>
                </div>
              ) : error ? (
                <div className="alert alert-danger rounded-2 m-4">{error}</div>
              ) : displayedNotifications.length === 0 ? (
                <div className="text-center py-5">
                  <FiBell size={40} className="text-muted mb-3" />
                  <h6 className="fw-semibold">No notifications found</h6>
                  <p className="text-muted small mb-0">Try clearing filters or running a refresh.</p>
                </div>
              ) : (
                <div className="table-responsive">
                  <table className="table table-hover align-middle mb-0" style={{ borderCollapse: 'separate' }}>
                    <thead className="table-light small text-uppercase">
                      <tr>
                        {activeTab === 'inbox' ? (
                          <>
                            <th style={{ width: '4%' }}></th>
                            <th style={{ width: '25%' }}>Title</th>
                            <th style={{ width: '38%' }}>Message</th>
                            <th style={{ width: '13%' }}>Sender</th>
                            <th style={{ width: '10%' }}>Category</th>
                            <th style={{ width: '10%' }}>Actions</th>
                          </>
                        ) : (
                          <>
                            <th style={{ width: '28%' }}>Title</th>
                            <th style={{ width: '25%' }}>Recipients</th>
                            <th style={{ width: '10%' }}>Priority</th>
                            <th style={{ width: '12%' }}>Category</th>
                            <th style={{ width: '13%' }}>Sent Date</th>
                            <th style={{ width: '12%' }}>Read Count</th>
                          </>
                        )}
                      </tr>
                    </thead>
                    <tbody style={{ fontSize: '0.875rem' }}>
                      {paginatedNotifications.map((notif) => {
                        const isUnread = activeTab === 'inbox' && notif.status === 'UNREAD';
                        return (
                          <tr
                            key={notif.notificationId}
                            style={{
                              cursor: 'pointer',
                              backgroundColor: isUnread ? 'rgba(76, 215, 246, 0.02)' : 'transparent',
                              fontWeight: isUnread ? '600' : 'normal'
                            }}
                            onClick={() => openDetails(notif)}
                          >
                            {activeTab === 'inbox' ? (
                              <>
                                {/* Unread indicator or dot */}
                                <td>
                                  <span
                                    className="d-block rounded-circle"
                                    style={{
                                      width: '8px',
                                      height: '8px',
                                      backgroundColor: isUnread ? getPriorityColor(notif.priority) : 'transparent',
                                      boxShadow: isUnread ? `0 0 8px ${getPriorityColor(notif.priority)}` : 'none'
                                    }}
                                  />
                                </td>
                                {/* Title */}
                                <td className={isUnread ? 'text-dark' : 'text-muted'}>
                                  <div className="d-flex align-items-center gap-2">
                                    <span className="fw-semibold">{notif.title || 'System Alert'}</span>
                                    <span className={`badge bg-light text-${getPriorityBadgeTone(notif.priority)} border border-${getPriorityBadgeTone(notif.priority)}`} style={{ fontSize: '0.65rem' }}>
                                      {notif.priority}
                                    </span>
                                  </div>
                                </td>
                                {/* Message preview */}
                                <td className="text-muted">
                                  <div className="text-truncate-2" style={{ maxWidth: '350px' }}>
                                    {notif.message}
                                  </div>
                                  <span className="small text-muted text-mono d-block mt-1" style={{ fontSize: '0.7rem' }}>
                                    <FiClock size={10} className="me-1" />
                                    {new Date(notif.createdDate).toLocaleString()}
                                  </span>
                                </td>
                                {/* Sender */}
                                <td className="text-muted">
                                  <div className="fw-semibold text-dark">{notif.senderUsername || 'SYSTEM'}</div>
                                  <div className="small text-muted" style={{ fontSize: '0.75rem' }}>{notif.senderRole || 'SYSTEM'}</div>
                                </td>
                                {/* Category */}
                                <td>
                                  <StatusBadge status={notif.category} tone={getCategoryBadgeTone(notif.category)} />
                                </td>
                                {/* Actions */}
                                <td>
                                  <div className="d-flex gap-1">
                                    {isUnread ? (
                                      <button
                                        type="button"
                                        className="btn btn-xs btn-outline-success rounded-2 p-1"
                                        onClick={(e) => handleMarkAsRead(e, notif.notificationId)}
                                        title="Mark as Read"
                                      >
                                        <FiCheck size={14} />
                                      </button>
                                    ) : (
                                      <button
                                        type="button"
                                        className="btn btn-xs btn-outline-secondary rounded-2 p-1"
                                        onClick={(e) => handleMarkAsUnread(e, notif.notificationId)}
                                        title="Mark as Unread"
                                      >
                                        <FiMail size={14} />
                                      </button>
                                    )}
                                    <button
                                      type="button"
                                      className="btn btn-xs btn-outline-danger rounded-2 p-1"
                                      onClick={(e) => handleDelete(e, notif.notificationId)}
                                      title="Delete Notification"
                                    >
                                      <FiTrash2 size={14} />
                                    </button>
                                  </div>
                                </td>
                              </>
                            ) : (
                              <>
                                {/* Outbox details */}
                                <td>
                                  <div className="fw-semibold text-dark">{notif.title}</div>
                                  <div className="text-truncate text-muted small" style={{ maxWidth: '250px' }}>{notif.message}</div>
                                </td>
                                <td>
                                  <span className="text-dark small"><FiUsers size={12} className="me-1 text-muted" />{notif.recipientSummary || 'Recipients'}</span>
                                </td>
                                <td>
                                  <StatusBadge status={notif.priority} tone={getPriorityBadgeTone(notif.priority)} />
                                </td>
                                <td>
                                  <StatusBadge status={notif.category} tone={getCategoryBadgeTone(notif.category)} />
                                </td>
                                <td className="text-muted text-mono small">
                                  {new Date(notif.createdDate).toLocaleDateString()}
                                </td>
                                <td>
                                  <span className="badge bg-light text-dark border fw-normal">
                                    {notif.readCount} / {notif.totalRecipients} Read
                                  </span>
                                </td>
                              </>
                            )}
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
            
            <Pagination
              currentPage={currentPage}
              totalPages={Math.ceil(displayedNotifications.length / itemsPerPage)}
              onPageChange={setCurrentPage}
            />
          </div>
        </div>
      )}

      {/* -------------------- SCREEN 3: COMPOSE NOTIFICATION -------------------- */}
      {activeTab === 'compose' && (
        <div className="row justify-content-center">
          <div className="col-lg-10">
            <div className="d-flex align-items-center gap-2 mb-3">
              <button
                type="button"
                className="btn btn-sm d-flex align-items-center gap-1 bg-transparent border rounded-2"
                onClick={() => handleTabChange('outbox')}
              >
                <FiArrowLeft size={14} /> Back to Outbox
              </button>
            </div>
            
            <div className="glass-card p-4">
              <h4 className="fw-bold mb-4 border-bottom pb-2" style={{ borderColor: 'var(--lc-border)' }}>Compose System Broadcast</h4>
              
              <div className="row g-3 mb-4">
                <div className="col-md-6">
                  <label className="form-label small fw-semibold">Priority Level *</label>
                  <div className="d-flex gap-2">
                    {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((p) => (
                      <button
                        key={p}
                        type="button"
                        className={`btn btn-sm flex-fill rounded-2 py-2 ${composePriority === p ? `btn-${getPriorityBadgeTone(p)}` : 'btn-outline-secondary'}`}
                        onClick={() => setComposePriority(p)}
                      >
                        {p}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="col-md-6">
                  <label className="form-label small fw-semibold">Target Category *</label>
                  <select
                    className="form-select"
                    value={composeCategory}
                    onChange={(e) => setComposeCategory(e.target.value)}
                  >
                    <option value="GENERAL">General</option>
                    <option value="PROTOCOL">Protocol</option>
                    <option value="PATIENT">Patient</option>
                    <option value="LABORATORY">Laboratory</option>
                    <option value="SAMPLE">Sample</option>
                    <option value="VISIT">Visit</option>
                    <option value="COMPLIANCE">Compliance</option>
                    <option value="SYSTEM">System</option>
                  </select>
                </div>

                <div className="col-12 mt-3">
                  <label className="form-label small fw-semibold">Title *</label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="e.g. Schedule Update or Lab Safety Guidelines"
                    value={composeTitle}
                    onChange={(e) => setComposeTitle(e.target.value)}
                    required
                  />
                </div>

                <div className="col-12">
                  <label className="form-label small fw-semibold">Message Body *</label>
                  <textarea
                    className="form-control"
                    rows={4}
                    placeholder="Provide details about the update or broadcast alert..."
                    value={composeMessage}
                    onChange={(e) => setComposeMessage(e.target.value)}
                    required
                  />
                </div>
              </div>

              {/* ----------------- RECIPIENT TARGETS SELECTION ----------------- */}
              <h5 className="h6 fw-bold mb-3 border-bottom pb-2 mt-4" style={{ borderColor: 'var(--lc-border)' }}>Recipients Target Groups</h5>

              <div className="row g-4">
                {/* Search Target: Users */}
                <div className="col-md-4">
                  <div className="p-3 border rounded-3 bg-light h-100 d-flex flex-column" style={{ borderColor: 'var(--lc-border)', minHeight: '220px' }}>
                    <div className="fw-semibold small mb-2 d-flex align-items-center gap-1"><FiUser className="text-muted" /> Individual Users</div>
                    <input
                      type="text"
                      className="form-control form-control-sm mb-2"
                      placeholder="Search users..."
                      value={userSearchText}
                      onChange={(e) => setUserSearchText(e.target.value)}
                    />
                    <div className="overflow-auto flex-grow-1" style={{ maxHeight: '140px' }}>
                      {allUsers
                        .filter((u) => u.username.toLowerCase().includes(userSearchText.toLowerCase()) && !selectedUsers.some((x) => x.id === u.id))
                        .map((u) => (
                          <div
                            key={u.id}
                            className="p-1 px-2 mb-1 rounded small bg-white border cursor-pointer hover-bg-light d-flex align-items-center justify-content-between"
                            onClick={() => setSelectedUsers([...selectedUsers, u])}
                          >
                            <span>{u.username} <span className="text-muted">({u.roleName?.replace('ROLE_', '') || 'User'})</span></span>
                            <FiPlus className="text-primary" size={12} />
                          </div>
                        ))}
                    </div>
                  </div>
                </div>

                {/* Search Target: Roles */}
                <div className="col-md-4">
                  <div className="p-3 border rounded-3 bg-light h-100 d-flex flex-column" style={{ borderColor: 'var(--lc-border)', minHeight: '220px' }}>
                    <div className="fw-semibold small mb-2 d-flex align-items-center gap-1"><FiUsers className="text-muted" /> User Roles</div>
                    <input
                      type="text"
                      className="form-control form-control-sm mb-2"
                      placeholder="Search roles..."
                      value={roleSearchText}
                      onChange={(e) => setRoleSearchText(e.target.value)}
                    />
                    <div className="overflow-auto flex-grow-1" style={{ maxHeight: '140px' }}>
                      {SYSTEM_ROLES
                        .filter((r) => r.label.toLowerCase().includes(roleSearchText.toLowerCase()) && !selectedRoles.includes(r.value))
                        .map((r) => (
                          <div
                            key={r.value}
                            className="p-1 px-2 mb-1 rounded small bg-white border cursor-pointer hover-bg-light d-flex align-items-center justify-content-between"
                            onClick={() => setSelectedRoles([...selectedRoles, r.value])}
                          >
                            <span>{r.label}</span>
                            <FiPlus className="text-primary" size={12} />
                          </div>
                        ))}
                    </div>
                  </div>
                </div>

                {/* Search Target: Sites */}
                <div className="col-md-4">
                  <div className="p-3 border rounded-3 bg-light h-100 d-flex flex-column" style={{ borderColor: 'var(--lc-border)', minHeight: '220px' }}>
                    <div className="fw-semibold small mb-2 d-flex align-items-center gap-1"><FiMapPin className="text-muted" /> Clinical Sites</div>
                    <input
                      type="text"
                      className="form-control form-control-sm mb-2"
                      placeholder="Search Sites"
                      value={siteSearchText}
                      onChange={(e) => setSiteSearchText(e.target.value)}
                    />
                    <div className="overflow-auto flex-grow-1" style={{ maxHeight: '140px' }}>
                      {allSites
                        .filter((s) => s.name.toLowerCase().includes(siteSearchText.toLowerCase()) && !selectedSites.some((x) => x.siteId === s.siteId))
                        .map((s) => (
                          <div
                            key={s.siteId}
                            className="p-1 px-2 mb-1 rounded small bg-white border cursor-pointer hover-bg-light d-flex align-items-center justify-content-between"
                            onClick={() => setSelectedSites([...selectedSites, s])}
                          >
                            <span>{s.name} <span className="text-muted">({s.location})</span></span>
                            <FiPlus className="text-primary" size={12} />
                          </div>
                        ))}
                    </div>
                  </div>
                </div>
              </div>

              {/* Selected Targets Chips Section */}
              <div className="mt-4 p-3 border rounded-3 bg-white" style={{ borderColor: 'var(--lc-border)' }}>
                <div className="text-muted small mb-2 fw-semibold">Target Broadcast Recipients:</div>
                
                {selectedUsers.length === 0 && selectedRoles.length === 0 && selectedSites.length === 0 ? (
                  <span className="text-muted small italic">No targets selected yet. Select from lists above.</span>
                ) : (
                  <div className="d-flex flex-wrap gap-2">
                    {/* User Chips */}
                    {selectedUsers.map((u) => (
                      <span key={u.id} className="badge bg-light text-dark border d-flex align-items-center gap-1 p-2 rounded-2">
                        <FiUser size={12} className="text-muted" /> {u.username}
                        <FiX size={12} className="cursor-pointer text-danger ms-1" onClick={() => setSelectedUsers(selectedUsers.filter((x) => x.id !== u.id))} />
                      </span>
                    ))}

                    {/* Role Chips */}
                    {selectedRoles.map((r) => {
                      const found = SYSTEM_ROLES.find((x) => x.value === r);
                      return (
                        <span key={r} className="badge bg-light text-primary border border-primary d-flex align-items-center gap-1 p-2 rounded-2">
                          <FiUsers size={12} /> {found ? found.label : r}
                          <FiX size={12} className="cursor-pointer text-danger ms-1" onClick={() => setSelectedRoles(selectedRoles.filter((x) => x !== r))} />
                        </span>
                      );
                    })}

                    {/* Site Chips */}
                    {selectedSites.map((s) => (
                      <span key={s.siteId} className="badge bg-light text-success border border-success d-flex align-items-center gap-1 p-2 rounded-2">
                        <FiMapPin size={12} /> {s.name}
                        <FiX size={12} className="cursor-pointer text-danger ms-1" onClick={() => setSelectedSites(selectedSites.filter((x) => x.siteId !== s.siteId))} />
                      </span>
                    ))}
                  </div>
                )}
                
                {/* Broadcast Users Summary */}
                {(selectedUsers.length > 0 || selectedRoles.length > 0 || selectedSites.length > 0) && (
                  <div className="alert alert-info rounded-2 py-2 px-3 small mb-0 mt-3 d-inline-block">
                    Notification will be sent to <strong>{getUniqueRecipients().length} unique users</strong>.
                  </div>
                )}
              </div>

              {/* Form Buttons */}
              <div className="d-flex justify-content-end gap-2 mt-4">
                <button
                  type="button"
                  className="btn btn-sm btn-outline-secondary rounded-2 px-4 py-2"
                  onClick={() => handleTabChange('outbox')}
                >
                  Cancel
                </button>
                <button
                  type="button"
                  className="btn btn-sm btn-primary rounded-2 px-4 py-2"
                  onClick={() => setShowConfirmSend(true)}
                  disabled={!composeTitle.trim() || !composeMessage.trim() || getUniqueRecipients().length === 0}
                >
                  Send Notification
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* -------------------- SCREEN 3b: CONFIRM SEND DIALOG -------------------- */}
      {showConfirmSend && (
        <div className="modal fade show d-block" style={{ backgroundColor: 'rgba(0,0,0,0.5)' }} tabIndex="-1" role="dialog">
          <div className="modal-dialog modal-dialog-centered" role="document">
            <div className="modal-content glass-card p-2 border-0">
              <div className="modal-header border-0 pb-1">
                <h5 className="modal-title fw-bold">Confirm Notification Send</h5>
                <button type="button" className="btn-close bg-white border rounded-circle p-2" onClick={() => setShowConfirmSend(false)}></button>
              </div>
              <div className="modal-body pb-3">
                <p className="text-muted mb-2">Are you sure you want to broadcast this notification to the selected target groups?</p>
                <div className="p-3 border rounded bg-light small">
                  <div className="mb-1"><strong>Title:</strong> {composeTitle}</div>
                  <div className="mb-1"><strong>Priority:</strong> <span className={`text-${getPriorityBadgeTone(composePriority)} fw-bold`}>{composePriority}</span></div>
                  <div><strong>Total Recipients:</strong> {getUniqueRecipients().length} unique users</div>
                </div>
              </div>
              <div className="modal-footer border-0 pt-0">
                <button type="button" className="btn btn-sm btn-outline-secondary rounded-2" onClick={() => setShowConfirmSend(false)}>
                  Cancel
                </button>
                <button type="button" className="btn btn-sm btn-primary rounded-2 px-3" onClick={handleSendNotification} disabled={sending}>
                  {sending ? 'Sending...' : 'Confirm & Send'}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* -------------------- SCREEN 4: NOTIFICATION DETAILS -------------------- */}
      {activeTab === 'details' && selectedNotification && (
        <div className="row justify-content-center">
          <div className="col-lg-8">
            <div className="d-flex align-items-center gap-2 mb-3">
              <button
                type="button"
                className="btn btn-sm d-flex align-items-center gap-1 bg-transparent border rounded-2"
                onClick={() => {
                  setActiveTab(detailsBackTab);
                  setSelectedNotification(null);
                }}
              >
                <FiArrowLeft size={14} /> Back to {detailsBackTab === 'outbox' ? 'Outbox' : 'Inbox'}
              </button>
            </div>

            <div className="glass-card p-4">
              <div className="d-flex align-items-start justify-content-between flex-wrap gap-2 mb-3 border-bottom pb-3" style={{ borderColor: 'var(--lc-border)' }}>
                <div>
                  <h3 className="fw-bold text-dark mb-2">{selectedNotification.title || 'System Alert'}</h3>
                  <div className="d-flex align-items-center gap-2 flex-wrap text-muted small">
                    <span className="d-flex align-items-center gap-1"><FiUser size={12} /> {selectedNotification.senderUsername || 'SYSTEM'} ({selectedNotification.senderRole || 'System Alert'})</span>
                    <span>•</span>
                    <span className="d-flex align-items-center gap-1"><FiClock size={12} /> {new Date(selectedNotification.createdDate).toLocaleString()}</span>
                  </div>
                </div>
                <div className="d-flex gap-2">
                  <StatusBadge status={selectedNotification.priority} tone={getPriorityBadgeTone(selectedNotification.priority)} />
                  <StatusBadge status={selectedNotification.category} tone={getCategoryBadgeTone(selectedNotification.category)} />
                </div>
              </div>

              <div className="py-2 mb-4" style={{ minHeight: '120px', whiteSpace: 'pre-wrap', lineHeight: '1.6' }}>
                {selectedNotification.message}
              </div>

              {/* Sent Notification Outbox Statistics Section */}
              {detailsBackTab === 'outbox' && (
                <div className="mt-4 p-4 border rounded-3 bg-light" style={{ borderColor: 'var(--lc-border)' }}>
                  <h6 className="fw-bold mb-3 d-flex align-items-center gap-1 text-dark"><FiEye size={16} className="text-primary" /> Delivery & Read Statistics</h6>
                  
                  <div className="row g-3 align-items-center">
                    <div className="col-md-5">
                      <div className="small text-muted mb-1">Target Recipients Summary:</div>
                      <div className="fw-semibold text-dark">{selectedNotification.recipientSummary || 'All Users'}</div>
                    </div>
                    <div className="col-md-7">
                      <div className="d-flex align-items-center justify-content-between small text-muted mb-1">
                        <span>Read Statistics:</span>
                        <span>{selectedNotification.readCount} of {selectedNotification.totalRecipients} read ({selectedNotification.totalRecipients > 0 ? Math.round((selectedNotification.readCount / selectedNotification.totalRecipients) * 100) : 0}%)</span>
                      </div>
                      <div className="progress" style={{ height: '8px', backgroundColor: 'var(--lc-border)' }}>
                        <div
                          className="progress-bar bg-success"
                          role="progressbar"
                          style={{
                            width: `${selectedNotification.totalRecipients > 0 ? (selectedNotification.readCount / selectedNotification.totalRecipients) * 100 : 0}%`,
                            borderRadius: '4px'
                          }}
                          aria-valuenow={selectedNotification.readCount}
                          aria-valuemin="0"
                          aria-valuemax={selectedNotification.totalRecipients}
                        />
                      </div>
                    </div>
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

