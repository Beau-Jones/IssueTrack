# IssueTrack — Project Status and Handoff

- **Last updated:** December 18, 2026
- **Branch:** `main`
- **Latest confirmed commit:** `c9dca63` — `Implement initial React frontend and project creation workflow`
- **Current milestone:** **Milestone 2 — project listing and navigation** implemented and manually verified; changes are **not yet confirmed committed**.
- **Last verified full backend build:** `.\mvnw.cmd clean verify` — **14 tests passed** and JAR built (before Milestone 2). **Latest backend test run:** `.\mvnw.cmd test` — **17 tests passed**, 0 failures/errors, December 18, 2026.
- **Last verified frontend checks:** `npm run build` and `npm run lint` both succeeded.

> This is a maintained handoff note, not a substitute for the code. When implementation and this file disagree, inspect the repository and update this file.

## Purpose and scope

IssueTrack is a **lightweight collaborative issue tracker**, inspired primarily by Jira's structured issue tracking and informed by Asana's approachable project navigation, task lists, and eventual board view. It should support a variety of projects without becoming a wholesale clone of either product. The goal is a **small, complete, well-engineered software engineering portfolio application**. Prioritize working end-to-end features, clear separation of concerns, relational modeling, authorization, meaningful tests, and deliberate design decisions. Avoid unnecessary infrastructure and feature sprawl.

**Design decisions:** Develop **vertical slices** end to end across repository, service, controller, API/client, frontend components, and tests. Use the term **issue** for work items. Start with straightforward statuses, priorities, and assignments; include both list and board views later. Defer visual theme and polish until core workflows function.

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

### Backend automated tests — last verified 17 passing

