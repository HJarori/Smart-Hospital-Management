import React, { useEffect, useState } from 'react';
import { api, clearStoredAuth, getStoredAuth, saveStoredAuth } from './api';

const PRESET_SLOTS = [
  '09:00',
  '09:30',
  '10:00',
  '10:30',
  '11:00',
  '11:30',
  '12:00',
  '14:00',
  '14:30',
  '15:00',
  '15:30',
  '16:00',
  '16:30',
  '17:00',
];

const DEFAULT_DOCTOR_SLOTS = [
  '09:00',
  '09:30',
  '10:00',
  '10:30',
  '11:00',
  '11:30',
  '14:00',
  '14:30',
  '15:00',
  '15:30',
  '16:00',
  '16:30',
];

function getTodayDateString() {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function StatusBadge({ status }) {
  const cls =
    status === 'COMPLETED'
      ? 'badge status-completed'
      : status === 'CANCELLED'
        ? 'badge status-cancelled'
        : 'badge status';
  return <span className={cls}>{status}</span>;
}

function SlotEditor({ selectedSlots, onChange }) {
  const [customTime, setCustomTime] = useState('');
  const allKnownSlots = Array.from(new Set([...PRESET_SLOTS, ...selectedSlots])).sort();

  const toggleSlot = (slot) => {
    if (selectedSlots.includes(slot)) {
      onChange(selectedSlots.filter((s) => s !== slot));
    } else {
      onChange([...selectedSlots, slot].sort());
    }
  };

  const addCustomSlot = () => {
    if (!customTime) return;
    const hhmm = customTime.slice(0, 5);
    if (!selectedSlots.includes(hhmm)) {
      onChange([...selectedSlots, hhmm].sort());
    }
    setCustomTime('');
  };

  return (
    <div>
      <div className="slot-grid">
        {allKnownSlots.map((slot) => (
          <button
            key={slot}
            type="button"
            className={`slot-btn ${selectedSlots.includes(slot) ? 'selected' : ''}`}
            onClick={() => toggleSlot(slot)}
          >
            {slot}
          </button>
        ))}
      </div>
      <div className="custom-slot-row">
        <input
          type="time"
          value={customTime}
          onChange={(e) => setCustomTime(e.target.value)}
        />
        <button type="button" className="btn-secondary" onClick={addCustomSlot}>
          + Add Custom Slot
        </button>
      </div>
    </div>
  );
}

export default function App() {
  const today = getTodayDateString();
  const [auth, setAuth] = useState(() => getStoredAuth());
  const [authMode, setAuthMode] = useState('login'); // 'login' | 'register'
  const [activeTab, setActiveTab] = useState('');

  // Data states
  const [patients, setPatients] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [queue, setQueue] = useState([]);
  const [allAppointments, setAllAppointments] = useState([]);
  const [myAppointments, setMyAppointments] = useState([]);
  const [doctorProfile, setDoctorProfile] = useState(null);
  const [doctorSlotDraft, setDoctorSlotDraft] = useState([]);
  const [bookingSlots, setBookingSlots] = useState([]);

  // Filters
  const [showAvailableOnly, setShowAvailableOnly] = useState(false);
  const [queueDoctorFilter, setQueueDoctorFilter] = useState('');
  const [adminApptStatusFilter, setAdminApptStatusFilter] = useState('ALL');

  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  // Auth forms
  const [loginForm, setLoginForm] = useState({
    role: 'PATIENT',
    identifier: '',
    password: '',
  });

  const [registerForm, setRegisterForm] = useState({
    name: '',
    age: '',
    gender: 'Male',
    phone: '',
    email: '',
    password: '',
  });

  // Admin / Patient forms
  const [patientForm, setPatientForm] = useState({
    name: '',
    age: '',
    gender: 'Male',
    phone: '',
    email: '',
    password: '',
  });

  const [doctorForm, setDoctorForm] = useState({
    name: '',
    email: '',
    phone: '',
    specializationName: '',
    password: '',
    available: true,
    availableSlots: DEFAULT_DOCTOR_SLOTS,
  });

  const [appointmentForm, setAppointmentForm] = useState({
    patientId: '',
    doctorId: '',
    appointmentDate: today,
    appointmentTime: '',
    emergency: false,
    symptoms: '',
  });

  const showSuccess = (text) => {
    setError('');
    setMessage(text);
  };

  const showError = (err) => {
    setMessage('');
    setError(typeof err === 'string' ? err : err.message);
  };

  const getDefaultTabForRole = (role) => {
    if (role === 'ADMIN') return 'queue';
    if (role === 'DOCTOR') return 'my-appointments';
    return 'my-appointments';
  };

  const handleLogout = () => {
    clearStoredAuth();
    setAuth(null);
    setActiveTab('');
    setPatients([]);
    setDoctors([]);
    setQueue([]);
    setAllAppointments([]);
    setMyAppointments([]);
    setDoctorProfile(null);
    setBookingSlots([]);
    setMessage('');
    setError('');
  };

  const loadRoleData = async (currentAuth = auth) => {
    if (!currentAuth) return;
    try {
      if (currentAuth.role === 'ADMIN') {
        const [patientList, doctorList, queueList, allAppts] = await Promise.all([
          api.getPatients(),
          api.getDoctors(showAvailableOnly),
          api.getPriorityQueue(queueDoctorFilter),
          api.getAllAppointments(),
        ]);
        setPatients(patientList);
        setDoctors(doctorList);
        setQueue(queueList);
        setAllAppointments(allAppts);
      } else if (currentAuth.role === 'DOCTOR') {
        const [myAppts, profile] = await Promise.all([
          api.getMyAppointments(),
          api.getDoctorById(currentAuth.userId),
        ]);
        setMyAppointments(myAppts);
        setDoctorProfile(profile);
        setDoctorSlotDraft(profile.availableSlots || []);
      } else if (currentAuth.role === 'PATIENT') {
        const [myAppts, availDocs] = await Promise.all([
          api.getMyAppointments(),
          api.getDoctors(true),
        ]);
        setMyAppointments(myAppts);
        setDoctors(availDocs);
      }
    } catch (err) {
      if (err.status === 401) {
        handleLogout();
        showError('Session expired. Please login again.');
      } else {
        showError('Could not load data: ' + err.message);
      }
    }
  };

  useEffect(() => {
    if (auth) {
      if (!activeTab) {
        setActiveTab(getDefaultTabForRole(auth.role));
      }
      loadRoleData(auth);
    }
  }, [auth, showAvailableOnly, queueDoctorFilter]);

  useEffect(() => {
    const fetchSlots = async () => {
      if (!auth || !appointmentForm.doctorId || !appointmentForm.appointmentDate) {
        setBookingSlots([]);
        return;
      }
      if (appointmentForm.appointmentDate < today) {
        setBookingSlots([]);
        return;
      }
      try {
        const slots = await api.getDoctorSlots(
          appointmentForm.doctorId,
          appointmentForm.appointmentDate
        );
        setBookingSlots(slots);
      } catch (err) {
        setBookingSlots([]);
      }
    };
    fetchSlots();
  }, [auth, appointmentForm.doctorId, appointmentForm.appointmentDate]);

  // Auth handlers
  const handleLogin = async (e) => {
    e.preventDefault();
    try {
      const res = await api.login(loginForm);
      saveStoredAuth(res);
      setAuth(res);
      setActiveTab(getDefaultTabForRole(res.role));
      setLoginForm({ ...loginForm, password: '' });
      showSuccess(`Welcome, ${res.name}!`);
    } catch (err) {
      showError(err);
    }
  };

  const handlePatientSelfRegister = async (e) => {
    e.preventDefault();
    try {
      const res = await api.registerPatientSelf({
        ...registerForm,
        age: Number(registerForm.age),
      });
      saveStoredAuth(res);
      setAuth(res);
      setActiveTab('my-appointments');
      setRegisterForm({ name: '', age: '', gender: 'Male', phone: '', email: '', password: '' });
      showSuccess(`Registration successful! Welcome, ${res.name}.`);
    } catch (err) {
      showError(err);
    }
  };

  // Admin handlers
  const handleAdminRegisterPatient = async (e) => {
    e.preventDefault();
    try {
      const saved = await api.registerPatient({
        ...patientForm,
        age: Number(patientForm.age),
      });
      showSuccess(`Patient "${saved.name}" registered (ID: ${saved.id})`);
      setPatientForm({ name: '', age: '', gender: 'Male', phone: '', email: '', password: '' });
      loadRoleData();
    } catch (err) {
      showError(err);
    }
  };

  const handleAdminRegisterDoctor = async (e) => {
    e.preventDefault();
    if (doctorForm.availableSlots.length === 0) {
      showError('Please select at least one available time slot for the doctor');
      return;
    }
    try {
      const saved = await api.registerDoctor(doctorForm);
      showSuccess(`Dr. ${saved.name} (${saved.specializationName}) registered!`);
      setDoctorForm({
        name: '',
        email: '',
        phone: '',
        specializationName: '',
        password: '',
        available: true,
        availableSlots: DEFAULT_DOCTOR_SLOTS,
      });
      loadRoleData();
    } catch (err) {
      showError(err);
    }
  };

  const handleToggleAvailability = async (doctor) => {
    try {
      const updated = await api.toggleDoctorAvailability(doctor.id, !doctor.available);
      showSuccess(
        `Dr. ${updated.name} is now ${updated.available ? 'Available' : 'Unavailable'}`
      );
      loadRoleData();
    } catch (err) {
      showError(err);
    }
  };

  const handleDoctorSaveSlots = async () => {
    if (!doctorProfile) return;
    if (doctorSlotDraft.length === 0) {
      showError('Please keep at least one available time slot');
      return;
    }
    try {
      await api.updateDoctorSlots(doctorProfile.id, doctorSlotDraft);
      showSuccess('Your available time slots have been updated!');
      loadRoleData();
    } catch (err) {
      showError(err);
    }
  };

  const handleBookAppointment = async (e) => {
    e.preventDefault();
    if (appointmentForm.appointmentDate < today) {
      showError("Cannot book an appointment before today's date");
      return;
    }
    if (!appointmentForm.appointmentTime) {
      showError('Please select an available time slot');
      return;
    }
    try {
      const payload = {
        ...appointmentForm,
        doctorId: Number(appointmentForm.doctorId),
        ...(auth.role === 'ADMIN'
          ? { patientId: Number(appointmentForm.patientId) }
          : { patientId: auth.userId }),
      };
      const saved = await api.bookAppointment(payload);
      showSuccess(
        `Appointment booked! Token #${saved.tokenNumber} (${
          saved.emergency ? 'EMERGENCY PRIORITY' : 'Normal'
        })`
      );
      setAppointmentForm({
        patientId: '',
        doctorId: '',
        appointmentDate: today,
        appointmentTime: '',
        emergency: false,
        symptoms: '',
      });
      setBookingSlots([]);
      setActiveTab(auth.role === 'ADMIN' ? 'queue' : 'my-appointments');
      loadRoleData();
    } catch (err) {
      showError(err);
    }
  };

  const handleStatusChange = async (appointmentId, newStatus) => {
    try {
      await api.updateAppointmentStatus(appointmentId, newStatus);
      showSuccess(`Appointment #${appointmentId} updated to ${newStatus}`);
      loadRoleData();
    } catch (err) {
      showError(err);
    }
  };

  const handleCompletionToggle = async (item) => {
    const nextCompleted = item.status !== 'COMPLETED';
    try {
      await api.updateAppointmentCompletion(item.id, nextCompleted);
      showSuccess(
        `Appointment #${item.id} marked as ${nextCompleted ? 'COMPLETED' : 'NOT COMPLETED (WAITING)'}`
      );
      loadRoleData();
    } catch (err) {
      showError(err);
    }
  };

  const filteredAdminAppointments =
    adminApptStatusFilter === 'ALL'
      ? allAppointments
      : allAppointments.filter((a) => a.status === adminApptStatusFilter);

  const renderBookingForm = (isAdmin) => (
    <form onSubmit={handleBookAppointment} className="form">
      {isAdmin && (
        <label>
          Patient
          <select
            required
            value={appointmentForm.patientId}
            onChange={(e) =>
              setAppointmentForm({ ...appointmentForm, patientId: e.target.value })
            }
          >
            <option value="">-- Select Patient --</option>
            {patients.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name} ({p.phone})
              </option>
            ))}
          </select>
        </label>
      )}

      <label>
        Available Doctor
        <select
          required
          value={appointmentForm.doctorId}
          onChange={(e) =>
            setAppointmentForm({
              ...appointmentForm,
              doctorId: e.target.value,
              appointmentTime: '',
            })
          }
        >
          <option value="">-- Select Doctor --</option>
          {doctors
            .filter((d) => d.available)
            .map((d) => (
              <option key={d.id} value={d.id}>
                {d.name} - {d.specializationName} (Waiting: {d.waitingCount})
              </option>
            ))}
        </select>
      </label>

      <label>
        Date (Today or later)
        <input
          type="date"
          required
          min={today}
          value={appointmentForm.appointmentDate}
          onChange={(e) =>
            setAppointmentForm({
              ...appointmentForm,
              appointmentDate: e.target.value,
              appointmentTime: '',
            })
          }
        />
      </label>

      <div>
        <div style={{ fontSize: '0.9rem', fontWeight: 600, marginBottom: '6px' }}>
          Available Time Slots
        </div>
        {!appointmentForm.doctorId ? (
          <p className="subtext">Select an available doctor to see their time slots.</p>
        ) : appointmentForm.appointmentDate < today ? (
          <p className="subtext" style={{ color: '#991b1b' }}>
            Appointment date cannot be before today ({today}).
          </p>
        ) : bookingSlots.length === 0 ? (
          <p className="subtext">No time slots configured for this doctor.</p>
        ) : (
          <div className="slot-grid">
            {bookingSlots.map((slot) => (
              <button
                key={slot.time}
                type="button"
                disabled={slot.booked}
                className={`slot-btn ${
                  slot.booked
                    ? 'booked'
                    : appointmentForm.appointmentTime === slot.time
                      ? 'selected'
                      : ''
                }`}
                onClick={() =>
                  setAppointmentForm({ ...appointmentForm, appointmentTime: slot.time })
                }
              >
                {slot.time} {slot.booked ? '(Booked)' : ''}
              </button>
            ))}
          </div>
        )}
      </div>

      <label>
        Symptoms / Notes
        <input
          type="text"
          placeholder="e.g. Fever, Chest pain, Routine checkup"
          value={appointmentForm.symptoms}
          onChange={(e) =>
            setAppointmentForm({ ...appointmentForm, symptoms: e.target.value })
          }
        />
      </label>

      <label className="checkbox-label">
        <input
          type="checkbox"
          checked={appointmentForm.emergency}
          onChange={(e) =>
            setAppointmentForm({ ...appointmentForm, emergency: e.target.checked })
          }
        />
        Emergency Case (Moves patient to top priority in queue)
      </label>

      <button type="submit" className="btn-primary">
        Book Appointment
      </button>
    </form>
  );

  // UNAUTHENTICATED VIEW (Login & Patient Registration)
  if (!auth) {
    return (
      <div className="container">
        <header className="header">
          <div>
            <h1>Smart Hospital Appointment & Emergency System</h1>
            <p>Manage doctors, patient bookings, tokens, and emergency priority queues</p>
          </div>
        </header>

        <nav className="tabs" style={{ justifyContent: 'center' }}>
          <button
            className={authMode === 'login' ? 'active' : ''}
            onClick={() => {
              setAuthMode('login');
              setError('');
              setMessage('');
            }}
          >
            Login (Patient / Doctor / Admin)
          </button>
          <button
            className={authMode === 'register' ? 'active' : ''}
            onClick={() => {
              setAuthMode('register');
              setError('');
              setMessage('');
            }}
          >
            Patient Register
          </button>
        </nav>

        {message && <div className="alert success">{message}</div>}
        {error && <div className="alert error">{error}</div>}

        {authMode === 'login' && (
          <section className="card auth-card">
            <h2>Login</h2>
            <form onSubmit={handleLogin} className="form">
              <label>
                Role
                <select
                  value={loginForm.role}
                  onChange={(e) =>
                    setLoginForm({ ...loginForm, role: e.target.value, identifier: '', password: '' })
                  }
                >
                  <option value="PATIENT">Patient</option>
                  <option value="DOCTOR">Doctor</option>
                  <option value="ADMIN">Admin</option>
                </select>
              </label>

              {loginForm.role === 'ADMIN' && (
                <div className="info-note">
                  Single Admin Account — Default ID: <strong>admin</strong> | Password:{' '}
                  <strong>admin123</strong>
                </div>
              )}

              {loginForm.role === 'DOCTOR' && (
                <div className="subtext">
                  Doctor login only. New doctor accounts are registered by the Admin.
                </div>
              )}

              <label>
                {loginForm.role === 'ADMIN' ? 'Admin ID / Email' : 'Email'}
                <input
                  type={loginForm.role === 'ADMIN' ? 'text' : 'email'}
                  required
                  placeholder={
                    loginForm.role === 'ADMIN' ? 'admin' : 'user@example.com'
                  }
                  value={loginForm.identifier}
                  onChange={(e) =>
                    setLoginForm({ ...loginForm, identifier: e.target.value })
                  }
                />
              </label>

              <label>
                Password
                <input
                  type="password"
                  required
                  placeholder="Enter password"
                  value={loginForm.password}
                  onChange={(e) =>
                    setLoginForm({ ...loginForm, password: e.target.value })
                  }
                />
              </label>

              <button type="submit" className="btn-primary">
                Login as {loginForm.role}
              </button>
            </form>
          </section>
        )}

        {authMode === 'register' && (
          <section className="card auth-card">
            <h2>Patient Registration</h2>
            <form onSubmit={handlePatientSelfRegister} className="form">
              <label>
                Full Name
                <input
                  type="text"
                  required
                  placeholder="Rahul Verma"
                  value={registerForm.name}
                  onChange={(e) =>
                    setRegisterForm({ ...registerForm, name: e.target.value })
                  }
                />
              </label>
              <div className="row">
                <label>
                  Age
                  <input
                    type="number"
                    min="0"
                    max="120"
                    required
                    value={registerForm.age}
                    onChange={(e) =>
                      setRegisterForm({ ...registerForm, age: e.target.value })
                    }
                  />
                </label>
                <label>
                  Gender
                  <select
                    value={registerForm.gender}
                    onChange={(e) =>
                      setRegisterForm({ ...registerForm, gender: e.target.value })
                    }
                  >
                    <option value="Male">Male</option>
                    <option value="Female">Female</option>
                    <option value="Other">Other</option>
                  </select>
                </label>
              </div>
              <label>
                Phone (10 digits)
                <input
                  type="text"
                  required
                  pattern="[0-9]{10}"
                  maxLength={10}
                  inputMode="numeric"
                  title="Phone number must be exactly 10 digits"
                  placeholder="9876543210"
                  value={registerForm.phone}
                  onChange={(e) =>
                    setRegisterForm({ ...registerForm, phone: e.target.value })
                  }
                />
              </label>
              <label>
                Email
                <input
                  type="email"
                  required
                  placeholder="rahul@example.com"
                  value={registerForm.email}
                  onChange={(e) =>
                    setRegisterForm({ ...registerForm, email: e.target.value })
                  }
                />
              </label>
              <label>
                Password
                <input
                  type="password"
                  required
                  minLength={4}
                  placeholder="Create password"
                  value={registerForm.password}
                  onChange={(e) =>
                    setRegisterForm({ ...registerForm, password: e.target.value })
                  }
                />
              </label>
              <button type="submit" className="btn-primary">
                Register & Login
              </button>
            </form>
          </section>
        )}
      </div>
    );
  }

  // AUTHENTICATED VIEW
  return (
    <div className="container">
      <header className="header">
        <div>
          <h1>Smart Hospital Appointment & Emergency System</h1>
          <p>Manage doctors, patient bookings, tokens, and emergency priority queues</p>
        </div>
        <div className="header-user">
          <span className="user-pill">
            {auth.role}: {auth.name}
          </span>
          <button className="btn-logout" onClick={handleLogout}>
            Logout
          </button>
        </div>
      </header>

      {/* ROLE-BASED TABS */}
      {auth.role === 'PATIENT' && (
        <nav className="tabs">
          <button
            className={activeTab === 'my-appointments' ? 'active' : ''}
            onClick={() => setActiveTab('my-appointments')}
          >
            My Appointments ({myAppointments.length})
          </button>
          <button
            className={activeTab === 'book' ? 'active' : ''}
            onClick={() => setActiveTab('book')}
          >
            Book Appointment
          </button>
          <button
            className={activeTab === 'available-doctors' ? 'active' : ''}
            onClick={() => setActiveTab('available-doctors')}
          >
            Available Doctors ({doctors.length})
          </button>
        </nav>
      )}

      {auth.role === 'DOCTOR' && (
        <nav className="tabs">
          <button
            className={activeTab === 'my-appointments' ? 'active' : ''}
            onClick={() => setActiveTab('my-appointments')}
          >
            My Appointments ({myAppointments.length})
          </button>
          <button
            className={activeTab === 'availability' ? 'active' : ''}
            onClick={() => setActiveTab('availability')}
          >
            Availability & Time Slots
          </button>
        </nav>
      )}

      {auth.role === 'ADMIN' && (
        <nav className="tabs">
          <button
            className={activeTab === 'queue' ? 'active' : ''}
            onClick={() => setActiveTab('queue')}
          >
            Priority Queue ({queue.length})
          </button>
          <button
            className={activeTab === 'appointments' ? 'active' : ''}
            onClick={() => setActiveTab('appointments')}
          >
            All Appointments ({allAppointments.length})
          </button>
          <button
            className={activeTab === 'doctors' ? 'active' : ''}
            onClick={() => setActiveTab('doctors')}
          >
            Doctors ({doctors.length})
          </button>
          <button
            className={activeTab === 'patients' ? 'active' : ''}
            onClick={() => setActiveTab('patients')}
          >
            Patients ({patients.length})
          </button>
        </nav>
      )}

      {message && <div className="alert success">{message}</div>}
      {error && <div className="alert error">{error}</div>}

      {/* ================= PATIENT VIEWS ================= */}
      {auth.role === 'PATIENT' && activeTab === 'my-appointments' && (
        <section className="card">
          <h2>My Existing Appointments</h2>
          {myAppointments.length === 0 ? (
            <p className="empty">You have not booked any appointments yet.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Token</th>
                  <th>Priority</th>
                  <th>Doctor</th>
                  <th>Date & Time</th>
                  <th>Symptoms</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {myAppointments.map((item) => (
                  <tr key={item.id} className={item.emergency ? 'emergency-row' : ''}>
                    <td><strong>#{item.tokenNumber}</strong></td>
                    <td>
                      <span className={item.emergency ? 'badge emergency' : 'badge normal'}>
                        {item.emergency ? 'EMERGENCY' : 'Normal'}
                      </span>
                    </td>
                    <td>
                      {item.doctorName}
                      <div className="subtext">{item.specializationName}</div>
                    </td>
                    <td>{item.appointmentDate} {item.appointmentTime}</td>
                    <td>{item.symptoms || '-'}</td>
                    <td><StatusBadge status={item.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      )}

      {auth.role === 'PATIENT' && activeTab === 'book' && (
        <section className="card">
          <h2>Book New Appointment</h2>
          {renderBookingForm(false)}
        </section>
      )}

      {auth.role === 'PATIENT' && activeTab === 'available-doctors' && (
        <section className="card">
          <h2>Available Doctors & Time Slots</h2>
          {doctors.length === 0 ? (
            <p className="empty">No doctors are currently available.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Specialization</th>
                  <th>Available Time Slots</th>
                  <th>Waiting</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {doctors.map((doc) => (
                  <tr key={doc.id}>
                    <td>{doc.name}</td>
                    <td>{doc.specializationName}</td>
                    <td>
                      {(doc.availableSlots || []).map((slot) => (
                        <span key={slot} className="slot-tag">{slot}</span>
                      ))}
                    </td>
                    <td>{doc.waitingCount}</td>
                    <td>
                      <span className="badge available readonly">Available</span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      )}

      {/* ================= DOCTOR VIEWS ================= */}
      {auth.role === 'DOCTOR' && activeTab === 'my-appointments' && (
        <section className="card">
          <h2>My Appointments</h2>
          {myAppointments.length === 0 ? (
            <p className="empty">No appointments scheduled for you yet.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Token</th>
                  <th>Priority</th>
                  <th>Patient</th>
                  <th>Date & Time</th>
                  <th>Symptoms</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {myAppointments.map((item) => (
                  <tr key={item.id} className={item.emergency ? 'emergency-row' : ''}>
                    <td><strong>#{item.tokenNumber}</strong></td>
                    <td>
                      <span className={item.emergency ? 'badge emergency' : 'badge normal'}>
                        {item.emergency ? 'EMERGENCY' : 'Normal'}
                      </span>
                    </td>
                    <td>
                      {item.patientName}
                      <div className="subtext">{item.patientPhone}</div>
                    </td>
                    <td>{item.appointmentDate} {item.appointmentTime}</td>
                    <td>{item.symptoms || '-'}</td>
                    <td><StatusBadge status={item.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      )}

      {auth.role === 'DOCTOR' && activeTab === 'availability' && doctorProfile && (
        <div className="grid">
          <section className="card">
            <h2>My Availability Status</h2>
            <div className="profile-summary">
              <div><strong>Name:</strong> {doctorProfile.name}</div>
              <div><strong>Specialization:</strong> {doctorProfile.specializationName}</div>
              <div><strong>Email:</strong> {doctorProfile.email}</div>
              <div><strong>Phone:</strong> {doctorProfile.phone}</div>
              <div>
                <strong>Current Status:</strong>{' '}
                <span className={doctorProfile.available ? 'badge available readonly' : 'badge unavailable readonly'}>
                  {doctorProfile.available ? 'Available' : 'Unavailable'}
                </span>
              </div>
            </div>
            <button
              className="btn-primary"
              onClick={() => handleToggleAvailability(doctorProfile)}
            >
              {doctorProfile.available ? 'Mark Myself as Unavailable' : 'Mark Myself as Available'}
            </button>
          </section>

          <section className="card">
            <h2>My Available Time Slots</h2>
            <p className="subtext" style={{ marginBottom: '10px' }}>
              Select the time slots when you are available for patient bookings.
            </p>
            <SlotEditor selectedSlots={doctorSlotDraft} onChange={setDoctorSlotDraft} />
            <div style={{ marginTop: '14px' }}>
              <button className="btn-primary" onClick={handleDoctorSaveSlots}>
                Save Time Slots
              </button>
            </div>
          </section>
        </div>
      )}

      {/* ================= ADMIN VIEWS ================= */}
      {auth.role === 'ADMIN' && activeTab === 'queue' && (
        <section className="card">
          <div className="section-header">
            <h2>Live Patient Queue (Emergency Priority First)</h2>
            <select
              value={queueDoctorFilter}
              onChange={(e) => setQueueDoctorFilter(e.target.value)}
            >
              <option value="">All Doctors</option>
              {doctors.map((doc) => (
                <option key={doc.id} value={doc.id}>
                  {doc.name} ({doc.specializationName})
                </option>
              ))}
            </select>
          </div>

          {queue.length === 0 ? (
            <p className="empty">No patients currently waiting in the queue.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Token</th>
                  <th>Priority</th>
                  <th>Patient</th>
                  <th>Doctor</th>
                  <th>Date & Time</th>
                  <th>Status</th>
                  <th>Admin Action</th>
                </tr>
              </thead>
              <tbody>
                {queue.map((item) => (
                  <tr key={item.id} className={item.emergency ? 'emergency-row' : ''}>
                    <td><strong>#{item.tokenNumber}</strong></td>
                    <td>
                      <span className={item.emergency ? 'badge emergency' : 'badge normal'}>
                        {item.emergency ? 'EMERGENCY' : 'Normal'}
                      </span>
                    </td>
                    <td>{item.patientName}</td>
                    <td>
                      {item.doctorName}
                      <div className="subtext">{item.specializationName}</div>
                    </td>
                    <td>{item.appointmentDate} {item.appointmentTime}</td>
                    <td><StatusBadge status={item.status} /></td>
                    <td>
                      <div className="action-stack">
                        <button
                          className="btn-sm btn-complete"
                          onClick={() => handleCompletionToggle(item)}
                        >
                          Mark Completed
                        </button>
                        <select
                          className="inline-select"
                          value={item.status}
                          onChange={(e) => handleStatusChange(item.id, e.target.value)}
                        >
                          <option value="WAITING">WAITING</option>
                          <option value="IN_PROGRESS">IN_PROGRESS</option>
                          <option value="COMPLETED">COMPLETED</option>
                          <option value="CANCELLED">CANCELLED</option>
                        </select>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      )}

      {auth.role === 'ADMIN' && activeTab === 'appointments' && (
        <div className="grid">
          <section className="card">
            <h2>Book Appointment</h2>
            {renderBookingForm(true)}
          </section>

          <section className="card">
            <div className="section-header">
              <h2>Manage All Appointments</h2>
              <select
                value={adminApptStatusFilter}
                onChange={(e) => setAdminApptStatusFilter(e.target.value)}
              >
                <option value="ALL">All Statuses</option>
                <option value="WAITING">WAITING</option>
                <option value="IN_PROGRESS">IN_PROGRESS</option>
                <option value="COMPLETED">COMPLETED</option>
                <option value="CANCELLED">CANCELLED</option>
              </select>
            </div>

            {filteredAdminAppointments.length === 0 ? (
              <p className="empty">No appointments found.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    <th>Token</th>
                    <th>Patient</th>
                    <th>Doctor</th>
                    <th>Date & Time</th>
                    <th>Status</th>
                    <th>Admin Action</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredAdminAppointments.map((item) => (
                    <tr key={item.id} className={item.emergency ? 'emergency-row' : ''}>
                      <td>
                        <strong>#{item.tokenNumber}</strong>
                        <div className="subtext">
                          {item.emergency ? 'EMERGENCY' : 'Normal'}
                        </div>
                      </td>
                      <td>{item.patientName}</td>
                      <td>
                        {item.doctorName}
                        <div className="subtext">{item.specializationName}</div>
                      </td>
                      <td>{item.appointmentDate} {item.appointmentTime}</td>
                      <td><StatusBadge status={item.status} /></td>
                      <td>
                        <div className="action-stack">
                          <button
                            className={`btn-sm ${
                              item.status === 'COMPLETED' ? 'btn-reopen' : 'btn-complete'
                            }`}
                            onClick={() => handleCompletionToggle(item)}
                          >
                            {item.status === 'COMPLETED'
                              ? 'Mark Not Completed'
                              : 'Mark Completed'}
                          </button>
                          <select
                            className="inline-select"
                            value={item.status}
                            onChange={(e) => handleStatusChange(item.id, e.target.value)}
                          >
                            <option value="WAITING">WAITING</option>
                            <option value="IN_PROGRESS">IN_PROGRESS</option>
                            <option value="COMPLETED">COMPLETED</option>
                            <option value="CANCELLED">CANCELLED</option>
                          </select>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>
        </div>
      )}

      {auth.role === 'ADMIN' && activeTab === 'doctors' && (
        <div className="grid">
          <section className="card">
            <h2>Register Doctor</h2>
            <form onSubmit={handleAdminRegisterDoctor} className="form">
              <label>
                Doctor Name
                <input
                  type="text"
                  required
                  placeholder="Dr. Priya Sharma"
                  value={doctorForm.name}
                  onChange={(e) => setDoctorForm({ ...doctorForm, name: e.target.value })}
                />
              </label>
              <label>
                Specialization
                <input
                  type="text"
                  required
                  placeholder="Cardiology"
                  value={doctorForm.specializationName}
                  onChange={(e) =>
                    setDoctorForm({ ...doctorForm, specializationName: e.target.value })
                  }
                />
              </label>
              <label>
                Email
                <input
                  type="email"
                  required
                  placeholder="priya@hospital.com"
                  value={doctorForm.email}
                  onChange={(e) => setDoctorForm({ ...doctorForm, email: e.target.value })}
                />
              </label>
              <label>
                Phone (10 digits)
                <input
                  type="text"
                  required
                  pattern="[0-9]{10}"
                  maxLength={10}
                  inputMode="numeric"
                  title="Phone number must be exactly 10 digits"
                  placeholder="9876543210"
                  value={doctorForm.phone}
                  onChange={(e) => setDoctorForm({ ...doctorForm, phone: e.target.value })}
                />
              </label>
              <label>
                Login Password
                <input
                  type="password"
                  required
                  minLength={4}
                  placeholder="Create doctor login password"
                  value={doctorForm.password}
                  onChange={(e) => setDoctorForm({ ...doctorForm, password: e.target.value })}
                />
              </label>
              <div>
                <div style={{ fontSize: '0.9rem', fontWeight: 600, marginBottom: '6px' }}>
                  Available Time Slots
                </div>
                <SlotEditor
                  selectedSlots={doctorForm.availableSlots}
                  onChange={(slots) =>
                    setDoctorForm({ ...doctorForm, availableSlots: slots })
                  }
                />
              </div>
              <button type="submit" className="btn-primary">Add Doctor</button>
            </form>
          </section>

          <section className="card">
            <div className="section-header">
              <h2>Doctors List</h2>
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={showAvailableOnly}
                  onChange={(e) => setShowAvailableOnly(e.target.checked)}
                />
                Available only
              </label>
            </div>

            {doctors.length === 0 ? (
              <p className="empty">No doctors found.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Specialization</th>
                    <th>Time Slots</th>
                    <th>Waiting</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {doctors.map((doc) => (
                    <tr key={doc.id}>
                      <td>
                        {doc.name}
                        <div className="subtext">{doc.email}</div>
                      </td>
                      <td>{doc.specializationName}</td>
                      <td>
                        {(doc.availableSlots || []).map((slot) => (
                          <span key={slot} className="slot-tag">{slot}</span>
                        ))}
                      </td>
                      <td>{doc.waitingCount}</td>
                      <td>
                        <button
                          className={doc.available ? 'badge available' : 'badge unavailable'}
                          onClick={() => handleToggleAvailability(doc)}
                        >
                          {doc.available ? 'Available (Click to toggle)' : 'Unavailable'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>
        </div>
      )}

      {auth.role === 'ADMIN' && activeTab === 'patients' && (
        <div className="grid">
          <section className="card">
            <h2>Register Patient</h2>
            <form onSubmit={handleAdminRegisterPatient} className="form">
              <label>
                Full Name
                <input
                  type="text"
                  required
                  placeholder="Rahul Verma"
                  value={patientForm.name}
                  onChange={(e) => setPatientForm({ ...patientForm, name: e.target.value })}
                />
              </label>
              <div className="row">
                <label>
                  Age
                  <input
                    type="number"
                    min="0"
                    max="120"
                    required
                    value={patientForm.age}
                    onChange={(e) => setPatientForm({ ...patientForm, age: e.target.value })}
                  />
                </label>
                <label>
                  Gender
                  <select
                    value={patientForm.gender}
                    onChange={(e) => setPatientForm({ ...patientForm, gender: e.target.value })}
                  >
                    <option value="Male">Male</option>
                    <option value="Female">Female</option>
                    <option value="Other">Other</option>
                  </select>
                </label>
              </div>
              <label>
                Phone (10 digits)
                <input
                  type="text"
                  required
                  pattern="[0-9]{10}"
                  maxLength={10}
                  inputMode="numeric"
                  title="Phone number must be exactly 10 digits"
                  placeholder="9876543210"
                  value={patientForm.phone}
                  onChange={(e) => setPatientForm({ ...patientForm, phone: e.target.value })}
                />
              </label>
              <label>
                Email
                <input
                  type="email"
                  required
                  placeholder="rahul@example.com"
                  value={patientForm.email}
                  onChange={(e) => setPatientForm({ ...patientForm, email: e.target.value })}
                />
              </label>
              <label>
                Password (defaults to patient123 if blank)
                <input
                  type="password"
                  placeholder="Optional password"
                  value={patientForm.password}
                  onChange={(e) => setPatientForm({ ...patientForm, password: e.target.value })}
                />
              </label>
              <button type="submit" className="btn-primary">Register Patient</button>
            </form>
          </section>

          <section className="card">
            <h2>Registered Patients</h2>
            {patients.length === 0 ? (
              <p className="empty">No patients registered yet.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Name</th>
                    <th>Age / Gender</th>
                    <th>Phone</th>
                    <th>Email</th>
                  </tr>
                </thead>
                <tbody>
                  {patients.map((p) => (
                    <tr key={p.id}>
                      <td>#{p.id}</td>
                      <td>{p.name}</td>
                      <td>{p.age} / {p.gender}</td>
                      <td>{p.phone}</td>
                      <td>{p.email}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
