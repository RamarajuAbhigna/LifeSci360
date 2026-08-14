// API client service client wrapper for labResultService.
import apiClient from '../api/axios';

export const labResultService = {
  // POST /api/lab-results — Record a result (Lab Tech only)
  create: (payload) => apiClient.post('/api/lab-results', payload).then((r) => r.data),

  // GET /api/lab-results/{id}
  getById: (id) => apiClient.get(`/api/lab-results/${id}`).then((r) => r.data),

  // GET /api/lab-results/sample/{sampleId}
  getBySample: (sampleId) => apiClient.get(`/api/lab-results/sample/${sampleId}`).then((r) => r.data),

  // GET /api/lab-results/status/{status}
  getByStatus: (status) => apiClient.get(`/api/lab-results/status/${status}`).then((r) => r.data),

  // GET /api/lab-results/protocol/{protocolId}
  getByProtocol: (protocolId) => apiClient.get(`/api/lab-results/protocol/${protocolId}`).then((r) => r.data),

  // GET /api/lab-results/investigator/{investigator}
  getByInvestigator: (investigator) => apiClient.get(`/api/lab-results/investigator/${investigator}`).then((r) => r.data),

  // GET /api/lab-results/site/{siteId}
  getBySite: (siteId) => apiClient.get(`/api/lab-results/site/${siteId}`).then((r) => r.data),

  // GET /api/lab-results/patient/{patientId}
  getByPatient: (patientId) => apiClient.get(`/api/lab-results/patient/${patientId}`).then((r) => r.data),

  // PUT /api/lab-results/{id}/review — Review, approve/reject (CTM/Scientist only)
  review: (id, { status, remarks, severity }) => {
    const params = { status };
    if (remarks) params.remarks = remarks;
    if (severity) params.severity = severity;
    return apiClient.put(`/api/lab-results/${id}/review`, null, { params }).then((r) => r.data);
  },
};

