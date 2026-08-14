// API service client for clinical site creation, overview updates, and investigator allocations.
import apiClient from '../api/axios';

export const siteService = {
  // GET /api/sites — one row per active investigator allocation (a site with
  // 2 active investigators appears twice, each with its own allocationId).
  getAll: (status) => apiClient.get('/api/sites', { params: { status } }).then((r) => r.data),

  // GET /api/sites/deleted — Admin only.
  getDeleted: () => apiClient.get('/api/sites/deleted').then((r) => r.data),

  // POST /api/sites — Admin only. Note: investigatorId/protocolId are
  // @JsonProperty(READ_ONLY) on SiteDto, so the backend silently ignores them
  // on write (verified against the live API) — only name/location/status are
  // actually persisted here. Investigator assignment happens via the Users
  // module (register/edit an Investigator with an assignedHomeSiteId).
  create: (payload) => apiClient.post('/api/sites', payload).then((r) => r.data),

  // PUT /api/sites/{id} — Admin or Clinical Trial Manager.
  update: (id, payload) => apiClient.put(`/api/sites/${id}`, payload).then((r) => r.data),

  // DELETE /api/sites/{id} — Admin only.
  remove: (id) => apiClient.delete(`/api/sites/${id}`),

  // GET /api/sites/allocations?investigatorId=&status= — used by the
  // Protocol Sites tab to list allocations available to assign.
  getAllocations: ({ investigatorId, status } = {}) =>
    apiClient
      .get('/api/sites/allocations', { params: { investigatorId, status } })
      .then((r) => r.data),
};

