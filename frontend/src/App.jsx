import { useEffect, useState } from 'react';
import { api } from './api';

function formatDate(value) {
  return new Date(value).toLocaleString();
}

function StatusBanner({ message, type = 'info' }) {
  if (!message) return null;
  return <div className={`status-banner status-${type}`}>{message}</div>;
}

function AuthPanel({ onAuthenticated }) {
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ email: '', password: '', fullName: '' });
  const [status, setStatus] = useState('');

  async function handleSubmit(e) {
    e.preventDefault();
    setStatus(mode === 'login' ? 'Signing in...' : 'Creating account...');
    try {
      const auth = mode === 'login'
        ? await api.login({ email: form.email, password: form.password })
        : await api.register(form);
      api.setAuth(auth);
      setStatus('Authenticated successfully');
      onAuthenticated(auth);
    } catch (error) {
      setStatus(error.message);
    }
  }

  return (
    <div className="card" style={{ maxWidth: 480, margin: '60px auto' }}>
      <h2>{mode === 'login' ? 'Login' : 'Register'}</h2>
      <form onSubmit={handleSubmit}>
        {mode === 'register' && (
          <>
            <label>Full Name</label>
            <input
              value={form.fullName}
              onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              required
            />
          </>
        )}
        <label>Email</label>
        <input
          type="email"
          value={form.email}
          onChange={(e) => setForm({ ...form, email: e.target.value })}
          required
        />
        <label>Password</label>
        <input
          type="password"
          value={form.password}
          onChange={(e) => setForm({ ...form, password: e.target.value })}
          required
          minLength={6}
        />
        <button className="primary" type="submit">
          {mode === 'login' ? 'Login' : 'Register'}
        </button>
      </form>
      <StatusBanner message={status} type={status.includes('success') ? 'success' : status ? 'info' : ''} />
      <p>
        {mode === 'login' ? "Don't have an account?" : 'Already registered?'}
        {' '}
        <button className="secondary" onClick={() => setMode(mode === 'login' ? 'register' : 'login')}>
          {mode === 'login' ? 'Register' : 'Login'}
        </button>
      </p>
    </div>
  );
}

function BookingPanel({ onBooked }) {
  const [doctors, setDoctors] = useState([]);
  const [doctorId, setDoctorId] = useState('');
  const [slots, setSlots] = useState([]);
  const [selectedSlot, setSelectedSlot] = useState('');
  const [status, setStatus] = useState('');

  useEffect(() => {
    api.getDoctors().then((data) => {
      setDoctors(data);
      if (data.length) setDoctorId(data[0].id);
    }).catch((error) => setStatus(error.message));
  }, []);

  useEffect(() => {
    if (!doctorId) return;
    setStatus('Fetching available slots...');
    api.getSlots(doctorId)
      .then((data) => {
        setSlots(data.filter((slot) => slot.available));
        setSelectedSlot('');
        setStatus('Slots loaded. Select a time to book.');
      })
      .catch((error) => setStatus(error.message));
  }, [doctorId]);

  async function book() {
    if (!selectedSlot) {
      setStatus('Please select a slot');
      return;
    }
    setStatus('Booking appointment...');
    try {
      const appointment = await api.bookAppointment({
        doctorId,
        slotStart: selectedSlot,
      });
      setStatus('Appointment booked successfully. Processing notification event...');
      onBooked(appointment);
    } catch (error) {
      setStatus(error.message);
    }
  }

  return (
    <div className="card">
      <h3>Book Appointment</h3>
      <label>Doctor</label>
      <select value={doctorId} onChange={(e) => setDoctorId(e.target.value)}>
        {doctors.map((doctor) => (
          <option key={doctor.id} value={doctor.id}>
            {doctor.name} - {doctor.specialty}
          </option>
        ))}
      </select>

      <label>Available Slots</label>
      <div className="slot-list">
        {slots.length === 0 && <p>No available slots</p>}
        {slots.map((slot) => (
          <label key={slot.slotStart} className="slot-option">
            <span>{formatDate(slot.slotStart)}</span>
            <input
              type="radio"
              name="slot"
              value={slot.slotStart}
              checked={selectedSlot === slot.slotStart}
              onChange={() => setSelectedSlot(slot.slotStart)}
            />
          </label>
        ))}
      </div>

      <button className="primary" onClick={book}>Book Selected Slot</button>
      <StatusBanner
        message={status}
        type={
          status.includes('successfully') ? 'success'
            : status.includes('Processing') ? 'warning'
              : status.includes('Fetching') || status.includes('Booking') ? 'info'
                : status ? 'error' : 'info'
        }
      />
    </div>
  );
}

