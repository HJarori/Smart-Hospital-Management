# Smart Hospital Appointment & Emergency Management System

A beginner-friendly Spring Boot + MySQL + React application to manage role-based portals (Patient, Doctor, Admin), doctor availability and time slots, appointment booking with past-date protection, token generation, and emergency priority queues.

## Project Structure

```
hospitalManagment/
├── backend/       # Spring Boot REST API (Java + JPA + MySQL)
├── frontend/      # Simple React + Vite UI
├── database/      # MySQL schema.sql script
└── postman/       # Postman collection for API testing
```

### Roles & Features
- **Patient**: Register, login, view available doctors & their time slots, book appointments (today or future dates only), and view existing appointments.
- **Doctor**: Login only (registered by Admin), view assigned appointments, toggle availability status, and configure available time slots.
- **Admin**: Single pre-seeded Admin account (`admin` / `admin123`), view all patients, doctors, priority queue, and all appointments; register new doctors and patients; mark appointments completed or not completed and manage all appointments.

## Setup Instructions

### 1. Database (MySQL)
1. Ensure MySQL is running on port `3306`.
2. Run `database/schema.sql` (or let Spring Boot auto-create the `hospital_db` database and tables).
3. Update `spring.datasource.username` and `spring.datasource.password` in `backend/src/main/resources/application.properties` if your local MySQL credentials differ.

### 2. Run Backend (Spring Boot)
```bash
cd backend
mvn spring-boot:run
```
Backend runs at `http://localhost:8080`.

### 3. Run Frontend (React)
```bash
cd frontend
npm install
npm run dev
```
Frontend runs at `http://localhost:5173`.

## REST API Endpoints

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| POST | `/api/auth/login` | Public | Login as `PATIENT`, `DOCTOR`, or `ADMIN` |
| POST | `/api/auth/register/patient` | Public | Patient self-registration |
| GET | `/api/auth/me` | Authenticated | Get current logged-in user info |
| POST | `/api/patients` | Admin | Register a new patient |
| GET | `/api/patients` | Admin | List all patients |
| POST | `/api/doctors` | Admin | Register a doctor with specialization & time slots |
| GET | `/api/doctors` | Authenticated | List doctors (Patients see available doctors) |
| GET | `/api/doctors/{id}/slots?date=YYYY-MM-DD` | Authenticated | Get doctor's time slots & booking status |
| PUT | `/api/doctors/{id}/availability?available=true` | Doctor (self), Admin | Toggle doctor availability |
| PUT | `/api/doctors/{id}/slots` | Doctor (self), Admin | Update doctor available time slots |
| POST | `/api/appointments` | Patient, Admin | Book an appointment (today or future dates, valid slot) |
| GET | `/api/appointments` | Admin | List all appointments |
| GET | `/api/appointments/my` | Patient, Doctor | List logged-in user's appointments |
| GET | `/api/appointments/queue` | Admin | View priority queue (emergency patients first) |
| PUT | `/api/appointments/{id}/status` | Admin | Update appointment status |
| PUT | `/api/appointments/{id}/completion` | Admin | Mark appointment completed (`true`) or not completed (`false`) |
| POST / GET | `/api/specializations` | Admin (POST) / Public (GET) | Create or list specializations |