- `IssuetrackBackendApplicationTests`: 1 startup/context test.
- `ProjectMembershipRepositoryTest`: 1 relational persistence test.
- `RegistrationIntegrationTest`: 4 tests for successful creation and hashing, invalid input, duplicate email, oversized password.
- `LoginIntegrationTest`: 4 tests covering successful login (including session reuse, `/api/auth/me`, and logout/session invalidation), incorrect password, missing CSRF, unauthenticated access.
- `ProjectCreationIntegrationTest`: 4 tests for project creation with actual OWNER relationship, unauthenticated rejection (401), CSRF rejection (403), invalid name (400).
- `ProjectListingIntegrationTest`: 3 tests confirming a user sees only their projects (not another user's), a user without projects receives `[]`, and unauthenticated listing returns 401. Tests use unique user emails.

The original 14-test suite passed `clean verify` on December 18, 2026; the backend JAR also built successfully. The expanded **17-test suite passed `mvnw.cmd test`** on December 18, 2026. A new full `clean verify` after Milestone 2 has **not yet been confirmed**.

## Implemented frontend — initial workflow committed (`c9dca63`); Milestone 2 changes pending commit

- `issuetrack-frontend` was scaffolded with React, TypeScript, Vite, npm, and ESLint; final theme/design intentionally deferred.
- `vite.config.ts` proxies `/api` to Spring Boot; no additional CORS setup needed for this local arrangement.
- `src/api/auth.ts` provides typed functions for registration, CSRF-token retrieval, form-encoded login, current-user lookup, and logout; browser manages same-origin session cookies.
- `src/components/RegisterForm.tsx` collects validated registration inputs, sends requests, and displays loading/error/success states.
- `src/components/LoginForm.tsx` sends login credentials and queries `/api/auth/me` to confirm the authenticated session.
- `src/App.tsx` maintains basic UI authentication state; queries `/api/auth/me` on load to restore an existing session, displays user email, and supports logout.
- `src/api/projects.ts` sends an authenticated project-creation POST using a CSRF token and retrieves the current user's projects with `GET /api/projects` (no CSRF token needed for GET).
- `src/components/CreateProjectForm.tsx` collects name/description, submits the request, displays the created project's ID/name/description, and invokes a parent callback on success.
- `src/components/ProjectList.tsx` retrieves the authenticated user's projects; supports loading/error/empty states; lists project names and allows selection of an in-page project detail view with back navigation.
- `src/App.tsx` coordinates refreshing `ProjectList` by incrementing `projectListRefreshKey` when the create-project callback fires.
- Manual browser checks passed: registration; login; refresh while authenticated; logout; refresh after logout; login again; project creation. **Milestone 2 browser checks also passed:** existing projects load, selection displays details, back navigation works, newly created projects appear without browser refresh, and project list persists after browser refresh. A previously running backend initially lacked the new route and needed to be restarted.
- Development PostgreSQL query verified **project ID 4**, `Website Redesign`, has OWNER membership for `test@test.com`. This is a disposable development account/project, not test-database fixture data.
- `npm run build` completed (TypeScript + Vite); `npm run lint` exited without errors.

**Current limitations:** project listing persists across reloads, but project selection/details are **in-memory only** (no URL routes, project-detail GET by ID, or deep linking). The UI deliberately retains basic starter styling. API error handling is minimal and does not yet display field-specific errors consistently. There are no frontend automated tests yet. Full OWNER/MEMBER authorization for future project/issue modifications remains to be designed and enforced.

## Milestone 1 — first end-to-end workflow

| Step | Status |
|---|---|
| Initialize repository, Spring Boot, Maven | Complete |
| Docker PostgreSQL and Flyway migrations | Complete |
| User/project/membership persistence | Complete |
| Registration and database-backed session authentication | Complete |
| Authenticated project creation API | Complete |
| Automatic project creator OWNER membership | Complete |
| Backend integration tests | Complete for Milestone 1 (14 passing); expanded to 17 for Milestone 2 |
| Minimal React registration/login/project creation interface | **Complete, verified, and committed** (`c9dca63`) |

## Milestone 2 — Project listing and navigation (implemented, pending commit)

- `ProjectMembershipRepository.findProjectsForUser(@Param("email") String email)` executes JPQL over memberships, returning associated projects ordered by descending project ID; does not alter existing save functionality.
- `ProjectQueryService` provides read-only retrieval of projects for a user.
- `ProjectSummaryResponse` maps project ID, name, and description to a response DTO.
- `ProjectController` now handles authenticated `GET /api/projects` alongside existing `POST /api/projects`; it derives user identity from Spring Security authentication, never caller-supplied email.
- Membership filtering is performed in the database query. `GET /api/projects` returns only projects the authenticated user belongs to, or an empty JSON array if none; unauthenticated access returns HTTP 401.
- New `ProjectListingIntegrationTest`: three tests for user isolation, empty-list behavior, and unauthenticated rejection.
- React `getProjects()` API helper, `ProjectList` list/detail/back UI, and `App` refresh-key callback connect listing to project creation. Local navigation state does not yet change the browser URL.
- Manual browser workflow verified; frontend `npm run build` and `npm run lint` both passed on December 18, 2026.
- The updated backend test suite ran **17 tests, 0 failures/errors** (`.\mvnw.cmd test`).

## Next implementation tasks

1. **Commit Milestone 2:** replace local `docs/PROJECT_STATUS.md` with this updated note, run backend `clean verify` if desired for a full post-change build, inspect `git status` and staged changes, then commit project-listing backend/frontend/tests and docs. Update the new commit hash during the next major status update.
2. **Design the Issue model and first vertical slice:** define fields and relationships (issue belongs to project; created by a user; initially title/description/status), add Flyway migration, backend create/list endpoints, secure project-membership checks, integration tests, and a basic project-specific React interface.
3. **Expand issue editing and workflow:** status, priority, editing; list view first, Kanban board later; filtering/sorting as needed.
4. **Extend collaboration:** OWNER/MEMBER roles and operations, membership management, assignee restricted to project members, comments.
5. **Polish and deployment:** UI design, focused frontend tests, better error/validation UX, CI/build automation, deployable configuration, portfolio README.

Avoid advanced workflow engines, notifications, complex automation, sprints and integrations prematurely. Access checks for issue endpoints must be implemented alongside those endpoints—not deferred until membership management UI exists.

## Working style and decisions

- Learn by doing, with focused explanations of architectural choices; proceed in small verified steps.
- Complete each new feature end to end (DB → API → security/tests → React → manual verification) rather than accumulating large backend-only batches.
- Keep controller, service, repository, and frontend API/component responsibilities separate.
- Let Spring Security identify authenticated users; use IssueTrack project membership logic for project-level authorization.
- Prefer meaningful integration tests over testing every trivial class/configuration method.
- Keep commits clean after working features; update this file at **major milestones** rather than every small change.
- Preserve working functionality before investing in final aesthetics.

## Handoff instruction for future chats

Read this file **and inspect relevant current source files** before planning changes. If the repository is unavailable to ChatGPT, ask for current code or files as needed rather than assuming this status document is automatically synchronized with subsequent work.