function RescheduleModal({ appointment, onClose, onRescheduled }) {
  const [doctorId, setDoctorId] = useState(appointment.doctorId);
  const [slots, setSlots] = useState([]);
  const [selectedSlot, setSelectedSlot] = useState('');
  const [status, setStatus] = useState('Fetching available slots...');
  const [doctors, setDoctors] = useState([]);

  useEffect(() => {
    api.getDoctors().then(setDoctors).catch((e) => setStatus(e.message));
  }, []);

  useEffect(() => {
    if (!doctorId) return;
    setStatus('Fetching available slots...');
    api.getSlots(doctorId)
      .then((data) => {
        setSlots(data.filter((s) => s.available));
        setSelectedSlot('');
        setStatus('Select a new slot.');
      })
      .catch((e) => setStatus(e.message));
  }, [doctorId]);

  async function submit() {
    if (!selectedSlot) {
      setStatus('Please select a slot');
      return;
    }
    setStatus('Rescheduling appointment...');
    try {
      await api.rescheduleAppointment(appointment.id, { doctorId, slotStart: selectedSlot });
      setStatus('Appointment rescheduled successfully');
      onRescheduled();
      onClose();
    } catch (e) {
      setStatus(e.message);
    }
  }

  return (
    <div className="modal-backdrop">
      <div className="modal card">
        <h3>Reschedule Appointment</h3>
        <p className="muted">Current: {appointment.doctorName} at {formatDate(appointment.slotStart)}</p>
        <label>Doctor</label>
        <select value={doctorId} onChange={(e) => setDoctorId(e.target.value)}>
          {doctors.map((d) => (
            <option key={d.id} value={d.id}>{d.name} - {d.specialty}</option>
          ))}
        </select>
        <label>New Slot</label>
        <div className="slot-list">
          {slots.map((slot) => (
            <label key={slot.slotStart} className="slot-option">
              <span>{formatDate(slot.slotStart)}</span>
              <input
                type="radio"
                name="reschedule-slot"
                checked={selectedSlot === slot.slotStart}
                onChange={() => setSelectedSlot(slot.slotStart)}
              />
            </label>
          ))}
        </div>
        <div className="action-row">
          <button className="primary" onClick={submit}>Confirm Reschedule</button>
          <button className="secondary" onClick={onClose}>Close</button>
        </div>
        <StatusBanner message={status} type={status.includes('success') ? 'success' : 'info'} />
      </div>
    </div>
  );
}

function AppointmentsPanel({ refreshKey, onChanged }) {
  const [appointments, setAppointments] = useState([]);
  const [status, setStatus] = useState('Loading appointments...');
  const [rescheduleTarget, setRescheduleTarget] = useState(null);

  async function load() {
    try {
      const data = await api.getAppointments();
      setAppointments(data.filter((a) => a.status === 'BOOKED' && new Date(a.slotStart) > new Date()));
      setStatus('');
    } catch (error) {
      setStatus(error.message);
    }
  }

  useEffect(() => { load(); }, [refreshKey]);
  useEffect(() => {
    const interval = setInterval(load, 5000);
    return () => clearInterval(interval);
  }, [refreshKey]);

  async function cancel(id) {
    setStatus('Cancelling appointment...');
    try {
      await api.cancelAppointment(id);
      setStatus('Appointment cancelled');
      load();
      onChanged();
    } catch (error) {
      setStatus(error.message);
    }
  }

  return (
    <div className="card">
      <h3>Upcoming Appointments</h3>
      <StatusBanner message={status} type={status.includes('cancelled') ? 'success' : 'info'} />
      {appointments.map((appointment) => (
        <div key={appointment.id} className="appointment-item">
          <strong>{appointment.doctorName}</strong>
          <div>{formatDate(appointment.slotStart)} - {formatDate(appointment.slotEnd)}</div>
          <div style={{ marginTop: 8 }}>
            <span className={`badge badge-${appointment.status.toLowerCase()}`}>{appointment.status}</span>
            <span className={`badge badge-${appointment.notificationStatus.toLowerCase()}`}>
              Notification: {appointment.notificationStatus}
            </span>
          </div>
          <div className="action-row" style={{ marginTop: 10 }}>
            <button className="secondary" onClick={() => setRescheduleTarget(appointment)}>Reschedule</button>
            <button className="danger" onClick={() => cancel(appointment.id)}>Cancel</button>
          </div>
        </div>
      ))}
      {!appointments.length && !status && <p>No upcoming appointments.</p>}
      {rescheduleTarget && (
        <RescheduleModal
          appointment={rescheduleTarget}
          onClose={() => setRescheduleTarget(null)}
          onRescheduled={() => { load(); onChanged(); }}
        />
      )}
    </div>
  );
}

