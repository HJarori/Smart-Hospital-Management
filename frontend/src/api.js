const API_BASE = 'http://localhost:8080/api';
const TOKEN_KEY = 'hospital_auth_token';
const USER_KEY = 'hospital_auth_user';

export function getStoredAuth() {
  const token = localStorage.getItem(TOKEN_KEY);
  const rawUser = localStorage.getItem(USER_KEY);
  if (!token || !rawUser) return null;
  try {
    return { token, ...JSON.parse(rawUser) };
  } catch {
    return null;
  }
}

export function saveStoredAuth(auth) {
  localStorage.setItem(TOKEN_KEY, auth.token);
  localStorage.setItem(
    USER_KEY,
    JSON.stringify({
      userId: auth.userId,
      role: auth.role,
      name: auth.name,
      email: auth.email,
    })
  );
}

export function clearStoredAuth() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

async function request(url, options = {}) {
  const token = localStorage.getItem(TOKEN_KEY);
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {}),
  };

  const response = await fetch(`${API_BASE}${url}`, {
    ...options,
    headers,
  });

  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const fieldMsgs = data.fields ? Object.values(data.fields).join(', ') : '';
    const err = new Error(fieldMsgs || data.error || 'Something went wrong');
    err.status = response.status;
    throw err;
  }
  return data;
}

export const api = {
  // Auth
  login: (credentials) =>
    request('/auth/login', { method: 'POST', body: JSON.stringify(credentials) }),
  registerPatientSelf: (patient) =>
    request('/auth/register/patient', { method: 'POST', body: JSON.stringify(patient) }),
  getMe: () => request('/auth/me'),

  // Patients
  getPatients: () => request('/patients'),
  registerPatient: (patient) =>
    request('/patients', { method: 'POST', body: JSON.stringify(patient) }),

  // Doctors
  getDoctors: (availableOnly = false) =>
    request(availableOnly ? '/doctors?available=true' : '/doctors'),
  getDoctorById: (id) => request(`/doctors/${id}`),
  getDoctorSlots: (id, date) =>
    request(date ? `/doctors/${id}/slots?date=${date}` : `/doctors/${id}/slots`),
  registerDoctor: (doctor) =>
    request('/doctors', { method: 'POST', body: JSON.stringify(doctor) }),
  toggleDoctorAvailability: (id, available) =>
    request(`/doctors/${id}/availability?available=${available}`, { method: 'PUT' }),
  updateDoctorSlots: (id, availableSlots) =>
    request(`/doctors/${id}/slots`, {
      method: 'PUT',
      body: JSON.stringify({ availableSlots }),
    }),

  // Appointments
  bookAppointment: (appointment) =>
    request('/appointments', { method: 'POST', body: JSON.stringify(appointment) }),
  getAllAppointments: () => request('/appointments'),
  getMyAppointments: () => request('/appointments/my'),
  getPriorityQueue: (doctorId = '') =>
    request(doctorId ? `/appointments/queue?doctorId=${doctorId}` : '/appointments/queue'),
  updateAppointmentStatus: (id, status) =>
    request(`/appointments/${id}/status`, {
      method: 'PUT',
      body: JSON.stringify({ status }),
    }),
  updateAppointmentCompletion: (id, completed) =>
    request(`/appointments/${id}/completion`, {
      method: 'PUT',
      body: JSON.stringify({ completed }),
    }),
};
