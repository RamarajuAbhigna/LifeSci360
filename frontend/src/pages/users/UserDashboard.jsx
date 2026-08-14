// Admin user management dashboard to search, register, reset, and delete user profiles.
import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import { FiPlus, FiTrash2 } from 'react-icons/fi';
import { userService } from '../../services/userService';
import { extractErrorMessage } from '../../utils/errors';
import { roleLabel } from '../../constants/roles';
import { useAuth } from '../../context/AuthContext';
import TempPasswordModal from '../../components/ui/TempPasswordModal';
import RegisterUserModal from './components/RegisterUserModal';
import EditUserModal from './components/EditUserModal';
import DeleteUserConfirmModal from './components/DeleteUserConfirmModal';
import Pagination from '../../components/ui/Pagination';

const STATUS_COLOR = {
  ACTIVE: 'var(--lc-success)',
  PASSWORD_RESET_REQUIRED: 'var(--lc-warning)',
  LOCKED: 'var(--lc-danger)',
};

function StatusBadge({ status }) {
  const color = STATUS_COLOR[status] || 'var(--lc-text-muted)';
  return (
    <span
      className="badge rounded-pill px-2 py-1 small"
      style={{ background: `rgba(0,0,0,0)`, border: `1px solid ${color}`, color }}
    >
      {status?.replaceAll('_', ' ')}
    </span>
  );
}

