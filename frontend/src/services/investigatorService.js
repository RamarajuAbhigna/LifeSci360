// API client service client wrapper for investigatorService.
import apiClient from '../api/axios';

export const investigatorService = {
  // GET /api/investigators/{investigatorId}/overview — Admin, CTM, Data
  // Manager, Research Scientist, Regulatory Officer (any investigator), or
  // Investigator (self only, enforced server-side).
  getOverview: (investigatorId) =>
    apiClient.get(`/api/investigators/${investigatorId}/overview`).then((r) => r.data),
};

