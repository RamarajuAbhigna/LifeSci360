// API service client for scheduling, updating, and tracking clinical patient visits.
import apiClient from '../api/axios';

export const visitService = {
  // POST /api/visits — Investigator/CTM only.
  schedule: (payload) => apiClient.post('/api/visits', payload).then((r) => r.data),

  // GET /api/visits/{id}
  getById: (id) => apiClient.get(`/api/visits/${id}`).then((r) => r.data),

  // GET /api/visits — Admin, CTM, RS, DM, RO only.
  getAll: () => apiClient.get('/api/visits').then((r) => r.data),

  // GET /api/visits/deleted — Admin only.
  getDeleted: () => apiClient.get('/api/visits/deleted').then((r) => r.data),

  // GET /api/visits/patient/{patientId}
  getByPatient: (patientId) => apiClient.get(`/api/visits/patient/${patientId}`).then((r) => r.data),

  // GET /api/visits/protocol/{protocolId}
  getByProtocol: (protocolId) => apiClient.get(`/api/visits/protocol/${protocolId}`).then((r) => r.data),

  // GET /api/visits/status/{status}
  getByStatus: (status) => apiClient.get(`/api/visits/status/${status}`).then((r) => r.data),

  // PUT /api/visits/{id} — Investigator only.
  update: (id, payload) => apiClient.put(`/api/visits/${id}`, payload).then((r) => r.data),

  // PUT /api/visits/{id}/status — Investigator only.
  // Query parameters: status (required), notes (optional), date (optional, for RESCHEDULED)
  updateStatus: (id, status, notes, date) => {
    const params = { status };
    if (notes) params.notes = notes;
    if (date) params.date = date;
    return apiClient.put(`/api/visits/${id}/status`, null, { params }).then((r) => r.data);
  },

  // DELETE /api/visits/{id} — Admin, CTM only.
  remove: (id) => apiClient.delete(`/api/visits/${id}`),
};