export default function UserDashboard() {
  const { user: currentUser } = useAuth();
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [filterText, setFilterText] = useState('');
  const [filterRole, setFilterRole] = useState('');
  const [filterStatus, setFilterStatus] = useState('');

  const filteredUsers = users.filter((u) => {
    const fullName = `${u.firstName || ''} ${u.lastName || ''}`.toLowerCase();
    const query = filterText.toLowerCase();
    const textMatches = !filterText || 
      fullName.includes(query) ||
      (u.username || '').toLowerCase().includes(query) ||
      (u.email || '').toLowerCase().includes(query) ||
      (u.id || '').toLowerCase().includes(query) ||
      (u.assignedHomeSiteName || '').toLowerCase().includes(query);

    const roleMatches = !filterRole || u.roleName === filterRole;
    const statusMatches = !filterStatus || u.status === filterStatus;

    return textMatches && roleMatches && statusMatches;
  });

  const [registerOpen, setRegisterOpen] = useState(false);
  const [editingUser, setEditingUser] = useState(null);
  const [deletingUser, setDeletingUser] = useState(null);
  const [tempPasswordInfo, setTempPasswordInfo] = useState(null);
  const [currentPage, setCurrentPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);

  const loadUsers = async () => {
    setLoading(true);
    setLoadError('');
    try {
      const data = await userService.getAll();
      setUsers(data);
      setCurrentPage(1);
    } catch (err) {
      setLoadError(extractErrorMessage(err, 'Could not load users.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadUsers();
  }, []);

  const handleRegistered = (created) => {
    setRegisterOpen(false);
    setUsers((prev) => [...prev, created]);
    setTempPasswordInfo({ username: created.username, temporaryPassword: created.temporaryPassword });
    toast.success(`User ${created.username} created successfully.`);
  };

  const handleUpdated = (updated) => {
    setEditingUser(null);
    setUsers((prev) => prev.map((u) => (u.id === updated.id ? updated : u)));
    toast.success(`User ${updated.username} updated successfully.`);
  };

  const handleDeleted = (id) => {
    setDeletingUser(null);
    setUsers((prev) => prev.filter((u) => u.id !== id));
    toast.success('User deleted successfully.');
  };

  return (
    <div>
      <div className="container py-5">
        <div className="d-flex align-items-center justify-content-between mb-4 flex-wrap gap-2">
          <div>
            <h1 className="h4 mb-1">User Management</h1>
            <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
              {filteredUsers.length} user{filteredUsers.length === 1 ? '' : 's'} found (out of {users.length})
            </p>
          </div>
          <button
            type="button"
            className="btn btn-primary rounded-2 d-flex align-items-center gap-2"
            onClick={() => setRegisterOpen(true)}
          >
            <FiPlus /> Register User
          </button>
        </div>

        <div className="glass-surface p-3 mb-4">
          <div className="row g-3 align-items-end">
            <div className="col-md-5">
              <label className="form-label small">Search User</label>
              <input
                type="text"
                className="form-control form-control-sm"
                placeholder="Search by Name, Username, Email, Site, or ID"
                value={filterText}
                onChange={(e) => {
                  setFilterText(e.target.value);
                  setCurrentPage(1);
                }}
              />
            </div>
            <div className="col-md-3">
              <label className="form-label small">Role</label>
              <select
                className="form-select form-select-sm"
                value={filterRole}
                onChange={(e) => {
                  setFilterRole(e.target.value);
                  setCurrentPage(1);
                }}
              >
                <option value="">All Roles</option>
                <option value="ROLE_ADMIN">Admin</option>
                <option value="ROLE_CLINICAL_TRIAL_MANAGER">Clinical Trial Manager</option>
                <option value="ROLE_RESEARCH_SCIENTIST">Research Scientist</option>
                <option value="ROLE_INVESTIGATOR">Investigator</option>
                <option value="ROLE_LAB_TECHNICIAN">Lab Technician</option>
                <option value="ROLE_DATA_MANAGER">Data Manager</option>
                <option value="ROLE_REGULATORY_OFFICER">Regulatory Officer</option>
              </select>
            </div>
            <div className="col-md-2">
              <label className="form-label small">Status</label>
              <select
                className="form-select form-select-sm"
                value={filterStatus}
                onChange={(e) => {
                  setFilterStatus(e.target.value);
                  setCurrentPage(1);
                }}
              >
                <option value="">All Statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="PASSWORD_RESET_REQUIRED">Reset Required</option>
                <option value="LOCKED">Locked</option>
              </select>
            </div>
            <div className="col-md-2">
              <button
                type="button"
                className="btn btn-sm btn-outline-secondary w-100"
                onClick={() => {
                  setFilterText('');
                  setFilterRole('');
                  setFilterStatus('');
                  setCurrentPage(1);
                }}
              >
                Clear Filters
              </button>
            </div>
          </div>
        </div>

        <div className="glass-surface p-0">
          {loading ? (
            <div className="d-flex justify-content-center py-5">
              <div className="spinner-border text-primary" role="status">
                <span className="visually-hidden">Loading…</span>
              </div>
            </div>
          ) : loadError ? (
            <div className="alert alert-danger rounded-2 m-3 mb-0">{loadError}</div>
          ) : (
            <>
              <div className="table-responsive">
              <table className="divider-table mb-0">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Name</th>
                    <th>Username</th>
                    <th>Email</th>
                    <th>Role</th>
                    <th>Status</th>
                    <th>Home Site</th>
                    <th className="text-end">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredUsers.slice((currentPage - 1) * pageSize, currentPage * pageSize).map((user) => (
                    <tr key={user.id}>
                      <td className="text-mono">{user.id}</td>
                      <td>
                        {user.firstName} {user.lastName}
                      </td>
                      <td className="text-mono">{user.username}</td>
                      <td>{user.email}</td>
                      <td>{roleLabel(user.roleName)}</td>
                      <td>
                        <StatusBadge status={user.status} />
                      </td>
                      <td>{user.assignedHomeSiteName || '—'}</td>
                      <td>
                        <div className="d-flex justify-content-end gap-1">
                          <button
                            type="button"
                            className="btn btn-sm rounded-2"
                            style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
                            title="Edit user"
                            onClick={() => setEditingUser(user)}
                          >
                            Edit
                          </button>

                          {currentUser?.username !== user.username && (
                            <button
                              type="button"
                              className="btn btn-sm rounded-2"
                              style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-danger)' }}
                              title="Delete user"
                              onClick={() => setDeletingUser(user)}
                            >
                              <FiTrash2 size={14} />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                  {!filteredUsers.length && (
                    <tr>
                      <td colSpan={8} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                        No users registered yet.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            <Pagination
              currentPage={currentPage}
              totalPages={Math.ceil(filteredUsers.length / pageSize)}
              onPageChange={setCurrentPage}
              pageSize={pageSize}
              onPageSizeChange={(newSize) => {
                setPageSize(newSize);
                setCurrentPage(1);
              }}
            />
            </>
          )}
        </div>
      </div>

      <RegisterUserModal
        open={registerOpen}
        onClose={() => setRegisterOpen(false)}
        onRegistered={handleRegistered}
      />

      <EditUserModal user={editingUser} onClose={() => setEditingUser(null)} onUpdated={handleUpdated} />

      <DeleteUserConfirmModal
        user={deletingUser}
        onClose={() => setDeletingUser(null)}
        onDeleted={handleDeleted}
      />

      <TempPasswordModal
        open={!!tempPasswordInfo}
        onClose={() => setTempPasswordInfo(null)}
        username={tempPasswordInfo?.username}
        temporaryPassword={tempPasswordInfo?.temporaryPassword}
      />
    </div>
  );
}

