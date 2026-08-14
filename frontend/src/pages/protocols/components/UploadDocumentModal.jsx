// Modal form to upload and version control protocol document attachments.
import { useEffect, useState } from 'react';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import Modal from '../../../components/ui/Modal';

export default function UploadDocumentModal({ open, protocolId, onClose, onUploaded }) {
  const [version, setVersion] = useState('v1.0');
  const [file, setFile] = useState(null);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    setVersion('v1.0');
    setFile(null);
    setError('');
  }, [open]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!file) {
      setError('Please choose a PDF file to upload.');
      return;
    }
    setSubmitting(true);
    try {
      await protocolService.uploadDocument(protocolId, version, file);
      onUploaded();
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not upload document.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Upload Protocol Document"
      size="sm"
      footer={
        <>
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" form="upload-document-form" className="btn btn-primary rounded-2" disabled={submitting}>
            {submitting ? 'Uploading…' : 'Upload'}
          </button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate id="upload-document-form">
        {error && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {error}
          </div>
        )}

        <div className="mb-3">
          <label className="form-label small">Version Label</label>
          <input className="form-control" value={version} onChange={(e) => setVersion(e.target.value)} placeholder="Enter Document Version" required />
        </div>

        <div className="mb-1">
          <label className="form-label small">PDF File (max 10MB)</label>
          <input
            type="file"
            accept="application/pdf,.pdf"
            className="form-control"
            onChange={(e) => setFile(e.target.files?.[0] || null)}
            required
          />
        </div>
      </form>
    </Modal>
  );
}