function HistoryPanel({ refreshKey }) {
  const [history, setHistory] = useState([]);
  const [filter, setFilter] = useState('all');
  const [status, setStatus] = useState('Loading history...');
  const [expandedId, setExpandedId] = useState(null);

  async function load() {
    try {
      const data = await api.getAppointmentHistory();
      setHistory(data);
      setStatus('');
    } catch (error) {
      setStatus(error.message);
    }
  }

  useEffect(() => { load(); }, [refreshKey]);
  useEffect(() => {
    const interval = setInterval(load, 8000);
    return () => clearInterval(interval);
  }, [refreshKey]);

  const filtered = history.filter((item) => {
    const isPast = new Date(item.slotStart) < new Date();
    if (filter === 'cancelled') return item.status === 'CANCELLED';
    if (filter === 'upcoming') return item.status === 'BOOKED' && !isPast;
    if (filter === 'past') return isPast;
    return true;
  });

  return (
    <div className="card history-card">
      <div className="history-header">
        <h3>Appointment History</h3>
        <div className="filter-tabs">
          {['all', 'upcoming', 'cancelled', 'past'].map((f) => (
            <button
              key={f}
              className={filter === f ? 'tab active' : 'tab'}
              onClick={() => setFilter(f)}
            >
              {f.charAt(0).toUpperCase() + f.slice(1)}
            </button>
          ))}
        </div>
      </div>
      <StatusBanner message={status} type="info" />
      {filtered.map((appointment) => (
        <div key={appointment.id} className={`appointment-item history-item history-${appointment.status.toLowerCase()}`}>
          <div className="history-item-top">
            <div>
              <strong>{appointment.doctorName}</strong>
              <div className="muted">{formatDate(appointment.slotStart)}</div>
            </div>
            <div>
              <span className={`badge badge-${appointment.status.toLowerCase()}`}>{appointment.status}</span>
              <span className={`badge badge-${appointment.notificationStatus.toLowerCase()}`}>
                {appointment.notificationStatus}
              </span>
            </div>
          </div>
          <div className="history-meta">
            <span>Booked: {formatDate(appointment.createdAt)}</span>
            <span>Last updated: {formatDate(appointment.updatedAt)}</span>
          </div>
          <button
            className="secondary"
            style={{ marginTop: 8 }}
            onClick={() => setExpandedId(expandedId === appointment.id ? null : appointment.id)}
          >
            {expandedId === appointment.id ? 'Hide activity' : 'View activity log'}
          </button>
          {expandedId === appointment.id && appointment.logs?.length > 0 && (
            <ul className="activity-log">
              {appointment.logs.map((log) => (
                <li key={log.id}>
                  <span className="log-action">{log.action}</span>
                  <span className="log-time">{formatDate(log.createdAt)}</span>
                  {log.details && <div className="log-details">{log.details}</div>}
                </li>
              ))}
            </ul>
          )}
        </div>
      ))}
      {!filtered.length && !status && <p>No appointments in this filter.</p>}
    </div>
  );
}

export default function App() {
  const [user, setUser] = useState(api.getUser());
  const [refreshKey, setRefreshKey] = useState(0);

  function bumpRefresh() {
    setRefreshKey((value) => value + 1);
  }

  if (!user) {
    return (
      <div className="app-shell">
        <h1>Healthcare Appointment Platform</h1>
        <AuthPanel onAuthenticated={setUser} />
      </div>
    );
  }

  return (
    <div className="app-shell">
      <div className="header">
        <div>
          <h1>Healthcare Appointment Platform</h1>
          <p>Welcome, {user.fullName}</p>
        </div>
        <button className="secondary" onClick={() => { api.clearAuth(); setUser(null); }}>
          Logout
        </button>
      </div>

      <div className="grid-2">
        <BookingPanel onBooked={bumpRefresh} />
        <AppointmentsPanel refreshKey={refreshKey} onChanged={bumpRefresh} />
      </div>

      <HistoryPanel refreshKey={refreshKey} />
    </div>
  );
}
