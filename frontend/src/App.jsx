import React, { useEffect, useState } from 'react';
import { api } from './api';

export default function App() {
  const [activeTab, setActiveTab] = useState('queue');
  const [patients, setPatients] = useState([]);
  const [doctors, setDoctors] = useState([]);
  const [queue, setQueue] = useState([]);
  const [showAvailableOnly, setShowAvailableOnly] = useState(false);
  const [queueDoctorFilter, setQueueDoctorFilter] = useState('');

  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  // Form states
  const [patientForm, setPatientForm] = useState({
    name: '',
    age: '',
    gender: 'Male',
    phone: '',
    email: '',
  });

  const [doctorForm, setDoctorForm] = useState({
    name: '',
    email: '',
    phone: '',
    specializationName: '',
    available: true,
  });

  const [appointmentForm, setAppointmentForm] = useState({
    patientId: '',
    doctorId: '',
    appointmentDate: '',
    appointmentTime: '',
    emergency: false,
    symptoms: '',
  });

  const loadAllData = async () => {
    try {
      const [patientList, doctorList, queueList] = await Promise.all([
        api.getPatients(),
        api.getDoctors(showAvailableOnly),
        api.getPriorityQueue(queueDoctorFilter),
      ]);
      setPatients(patientList);
      setDoctors(doctorList);
      setQueue(queueList);
    } catch (err) {
      setError('Could not connect to backend: ' + err.message);
    }
  };

  useEffect(() => {
    loadAllData();
  }, [showAvailableOnly, queueDoctorFilter]);

  const showSuccess = (text) => {
    setError('');
    setMessage(text);
  };

  const showError = (err) => {
    setMessage('');
    setError(err.message);
  };

  const handleRegisterPatient = async (e) => {
    e.preventDefault();
    try {
      const saved = await api.registerPatient({
        ...patientForm,
        age: Number(patientForm.age),
      });
      showSuccess(`Patient "${saved.name}" registered (ID: ${saved.id})`);
      setPatientForm({ name: '', age: '', gender: 'Male', phone: '', email: '' });
      loadAllData();
    } catch (err) {
      showError(err);
    }
  };

  const handleRegisterDoctor = async (e) => {
    e.preventDefault();
    try {
      const saved = await api.registerDoctor(doctorForm);
      showSuccess(`Dr. ${saved.name} (${saved.specializationName}) registered!`);
      setDoctorForm({ name: '', email: '', phone: '', specializationName: '', available: true });
      loadAllData();
    } catch (err) {
      showError(err);
    }
  };

  const handleToggleAvailability = async (doctor) => {
    try {
      await api.toggleDoctorAvailability(doctor.id, !doctor.available);
      showSuccess(`Updated availability for ${doctor.name}`);
      loadAllData();
    } catch (err) {
      showError(err);
    }
  };

  const handleBookAppointment = async (e) => {
    e.preventDefault();
    try {
      const saved = await api.bookAppointment({
        ...appointmentForm,
        patientId: Number(appointmentForm.patientId),
        doctorId: Number(appointmentForm.doctorId),
      });
      showSuccess(
        `Appointment booked! Token #${saved.tokenNumber} (${saved.emergency ? 'EMERGENCY PRIORITY' : 'Normal'})`
      );
      setAppointmentForm({
        patientId: '',
        doctorId: '',
        appointmentDate: '',
        appointmentTime: '',
        emergency: false,
        symptoms: '',
      });
      setActiveTab('queue');
      loadAllData();
    } catch (err) {
      showError(err);
    }
  };

  const handleStatusChange = async (appointmentId, newStatus) => {
    try {
      await api.updateAppointmentStatus(appointmentId, newStatus);
      showSuccess(`Appointment #${appointmentId} updated to ${newStatus}`);
      loadAllData();
    } catch (err) {
      showError(err);
    }
  };

  return (
    <div className="container">
      <header className="header">
        <h1>Smart Hospital Appointment & Emergency System</h1>
        <p>Manage doctors, patient bookings, tokens, and emergency priority queues</p>
      </header>

      <nav className="tabs">
        <button className={activeTab === 'queue' ? 'active' : ''} onClick={() => setActiveTab('queue')}>
          Priority Queue ({queue.length})
        </button>
        <button className={activeTab === 'book' ? 'active' : ''} onClick={() => setActiveTab('book')}>
          Book Appointment
        </button>
        <button className={activeTab === 'doctors' ? 'active' : ''} onClick={() => setActiveTab('doctors')}>
          Doctors ({doctors.length})
        </button>
        <button className={activeTab === 'patients' ? 'active' : ''} onClick={() => setActiveTab('patients')}>
          Patients ({patients.length})
        </button>
      </nav>

      {message && <div className="alert success">{message}</div>}
      {error && <div className="alert error">{error}</div>}

      {/* TAB 1: PRIORITY QUEUE */}
      {activeTab === 'queue' && (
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
                  <th>Doctor Action</th>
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
                    <td>
                      <span className="badge status">{item.status}</span>
                    </td>
                    <td>
                      <select
                        value={item.status}
                        onChange={(e) => handleStatusChange(item.id, e.target.value)}
                      >
                        <option value="WAITING">WAITING</option>
                        <option value="IN_PROGRESS">IN_PROGRESS</option>
                        <option value="COMPLETED">COMPLETED</option>
                        <option value="CANCELLED">CANCELLED</option>
                      </select>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      )}

      {/* TAB 2: BOOK APPOINTMENT */}
      {activeTab === 'book' && (
        <section className="card">
          <h2>Book New Appointment</h2>
          <form onSubmit={handleBookAppointment} className="form">
            <label>
              Patient
              <select
                required
                value={appointmentForm.patientId}
                onChange={(e) => setAppointmentForm({ ...appointmentForm, patientId: e.target.value })}
              >
                <option value="">-- Select Patient --</option>
                {patients.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.name} ({p.phone})
                  </option>
                ))}
              </select>
            </label>

            <label>
              Available Doctor
              <select
                required
                value={appointmentForm.doctorId}
                onChange={(e) => setAppointmentForm({ ...appointmentForm, doctorId: e.target.value })}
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

            <div className="row">
              <label>
                Date
                <input
                  type="date"
                  required
                  value={appointmentForm.appointmentDate}
                  onChange={(e) => setAppointmentForm({ ...appointmentForm, appointmentDate: e.target.value })}
                />
              </label>

              <label>
                Time
                <input
                  type="time"
                  required
                  value={appointmentForm.appointmentTime}
                  onChange={(e) => setAppointmentForm({ ...appointmentForm, appointmentTime: e.target.value })}
                />
              </label>
            </div>

            <label>
              Symptoms / Notes
              <input
                type="text"
                placeholder="e.g. Fever, Chest pain, Routine checkup"
                value={appointmentForm.symptoms}
                onChange={(e) => setAppointmentForm({ ...appointmentForm, symptoms: e.target.value })}
              />
            </label>

            <label className="checkbox-label">
              <input
                type="checkbox"
                checked={appointmentForm.emergency}
                onChange={(e) => setAppointmentForm({ ...appointmentForm, emergency: e.target.checked })}
              />
              Emergency Case (Moves patient to top priority in queue)
            </label>

            <button type="submit" className="btn-primary">Book Appointment</button>
          </form>
        </section>
      )}

      {/* TAB 3: DOCTORS */}
      {activeTab === 'doctors' && (
        <div className="grid">
          <section className="card">
            <h2>Register Doctor</h2>
            <form onSubmit={handleRegisterDoctor} className="form">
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
                  onChange={(e) => setDoctorForm({ ...doctorForm, specializationName: e.target.value })}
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
                Phone (10-15 digits)
                <input
                  type="text"
                  required
                  placeholder="9876543210"
                  value={doctorForm.phone}
                  onChange={(e) => setDoctorForm({ ...doctorForm, phone: e.target.value })}
                />
              </label>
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
                    <th>Waiting</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {doctors.map((doc) => (
                    <tr key={doc.id}>
                      <td>{doc.name}</td>
                      <td>{doc.specializationName}</td>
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

      {/* TAB 4: PATIENTS */}
      {activeTab === 'patients' && (
        <div className="grid">
          <section className="card">
            <h2>Register Patient</h2>
            <form onSubmit={handleRegisterPatient} className="form">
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
                Phone (10-15 digits)
                <input
                  type="text"
                  required
                  placeholder="9876543210"
                  value={patientForm.phone}
                  onChange={(e) => setPatientForm({ ...patientForm, phone: e.target.value })}
                />
              </label>
              <label>
                Email (optional)
                <input
                  type="email"
                  placeholder="rahul@example.com"
                  value={patientForm.email}
                  onChange={(e) => setPatientForm({ ...patientForm, email: e.target.value })}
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
                  </tr>
                </thead>
                <tbody>
                  {patients.map((p) => (
                    <tr key={p.id}>
                      <td>#{p.id}</td>
                      <td>{p.name}</td>
                      <td>{p.age} / {p.gender}</td>
                      <td>{p.phone}</td>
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
