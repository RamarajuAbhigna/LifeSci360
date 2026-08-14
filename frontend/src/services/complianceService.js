// API client service client wrapper for complianceService.
import apiClient from '../api/axios';

export const complianceService = {
  // GET /api/compliance/dashboard
  getDashboard: (params) => apiClient.get('/api/compliance/dashboard', { params }).then((r) => r.data),

  // GET /api/compliance/audit-logs — Search and filter activity logs
  getAuditLogs: (params) => apiClient.get('/api/compliance/audit-logs', { params }).then((r) => r.data),

  // POST /api/compliance/reports — Create compliance report (uses URL Search Parameters)
  createReport: (params) => {
    return apiClient.post('/api/compliance/reports', null, { params }).then((r) => r.data);
  },

  // GET /api/compliance/reports/{id}
  getReportById: (id) => apiClient.get(`/api/compliance/reports/${id}`).then((r) => r.data),

  // GET /api/compliance/reports
  searchReports: (scope) => apiClient.get('/api/compliance/reports', { params: scope ? { scope } : {} }).then((r) => r.data),

  // GET /api/compliance/reports/{id}/export — Expose as blob for browser download
  exportReport: (id) => apiClient.get(`/api/compliance/reports/${id}/export`, { responseType: 'blob' }).then((r) => r.data),
};

