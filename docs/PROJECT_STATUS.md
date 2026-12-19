# IssueTrack — Project Status and Handoff

- **Last updated:** December 18, 2026
- **Branch:** `main`
- **Latest confirmed commit:** `357aafb` — `Implement authenticated project creation and ownership`
- **Current milestone:** initial React frontend workflow is functional and verified locally; frontend changes and this documentation update are **not yet confirmed committed**.
- **Last verified backend build:** `./mvnw.cmd clean verify` — **14 tests passed**, 0 failures/errors; Spring Boot JAR built successfully.
- **Last verified frontend checks:** `npm run build` and `npm run lint` both succeeded.

> This is a maintained handoff note, not a substitute for the code. When implementation and this file disagree, inspect the repository and update this file.

## Purpose and scope

IssueTrack is a general-purpose, Jira-like issue tracker built as a **software engineering portfolio project**. The goal is a **small, complete, well-engineered application** rather than a broad imitation of Jira. Prioritize working end-to-end features, clear separation of concerns, relational modeling, authorization, meaningful tests, and deliberate design decisions. Avoid unnecessary infrastructure and feature sprawl.

**Design decision:** Get a functional frontend and core workflows working first; choose the application's visual theme and refine styling afterward.

## Stack and environment

- **Backend:** Java (Maven target 21), Spring Boot **4.1.2**, Spring MVC, Spring Security, Spring Data JPA, Hibernate, Maven wrapper.
- **Database:** PostgreSQL **17** running in Docker Compose, Flyway versioned migrations.
- **Frontend:** React + TypeScript + Vite **8.4.4**, ESLint, npm. Vite project scaffolded with `react-ts`; Vite DevTools was declined.
- **Local tooling:** Windows PowerShell, Node.js **26.15.1**, npm **11.21.3**, IntelliJ IDEA.
- **Repository root:** `D:\projects\IssueTrack`.
- **Backend directory:** `issuetrack-backend`; dev API `http://localhost:8080`.
- **Frontend directory:** `issuetrack-frontend`; Vite dev app `http://localhost:5173`.
- **Databases:** normal development DB `issuetrack`; separate automated test DB `issuetrack_test` on the same Postgres container.
- **Secrets:** repo-root `.env` is git-ignored and defines `ISSUETRACK_DB_PASSWORD`. Do **not** commit or paste real secrets into source files.

### PowerShell: load the backend's database password

From `D:\projects\IssueTrack\issuetrack-backend`:

```powershell
$entry = Get-Content ..\.env |
    Where-Object { $_ -match '^ISSUETRACK_DB_PASSWORD=' } |
    Select-Object -First 1
if (-not $entry) { throw 'ISSUETRACK_DB_PASSWORD not found in .env' }
$env:ISSUETRACK_DB_PASSWORD = $entry.Substring('ISSUETRACK_DB_PASSWORD='.Length)
```

Environment variables are per-process; new PowerShell terminals may require reloading the password.

### Starting and verifying the application

Use separate terminals for the services:

```powershell
# From repository root: ensure Docker Desktop is running
cd D:\projects\IssueTrack
docker compose up -d db

# From backend directory, after loading the password as shown above
cd D:\projects\IssueTrack\issuetrack-backend
.\mvnw.cmd spring-boot:run

# From another terminal
cd D:\projects\IssueTrack\issuetrack-frontend
npm run dev
```

Vite proxies `/api` to `http://localhost:8080` in `vite.config.ts`, so the browser makes same-origin relative requests. This is important for the session cookie and CSRF flow during development. `http://localhost:5173/api/auth/csrf` returned `headerName`, `parameterName`, and a token, confirming the proxy works.

### Tests and builds

```powershell
# Backend (password environment variable required)
cd D:\projects\IssueTrack\issuetrack-backend
.\mvnw.cmd clean verify

# Frontend
cd D:\projects\IssueTrack\issuetrack-frontend
npm run build
npm run lint
```

