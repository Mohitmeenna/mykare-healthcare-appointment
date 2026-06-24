# Submission Checklist

Use this when emailing or submitting the assignment.

## Deliverables

| # | Deliverable | Status | Link / Location |
|---|-------------|--------|-----------------|
| 1 | GitHub Repository | ✅ | https://github.com/Mohitmeenna/mykare-healthcare-appointment |
| 2 | API Documentation & Swagger | ✅ | http://localhost:8080/swagger-ui.html (run backend locally) |
| 3 | Database Schema | ✅ | [docs/schema.sql](schema.sql) |
| 4 | README with setup | ✅ | [../README.md](../README.md) |
| 5 | Screenshots (instead of video) | 📸 You upload | [screenshots/](screenshots/) |

## What to include in your submission email/form

```
GitHub Repository:
https://github.com/Mohitmeenna/mykare-healthcare-appointment

Swagger API Documentation:
http://localhost:8080/swagger-ui.html
(OpenAPI JSON: http://localhost:8080/api-docs)

Database Schema:
docs/schema.sql (in repository)

Setup Instructions:
See README.md in repository root

Screenshots:
docs/screenshots/ folder in repository
```

## Screenshots to capture

Save PNG files in `docs/screenshots/` with these names:

| File | What to capture |
|------|-----------------|
| `01-login-register.png` | Login / Register screen |
| `02-available-slots.png` | Doctor selection + available slots list |
| `03-booking-success.png` | "Appointment booked successfully" message |
| `04-notification-sent.png` | Upcoming appointment with Notification: SENT |
| `05-appointment-history.png` | History panel with filters (All/Upcoming/Cancelled/Past) |
| `06-activity-log.png` | Expanded activity log (BOOKED, CANCELLED, RESCHEDULED) |
| `07-swagger-ui.png` | Swagger UI showing API endpoints |
| `08-cancelled-appointment.png` | Cancelled appointment in history |

## Features demonstrated

- [x] Spring Boot + Python services
- [x] Kafka event-driven notifications
- [x] JWT authentication
- [x] Book / Cancel / Reschedule appointments
- [x] Appointment history with activity logs
- [x] Duplicate booking prevention
- [x] Swagger API documentation
- [x] React frontend with live status updates
- [x] Docker Compose (bonus)

## Before submitting

1. Push latest code to GitHub
2. Take all 8 screenshots while services are running
3. Add screenshots to `docs/screenshots/` and push again
4. Double-check README links work
