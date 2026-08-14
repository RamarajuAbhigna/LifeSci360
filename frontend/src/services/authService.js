// API service client for user authentication, token refresh, and password recovery.
import apiClient from '../api/axios';

export const authService = {
  forgotPassword: (email) =>
    apiClient.post('/api/auth/forgot-password', { email }).then((r) => r.data),

  verifyOtp: (email, otp) =>
    apiClient.post('/api/auth/verify-otp', { email, otp }).then((r) => r.data),

  resetPasswordWithOtp: (email, otp, newPassword) =>
    apiClient
      .post('/api/auth/reset-password-otp', { email, otp, newPassword })
      .then((r) => r.data),

  changePassword: (oldPassword, newPassword) =>
    apiClient
      .post('/api/auth/change-password', { oldPassword, newPassword })
      .then((r) => r.data),
};

