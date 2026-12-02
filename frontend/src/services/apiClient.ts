import axios, { AxiosError } from 'axios';

/**
 * Recommended Best Practice for API Base URL in React SPAs:
 * - In Development: Uses Vite's reverse proxy (`/api/v1` -> `http://localhost:8080/api/v1`)
 *   This avoids CORS restrictions, cookie issues, and hardcoded hostnames/ports.
 * - In Production: Can be configured via the `VITE_API_BASE_URL` environment variable,
 *   or defaults to relative `/api/v1` if served behind an NGINX / Caddy reverse proxy.
 */
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api/v1';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 60000,
});

// Request Interceptor: Automatically attaches the JWT Bearer token and normalizes endpoint URLs
apiClient.interceptors.request.use(
  (config) => {
    // If caller accidentally includes '/api/v1' prefix while baseURL already points to '/api/v1', strip it
    if (config.url && config.url.startsWith('/api/v1/')) {
      config.url = config.url.substring(7); // e.g., '/api/v1/subjects' -> '/subjects'
    } else if (config.url === '/api/v1') {
      config.url = '/';
    }

    const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response Interceptor: Centralized error handling and session management
apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<{ message?: string }>) => {
    if (error.response?.status === 401) {
      console.warn('[apiClient] 401 Unauthorized - user session may be expired.');
      const isAuthEndpoint = error.config?.url?.includes('/auth/');
      if (!isAuthEndpoint) {
        localStorage.removeItem('nslb_token');
        localStorage.removeItem('token');
        localStorage.removeItem('nslb_user');
        window.dispatchEvent(new Event('auth:unauthorized'));
      }
    }
    return Promise.reject(error);
  }
);

/**
 * Utility helper to extract a user-friendly error message from Axios errors
 */
export function getApiErrorMessage(error: unknown, fallbackMessage = 'An unexpected error occurred'): string {
  if (axios.isAxiosError(error)) {
    const responseData = error.response?.data as { message?: string } | undefined;
    if (responseData?.message) return responseData.message;
    if (typeof error.response?.data === 'string' && error.response.data.length < 200) {
      return error.response.data;
    }
    if (error.message) return error.message;
  } else if (error instanceof Error) {
    return error.message;
  }
  return fallbackMessage;
}

export default apiClient;
