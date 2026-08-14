// API service client for registering, searching, and managing clinical trial patient records.
import apiClient from '../api/axios';

export const patientService = {
  // POST /api/patients — Investigator only. protocolId is required; there is
  // no investigatorId field on PatientDto — enrolledBy is derived server-side
  // from the JWT, so no investigator picker is needed on the create form.
  register: (payload) => apiClient.post('/api/patients', payload).then((r) => r.data),

  getById: (id) => apiClient.get(`/api/patients/${id}`).then((r) => r.data),


  // GET /api/patients — full registry. Admin, CTM, Data Manager, Regulatory
  // Officer only (no query params supported — Investigator must use search()).
  getAll: () => apiClient.get('/api/patients').then((r) => r.data),

  // GET /api/patients/search?name=&status= — Admin, CTM, Data Manager,
  // Investigator. Results are auto-scoped server-side for Investigators
  // (their own enrollees + colleagues sharing the same protocol AND site).
  search: ({ name, status } = {}) =>
    apiClient.get('/api/patients/search', { params: { name, status } }).then((r) => r.data),

  // GET /api/patients/protocol/{protocolId} — Admin, CTM, Data Manager,
  // Research Scientist (not Investigator, not Regulatory Officer).
  getByProtocol: (protocolId) =>
    apiClient.get(`/api/patients/protocol/${protocolId}`).then((r) => r.data),

  // GET /api/patients/investigator/{investigatorId} — broader role set, but
  // Investigators may only request their own ID.
  getByInvestigator: (investigatorId) =>
    apiClient.get(`/api/patients/investigator/${investigatorId}`).then((r) => r.data),

  // PUT /api/patients/{id} — CTM, Investigator. Full profile replace
  // (name/dob/gender/contact/phone/protocolId/enrollmentStatus all required
  // by the backend) — send the existing enrollmentStatus untouched here and
  // use updateStatus() for the dedicated status-change flow.
  update: (id, payload) => apiClient.put(`/api/patients/${id}`, payload).then((r) => r.data),

  // PATCH /api/patients/{id}/status?status= — CTM, Investigator.
  updateStatus: (id, status) =>
    apiClient.patch(`/api/patients/${id}/status`, null, { params: { status } }).then((r) => r.data),

};

