// Shared UI component StatTile.
export default function StatTile({ icon: Icon, label, value }) {
  return (
    <div className="glass-surface p-3 d-flex align-items-center gap-3">
      <div
        className="d-flex align-items-center justify-content-center rounded-2 flex-shrink-0"
        style={{ width: 42, height: 42, background: 'rgba(var(--lc-primary-rgb), 0.12)', color: 'var(--lc-primary)' }}
      >
        <Icon size={18} />
      </div>
      <div>
        <div className="h5 mb-0">{value}</div>
        <div className="small" style={{ color: 'var(--lc-text-muted)' }}>
          {label}
        </div>
      </div>
    </div>
  );
}
