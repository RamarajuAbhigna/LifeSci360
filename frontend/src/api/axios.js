// Axios HTTP client configuration with request/response interceptors for JWT auth and errors.
import axios from 'axios';
import { toast } from 'react-toastify';
import { tokenStorage } from './tokenStorage';

export const BASE_URL = 'http://localhost:8083';

// Public, unauthenticated endpoints — the request interceptor skips attaching
// a (possibly stale) Authorization header, and the response interceptor
// never attempts a token refresh for them.
const PUBLIC_PATHS = [
  '/api/auth/login',
  '/api/auth/refresh',
  '/api/auth/forgot-password',
  '/api/auth/verify-otp',
  '/api/auth/reset-password-otp',
];

const isPublicPath = (url = '') => PUBLIC_PATHS.some((path) => url.includes(path));

const apiClient = axios.create({
  baseURL: BASE_URL,
  headers: { 'Content-Type': 'application/json' },
});

// A bare axios instance (no interceptors) is used for the refresh call
// itself, so a failed refresh can never re-trigger this same 401 handler.
const refreshClient = axios.create({ baseURL: BASE_URL });

// Registered by AuthContext on mount so the interceptor can clear in-memory
// app state (user, isAuthenticated) once storage has been wiped.
let onAuthFailure = () => {};
export const setAuthFailureHandler = (handler) => {
  onAuthFailure = handler;
};

apiClient.interceptors.request.use((config) => {
  if (!isPublicPath(config.url)) {
    const token = tokenStorage.getAccessToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
  }
  return config;
});

// Concurrent requests that 401 while a refresh is already in flight queue up
// here and are released (or rejected) once that single refresh settles.
let isRefreshing = false;
let pendingQueue = [];

const resolveQueue = (error, token) => {
  pendingQueue.forEach(({ resolve, reject }) => {
    if (error) reject(error);
    else resolve(token);
  });
  pendingQueue = [];
};

const redirectToLogin = () => {
  tokenStorage.clearTokens();
  onAuthFailure();
  if (window.location.pathname !== '/signin') {
    window.location.href = '/signin';
  }
};

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const { response, config: originalRequest } = error;

    if (!response) {
      return Promise.reject(error);
    }

    if (response.status === 403) {
      const msg = response.data?.message || '';
      if (!msg.includes('password change required') && !msg.includes('First login')) {
        toast.error('Permission Denied: you do not have access to perform this action.');
      }
      return Promise.reject(error);
    }

    const isAuthEndpoint = isPublicPath(originalRequest?.url);

    if (response.status === 401 && !originalRequest._retry && !isAuthEndpoint) {
      const refreshToken = tokenStorage.getRefreshToken();
      if (!refreshToken) {
        redirectToLogin();
        return Promise.reject(error);
      }

      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          pendingQueue.push({ resolve, reject });
        }).then((newToken) => {
          originalRequest.headers.Authorization = `Bearer ${newToken}`;
          return apiClient(originalRequest);
        });
      }

      originalRequest._retry = true;
      isRefreshing = true;

      try {
        const { data } = await refreshClient.post('/api/auth/refresh', {
          refreshToken,
        });
        tokenStorage.setTokens(data.token, data.refreshToken);
        resolveQueue(null, data.token);
        originalRequest.headers.Authorization = `Bearer ${data.token}`;
        return apiClient(originalRequest);
      } catch (refreshError) {
        resolveQueue(refreshError, null);
        redirectToLogin();
        return Promise.reject(refreshError);
      } finally {
        isRefreshing = false;
      }
    }

    return Promise.reject(error);
  }
);

export default apiClient;
