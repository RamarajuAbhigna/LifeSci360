// API service client for user accounts registration, listing, editing, and status management.
import apiClient from '../api/axios';

export const userService = {
  getAll: () => apiClient.get('/api/users').then((r) => r.data),

  // GET /api/users/deleted — Admin only.
  getDeleted: () => apiClient.get('/api/users/deleted').then((r) => r.data),

  register: (payload) =>
    apiClient.post('/api/auth/register', payload).then((r) => r.data),

  update: (id, payload) =>
    apiClient.put(`/api/users/${id}`, payload).then((r) => r.data),

  remove: (id) => apiClient.delete(`/api/users/${id}`),
};

