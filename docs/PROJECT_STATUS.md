# IssueTrack — Project Status and Handoff

- **Last updated:** December 19, 2026
- **Branch:** `main`
- **Latest confirmed commit:** `d916179` — `Implement URL-based project navigation and authorized project details` (Milestone 2.5). Previous: `fd2288f` (Milestone 2), `c9dca63` (initial frontend).
- **Current milestone:** **Milestone 3 — Issue Creation and Retrieval** implemented end-to-end and manually verified; **not yet committed**. Includes Flyway V4, issue entity/enums, authenticated membership-authorized create/list endpoints, backend integration tests, and React issue form/list on project pages.
- **Latest backend tests:** `.\mvnw.cmd test` — **31 tests passed**, 0 failures/errors (December 19, 2026). The last reported full `.\mvnw.cmd clean verify` completed for Milestone 2.5 (21 tests). **Run `clean verify` again before committing Milestone 3.**
- **Frontend status:** issue API module and components previously passed build/lint checks during development; **all six final browser workflow checks passed** (December 19, 2026). **Rerun `npm run build` and `npm run lint` after the final ProjectDetails integration before committing.**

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

`issuetrack-backend/src/test/resources/application.properties` targets `jdbc:postgresql://localhost:5432/issuetrack_test`. Confirm this destination in Flyway/Hibernate startup output after changes to test configuration. Integration tests use unique user emails to avoid collisions; confirm test-data cleanup/rollback behavior from the test source before assuming records are removed between runs. **Frontend automated tests have not been added yet**; the current frontend workflow was tested manually in the browser, plus build/lint checks.

## Database and existing domain model

Flyway migrations:

1. `V1__create_users_table.sql`: users with email, display name, password hash, timestamp.
2. `V2__create_projects_table.sql`: projects with name, description, timestamps, optional archival timestamp.
3. `V3__create_project_memberships_table.sql`: membership links users and projects with `OWNER` / `MEMBER` role; uniqueness constraints, including one OWNER per project.
4. `V4__create_issues_table.sql`: issue ID, project FK, title (<=200), optional description, status (`TODO`, `IN_PROGRESS`, `DONE`), priority (`LOW`, `MEDIUM`, `HIGH`), creator FK, creation timestamp. Database checks prevent blank titles / invalid status / priority; index on project_id. Flyway reported schema version 4 on December 19, 2026.

Java entities and Spring Data repositories exist for `User`, `Project`, `ProjectMembership`, and `Issue`. `UserRepository` exposes `existsByEmail(String)` and `findByEmail(String)`. Issue has `@ManyToOne` relationships to `Project` and creator `User`; status and priority are string-mapped Java enums. `IssueRepository.findByProject_IdOrderByIdDesc(projectId)` is a derived query.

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

### Issue creation and retrieval — implemented, pending commit

- `POST /api/projects/{projectId}/issues`: authenticated and CSRF-protected; request requires a nonblank title (up to 200 characters) and optional description (up to 2,000 characters). `IssueCreationService` uses `ProjectQueryService.getProjectForUser(projectId, email)` to enforce membership **before** saving. Creator identity comes from Spring Security, not client input. Default status is `TODO`, priority `MEDIUM`. Returns HTTP 201 and an `IssueResponse` DTO; returns 404 for nonexistent or inaccessible projects.
- `GET /api/projects/{projectId}/issues`: authenticated; `IssueQueryService` verifies membership and returns newest-ID-first issue DTOs for that project. Inaccessible/nonexistent project gets HTTP 404.
- `IssueResponse` includes id, projectId, title, description, status, priority, createdBy email, and createdAt. Read mapping is done inside a read-only transaction to support LAZY relationships.
- Controllers/services/repositories follow existing separation of concerns; no issue editing, assignment, comments or issue-detail URLs yet.

### Backend automated tests — last verified 31 passing

- `IssuetrackBackendApplicationTests`: 1 startup/context test.
- `ProjectMembershipRepositoryTest`: 1 relational persistence test.
- `RegistrationIntegrationTest`: 4 tests for successful creation and hashing, invalid input, duplicate email, oversized password.
- `LoginIntegrationTest`: 4 tests covering successful login (including session reuse, `/api/auth/me`, and logout/session invalidation), incorrect password, missing CSRF, unauthenticated access.
- `ProjectCreationIntegrationTest`: 4 tests for project creation with actual OWNER relationship, unauthenticated rejection (401), CSRF rejection (403), invalid name (400).
- `ProjectListingIntegrationTest`: **7 tests total**. Three listing tests confirm a user only sees their projects, a user without projects receives `[]`, and unauthenticated listing returns 401. Four individual project tests confirm a member can retrieve details, a nonmember gets 404, a nonexistent project gets 404, and an unauthenticated request gets 401. Tests use unique user emails.
- `IssueCreationIntegrationTest`: **5 tests** for successful HTTP 201 plus actual issue persistence/defaults, nonmember denial without saving, blank title rejection, CSRF rejection, and unauthenticated denial.
- `IssueRetrievalIntegrationTest`: **5 tests** for retrieving only project-specific issues (newest first), empty project list, nonmember denial, nonexistent project 404, and unauthenticated denial.

