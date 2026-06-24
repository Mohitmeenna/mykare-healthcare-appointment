# Healthcare Appointment Platform

**Repository:** [github.com/Mohitmeenna/mykare-healthcare-appointment](https://github.com/Mohitmeenna/mykare-healthcare-appointment)

A production-style healthcare appointment management system built for the MyKare Backend Engineer assignment.

## Live URLs (local)

| Resource | URL |
|----------|-----|
| Frontend UI | http://localhost:5173 |
| REST API | http://localhost:8080 |
| **Swagger UI** | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/api-docs |

## Tech Stack

| Layer | Technology |
|-------|------------|
| Backend | Spring Boot 3, Java 17, JWT, JPA |
| Worker | Python 3, Kafka consumer |
| Database | H2 (local) / PostgreSQL (Docker) |
| Messaging | Apache Kafka |
| Frontend | Vite + React |
| API Docs | SpringDoc OpenAPI (Swagger) |
| Containers | Docker Compose |

## Architecture

```text
React UI --> Spring Boot API --> Database (H2 / PostgreSQL)
                  |
                  v
            Kafka (appointment-events)
                  |
                  v
         Python Notification Worker --> Internal API (status update)
```

### Event workflow

1. User books/cancels/reschedules via Spring Boot API
2. Spring Boot publishes event to Kafka (`APPOINTMENT_BOOKED`, `APPOINTMENT_CANCELLED`, `APPOINTMENT_RESCHEDULED`)
3. Python worker consumes event, sets notification `PROCESSING`
4. Worker simulates email/SMS and updates status to `SENT`
5. UI polls and shows live notification + appointment history

## Quick Start

### Option A — Docker (recommended if Docker Desktop works)

```bash
docker compose up --build
```

### Option B — Local (Windows, no Docker)

See [docs/RUN-WITHOUT-DOCKER.md](docs/RUN-WITHOUT-DOCKER.md).

**Startup order:** Kafka → Backend → Python worker → Frontend

```powershell
# 1. Kafka
cd C:\kafka-local
cmd /c "bin\windows\kafka-server-start.bat config\kraft\server.properties"

# 2. Backend
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot"
$env:KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
cd backend
mvn spring-boot:run

# 3. Worker
cd worker
pip install -r requirements.txt
python main.py

# 4. Frontend
cd frontend
npm install
npm run dev
```

## API Endpoints

### Authentication
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register user |
| POST | `/api/auth/login` | Login, returns JWT |

### Appointments (Bearer token required)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/appointments/doctors` | List doctors |
| GET | `/api/appointments/slots?doctorId=doc-1` | Available slots |
| POST | `/api/appointments` | Book appointment |
| GET | `/api/appointments` | Upcoming appointments |
| GET | `/api/appointments/history` | Full history with activity logs |
| GET | `/api/appointments/{id}` | Appointment detail + logs |
| POST | `/api/appointments/{id}/cancel` | Cancel appointment |
| POST | `/api/appointments/{id}/reschedule` | Reschedule to new slot |

### Internal (Python worker only)
| Method | Endpoint | Header |
|--------|----------|--------|
| PATCH | `/api/internal/appointments/{id}/notification-status` | `X-Internal-Api-Key` |

## Database Schema

See [docs/schema.sql](docs/schema.sql).

| Table | Purpose |
|-------|---------|
| `users` | Registered patients |
| `appointments` | Bookings, status, notification status |
| `appointment_logs` | Audit trail (BOOKED, CANCELLED, RESCHEDULED, notifications) |

## Testing

```bash
cd backend
mvn test
```

Smoke test (PowerShell, services running):

```powershell
.\scripts\test-api.ps1
```

## Screenshots

Demo screenshots are in [docs/screenshots/](docs/screenshots/). See [docs/screenshots/README.md](docs/screenshots/README.md) for the list of required captures.

## Project Structure

```text
backend/          Spring Boot REST API
worker/           Python Kafka notification worker
frontend/         Vite + React UI
docs/             Schema, setup guides, screenshots
scripts/          Local run & API test scripts
docker-compose.yml
```

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `JWT_SECRET` | (dev key in yml) | JWT signing key |
| `INTERNAL_API_KEY` | internal-worker-key-change-in-prod | Worker auth |
| `KAFKA_BOOTSTRAP_SERVERS` | localhost:9092 | Kafka brokers |
| `SPRING_DATASOURCE_URL` | H2 in-memory | JDBC URL |

## Author

Mohit Meena — Backend Engineer Assignment Submission
