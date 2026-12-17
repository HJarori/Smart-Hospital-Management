const API_BASE = 'http://localhost:8080/api';

async function request(url, options = {}) {
  const response = await fetch(`${API_BASE}${url}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });

  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    // Show field validation message if present, otherwise main error
    const fieldMsgs = data.fields ? Object.values(data.fields).join(', ') : '';
    throw new Error(fieldMsgs || data.error || 'Something went wrong');
  }
  return data;
}

export const api = {
  // Patients
  getPatients: () => request('/patients'),
  registerPatient: (patient) =>
    request('/patients', { method: 'POST', body: JSON.stringify(patient) }),

  // Doctors
  getDoctors: (availableOnly = false) =>
    request(availableOnly ? '/doctors?available=true' : '/doctors'),
  registerDoctor: (doctor) =>
    request('/doctors', { method: 'POST', body: JSON.stringify(doctor) }),
  toggleDoctorAvailability: (id, available) =>
    request(`/doctors/${id}/availability?available=${available}`, { method: 'PUT' }),

  // Appointments
  bookAppointment: (appointment) =>
    request('/appointments', { method: 'POST', body: JSON.stringify(appointment) }),
  getPriorityQueue: (doctorId = '') =>
    request(doctorId ? `/appointments/queue?doctorId=${doctorId}` : '/appointments/queue'),
  updateAppointmentStatus: (id, status) =>
    request(`/appointments/${id}/status`, {
      method: 'PUT',
      body: JSON.stringify({ status }),
    }),
};