The original 14-test suite passed `clean verify` December 18; the 17-test suite passed `test` December 18; the 21-test suite passed `test` and reported final `clean verify` December 19 for Milestone 2.5. The **31-test suite passed `mvnw.cmd test` on December 19, 2026** for Milestone 3. The new issue integration tests use unique user emails.

## Implemented frontend — through Milestone 3 (Milestone 3 pending commit)

- `issuetrack-frontend` scaffolded with React, TypeScript, Vite, npm, and ESLint; final theme/design intentionally deferred.
- `vite.config.ts` proxies `/api` to Spring Boot at `localhost:8080`, avoiding cross-origin requests for development session cookies. If Vite logs `ECONNREFUSED` / HTTP 502, **check/restart Spring Boot**, not necessarily frontend code. Empty proxy error bodies can cause `response.json()` parsing errors in current `auth.ts`.
- `src/api/auth.ts`: typed registration, CSRF-token retrieval, form-encoded login, current-user lookup, and logout. Browser manages same-origin cookies.
- `src/components/RegisterForm.tsx` and `LoginForm.tsx`: account creation and login with loading/error states. `src/App.tsx` restores sessions with `GET /api/auth/me` and manages logout.
- `src/api/projects.ts`: `createProject()` (authenticated POST + CSRF), `getProjects()` (membership-filtered list GET), and **`getProject(id)`** (`GET /api/projects/{id}`; 404 reported as not found/access denied).
- `src/components/CreateProjectForm.tsx`: project creation form, success confirmation, and parent callback; `src/App.tsx` increments `projectListRefreshKey` to trigger list re-fetch after project creation.
- **React Router**: `src/main.tsx` wraps `App` in `BrowserRouter`; `src/App.tsx` selects routes with `Routes`, `Route`, and `Navigate`. Authenticated `/` redirects to `/projects`; `/projects` shows the list and creation form; `/projects/:id` shows dedicated project details. Unauthenticated users are redirected to `/` to see login/registration. Other unmatched routes currently redirect to `/projects` for authenticated users.
- **`src/components/ProjectList.tsx`** retrieves and displays projects with `Link` elements pointing to `/projects/${project.id}`. No longer stores `selectedProject` or renders project details inline. A React lint `react-hooks/set-state-in-effect` warning was resolved by removing synchronous loading/error setters from the effect; request completion still updates state safely.
- **`src/components/ProjectDetails.tsx`** uses `useParams()` to get the URL's `id` and `getProject(id)` to fetch authorized details. Displays loading, not-found/error, project name, ID and description, and a `Link` back to `/projects`. Handles stale requests via an effect cleanup flag and retains the ID with each result to prevent showing a previous project's data. **Milestone 3:** additionally renders `IssueList` and `CreateIssueForm` after the project loads and manages `issueListRefreshKey`, allowing issue list re-fetch after creation.
- `src/api/issues.ts`: typed `Issue` and `CreateIssueRequest` interfaces, `getIssues(projectId)` GET, `createIssue(projectId, request)` POST with session CSRF token.
- `src/components/IssueList.tsx`: loads the selected project's issues, shows loading/empty/error states, lists issue title, description, status, priority and creator. Refetches when project ID or refresh key changes; guards against stale data.
- `src/components/CreateIssueForm.tsx`: creates issues with title and optional description; handles loading/errors, displays a brief success message, and calls `onIssueCreated()` so the parent triggers list refresh.
- Successfully tested in browser: registration, login, session restoration, logout; creation and automatic project-list refresh; navigation `/projects` ⇄ `/projects/4`; direct opening/refresh of `/projects/4`; browser Back/Forward; missing project ID gives a not-found message; logout/login still work. **Milestone 3 six checks passed:** project details displayed, initial empty issue state, new issue creation, immediate display with default TODO/MEDIUM, persistence after refresh, and project-specific issue separation.
- Development PostgreSQL query verified project ID 4 `Website Redesign` belongs to `test@test.com` as OWNER. These are example dev records, not test fixtures.
- `npm run build` and `npm run lint` passed after implementing routes and project details.

