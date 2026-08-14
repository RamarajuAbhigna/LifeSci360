// Generic reusable backdrop-based modal wrapper component for forms and alert dialogs.
import { useEffect } from 'react';
import { createPortal } from 'react-dom';
import { FiX } from 'react-icons/fi';

// Small self-contained modal (no bootstrap.bundle/Popper dependency) so it
// works purely off React state and our own glass styling.
export default function Modal({ open, onClose, title, children, footer, size = 'md' }) {
  useEffect(() => {
    if (!open) return undefined;
    const onKeyDown = (e) => e.key === 'Escape' && onClose?.();
    document.addEventListener('keydown', onKeyDown);
    document.body.style.overflow = 'hidden';
    return () => {
      document.removeEventListener('keydown', onKeyDown);
      document.body.style.overflow = '';
    };
  }, [open, onClose]);

  if (!open) return null;

  const maxWidth = { sm: 420, md: 560, lg: 760 }[size] || 560;

  return createPortal(
    <div
      className="modal-backdrop-custom"
      onMouseDown={(e) => e.target === e.currentTarget && onClose?.()}
    >
      <div className="modal-dialog-custom glass-surface" style={{ maxWidth }}>
        <div className="d-flex align-items-center justify-content-between px-4 py-3 modal-header-custom">
          <h3 className="h5 mb-0">{title}</h3>
          <button
            type="button"
            className="btn-close-custom"
            aria-label="Close"
            onClick={onClose}
          >
            <FiX size={18} />
          </button>
        </div>
        <div className="px-4 py-3">{children}</div>
        {footer && <div className="px-4 py-3 modal-footer-custom d-flex justify-content-end gap-2">{footer}</div>}
      </div>
    </div>,
    document.body
  );
}
