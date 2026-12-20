# IssueTrack — Project Status and Handoff

- **Last updated:** December 19, 2026
- **Branch:** `main`
- **Latest confirmed milestone commit:** Milestone 2 — project listing/navigation **committed by the user** (commit hash not supplied here). Earlier known commit: `c9dca63` — `Implement initial React frontend and project creation workflow`.
- **Current milestone:** **Milestone 2.5 — URL-based project navigation and individually authorized project details** implemented and manually verified; **not yet confirmed committed**.
- **Last verified full backend build:** `.\mvnw.cmd clean verify` — user reports passing as part of final verification, with **21 tests**, 0 failures/errors. The explicit 21-test `mvnw.cmd test` result was shown December 19, 2026.
- **Last verified frontend checks:** `npm run build` and `npm run lint` — user reports both passing after final changes.

> This is a maintained handoff note, not a substitute for the code. When implementation and this file disagree, inspect the repository and update this file.

## Purpose and scope

IssueTrack is a **lightweight collaborative issue tracker**, inspired primarily by Jira's structured issue tracking and informed by Asana's approachable project navigation, task lists, and eventual board view. It should support a variety of projects without becoming a wholesale clone of either product. The goal is a **small, complete, well-engineered software engineering portfolio application**. Prioritize working end-to-end features, clear separation of concerns, relational modeling, authorization, meaningful tests, and deliberate design decisions. Avoid unnecessary infrastructure and feature sprawl.

**Design decisions:** Develop **vertical slices** end to end across repository, service, controller, API/client, frontend components, and tests. Use the term **issue** for work items. Start with straightforward statuses, priorities, and assignments; include both list and board views later. Defer visual theme and polish until core workflows function.

## Stack and environment

- **Backend:** Java (Maven target 21), Spring Boot **4.1.2**, Spring MVC, Spring Security, Spring Data JPA, Hibernate, Maven wrapper.
- **Database:** PostgreSQL **17** running in Docker Compose, Flyway versioned migrations.
- **Frontend:** React + TypeScript + Vite **8.4.4**, ESLint, npm; **React Router** (`react-router`, Declarative Mode with `BrowserRouter`). Vite project scaffolded with `react-ts`; Vite DevTools was declined.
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

### Backend automated tests — last verified 21 passing

- `IssuetrackBackendApplicationTests`: 1 startup/context test.
- `ProjectMembershipRepositoryTest`: 1 relational persistence test.
- `RegistrationIntegrationTest`: 4 tests for successful creation and hashing, invalid input, duplicate email, oversized password.
- `LoginIntegrationTest`: 4 tests covering successful login (including session reuse, `/api/auth/me`, and logout/session invalidation), incorrect password, missing CSRF, unauthenticated access.
- `ProjectCreationIntegrationTest`: 4 tests for project creation with actual OWNER relationship, unauthenticated rejection (401), CSRF rejection (403), invalid name (400).
- `ProjectListingIntegrationTest`: **7 tests total**. Three listing tests confirm a user only sees their projects, a user without projects receives `[]`, and unauthenticated listing returns 401. Four individual project tests confirm a member can retrieve details, a nonmember gets 404, a nonexistent project gets 404, and an unauthenticated request gets 401. Tests use unique user emails.

The original 14-test suite passed `clean verify` on December 18, 2026; the 17-test suite passed `test` on December 18; the expanded **21-test suite passed `mvnw.cmd test` on December 19, 2026**. User subsequently reported all Milestone 2.5 final checks, including backend `clean verify`, passed.

## Implemented frontend — initial workflow and Milestone 2 committed; Milestone 2.5 pending commit

- `issuetrack-frontend` scaffolded with React, TypeScript, Vite, npm, and ESLint; final theme/design intentionally deferred.
- `vite.config.ts` proxies `/api` to Spring Boot at `localhost:8080`, avoiding cross-origin requests for development session cookies. If Vite logs `ECONNREFUSED` / HTTP 502, **check/restart Spring Boot**, not necessarily frontend code. Empty proxy error bodies can cause `response.json()` parsing errors in current `auth.ts`.
- `src/api/auth.ts`: typed registration, CSRF-token retrieval, form-encoded login, current-user lookup, and logout. Browser manages same-origin cookies.
- `src/components/RegisterForm.tsx` and `LoginForm.tsx`: account creation and login with loading/error states. `src/App.tsx` restores sessions with `GET /api/auth/me` and manages logout.
- `src/api/projects.ts`: `createProject()` (authenticated POST + CSRF), `getProjects()` (membership-filtered list GET), and **`getProject(id)`** (`GET /api/projects/{id}`; 404 reported as not found/access denied).
- `src/components/CreateProjectForm.tsx`: project creation form, success confirmation, and parent callback; `src/App.tsx` increments `projectListRefreshKey` to trigger list re-fetch after project creation.
- **React Router**: `src/main.tsx` wraps `App` in `BrowserRouter`; `src/App.tsx` selects routes with `Routes`, `Route`, and `Navigate`. Authenticated `/` redirects to `/projects`; `/projects` shows the list and creation form; `/projects/:id` shows dedicated project details. Unauthenticated users are redirected to `/` to see login/registration. Other unmatched routes currently redirect to `/projects` for authenticated users.
- **`src/components/ProjectList.tsx`** retrieves and displays projects with `Link` elements pointing to `/projects/${project.id}`. No longer stores `selectedProject` or renders project details inline. A React lint `react-hooks/set-state-in-effect` warning was resolved by removing synchronous loading/error setters from the effect; request completion still updates state safely.
- **`src/components/ProjectDetails.tsx`** uses `useParams()` to get the URL's `id` and `getProject(id)` to fetch authorized details. Displays loading, not-found/error, project name, ID and description, and a `Link` back to `/projects`. Handles stale requests via an effect cleanup flag and retains the ID with each result to prevent showing a previous project's data.
- Successfully tested in browser: registration, login, session restoration, logout; creation and automatic project-list refresh; navigation `/projects` ⇄ `/projects/4`; direct opening/refresh of `/projects/4`; browser Back/Forward; missing project ID gives a not-found message; logout/login still work.
- Development PostgreSQL query verified project ID 4 `Website Redesign` belongs to `test@test.com` as OWNER. These are example dev records, not test fixtures.
- `npm run build` and `npm run lint` passed after implementing routes and project details.

