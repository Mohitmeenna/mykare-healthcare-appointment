const API_BASE = import.meta.env.VITE_API_BASE || '/api';

function getToken() {
  return localStorage.getItem('token');
}

function setAuth(auth) {
  localStorage.setItem('token', auth.token);
  localStorage.setItem('user', JSON.stringify(auth));
}

function clearAuth() {
  localStorage.removeItem('token');
  localStorage.removeItem('user');
}

function getUser() {
  const raw = localStorage.getItem('user');
  return raw ? JSON.parse(raw) : null;
}

async function request(path, options = {}) {
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  };

  const token = getToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
  });

  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(data.message || 'Request failed');
  }
  return data;
}

export const api = {
  register: (body) => request('/auth/register', { method: 'POST', body: JSON.stringify(body) }),
  login: (body) => request('/auth/login', { method: 'POST', body: JSON.stringify(body) }),
  getDoctors: () => request('/appointments/doctors'),
  getSlots: (doctorId) => request(`/appointments/slots?doctorId=${encodeURIComponent(doctorId)}`),
  getAppointments: () => request('/appointments'),
  getAppointmentHistory: () => request('/appointments/history'),
  getAppointment: (id) => request(`/appointments/${id}`),
  bookAppointment: (body) => request('/appointments', { method: 'POST', body: JSON.stringify(body) }),
  cancelAppointment: (id) => request(`/appointments/${id}/cancel`, { method: 'POST' }),
  rescheduleAppointment: (id, body) => request(`/appointments/${id}/reschedule`, { method: 'POST', body: JSON.stringify(body) }),
  getToken,
  setAuth,
  clearAuth,
  getUser,
};
