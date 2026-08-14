import Modal from './Modal';
import { FiLogOut } from 'react-icons/fi';

export default function LogoutConfirmModal({ open, onClose, onConfirm }) {
  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Confirm Logout"
      size="sm"
      footer={
        <>
          <button
            type="button"
            className="btn btn-outline-secondary rounded-2"
            onClick={onClose}
          >
            Cancel
          </button>
          <button
            type="button"
            className="btn btn-danger rounded-2 d-flex align-items-center gap-2"
            onClick={onConfirm}
          >
            <FiLogOut size={14} /> Log Out
          </button>
        </>
      }
    >
      <div className="text-center py-3">
        <div
          className="d-inline-flex align-items-center justify-content-center rounded-circle mb-3"
          style={{ width: '56px', height: '56px', backgroundColor: 'rgba(220, 53, 69, 0.1)', color: '#dc3545' }}
        >
          <FiLogOut size={26} />
        </div>
        <h6 className="fw-semibold mb-2">Are you sure you want to log out?</h6>

      </div>
    </Modal>
  );
}