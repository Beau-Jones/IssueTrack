# IssueTrack — Project Status and Handoff

- **Last updated:** December 18, 2026
- **Branch:** `main`
- **Latest committed checkpoint:** `5d5b332` — `Add project status documentation and development roadmap`
- **Pending milestone:** authenticated project creation and automatic OWNER assignment (tested, not yet committed)
- **Working tree:** project-creation changes awaiting a milestone commit
- **Last full build:** `.\mvnw.cmd clean verify` — **14 tests passed**, 0 failures/errors; Spring Boot JAR built successfully.

> This is a maintained handoff note, not a substitute for the code. When implementation and this file disagree, inspect the repository and update this file.

## Purpose and scope

IssueTrack is a general-purpose, Jira-like issue tracker built as a **software engineering portfolio project**. The goal is a **small, complete, well-engineered application** rather than a broad imitation of Jira. Prioritize working end-to-end features, clear separation of concerns, relational modeling, authorization, meaningful integration tests, and deliberate design decisions. Avoid unnecessary infrastructure and feature sprawl.

## Stack and environment

- **Backend:** Java (Maven target 21), Spring Boot **4.1.2**, Spring MVC, Spring Security, Spring Data JPA, Hibernate, Maven wrapper.
- **Database:** PostgreSQL **17** running in Docker Compose, Flyway versioned migrations.
- **Planned frontend:** React + TypeScript (not built yet).
- **Repository:** `D:\projects\IssueTrack` on Windows; backend `D:\projects\IssueTrack\issuetrack-backend`.
- **PowerShell:** Run Maven from the **backend directory** with `.\mvnw.cmd`.
- **Databases:** normal development DB `issuetrack`; separate automated test DB `issuetrack_test` on the same Postgres container.
- **Secrets:** repo-root `.env` is git-ignored and defines `ISSUETRACK_DB_PASSWORD`. Do **not** commit or paste real secrets into source files.

### PowerShell: load the database password

From `D:\projects\IssueTrack\issuetrack-backend`:

```powershell
$entry = Get-Content ..\.env |
    Where-Object { $_ -match '^ISSUETRACK_DB_PASSWORD=' } |
    Select-Object -First 1
if (-not $entry) { throw 'ISSUETRACK_DB_PASSWORD not found in .env' }
$env:ISSUETRACK_DB_PASSWORD = $entry.Substring('ISSUETRACK_DB_PASSWORD='.Length)
```

Environment variables are per-process; new PowerShell terminals may require reloading the password.

### Tests and verification

```powershell
cd D:\projects\IssueTrack\issuetrack-backend
.\mvnw.cmd clean verify
```

The file `src/test/resources/application.properties` points Spring tests at `jdbc:postgresql://localhost:5432/issuetrack_test`. Confirm that destination in Flyway/Hibernate startup output after test configuration changes. Tests use transactions and rollback for the current synchronous MockMvc workflows.

## Database and existing domain model

Flyway migrations:

1. `V1__create_users_table.sql`: users with email, display name, password hash, timestamp.
2. `V2__create_projects_table.sql`: projects with name, description, timestamps, optional archival timestamp.
3. `V3__create_project_memberships_table.sql`: membership links users and projects with `OWNER` / `MEMBER` role; uniqueness constraints, including one OWNER per project.

Java entities and Spring Data repositories exist for `User`, `Project`, and `ProjectMembership`. `UserRepository` exposes `existsByEmail(String)` and `findByEmail(String)`.

## Implemented features

### User registration — committed in `0e3a503`

- `POST /api/auth/register` is public and deliberately CSRF-exempt.
- Validates email, display name, password; normalizes email; rejects duplicate email with HTTP 409.
- Stores password using Spring Security `PasswordEncoder` (delegating encoder, bcrypt default), never plaintext.
- Checks bcrypt's 72-byte input restriction and responds with a field-specific validation error.
- Returns HTTP 201 with user ID, email, display name (not hash).
- Centralized API validation/error responses via `ApiExceptionHandler`.

### Database-backed session authentication — committed in `8aea408`

- `DatabaseUserDetailsService` translates a database user to Spring Security `UserDetails`, using the email as username and a general `USER` authority (separate from project-specific OWNER/MEMBER).
- `SecurityConfig` configures authenticated routes and Spring Security's form-login processing.
- `GET /api/auth/csrf` publicly provides a session-associated CSRF token.
- `POST /api/auth/login` accepts **form-encoded** fields `email` and `password` plus CSRF token; successful authentication establishes a session and returns JSON HTTP 200; invalid credentials return HTTP 401.
- `GET /api/auth/me` requires authentication and returns the current user's email.
- `POST /api/auth/logout` requires a valid CSRF token, clears authentication, invalidates the session, and returns JSON HTTP 200.
- HTTP Basic was removed in favor of session-based authentication. Other endpoints require an authenticated user by default.
- Intended frontend uses an HTTP-only session cookie; CSRF is distinct from preventing session theft. Production cookie/HTTPS configuration and cross-origin arrangements remain future concerns.