**Current limitations:** no issue model/CRUD or issue-specific routes yet; minimal starter styling; no separate login/register routes; basic API errors (including JSON parsing on empty non-JSON responses); no frontend automated tests; member management UI not yet present. Full OWNER/MEMBER authorization for future project/issue modifications must be enforced when those endpoints are added. BrowserRouter deep-link deployment requires a server fallback to the frontend entry point (in addition to `/api` reverse-proxy routing).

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

## Milestone 2 — Project listing and navigation (committed)

- `ProjectMembershipRepository.findProjectsForUser(email)` returns memberships' projects ordered by descending project ID.
- `ProjectQueryService.getProjectsForUser(email)` and `ProjectController GET /api/projects` expose only the current authenticated user's projects, mapped to `ProjectSummaryResponse` DTOs.
- `ProjectListingIntegrationTest`: three tests for authorization isolation, empty lists and unauthenticated access.
- React `ProjectList` fetches projects; `App` triggers re-fetch through `refreshKey` when `CreateProjectForm` reports success.
- Manual browser checks and frontend build/lint passed, 17 backend tests. **User confirmed milestone committed** (hash unknown).

## Milestone 2.5 — URL-based navigation and individual project details (implemented, pending commit)

- Installed `react-router` and added `BrowserRouter` around `App` in `src/main.tsx`.
- `App.tsx` routes authenticated users to `/projects`, and renders project-specific pages for `/projects/:id`; existing sessions, creation, list re-fetch and logout behavior preserved.
- `ProjectList.tsx` switched from in-memory `selectedProject` navigation to React Router links targeting `/projects/:id`, allowing bookmarkable URLs and browser history. `CreateProjectForm` remains on `/projects` and still displays its own creation confirmation.
- Added `ProjectMembershipRepository.findProjectForUser(projectId, email)` with an `Optional<Project>` JPQL query requiring matching project ID **and** user membership.
- Added `ProjectQueryService.getProjectForUser(projectId, email)` with read-only transaction, and `ProjectController GET /api/projects/{id}`. Controller returns `ProjectSummaryResponse` or HTTP **404** for both nonexistent and inaccessible projects; unauthenticated users get **401**.
- Added four MockMvc tests for authorized details, nonmember denial, nonexistent ID, unauthenticated request: **21 backend tests total**, all passing.
- Added `getProject(id)` frontend API function and `ProjectDetails.tsx`, which uses the route ID to fetch and render the project independently of the list. Opening or refreshing a deep URL works; Back and browser history work; inaccessible/missing IDs show an error.
- Frontend `npm run build`, `npm run lint` and manual browser checks passed on December 19. User confirmed final backend verification passed as well.
- A login failure during testing was traced to a stopped backend (`Vite proxy ECONNREFUSED`, HTTP 502), not the new router. Restarting Spring Boot restored connectivity.

## Next implementation tasks

1. **Commit Milestone 2.5:** Save this status document to `docs/PROJECT_STATUS.md`, check `git status`/staged diff, exclude secrets and generated artifacts, and commit frontend routing and API changes, backend repository/service/controller/test changes, and docs. Record the new commit hash at the next checkpoint.
2. **Milestone 3 — Design the initial Issue model:** decide narrowly scoped fields (project, title, optional description, status; creator, priority/assignee if justified), relationships and constraints; write **V4** Flyway migration and entities/repositories. Keep the first slice small.
3. **Complete the first issue vertical slice:** membership-authorized create/list (and then details/edit) endpoints, tests for isolation and validation, React UI on `/projects/:id`. Introduce issue-specific URL routes when appropriate, e.g. `/projects/:id/issues/:issueId`.
4. **Expand issue workflow and collaboration incrementally:** status/priority transitions, assignments restricted to project members, comments, member-management permissions, list and board views.
5. **Polish and deploy:** UI design, focused frontend tests, better error and validation UX, CI, deployment configuration, portfolio README. Configure hosting for SPA deep links.

Avoid configurable workflow engines, notifications, complex automations, sprints, and integrations prematurely. Implement project-membership checks alongside issue endpoints, not as a later security retrofit.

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
