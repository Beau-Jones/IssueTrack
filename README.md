# IssueTrack

![CI](https://github.com/Beau-Jones/IssueTrack/actions/workflows/ci.yml/badge.svg)

IssueTrack is a full-stack collaborative issue tracking application built to
demonstrate end-to-end software engineering, from application development and
relational database design to automated testing, security, and production
deployment.

## Features

- User registration and session-based authentication
- Project creation and role-based membership
- Issue creation, editing, assignment, and deletion
- Issue statuses and priorities
- Interactive drag-and-drop Kanban board
- Issue search and filtering
- Chronological issue discussions
- Project-level authorization and data isolation

## Screenshots

### Kanban Board

![Kanban board](docs/screenshots/kanban-board.png)

### Issue Details

![Issue details](docs/screenshots/issue-details.png)

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, TypeScript, Vite, React Router, dnd-kit |
| Backend | Java 21, Spring Boot, Spring Security, Spring Data JPA |
| Database | PostgreSQL 17, Flyway |
| Testing | JUnit, Spring Boot Test, MockMvc, frontend automated tests |
| CI | GitHub Actions |
| Deployment | Docker Compose, Caddy, Raspberry Pi, Tailscale Funnel |

## Live Demo

[Launch IssueTrack](https://issuetrack.tail3966b6.ts.net)

The application is self-hosted on a Raspberry Pi and made publicly accessible
over HTTPS using Tailscale Funnel. The demonstration environment operates
on demand and may be temporarily offline.

Please do not store confidential or sensitive information in the demonstration
environment.

## Architecture

```mermaid
flowchart TD
    A[Web Browser] -->|HTTPS| B[Tailscale Funnel]

    subgraph Raspberry Pi
        B --> C[Caddy / React]
        C -->|REST API| D[Spring Boot]
        D --> E[(PostgreSQL)]
    end
```

The backend follows a layered architecture with separate controllers,
services, repositories, entities, and DTOs. Database schema changes are
managed through versioned Flyway migrations.

## Security

- BCrypt password hashing
- Session-based authentication
- Secure, HttpOnly, and SameSite session cookies in production
- CSRF protection for authenticated state-changing requests
- Authentication and registration rate limiting
- Project-level access controls and role-based authorization
- Dedicated non-superuser PostgreSQL application account
- HTTPS-only public ingress
- Database and backend ports isolated from public access

## Getting Started

### Prerequisites

- Java 21
- Node.js 24 or compatible version
- Docker and Docker Compose
- Git

### Clone the repository

```bash
git clone https://github.com/Beau-Jones/IssueTrack.git
cd IssueTrack
```

Create a `.env` file in the repository root containing a local development
database password:

```dotenv
ISSUETRACK_DB_PASSWORD=your-local-development-password
```

### Start PostgreSQL

```bash
docker compose up -d db
```

### Start the backend

Set the `ISSUETRACK_DB_PASSWORD` environment variable to the password
configured in `.env`.

From the backend directory, run:

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux or macOS:

```bash
./mvnw spring-boot:run
```

### Start the frontend

```bash
cd issuetrack-frontend
npm ci
npm run dev
```

Open `http://localhost:5173`.

## Testing and Continuous Integration

Backend integration tests use a dedicated PostgreSQL test database.

The GitHub Actions workflow automatically validates:

- Backend tests and Maven build
- Frontend automated tests
- ESLint
- Frontend production build

Production deployments are intentionally performed through a manually
approved, pull-based process rather than automatically deploying every push.

## Production Deployment

IssueTrack runs as three Docker containers:

- PostgreSQL database
- Spring Boot backend
- Caddy-served React frontend

Production database storage resides on an SSD. Automated weekly database
backups are managed through systemd, and backup restoration has been
independently tested.

Public access is provided through Tailscale Funnel without traditional
router port forwarding.

## Project Status

See [PROJECT_STATUS.md](docs/PROJECT_STATUS.md) for the development
history, architectural decisions, milestones, and operational documentation.

## Author

Beau Jones — Software Engineer