### Authenticated project creation — implemented, pending commit

- `POST /api/projects` requires an authenticated session and CSRF token.
- `CreateProjectRequest` validates a required project name (maximum 150 characters) and optional description (maximum 2,000 characters).
- `ProjectController` obtains the creator's email from Spring Security's authenticated identity, **not** from client-supplied project ownership data.
- `ProjectCreationService` finds the user, saves the `Project`, and saves their `ProjectMembership` with `OWNER` role in a single `@Transactional` service operation.
- Successful creation returns HTTP 201 with project `id`, `name`, and `description`.
- Rollback on unexpected runtime failures is provided by Spring transaction management, but no dedicated injected-failure rollback test has been written; that test was deliberately deferred.

### Automated tests — last verified 14 passing

- `IssuetrackBackendApplicationTests`: 1 startup/context test.
- `ProjectMembershipRepositoryTest`: 1 relational persistence test.
- `RegistrationIntegrationTest`: 4 tests for successful creation and hashing, invalid inputs, duplicate email, and oversized password.
- `LoginIntegrationTest`: 4 tests for successful login, failed password, missing CSRF, and unauthenticated protected-route access. The successful-login test additionally verifies reuse of the authenticated session, `/api/auth/me`, logout, and session invalidation.
- `ProjectCreationIntegrationTest`: 4 tests covering successful creation and actual database OWNER relationship, unauthenticated access rejected (401), CSRF protection (403), and invalid name validation (400).

Tests run against `issuetrack_test`, not the regular development database. The **full 14-test suite passed `.\mvnw.cmd clean verify` on December 18, 2026**; the backend JAR also built successfully. No project creation changes have yet been committed at this checkpoint.

## Milestone 1 — first end-to-end user workflow

| Step | Status |
|---|---|
| Initialize repository, Spring Boot, Maven | Complete |
| Configure Docker PostgreSQL and Flyway | Complete |
| User, project, and membership persistence models | Complete |
| Registration and database-backed authentication | Complete (backend) |
| Project entity and repository | Complete |
| Authenticated project creation endpoint | Complete (backend; pending commit) |
| Automatically assign project creator `OWNER` membership | Complete (backend; pending commit) |
| Project creation integration tests | Complete (4 passing) |
| Minimal React interface for registration/login/project creation | Not started |

## Next implementation task: commit project creation, then build minimal React frontend

1. Review the pending project creation changes and update this status file to match the code.
2. Stage backend and documentation changes; run `git diff --cached --check` and inspect the staged file list for credentials or other unwanted files. Commit the milestone, then verify `git status` is clean and update the commit reference in this file at the next documentation checkpoint.
3. Start the **minimal React + TypeScript interface** for registration, login, current-user display, and project creation. Keep the UI small and functional; do not build an elaborate design system yet.
4. Carefully handle same-origin development routing (e.g. frontend dev proxy) and Spring Security session cookies/CSRF tokens; the login API currently expects **form-encoded** credentials, while project creation expects JSON.
5. Exercise the full browser workflow: register → obtain CSRF → log in → create project → automatically become OWNER. Add appropriate frontend or integration tests as the interface takes shape.

**Later roadmap:** project membership permissions and management; issue creation/editing/status/priority/assignee; issue viewing/filtering; comments; coherent React interface; focused testing, containerization/deployment, README/documentation. Avoid adding advanced workflow engines, notifications, integrations, or other Jira-scale features prematurely.

## Working style and decisions

- Learn through implementation, with focused explanations of why an architectural choice matters.
- Prefer short, sequential tasks and verify each change before moving on.
- Test **meaningful workflows** via integration tests; don't add a separate test for every trivial class or configuration bean.
- Maintain clean commits after working, tested features.
- Keep database, web, security, and business authorization responsibilities separate: Spring Security identifies the logged-in user; IssueTrack's membership rules determine project-level permissions.

## Handoff instruction for future chats

Read this file **and inspect relevant current source files** before planning changes. Ask for the latest file or code when repository access is unavailable; don't assume this snapshot is automatically synchronized with subsequent work.
