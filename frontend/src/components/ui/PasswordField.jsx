// Input field component providing toggleable password visibility (show/hide text).
import { useState } from 'react';
import { FiEye, FiEyeOff } from 'react-icons/fi';

export default function PasswordField({ className = '', invalid, ...inputProps }) {
  const [visible, setVisible] = useState(false);

  return (
    <div className="input-group">
      <input
        {...inputProps}
        type={visible ? 'text' : 'password'}
        className={`form-control ${invalid ? 'is-invalid' : ''} ${className}`}
      />
      <button
        type="button"
        className="btn"
        style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text-muted)' }}
        onClick={() => setVisible((v) => !v)}
        tabIndex={-1}
        aria-label={visible ? 'Hide password' : 'Show password'}
      >
        {visible ? <FiEyeOff /> : <FiEye />}
      </button>
    </div>
  );
}