`issuetrack-backend/src/test/resources/application.properties` targets `jdbc:postgresql://localhost:5432/issuetrack_test`. Confirm this destination in Flyway/Hibernate startup output after changes to test configuration. Existing synchronous MockMvc integration tests use transactional rollback. **Frontend automated tests have not been added yet**; the current frontend workflow was tested manually in the browser, plus build/lint checks.

## Database and existing domain model

Flyway migrations:

1. `V1__create_users_table.sql`: users with email, display name, password hash, timestamp.
2. `V2__create_projects_table.sql`: projects with name, description, timestamps, optional archival timestamp.
3. `V3__create_project_memberships_table.sql`: membership links users and projects with `OWNER` / `MEMBER` role; uniqueness constraints, including one OWNER per project.

Java entities and Spring Data repositories exist for `User`, `Project`, and `ProjectMembership`. `UserRepository` exposes `existsByEmail(String)` and `findByEmail(String)`.

## Implemented backend features

### User registration — committed in `0e3a503`

- `POST /api/auth/register` is public and deliberately CSRF-exempt.
- Validates email, display name, password; normalizes email; rejects duplicate email with HTTP 409.
- Stores password using Spring Security `PasswordEncoder` (delegating encoder, bcrypt default), never plaintext.
- Checks bcrypt's 72-byte input restriction and returns a field-specific validation error.
- Returns HTTP 201 with user ID, email, display name (not password hash).
- Centralized validation/error responses via `ApiExceptionHandler`.

### Database-backed session authentication — committed in `8aea408`

- `DatabaseUserDetailsService` translates database users to Spring Security `UserDetails`, using email as username and general `USER` authority (separate from project-specific `OWNER`/`MEMBER`).
- `SecurityConfig` configures protected routes and Spring Security's form-login processing.
- `GET /api/auth/csrf` publicly provides a session-associated CSRF token.
- `POST /api/auth/login` accepts **form-encoded** `email` and `password` plus a CSRF token; success establishes a session and returns JSON HTTP 200; invalid credentials return HTTP 401.
- `GET /api/auth/me` requires authentication and returns the current user's email.
- `POST /api/auth/logout` requires a valid CSRF token, clears authentication, invalidates the session, and returns JSON HTTP 200.
- HTTP Basic was removed in favor of session-based authentication. Other endpoints require authentication by default.
- Intended frontend uses an HTTP-only session cookie; production HTTPS/cookie/cross-origin deployment settings remain future concerns.

### Authenticated project creation — committed in `357aafb`

- `POST /api/projects` requires an authenticated session and CSRF token.
- `CreateProjectRequest` validates a required name (maximum 150 characters) and optional description (maximum 2,000 characters).
- `ProjectController` obtains creator identity from Spring Security, **not** from a client-supplied owner field.
- `ProjectCreationService` saves a `Project` and a corresponding `ProjectMembership` with `OWNER` role in a single `@Transactional` operation.
- HTTP 201 returns project `id`, `name`, and `description`.
- Dedicated failure-injection rollback test was deferred; successful persistence and membership creation are integration-tested.

### Backend automated tests — last verified 14 passing

- `IssuetrackBackendApplicationTests`: 1 startup/context test.
- `ProjectMembershipRepositoryTest`: 1 relational persistence test.
- `RegistrationIntegrationTest`: 4 tests for successful creation and hashing, invalid input, duplicate email, oversized password.
- `LoginIntegrationTest`: 4 tests covering successful login (including session reuse, `/api/auth/me`, and logout/session invalidation), incorrect password, missing CSRF, unauthenticated access.
- `ProjectCreationIntegrationTest`: 4 tests for project creation with actual OWNER relationship, unauthenticated rejection (401), CSRF rejection (403), invalid name (400).

The full suite passed `clean verify` on December 18, 2026; the backend JAR also built successfully.

