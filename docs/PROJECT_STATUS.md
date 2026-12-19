# IssueTrack — Project Status and Handoff

**Last updated:** December 18, 2026  
**Branch:** `main`  
**Latest verified commit:** `8aea408` — `Implement session-based authentication and integration tests`  
**Working tree at checkpoint:** clean  
**Last full build:** `./mvnw.cmd clean verify` — 10 tests passed, 0 failures/errors; Spring Boot JAR built successfully.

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

### Automated tests — last verified 10 passing

- `IssuetrackBackendApplicationTests`: 1 startup/context test.
- `ProjectMembershipRepositoryTest`: 1 relational persistence test.
- `RegistrationIntegrationTest`: 4 tests for successful creation and hashing, invalid inputs, duplicate email, and oversized password.
- `LoginIntegrationTest`: 4 tests for successful login, failed password, missing CSRF, and unauthenticated protected-route access. The successful-login test additionally verifies reuse of the authenticated session, `/api/auth/me`, logout, and session invalidation.

Tests run against `issuetrack_test`, not the regular development database. The existing tests passed `clean verify` before commit `8aea408`.

## Milestone 1 — first end-to-end user workflow

| Step | Status |
|---|---|
| Initialize repository, Spring Boot, Maven | Complete |
| Configure Docker PostgreSQL and Flyway | Complete |
| User, project, and membership persistence models | Complete |
| Registration and database-backed authentication | Complete (backend) |
| Project entity and repository | Complete |
| Authenticated project creation endpoint | **Next** |
| Automatically assign project creator `OWNER` membership | **Next** |
| Project creation integration tests | Not started |
| Minimal React interface for registration/login/project creation | Not started |

## Next implementation task: authenticated project creation

Implement `POST /api/projects` in small, tested increments:

1. Review the existing `Project`, `ProjectMembership`, repositories, and constraints before modifying them.
2. Add a service (e.g. `ProjectCreationService`) that identifies the authenticated user, creates a `Project`, and creates their `OWNER` membership **in one `@Transactional` operation**. Avoid trusting a user ID supplied in request JSON for ownership.
3. Add a request DTO with sensible validation (e.g. project name and description), response DTO, and authenticated controller endpoint.
4. Add integration tests against `issuetrack_test`: authenticated success + owner linkage; unauthenticated rejection; invalid input; rollback/constraints if relevant.
5. Run the **entire** Maven test suite, check `git status` / staged diff / secret exclusions, and commit this coherent milestone.

**Later roadmap:** project membership permissions and management; issue creation/editing/status/priority/assignee; issue viewing/filtering; comments; coherent React interface; focused testing, containerization/deployment, README/documentation. Avoid adding advanced workflow engines, notifications, integrations, or other Jira-scale features prematurely.

## Working style and decisions

- Learn through implementation, with focused explanations of why an architectural choice matters.
- Prefer short, sequential tasks and verify each change before moving on.
- Test **meaningful workflows** via integration tests; don't add a separate test for every trivial class or configuration bean.
- Maintain clean commits after working, tested features.
- Keep database, web, security, and business authorization responsibilities separate: Spring Security identifies the logged-in user; IssueTrack's membership rules determine project-level permissions.

## Handoff instruction for future chats

Read this file **and inspect relevant current source files** before planning changes. Ask for the latest file or code when repository access is unavailable; don't assume this snapshot is automatically synchronized with subsequent work.
