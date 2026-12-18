import axios from 'axios';

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/car-rental/api';

let onUnauthorized = null;

export function registerUnauthorizedHandler(handler) {
  onUnauthorized = handler;
}

/**
 * Shared Axios instance configured to send HttpOnly JSESSIONID cookies
 * to the Apache Tomcat 10.1 Servlet backend.
 */
const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const url = error?.config?.url || '';
    const isAuthProbe = url.includes('/auth/me') || url.includes('/auth/login');
    if (status === 401 && !isAuthProbe && typeof onUnauthorized === 'function') {
      onUnauthorized();
    }
    return Promise.reject(error);
  }
);

/**
 * Extracts a human-readable message from standard backend ApiError envelopes.
 */
export function extractErrorMessage(error, fallback = 'An unexpected error occurred') {
  const data = error?.response?.data;
  if (data?.details?.length) {
    return data.details.map((d) => `${d.field}: ${d.message}`).join(' • ');
  }
  return data?.message || error?.message || fallback;
}

export default api;