**Current limitations:** issues support **create and list only** (not update, detail, delete, assignment, comments, filtering or board view). No issue-detail URL yet; minimal starter styling; no separate login/register routes; basic API errors (including JSON parsing on empty non-JSON responses); no frontend automated tests; member management UI not yet present. Full OWNER/MEMBER authorization for future project/issue modifications must be enforced as those endpoints are added. BrowserRouter deep-link deployment requires a server fallback to the frontend entry point (in addition to `/api` reverse-proxy routing).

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
- Manual browser checks and frontend build/lint passed, 17 backend tests. **Committed as `fd2288f`**.

## Milestone 2.5 — URL-based navigation and individual project details (committed as `d916179`)

- Installed `react-router` and added `BrowserRouter` around `App` in `src/main.tsx`.
- `App.tsx` routes authenticated users to `/projects`, and renders project-specific pages for `/projects/:id`; existing sessions, creation, list re-fetch and logout behavior preserved.
- `ProjectList.tsx` switched from in-memory `selectedProject` navigation to React Router links targeting `/projects/:id`, allowing bookmarkable URLs and browser history. `CreateProjectForm` remains on `/projects` and still displays its own creation confirmation.
- Added `ProjectMembershipRepository.findProjectForUser(projectId, email)` with an `Optional<Project>` JPQL query requiring matching project ID **and** user membership.
- Added `ProjectQueryService.getProjectForUser(projectId, email)` with read-only transaction, and `ProjectController GET /api/projects/{id}`. Controller returns `ProjectSummaryResponse` or HTTP **404** for both nonexistent and inaccessible projects; unauthenticated users get **401**.
- Added four MockMvc tests for authorized details, nonmember denial, nonexistent ID, unauthenticated request: **21 backend tests total**, all passing.
- Added `getProject(id)` frontend API function and `ProjectDetails.tsx`, which uses the route ID to fetch and render the project independently of the list. Opening or refreshing a deep URL works; Back and browser history work; inaccessible/missing IDs show an error.
- Frontend `npm run build`, `npm run lint` and manual browser checks passed on December 19. User confirmed final backend verification passed as well.
- A login failure during testing was traced to a stopped backend (`Vite proxy ECONNREFUSED`, HTTP 502), not the new router. Restarting Spring Boot restored connectivity.

## Milestone 3 — Issue Creation and Retrieval (implemented and manually verified; pending final checks and commit)

- Designed and applied Flyway V4 issues table with relationships, constraints and project index.
- Added `IssueStatus` and `IssuePriority` enums, JPA `Issue` entity and `IssueRepository` with project-specific ordered query.
- Implemented `IssueCreationService` and `IssueQueryService`, each requiring an authorized project membership via existing `ProjectQueryService`.
- Added request/response DTOs and `IssueController`, exposing `POST` and `GET` on `/api/projects/{projectId}/issues`.
- Added ten focused new integration tests (five creation, five retrieval), bringing the total to **31 passing tests** with zero failures/errors, last confirmed December 19.
- Added typed `src/api/issues.ts`, `IssueList.tsx`, `CreateIssueForm.tsx`, and connected them through `ProjectDetails.tsx` using the established refresh-key/callback pattern.
- User confirmed **all six manual browser checks** December 19: project page loads, issue section displays, POST works, new issue immediately lists with TODO/MEDIUM defaults, refresh preserves issue, and issues remain isolated by project.
- **Before commit:** run frontend `npm run build` and `npm run lint` after final integration, run backend `.\mvnw.cmd clean verify`, update this doc as needed, and `git add`/inspect/commit. Last confirmed Git checkpoint is `d916179` (prior milestone); Milestone 3 commit hash not yet known.

## Next implementation tasks

1. **Finish and commit Milestone 3:** complete final frontend build/lint and backend `clean verify`, review staged changes and secrets, commit V4 migration, backend issue functionality/tests, frontend issue API/UI and this document.
2. **Plan Milestone 4 — Issue details/editing:** decide issue detail URL (`/projects/:projectId/issues/:issueId`), retrieval and membership enforcement, plus a focused way to update status and priority. Validate changes in API, database, and UI.
3. **Expand issue workflows and collaboration incrementally:** status/priority transitions, assignments restricted to project members, comments, project membership management, list and board views.
4. **Polish and deploy:** UI design, focused frontend tests, better error and validation UX, CI, deployment configuration, portfolio README. Configure hosting for SPA deep links.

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
