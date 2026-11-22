import { request } from './http';

const AUTH = '/auth-api';

export const authApi = {
  login: (email, password) => request(AUTH, '/api/auth/login', { method: 'POST', body: { email, password } }),
  register: (name, email, password) => request(AUTH, '/api/auth/register', { method: 'POST', body: { name, email, password } }),
  me: (token) => request(AUTH, '/api/auth/me', { token }),
  health: () => request(AUTH, '/actuator/health')
};

export function saveSession(response) {
  if (!response?.accessToken || !response?.user) {
    throw new Error('The login response did not include accessToken and user. Check the Auth API response contract.');
  }
  sessionStorage.setItem('stockflow.accessToken', response.accessToken);
  sessionStorage.setItem('stockflow.user', JSON.stringify(response.user));
}

export function clearSession() {
  sessionStorage.removeItem('stockflow.accessToken');
  sessionStorage.removeItem('stockflow.user');
}

export function readSession() {
  const token = sessionStorage.getItem('stockflow.accessToken');
  const userText = sessionStorage.getItem('stockflow.user');
  if (!token || !userText) return null;
  try { return { token, user: JSON.parse(userText) }; }
  catch { clearSession(); return null; }
}
