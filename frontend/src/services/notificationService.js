// API service client for fetching, marking, and deleting system and user notifications.
import apiClient from '../api/axios';

export const notificationService = {
  // POST /api/notifications — Admin/CTM only
  create: (payload) => apiClient.post('/api/notifications', payload).then((r) => r.data),

  // GET /api/notifications — Retrieves user notifications (optional query params: mode, status, category, priority, search)
  getNotifications: ({ all, mode, status, category, priority, search } = {}) => {
    const params = {};
    if (all !== undefined) params.all = all;
    if (mode) params.mode = mode;
    if (status) params.status = status;
    if (category) params.category = category;
    if (priority) params.priority = priority;
    if (search !== undefined) params.search = search;
    return apiClient.get('/api/notifications', { params }).then((r) => r.data);
  },

  // PUT /api/notifications/{id}/read
  markAsRead: (id) => apiClient.put(`/api/notifications/${id}/read`).then((r) => r.data),

  // PUT /api/notifications/{id}/unread
  markAsUnread: (id) => apiClient.put(`/api/notifications/${id}/unread`).then((r) => r.data),

  // DELETE /api/notifications/{id}
  delete: (id) => apiClient.delete(`/api/notifications/${id}`).then((r) => r.data),

  // PUT /api/notifications/read-all
  markAllAsRead: () => apiClient.put('/api/notifications/read-all').then((r) => r.data),
};

