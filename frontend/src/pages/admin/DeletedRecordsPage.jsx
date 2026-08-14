// Admin-only page listing soft-deleted records across core clinical entities.
import { useEffect, useState } from 'react';
import { FiRefreshCw, FiArchive } from 'react-icons/fi';
import { extractErrorMessage } from '../../utils/errors';
import { userService } from '../../services/userService';
import { protocolService } from '../../services/protocolService';
import { siteService } from '../../services/siteService';
import { visitService } from '../../services/visitService';

const ENTITIES = [
  {
    key: 'users',
    label: 'Users',
    fetch: userService.getDeleted,
    columns: [
      { header: 'ID', render: (r) => r.id },
      { header: 'Username', render: (r) => r.username },
      { header: 'Email', render: (r) => r.email },
      { header: 'Role', render: (r) => r.roleName },
    ],
  },
  {
    key: 'protocols',
    label: 'Protocols',
    fetch: protocolService.getDeleted,
    columns: [
      { header: 'ID', render: (r) => r.protocolId },
      { header: 'Title', render: (r) => r.title },
      { header: 'Phase', render: (r) => r.phase },
      { header: 'Status', render: (r) => r.status },
    ],
  },
  {
    key: 'sites',
    label: 'Sites',
    fetch: siteService.getDeleted,
    columns: [
      { header: 'ID', render: (r) => r.siteId },
      { header: 'Name', render: (r) => r.name },
      { header: 'Location', render: (r) => r.location },
      { header: 'Status', render: (r) => r.status },
    ],
  },
  {
    key: 'visits',
    label: 'Visits',
    fetch: visitService.getDeleted,
    columns: [
      { header: 'ID', render: (r) => r.visitId },
      { header: 'Patient', render: (r) => r.patientId },
      { header: 'Protocol', render: (r) => r.protocolId },
      { header: 'Visit Date', render: (r) => r.visitDate },
    ],
  },
];

export default function DeletedRecordsPage() {
  const [activeKey, setActiveKey] = useState(ENTITIES[0].key);
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const activeEntity = ENTITIES.find((e) => e.key === activeKey);

  const loadRecords = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await activeEntity.fetch();
      setRecords(data);
    } catch (err) {
      setError(extractErrorMessage(err, `Could not load deleted ${activeEntity.label.toLowerCase()}.`));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadRecords();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [activeKey]);

  return (
    <div className="container py-5">
      <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-4">
        <div>
          <h1 className="h3 mb-1">Deleted Records</h1>
          <p className="text-muted small mb-0">
            Records here have been soft-deleted and are excluded from every normal screen in the app. Nothing is permanently removed from the database.
          </p>
        </div>
        <button
          type="button"
          className="btn btn-sm rounded-2 d-flex align-items-center gap-1"
          style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
          onClick={loadRecords}
        >
          <FiRefreshCw size={14} /> Refresh
        </button>
      </div>

      <div className="d-flex gap-2 mb-4 flex-wrap">
        {ENTITIES.map((entity) => (
          <button
            key={entity.key}
            type="button"
            className="btn btn-sm rounded-2"
            style={
              activeKey === entity.key
                ? { background: 'var(--lc-primary)', color: 'var(--lc-primary-contrast)', border: '1px solid var(--lc-primary)' }
                : { border: '1px solid var(--lc-border)', color: 'var(--lc-text-muted)' }
            }
            onClick={() => setActiveKey(entity.key)}
          >
            {entity.label}
          </button>
        ))}
      </div>

      <div className="glass-surface p-0">
        {loading ? (
          <div className="d-flex justify-content-center py-5">
            <div className="spinner-border text-primary" role="status">
              <span className="visually-hidden">Loading…</span>
            </div>
          </div>
        ) : error ? (
          <div className="alert alert-danger rounded-2 m-3 mb-0">{error}</div>
        ) : records.length === 0 ? (
          <div className="text-center py-5">
            <FiArchive size={32} className="mb-2" style={{ color: 'var(--lc-text-muted)' }} />
            <p className="mb-0" style={{ color: 'var(--lc-text-muted)' }}>
              No deleted {activeEntity.label.toLowerCase()} found.
            </p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="divider-table mb-0">
              <thead>
                <tr>
                  {activeEntity.columns.map((col) => (
                    <th key={col.header}>{col.header}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {records.map((record, idx) => (
                  <tr key={record.id || record.patientId || record.protocolId || record.siteId || record.visitId || idx}>
                    {activeEntity.columns.map((col) => (
                      <td key={col.header} className="small">{col.render(record) ?? '—'}</td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

