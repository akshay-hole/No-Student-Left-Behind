import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios';
import { toast } from 'sonner';
import { apiActivity } from '../components/ui/apiActivity';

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

// Keep each tab's request scope aligned with the dashboard displayed in that tab.
let activeWorkspace: 'FACULTY' | 'DEPT_ADMIN' | undefined;
export function setActiveWorkspace(role?: 'FACULTY' | 'DEPT_ADMIN') {
  activeWorkspace = role;
}

// Request Interceptor: Automatically attaches the JWT Bearer token and normalizes endpoint URLs
/** Marks requests counted by the top progress bar, so each is counted down exactly once. */
type TrackedConfig = InternalAxiosRequestConfig & { __nslbTracked?: boolean };

function finishTracking(config: TrackedConfig | undefined) {
  if (config?.__nslbTracked) {
    config.__nslbTracked = false;
    apiActivity.end();
  }
}

apiClient.interceptors.request.use(
  (config) => {
    (config as TrackedConfig).__nslbTracked = true;
    apiActivity.start();

    // If caller accidentally includes '/api/v1' prefix while baseURL already points to '/api/v1', strip it
    if (config.url && config.url.startsWith('/api/v1/')) {
      config.url = config.url.substring(7); // e.g., '/api/v1/subjects' -> '/subjects'
    } else if (config.url === '/api/v1') {
      config.url = '/';
    }

    const token = localStorage.getItem('nslb_token') || localStorage.getItem('token');
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
      if (!config.url?.startsWith('/auth/') && activeWorkspace) {
        config.headers['X-Active-Role'] = activeWorkspace;
      }
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response Interceptor: Centralized error handling and session management
apiClient.interceptors.response.use(
  (response) => {
    finishTracking(response.config as TrackedConfig);
    return response;
  },
  (error: AxiosError<{ message?: string }>) => {
    finishTracking(error.config as TrackedConfig | undefined);

    // The server could not be reached at all: say so once, instead of leaving empty screens.
    const status = error.response?.status;
    if (error.code !== 'ERR_CANCELED' && (!error.response || status === 502 || status === 503 || status === 504)) {
      const timedOut = error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT';
      toast.error(timedOut ? 'The server is taking too long to respond' : 'Cannot reach the server', {
        id: 'api-unreachable',
        description: timedOut
          ? 'Please try again in a moment.'
          : 'Check your connection, or that the backend is running, then try again.',
      });
    }

    if (error.response?.status === 401) {
      console.warn('[apiClient] 401 Unauthorized - user session may be expired.');
      const isAuthEndpoint = error.config?.url?.includes('/auth/');
      if (!isAuthEndpoint) {
        if (localStorage.getItem('nslb_token')) {
          toast.info('Your session has ended', { id: 'session-ended', description: 'Please sign in again to continue.' });
        }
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
