// API client service client wrapper for analyticsService.
import apiClient from '../api/axios';

export const analyticsService = {
  // GET /api/analytics/dashboard
  getDashboard: () => apiClient.get('/api/analytics/dashboard').then((r) => r.data),

  // GET /api/analytics/kpis
  getKPISummary: (params) => apiClient.get('/api/analytics/kpis', { params }).then((r) => r.data),

  // GET /api/analytics/trends
  getTrendData: () => apiClient.get('/api/analytics/trends').then((r) => r.data),

  // POST /api/analytics/reports — Create KPI report (uses URL Search Parameters)
  createReport: (params) => {
    return apiClient.post('/api/analytics/reports', null, { params }).then((r) => r.data);
  },

  // GET /api/analytics/reports/{id}
  getReportById: (id) => apiClient.get(`/api/analytics/reports/${id}`).then((r) => r.data),

  // GET /api/analytics/reports
  searchReports: (scope) => apiClient.get('/api/analytics/reports', { params: scope ? { scope } : {} }).then((r) => r.data),

  // GET /api/analytics/reports/{id}/export — Expose as blob for browser download
  exportReport: (id) => apiClient.get(`/api/analytics/reports/${id}/export`, { responseType: 'blob' }).then((r) => r.data),
};

