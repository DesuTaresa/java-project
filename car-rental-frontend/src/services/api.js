import axios from 'axios';

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/car-rental/api';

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
