// API service client for biospecimen sample registration, retrieval, and status updates.
import apiClient from '../api/axios';

export const sampleService = {
  // POST /api/samples — Investigator only.
  register: (payload) => apiClient.post('/api/samples', payload).then((r) => r.data),

  // GET /api/samples/{id}
  getById: (id) => apiClient.get(`/api/samples/${id}`).then((r) => r.data),

  // GET /api/samples — Filters: sampleType (optional), status (optional)
  search: ({ sampleType, status } = {}) => {
    const params = {};
    if (sampleType) params.sampleType = sampleType;
    if (status) params.status = status;
    return apiClient.get('/api/samples', { params }).then((r) => r.data);
  },

  // GET /api/samples/patient/{patientId}
  getByPatient: (patientId) => apiClient.get(`/api/samples/patient/${patientId}`).then((r) => r.data),

  // GET /api/samples/protocol/{protocolId}
  getByProtocol: (protocolId) => apiClient.get(`/api/samples/protocol/${protocolId}`).then((r) => r.data),

  // PUT /api/samples/{id}/status — Lab Tech only.
  // Query parameters: status (required)
  updateStatus: (id, status) =>
    apiClient.put(`/api/samples/${id}/status`, null, { params: { status } }).then((r) => r.data),
};

