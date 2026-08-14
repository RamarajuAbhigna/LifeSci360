// Badge component providing custom status-dependent visual highlight and status translation labels.
const TONE_VAR = {
  success: '--lc-success',
  warning: '--lc-warning',
  danger: '--lc-danger',
  info: '--lc-info',
  primary: '--lc-primary',
  neutral: '--lc-text-muted',
};

// Vibrant glowing pill badge for ACTIVE/SUSPENDED/etc. status displays,
// shared across Users, Protocols, and Sites tables.
export default function StatusBadge({ status, tone = 'neutral', className = '', style = {} }) {
  const colorVar = `var(${TONE_VAR[tone] || TONE_VAR.neutral})`;
  // Darken the label text a touch relative to the accent color so it stays readable
  // against the badge's own tinted background, while the border/dot keep full saturation.
  const textColor = `color-mix(in srgb, ${colorVar} 78%, black)`;

  return (
    <span
      className={`status-badge ${className}`}
      style={{ borderColor: colorVar, '--glow-color': colorVar, '--status-badge-text': textColor, ...style }}
    >
      <span className="status-badge-dot" style={{ background: colorVar }} />
      {status?.replaceAll('_', ' ')}
    </span>
  );
}
