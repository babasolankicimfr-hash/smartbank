import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json'
  }
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('smartbank_token');
  if (token && !config.headers.Authorization) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const url = error.config?.url || '';
    if (status === 401 && !url.includes('/auth/login') && !url.includes('/atm/')) {
      localStorage.removeItem('smartbank_token');
      localStorage.removeItem('smartbank_user');
      if (window.location.pathname !== '/login' && window.location.pathname !== '/admin/login') {
        window.location.href = '/login?expired=1';
      }
    }
    return Promise.reject(error);
  }
);

export const extractError = (err, fallback = 'Operation failed') =>
  err?.response?.data?.message || err?.message || fallback;

export const generateIdempotencyKey = () =>
  `sb-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;

export default apiClient;
