# Smart Hospital Appointment & Emergency Management System

A beginner-friendly Spring Boot + MySQL + React application to manage patient registration, doctor availability with specializations, appointment slot booking without duplicates, token generation, and emergency priority queues.

## Project Structure

```
hospitalManagment/
├── backend/       # Spring Boot REST API (Java + JPA + MySQL)
├── frontend/      # Simple React + Vite UI
├── database/      # MySQL schema.sql script
└── postman/       # Postman collection for API testing
```

### Backend Packages (`com.hospital`)
- `entity` — JPA entities (`Patient`, `Doctor`, `Specialization`, `Appointment`, `AppointmentStatus`)
- `dto` — Request & Response DTO classes with simple field validation (`@NotBlank`, `@NotNull`, `@Email`, `@Pattern`)
- `repository` — Spring Data JPA repositories (`@Repository`)
- `services` — Business logic and simple manual DTO-to-Entity conversions (`@Service`, `@Autowired`)
- `controller` — REST endpoints (`@RestController`, `@GetMapping`, `@PostMapping`, `@PutMapping`)
- `exception` — Custom exceptions & global exception handler (`@RestControllerAdvice`)

## Setup Instructions

### 1. Database (MySQL)
1. Ensure MySQL is running on port `3306`.
2. Run `database/schema.sql` (or let Spring Boot auto-create the `hospital_db` database and tables).
3. Update `spring.datasource.username` and `spring.datasource.password` in `backend/src/main/resources/application.properties` if your local MySQL credentials differ from `root` / `root`.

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

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/patients` | Register a new patient |
| GET | `/api/patients` | List all patients |
| POST | `/api/doctors` | Register a doctor with specialization |
| GET | `/api/doctors` | List doctors (add `?available=true` for available doctors only) |
| PUT | `/api/doctors/{id}/availability?available=true` | Toggle doctor availability |
| POST | `/api/appointments` | Book an appointment (prevents duplicate slots, generates token) |
| GET | `/api/appointments/{id}` | Get appointment details by ID |
| PUT | `/api/appointments/{id}/status` | Update appointment status (`WAITING`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`) |
| GET | `/api/appointments/queue` | View priority queue (emergency patients first) |
| POST / GET | `/api/specializations` | Create or list specializations |
