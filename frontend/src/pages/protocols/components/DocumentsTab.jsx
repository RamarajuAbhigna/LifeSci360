// Tab component inside protocol details displaying uploaded documents.
import { useState } from 'react';
import { toast } from 'react-toastify';
import { FiDownload, FiEye, FiPlus, FiTrash2 } from 'react-icons/fi';
import { protocolService } from '../../../services/protocolService';
import { extractErrorMessage } from '../../../utils/errors';
import { useAuth } from '../../../context/AuthContext';
import { userHasRole } from '../../../utils/roles';
import Modal from '../../../components/ui/Modal';
import UploadDocumentModal from './UploadDocumentModal';

const DOWNLOAD_ROLES = ['ADMIN', 'RESEARCH_SCIENTIST', 'REGULATORY_OFFICER', 'CLINICAL_TRIAL_MANAGER', 'INVESTIGATOR'];

const formatBytes = (bytes) => {
  if (!bytes) return '—';
  const kb = bytes / 1024;
  return kb < 1024 ? `${kb.toFixed(0)} KB` : `${(kb / 1024).toFixed(1)} MB`;
};

export default function DocumentsTab({ protocol, onRefresh }) {
  const { user } = useAuth();
  const [uploadOpen, setUploadOpen] = useState(false);
  const [deletingDoc, setDeletingDoc] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState('');
  const [downloadingId, setDownloadingId] = useState(null);
  const [previewDoc, setPreviewDoc] = useState(null);
  const [previewUrl, setPreviewUrl] = useState(null);
  const [previewLoadingId, setPreviewLoadingId] = useState(null);

  // Flexible check matching username OR full name
  const isCreator =
    user?.username === protocol.createdBy ||
    `${user?.firstName || ''} ${user?.lastName || ''}`.trim().toLowerCase() === (protocol.createdBy || '').toLowerCase() ||
    user?.name?.toLowerCase() === (protocol.createdBy || '').toLowerCase();

  const canModify = user?.roleName === 'ROLE_RESEARCH_SCIENTIST' && isCreator;
  const canDownload = userHasRole(user?.roleName, DOWNLOAD_ROLES);
  const documents = protocol.documents || [];

  const handleUploaded = () => {
    setUploadOpen(false);
    toast.success('Document uploaded successfully.');
    onRefresh();
  };

  const handleDownload = async (doc) => {
    setDownloadingId(doc.documentId);
    try {
      await protocolService.downloadDocument(protocol.protocolId, doc.documentId, doc.fileName);
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not download document.'));
    } finally {
      setDownloadingId(null);
    }
  };

  const handlePreview = async (doc) => {
    setPreviewLoadingId(doc.documentId);
    try {
      const url = await protocolService.getDocumentPreviewUrl(protocol.protocolId, doc.documentId);
      setPreviewUrl(url);
      setPreviewDoc(doc);
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not preview document.'));
    } finally {
      setPreviewLoadingId(null);
    }
  };

  const closePreview = () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    setPreviewUrl(null);
    setPreviewDoc(null);
  };

  const handleDelete = async () => {
    setDeleteError('');
    setDeleting(true);
    try {
      await protocolService.deleteDocument(protocol.protocolId, deletingDoc.documentId);
      setDeletingDoc(null);
      toast.success('Document deleted successfully.');
      onRefresh();
    } catch (err) {
      setDeleteError(extractErrorMessage(err, 'Could not delete this document.'));
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h2 className="h6 mb-0">Documents</h2>
        {canModify && (
          <button
            type="button"
            className="btn btn-primary btn-sm rounded-2 d-flex align-items-center gap-1"
            onClick={() => setUploadOpen(true)}
          >
            <FiPlus size={14} /> Upload Document
          </button>
        )}
      </div>

      <div className="glass-surface p-0">
        <div className="table-responsive">
          <table className="divider-table mb-0">
            <thead>
              <tr>
                <th>File Name</th>
                <th>Version</th>
                <th>Size</th>
                <th>Uploaded By</th>
                <th>Uploaded At</th>
                <th className="text-end">Actions</th>
              </tr>
            </thead>
            <tbody>
              {documents.map((doc) => (
                <tr key={doc.documentId}>
                  <td>{doc.fileName}</td>
                  <td className="text-mono">{doc.version}</td>
                  <td>{formatBytes(doc.fileSize)}</td>
                  <td className="text-mono">{doc.uploadedBy}</td>
                  <td>{doc.uploadedAt}</td>
                  <td>
                    <div className="d-flex justify-content-end gap-1">
                      {canDownload && (
                        <button
                          type="button"
                          className="btn btn-sm rounded-2"
                          style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
                          title="Preview document"
                          disabled={previewLoadingId === doc.documentId}
                          onClick={() => handlePreview(doc)}
                        >
                          <FiEye size={14} />
                        </button>
                      )}
                      {canDownload && (
                        <button
                          type="button"
                          className="btn btn-sm rounded-2"
                          style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
                          title="Download document"
                          disabled={downloadingId === doc.documentId}
                          onClick={() => handleDownload(doc)}
                        >
                          <FiDownload size={14} />
                        </button>
                      )}
                      {canModify && (
                        <button
                          type="button"
                          className="btn btn-sm rounded-2"
                          style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-danger)' }}
                          title="Delete document"
                          onClick={() => setDeletingDoc(doc)}
                        >
                          <FiTrash2 size={14} />
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
              {!documents.length && (
                <tr>
                  <td colSpan={6} className="text-center py-4" style={{ color: 'var(--lc-text-muted)' }}>
                    No documents uploaded yet.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <UploadDocumentModal
        open={uploadOpen}
        protocolId={protocol.protocolId}
        onClose={() => setUploadOpen(false)}
        onUploaded={handleUploaded}
      />

      <Modal
        open={!!deletingDoc}
        onClose={() => setDeletingDoc(null)}
        title="Delete Document"
        size="sm"
        footer={
          <>
            <button type="button" className="btn btn-outline-secondary rounded-2" onClick={() => setDeletingDoc(null)}>
              Cancel
            </button>
            <button type="button" className="btn btn-danger rounded-2" onClick={handleDelete} disabled={deleting}>
              {deleting ? 'Deleting…' : 'Delete Document'}
            </button>
          </>
        }
      >
        {deleteError && (
          <div className="alert alert-danger rounded-2 py-2 small" role="alert">
            {deleteError}
          </div>
        )}
        <p className="mb-0">
          Delete document <span className="text-mono">{deletingDoc?.fileName}</span>?
        </p>
      </Modal>

      <Modal open={!!previewDoc} onClose={closePreview} title={previewDoc?.fileName || 'Document Preview'} size="lg">
        {previewUrl && (
          <iframe
            src={previewUrl}
            title={previewDoc?.fileName || 'Document preview'}
            style={{ width: '100%', height: '70vh', border: 'none' }}
          />
        )}
      </Modal>
    </div>
  );
}