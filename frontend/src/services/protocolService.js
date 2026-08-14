// API service client for managing clinical trial protocols, workflow steps, documents, and site allocations.
import apiClient from '../api/axios';

const triggerBrowserDownload = (blob, fileName) => {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = fileName;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
};

export const protocolService = {
  // POST /api/protocols?ignoreDuplicateWarning= — RESEARCH_SCIENTIST only.
  // Always created in ACTIVE status server-side; status/protocolId/createdBy
  // /createdAt/documents are READ_ONLY and ignored if sent.
  create: (payload, ignoreDuplicateWarning = false) =>
    apiClient
      .post('/api/protocols', payload, { params: { ignoreDuplicateWarning } })
      .then((r) => r.data),

  // GET /api/protocols?title=&phase=&status=&studyCode= — all params optional.
  search: ({ title, phase, status, studyCode } = {}) =>
    apiClient
      .get('/api/protocols', { params: { title, phase, status, studyCode } })
      .then((r) => r.data),

  getById: (id) => apiClient.get(`/api/protocols/${id}`).then((r) => r.data),

  // GET /api/protocols/deleted — Admin only.
  getDeleted: () => apiClient.get('/api/protocols/deleted').then((r) => r.data),

  // PUT /api/protocols/{id} — RESEARCH_SCIENTIST only, and only the creator
  // (or Admin/CTM at the service layer, though the controller only lets
  // RESEARCH_SCIENTIST reach it). Status is immutable via this endpoint.
  update: (id, payload) => apiClient.put(`/api/protocols/${id}`, payload).then((r) => r.data),

  // PUT /api/protocols/{id}/status?status= — Admin only. Valid transitions:
  // ACTIVE -> COMPLETED|SUSPENDED, SUSPENDED -> ACTIVE|COMPLETED, COMPLETED is terminal.
  transitionStatus: (id, status) =>
    apiClient.put(`/api/protocols/${id}/status`, null, { params: { status } }).then((r) => r.data),

  // DELETE /api/protocols/{id} — Admin only. Backend also rejects ACTIVE
  // protocols and protocols with enrolled patients (400).
  remove: (id) => apiClient.delete(`/api/protocols/${id}`),

  // ─── Steps ─────────────────────────────────────────────────────────────
  addStep: (id, stepDto) => apiClient.post(`/api/protocols/${id}/steps`, stepDto).then((r) => r.data),

  updateStep: (id, stepId, stepDto) =>
    apiClient.put(`/api/protocols/${id}/steps/${stepId}`, stepDto).then((r) => r.data),

  deleteStep: (id, stepId) => apiClient.delete(`/api/protocols/${id}/steps/${stepId}`),

  // ─── Documents ─────────────────────────────────────────────────────────
  getDocuments: (id) => apiClient.get(`/api/protocols/${id}/documents`).then((r) => r.data),

  uploadDocument: (id, version, file) => {
    const formData = new FormData();
    formData.append('version', version);
    formData.append('file', file);
    return apiClient
      .post(`/api/protocols/${id}/documents`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data);
  },

  // fileName is passed in from the caller's already-fetched ProtocolDocumentDto
  // — the backend's CORS config only exposes the Authorization header, so
  // Content-Disposition isn't readable from JS on this cross-origin dev setup.
  downloadDocument: async (id, documentId, fileName) => {
    const response = await apiClient.get(`/api/protocols/${id}/documents/${documentId}/download`, {
      responseType: 'blob',
    });
    triggerBrowserDownload(response.data, fileName);
  },

  // Fetches the same bytes as downloadDocument but returns an object URL
  // instead of forcing a save-to-disk — used to render the document inline
  // (e.g. in an <iframe>) for the Preview action.
  getDocumentPreviewUrl: async (id, documentId) => {
    const response = await apiClient.get(`/api/protocols/${id}/documents/${documentId}/download`, {
      responseType: 'blob',
    });
    return URL.createObjectURL(response.data);
  },

  deleteDocument: (id, documentId) => apiClient.delete(`/api/protocols/${id}/documents/${documentId}`),

  // ─── Site assignment ───────────────────────────────────────────────────
  // POST/DELETE /api/protocols/{id}/sites/{allocationId} — Admin or CTM.
  assignSite: (protocolId, allocationId) =>
    apiClient.post(`/api/protocols/${protocolId}/sites/${allocationId}`).then((r) => r.data),

  unassignSite: (protocolId, allocationId) =>
    apiClient.delete(`/api/protocols/${protocolId}/sites/${allocationId}`).then((r) => r.data),
};

