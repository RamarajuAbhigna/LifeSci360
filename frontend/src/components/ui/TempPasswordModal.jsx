// Modal dialog component for TempPassword.
import { useState } from 'react';
import { FiCheck, FiCopy, FiShield } from 'react-icons/fi';
import { toast } from 'react-toastify';
import Modal from './Modal';

// Shown once, right after /api/auth/register or /api/users/{id}/reset-password-auto.
// The temporary password never appears anywhere else in the UI after this closes.
export default function TempPasswordModal({ open, onClose, username, temporaryPassword }) {
  const [copied, setCopied] = useState(false);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(temporaryPassword);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      toast.error('Could not copy to clipboard — copy it manually.');
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Temporary Password Generated"
      size="sm"
      footer={
        <button type="button" className="btn btn-primary rounded-2" onClick={onClose}>
          Done
        </button>
      }
    >
      <div className="d-flex align-items-start gap-2 mb-3">
        <FiShield className="mt-1 flex-shrink-0" style={{ color: 'var(--lc-warning)' }} />
        <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
          This password is shown <strong>once</strong>. Share it with{' '}
          <span className="text-mono">{username}</span> through a secure channel — it will not be
          retrievable from this screen again.
        </p>
      </div>

      <label className="form-label small text-uppercase" style={{ color: 'var(--lc-text-muted)' }}>
        Temporary Password
      </label>
      <div className="input-group">
        <span
          className="form-control text-mono fw-semibold"
          style={{ background: 'var(--lc-surface-2)', color: 'var(--lc-primary)', letterSpacing: '0.03em' }}
        >
          {temporaryPassword}
        </span>
        <button type="button" className="btn btn-outline-secondary" onClick={handleCopy}>
          {copied ? <FiCheck /> : <FiCopy />}
        </button>
      </div>
    </Modal>
  );
}
