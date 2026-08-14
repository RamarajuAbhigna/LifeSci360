// API client service client wrapper for auditLogService.
import apiClient from '../api/axios';

export const auditLogService = {
  // GET /api/audit-logs
  getAllAuditLogs: () => apiClient.get('/api/audit-logs').then((r) => r.data),
};