## Implemented frontend — initial browser workflow, pending commit

- `issuetrack-frontend` was scaffolded with React, TypeScript, Vite, npm, and ESLint; final theme/design intentionally deferred.
- `vite.config.ts` proxies `/api` to Spring Boot; no additional CORS setup needed for this local arrangement.
- `src/api/auth.ts` provides typed functions for registration, CSRF-token retrieval, form-encoded login, current-user lookup, and logout; browser manages same-origin session cookies.
- `src/components/RegisterForm.tsx` collects validated registration inputs, sends requests, and displays loading/error/success states.
- `src/components/LoginForm.tsx` sends login credentials and queries `/api/auth/me` to confirm the authenticated session.
- `src/App.tsx` maintains basic UI authentication state; queries `/api/auth/me` on load to restore an existing session, displays user email, and supports logout.
- `src/api/projects.ts` sends an authenticated project-creation POST using a CSRF token.
- `src/components/CreateProjectForm.tsx` collects name/description, submits the request, and displays the created project's ID, name, and description.
- Manual browser checks passed: registration; login; refresh while authenticated; logout; refresh after logout; login again; project creation.
- Development PostgreSQL query verified **project ID 4**, `Website Redesign`, has OWNER membership for `test@test.com`. This is a disposable development account/project, not test-database fixture data.
- `npm run build` completed (TypeScript + Vite); `npm run lint` exited without errors.

**Current limitations:** project confirmation lives only in React state; projects persist in PostgreSQL but disappear from the visible UI on page refresh because listing/retrieval endpoints are not implemented. The initial UI deliberately retains basic starter styling. API error handling is minimal and does not yet display field-specific errors consistently. There are no frontend automated tests yet.

## Milestone 1 — first end-to-end workflow

| Step | Status |
|---|---|
| Initialize repository, Spring Boot, Maven | Complete |
| Docker PostgreSQL and Flyway migrations | Complete |
| User/project/membership persistence | Complete |
| Registration and database-backed session authentication | Complete |
| Authenticated project creation API | Complete |
| Automatic project creator OWNER membership | Complete |
| Backend integration tests | Complete for current workflow (14 passing) |
| Minimal React registration/login/project creation interface | **Complete and manually verified; pending frontend commit** |

## Next implementation tasks

1. **Commit the frontend milestone:** review changes using `git status`, `git diff --stat`, and staged diff; ensure `node_modules`, `dist`, local secrets, and `.env` are not staged. Commit `issuetrack-frontend` and this updated `docs/PROJECT_STATUS.md`. Record the resulting commit in the next documentation update.
2. **Add project retrieval and listing:** authenticated users should be able to see their projects after refreshing. Enforce project membership when listing/retrieving and test authorization with more than one user.
3. **Continue membership and permission work:** distinguish project OWNER from MEMBER operations; use project-specific permission checks in the service layer.
4. **Build issue-tracking core:** issue create/read/update, status, priority, assignee, filters; add comments when the core is stable.
5. **Refine UI and deployment:** establish theme/design once functionality is working, add focused frontend testing, improve validation/error UX, containerization/deployment, portfolio README.

Avoid adding advanced workflow engines, notifications, integrations, or Jira-scale features prematurely.

## Working style and decisions

- Learn by doing, with focused explanations of architectural choices; proceed in small verified steps.
- Keep controller, service, repository, and frontend API/component responsibilities separate.
- Let Spring Security identify authenticated users; use IssueTrack project membership logic for project-level authorization.
- Prefer meaningful integration tests over testing every trivial class/configuration method.
- Keep commits clean after working features; update this file at **major milestones** rather than every small change.
- Preserve working functionality before investing in final aesthetics.

## Handoff instruction for future chats

Read this file **and inspect relevant current source files** before planning changes. If the repository is unavailable to ChatGPT, ask for current code or files as needed rather than assuming this status document is automatically synchronized with subsequent work.
