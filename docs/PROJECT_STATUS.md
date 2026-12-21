# IssueTrack — Project Status and Handoff

- **Last updated:** December 20, 2026
- **Branch:** `main`
- **Latest confirmed commit:** `0161ecc` — `Implement issue discussions` (Milestone 5); before that `d70c8af` (Milestone 4), `d001601` (Milestone 3), `d916179` (Milestone 2.5), `fd2288f` (Milestone 2), `c9dca63` (initial frontend).
- **Current milestone:** **Milestone 6 — Project Membership and Issue Assignments**: implemented, backend and browser verified, **pending final `clean verify`, frontend build/lint confirmation, docs replacement, and milestone commit**. No Milestone 6 commit hash has been reported yet.
- **Latest backend tests:** `.\mvnw.cmd test` — **77 tests passed**, 0 failures/errors (December 20, 2026, 20:33 PST). These include 53 previously passing tests, 14 membership endpoint tests (8 add-member + 6 member-list), and 10 assignment tests. Run `clean verify` for final closure.
- **Frontend status:** all **8 membership browser checks** and **9 assignment browser checks** passed December 20, 2026. Project sharing, member roster/owner-only add form, cross-account collaboration, assignee selection, persistence, reassignment and unassignment confirmed. Final frontend build/lint still needs explicit confirmation after the latest changes.

> This is a maintained handoff note, not a substitute for the code. When implementation and this file disagree, inspect the repository and update this file.

## Purpose and scope

IssueTrack is a **lightweight collaborative issue tracker**, inspired primarily by Jira's structured issue tracking and informed by Asana's approachable project navigation, task lists, and eventual board view. It should support a variety of projects without becoming a wholesale clone of either product. The goal is a **small, complete, well-engineered software engineering portfolio application**. Prioritize working end-to-end features, clear separation of concerns, relational modeling, authorization, meaningful tests, and deliberate design decisions. Avoid unnecessary infrastructure and feature sprawl.

**Design decisions:** Develop **vertical slices** end to end across repository, service, controller, API/client, frontend components, and tests. Use the term **issue** for work items. Start with straightforward statuses, priorities, and assignments; include both list and board views later. Defer visual theme and polish until core workflows function. **Each issue contains one continuous, chronological Slack-like discussion** with author, message body, and timestamp (Milestone 5). Nested reply threads and real-time chat are deferred. A first cohesive UI/wireframe pass is planned **as Milestone 7, after Milestone 6**, rather than prematurely styling each feature.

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

5. `V5__create_issue_messages_table.sql`: `issue_messages` with `id` identity PK, `issue_id` FK to issues, `author_id` FK to users, required text content (trimmed nonblank, maximum 2,000 characters), `created_at` timestamp, index on `(issue_id, created_at, id)`. The migration was included in the successful December 20 integration test run. No separate discussions table or parent message ID is needed for the one-conversation-per-issue design.

6. `V6__add_issue_assignee.sql`: adds a nullable `issues.assignee_id BIGINT REFERENCES users(id)` plus index `idx_issues_assignee_id`. Existing issues remain unassigned (`NULL`); service logic enforces that assignees are members of the same project. The migration was included in the successful December 20 test run.

Java entities and Spring Data repositories exist for `User`, `Project`, `ProjectMembership`, `Issue`, and `IssueMessage`. `UserRepository` exposes `existsByEmail(String)` and `findByEmail(String)`. Issue has `@ManyToOne` relationships to `Project`, creator `User`, and an optional assignee `User`; status and priority are string-mapped Java enums. `IssueRepository.findByProject_IdOrderByIdDesc(projectId)` and `findByIdAndProject_Id(issueId, projectId)` are derived queries. `Issue.updateDetails(title, description, status, priority)` changes issue details, while `Issue.assignTo(User)` sets or clears the assignee; ID, project, creator and creation timestamp are not changed by this method. No V5 migration was required for Milestone 4.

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

### Issue creation and retrieval — committed as `d001601`

- `POST /api/projects/{projectId}/issues`: authenticated and CSRF-protected; request requires a nonblank title (up to 200 characters) and optional description (up to 2,000 characters). `IssueCreationService` uses `ProjectQueryService.getProjectForUser(projectId, email)` to enforce membership **before** saving. Creator identity comes from Spring Security, not client input. Default status is `TODO`, priority `MEDIUM`. Returns HTTP 201 and an `IssueResponse` DTO; returns 404 for nonexistent or inaccessible projects.
- `GET /api/projects/{projectId}/issues`: authenticated; `IssueQueryService` verifies membership and returns newest-ID-first issue DTOs for that project. Inaccessible/nonexistent project gets HTTP 404.
- `IssueResponse` includes id, projectId, nullable `assigneeId` / `assigneeName`, title, description, status, priority, createdBy email, and createdAt. Read mapping is done inside a read-only transaction to support LAZY relationships.
- Controllers/services/repositories follow existing separation of concerns. Individual issue detail/edit operations were added in Milestone 4 (below). Discussion was subsequently implemented in Milestone 5, and assignment in Milestone 6; issue delete remains unimplemented.

### Individual issue retrieval and editing — committed as `d70c8af`

- `GET /api/projects/{projectId}/issues/{issueId}`: `IssueQueryService.getIssueForProject(projectId, issueId, email)` verifies project membership using `ProjectQueryService.getProjectForUser` before retrieving an issue with `IssueRepository.findByIdAndProject_Id`. Returns `IssueResponse`; 404 for inaccessible/nonexistent project or issue, 401 without a session. Prevents retrieving an issue through a different project's URL, even for members of both projects.
- `PATCH /api/projects/{projectId}/issues/{issueId}`: `IssueUpdateService.updateIssue(projectId, issueId, request, email)` verifies membership and issue/project association, trims/checks title, applies `Issue.updateDetails(...)` to a managed entity under `@Transactional`, and returns `IssueResponse`. Hibernate dirty checking persists changes without an explicit save call.
- `UpdateIssueRequest` record has required nonblank, max-200 title; optional max-2000 description; required status and priority typed as `IssueStatus` (`TODO`, `IN_PROGRESS`, `DONE`) and `IssuePriority` (`LOW`, `MEDIUM`, `HIGH`). `@Valid` enforces field requirements; JSON deserialization rejects unknown enum strings. Existing DB checks also constrain valid values.
- The PATCH endpoint currently accepts **all four editable fields at once**; despite the HTTP verb, it is not a sparse/partial-field patch. Issue ID, parent project, creator and creation timestamp are not editable. Authenticated project members may edit; finer-grained role permissions are deferred.
- No additional Flyway migration was necessary.

### Issue discussion messages — committed in `0161ecc`

- `POST /api/projects/{projectId}/issues/{issueId}/messages` accepts `CreateIssueMessageRequest` (`content` required, nonblank, <=2,000 characters), is authenticated and CSRF-protected, returns HTTP **201** with `IssueMessageResponse`.
- `GET /api/projects/{projectId}/issues/{issueId}/messages` returns HTTP **200** with a list of `IssueMessageResponse` ordered by `createdAt ASC, id ASC` (oldest first); an empty discussion returns `[]`.
- `IssueMessage` JPA entity links each message to an `Issue` and `User` author with lazy `@ManyToOne` mappings; persists content and `Instant createdAt` timestamp. Messages do not support edits, deletes, replies or realtime delivery yet.
- `IssueMessageRepository.findByIssue_IdOrderByCreatedAtAscIdAsc(issueId)` performs ordered issue-specific lookups.
- `IssueMessageCreationService` and `IssueMessageQueryService` both verify the caller's project membership and check that the issue belongs to the specified project before writing or reading messages. Creation resolves the author from the authenticated email, **never** a client-supplied author ID. Read mapping happens within a read-only transaction to resolve author display names.
- `IssueMessageResponse` contains `id`, `issueId`, `authorName` (from `User.displayName`), `content`, `createdAt`; the discussion UI shows a human-readable name instead of a numeric foreign key. `IssueMessageController` owns these dedicated routes independently of the general issue controller.
- `IssueMessageIntegrationTest` adds **10 MockMvc integration tests**, covering posting and persistence, chronological retrieval, empty state, permissions, wrong-project access, missing issues, validation, CSRF, and authentication. **53 total backend tests passed** December 20, 2026.

### Project membership management — Milestone 6 implemented, pending commit

- Reused existing `ProjectMembership` (`User`, `Project`, `MembershipRole`, `joinedAt`) and membership database model from V3; **no additional migration required for project membership**.
- Extended `ProjectMembershipRepository` with `findByProject_IdAndUser_Email` (inspect caller's role), `existsByProject_IdAndUser_Id` (prevent duplicate adds and validate assignees), and `findByProject_IdOrderByIdAsc` (ordered member roster).
- `POST /api/projects/{projectId}/members`: `AddProjectMemberRequest` accepts a validated email. `ProjectMembershipService.addMember` permits **OWNER only**, resolves an existing registered user, rejects duplicate membership (409), and creates a new `MEMBER` membership. Nonmembers get 404 and existing non-owner members get 403. Backend determines the new role rather than trusting a client-provided role. The requester's identity is obtained from authentication.
- `GET /api/projects/{projectId}/members`: `ProjectMembershipQueryService.getMembers` verifies requester membership (`OWNER` or `MEMBER`), retrieves memberships, and maps them to `ProjectMemberResponse(userId, displayName, email, role, joinedAt)` inside a read-only transaction. Unrelated users cannot see the roster.
- Dedicated `ProjectMembershipController` handles the two HTTP operations, delegating authorization and business logic to the services.
- `ProjectMembershipIntegrationTest` grew by **14 tests** total: eight for member creation and role/security cases; six more for member roster retrieval. Suite increased from **53 to 67 passing tests** before assignments.

### Issue assignment — Milestone 6 implemented, pending commit

- `Issue.assignee` is an optional lazy `@ManyToOne User` and `Issue.assignTo(User)` sets or clears it. Flyway V6 adds `assignee_id` FK and index.
- `IssueResponse` now exposes nullable `assigneeId` and `assigneeName` in addition to existing fields. Updated `IssueController`'s creation mapping, both `IssueQueryService` mappings, and `IssueUpdateService` response mapping. New issues begin unassigned; detail edits preserve the existing assignee.
- `PATCH /api/projects/{projectId}/issues/{issueId}/assignee` accepts `AssignIssueRequest(Long assigneeId)`; numeric ID assigns, `null` unassigns. `IssueAssignmentService` checks authenticated project membership, confirms issue belongs to project, and rejects a target user who is not a project member (HTTP 400). Both project OWNERS and MEMBERS may assign issues at this stage.
- `IssueAssignmentService` makes the change via `issue.assignTo(assignee)` inside `@Transactional`; JPA dirty checking persists it. Returns updated `IssueResponse` with assignee name/ID.
- `IssueAssignmentIntegrationTest` adds **10 tests** for valid assignment, persistence, member/owner behavior, unassignment, outsider assignees, wrong-project access, missing issues, CSRF and authentication. Suite grew from 67 to **77 passing tests**.

### Backend automated tests — last verified 77 passing

- `IssuetrackBackendApplicationTests`: 1 startup/context test.
- `ProjectMembershipRepositoryTest`: 1 relational persistence test.
- `RegistrationIntegrationTest`: 4 registration and validation tests.
- `LoginIntegrationTest`: 4 login, session, CSRF and unauthorized tests.
- `ProjectCreationIntegrationTest`: 4 tests covering creation, persisted OWNER membership, authentication, CSRF, and validation.
- `ProjectListingIntegrationTest`: 7 project listing and individual project detail/authorization tests.
- `IssueCreationIntegrationTest`: 5 issue creation, default-value, project-authorization and validation/security tests.
- `IssueRetrievalIntegrationTest`: **10 tests** — original five for project issue lists plus five for individual issue retrieval: authorized success, nonmember denial, wrong project ID, missing issue ID, unauthenticated access.
- `IssueUpdateIntegrationTest`: **7 tests** — successful PATCH with persisted values, nonmember denial without modification, wrong-project denial, unknown status enum rejection, blank title rejection, missing CSRF rejection, unauthenticated rejection.
- `IssueMessageIntegrationTest`: **10 tests** — creating and retrieving messages, persistence, ordering, isolation and authorization, input validation and request security.
- `ProjectMembershipIntegrationTest`: **14 tests** — eight create-member tests and six GET member roster tests, covering owner-only writes, member reads, registration checks, duplicate prevention, authorization and CSRF.
- `IssueAssignmentIntegrationTest`: **10 tests** — assignment, reassignment/unassignment, persistence, project membership restrictions, isolation and request security.

**77 tests passed, 0 failures/errors, `BUILD SUCCESS`** on December 20, 2026 at 20:33 PST (`.\mvnw.cmd test`). Run `.\mvnw.cmd clean verify` for final Milestone 6 closure. Test integration emails are unique, and the tests use the separate `issuetrack_test` database.

## Implemented frontend — through Milestone 6 (Milestone 6 pending commit)

- `issuetrack-frontend` scaffolded with React, TypeScript, Vite, npm, and ESLint; final theme/design intentionally deferred.
- `vite.config.ts` proxies `/api` to Spring Boot at `localhost:8080`, avoiding cross-origin requests for development session cookies. If Vite logs `ECONNREFUSED` / HTTP 502, **check/restart Spring Boot**, not necessarily frontend code. Empty proxy error bodies can cause `response.json()` parsing errors in current `auth.ts`.
- `src/api/auth.ts`: typed registration, CSRF-token retrieval, form-encoded login, current-user lookup, and logout. Browser manages same-origin cookies.
- `src/components/RegisterForm.tsx` and `LoginForm.tsx`: account creation and login with loading/error states. `src/App.tsx` restores sessions with `GET /api/auth/me` and manages logout.
- `src/api/projects.ts`: `createProject()` (authenticated POST + CSRF), `getProjects()` (membership-filtered list GET), and **`getProject(id)`** (`GET /api/projects/{id}`; 404 reported as not found/access denied).
- `src/components/CreateProjectForm.tsx`: project creation form, success confirmation, and parent callback; `src/App.tsx` increments `projectListRefreshKey` to trigger list re-fetch after project creation.
- **React Router**: `src/main.tsx` wraps `App` in `BrowserRouter`; `src/App.tsx` selects routes with `Routes`, `Route`, and `Navigate`. Authenticated `/` redirects to `/projects`; `/projects` shows the list and creation form; `/projects/:id` shows dedicated project details; `/projects/:projectId/issues/:issueId` shows individual issue details and editing. Unauthenticated users are redirected to `/` to see login/registration. Other unmatched routes currently redirect to `/projects` for authenticated users.
- **`src/components/ProjectList.tsx`** retrieves and displays projects with `Link` elements pointing to `/projects/${project.id}`. No longer stores `selectedProject` or renders project details inline. A React lint `react-hooks/set-state-in-effect` warning was resolved by removing synchronous loading/error setters from the effect; request completion still updates state safely.
- **`src/components/ProjectDetails.tsx`** uses `useParams()` to get the URL's `id` and `getProject(id)` to fetch authorized details. Displays loading, not-found/error, project name, ID and description, and a `Link` back to `/projects`. Handles stale requests via an effect cleanup flag and retains the ID with each result to prevent showing a previous project's data. **Milestone 3:** additionally renders `IssueList` and `CreateIssueForm` after the project loads and manages `issueListRefreshKey`, allowing issue list re-fetch after creation. **Milestone 6:** also renders `ProjectMembers`.
- `src/api/issues.ts`: typed `Issue`, `CreateIssueRequest` and `UpdateIssueRequest`; `getIssues(projectId)` GET list, `getIssue(projectId, issueId)` GET one, `createIssue(projectId, request)` POST with CSRF token, and `updateIssue(projectId, issueId, request)` PATCH JSON with CSRF token. `UpdateIssueRequest` reuses the `Issue['status']` and `Issue['priority']` unions. In Milestone 6 the `Issue` interface gained nullable `assigneeId` and `assigneeName`, and `assignIssue(projectId, issueId, assigneeId)` PATCHes assignment with CSRF protection.
- `src/components/IssueList.tsx`: loads the selected project's issues, shows loading/empty/error states, lists issue title, description, status, priority and creator. Each issue title is a `Link` to `/projects/${projectId}/issues/${issue.id}`. Refetches when project ID or refresh key changes; guards against stale data. The list currently duplicates information displayed on issue detail pages; compact list presentation/polish is deferred.
- `src/components/CreateIssueForm.tsx`: creates issues with title and optional description; handles loading/errors, displays a brief success message, and calls `onIssueCreated()` so the parent triggers list refresh.
- `src/components/IssueDetails.tsx`: loads an issue from both route IDs, displays its details and metadata, links back to the project, and presents loading/not-found/error states. Cleans up stale loads on route change; uses ID-associated result state. An initial TS18047 nullable-result error was resolved by optional chaining on `result?.issueId`.
- `IssueDetails.tsx` also contains `IssueContent` for display/edit mode and `IssueEditForm` for title, description, status and priority. On Save, PATCH returns the updated issue and the UI displays it without reload; Cancel discards unsaved field edits; server errors appear in the form; creator/time remain read-only.
- `src/api/issueMessages.ts`: typed `IssueMessage`, `getIssueMessages(projectId, issueId)` GET, `createIssueMessage(projectId, issueId, content)` POST with CSRF token and same-origin credentials.
- `src/components/IssueDiscussion.tsx`: on page mount, fetches issue-specific messages; shows loading, empty and error states; renders author display name, localized timestamp and multiline content oldest-first; supports message composition and posting; appends successful POST response to local React state without a full refetch. No polling/WebSockets.
- `IssueDetails.tsx` renders `<IssueDiscussion>` beneath `<IssueContent>` for every authorized issue. A route-scoped React `key` resets component state when navigating to another issue.
- `src/api/projectMembers.ts`: typed `ProjectMember` DTO plus `getProjectMembers(projectId)` and `addProjectMember(projectId, email)`, with CSRF header for POST and user-friendly error responses for 403/404/409.
- `src/components/ProjectMembers.tsx`: gets a project roster and the logged-in user's email from `/api/auth/me`; displays member names/emails/OWNER-MEMBER role; displays an add-member form only to the owner. Refreshes roster on success. Backend checks remain authoritative even when the form is hidden.
- `src/components/IssueAssignment.tsx`: fetches roster, shows current assignee, provides an Unassigned option and selector of project members, saves via `assignIssue`, and calls parent `onAssigned` callback to update issue state without page refresh. `IssueDetails.tsx` renders it between issue content and discussion, keyed by issue route IDs.
- **Milestone 6 browser checks:** all **8/8 membership checks passed** using two registered accounts in normal/private browser windows. Owner can add an existing registered user; new member appears as MEMBER, sees and uses the shared project and discussion but not owner-only add form. All **9/9 assignment checks passed**: dropdown, member selection, save with immediate name update, refresh persistence, cross-account visibility, reassignment, unassignment, editing/discussion regression.
- Successfully tested in browser: registration, login, session restoration, logout; creation and automatic project-list refresh; navigation `/projects` ⇄ `/projects/4`; direct opening/refresh of `/projects/4`; browser Back/Forward; missing project ID gives a not-found message; logout/login still work. **Milestone 3 six checks passed:** project details displayed, initial empty issue state, new issue creation, immediate display with default TODO/MEDIUM, persistence after refresh, and project-specific issue separation.
- Development PostgreSQL query verified project ID 4 `Website Redesign` belongs to `test@test.com` as OWNER. These are example dev records, not test fixtures.
- `npm run build` and `npm run lint` passed in earlier route/project work. During Milestone 4 an initial build found `result` possibly null in `IssueDetails.tsx`; code was corrected. User reported **all six detail-page checks and eight editing-page checks passed**. All seven Milestone 5 browser checks passed December 20, 2026 (empty discussion, posting, display names/timestamps, chronological ordering, persistence, issue separation, and editing still works). Both membership (8/8) and assignment (9/9) browser checks for Milestone 6 passed December 20. Final `npm run build` and `npm run lint` verification for Milestone 6 is pending explicit confirmation.

**Current limitations:** issues support create, list, detail, edit, assignment, and issue-scoped discussions, but not delete, filtering or board view. Messages cannot be edited/deleted; no nested replies, auto-updating message feed, presence, typing indicators or notifications. Issue-list presentation duplicates fields shown in individual issue pages; minimal starter styling; no separate login/register routes; basic API errors (including JSON parsing on empty non-JSON responses); no frontend automated tests; member removal, invites, role changes, and ownership transfer are not yet implemented. Project membership is enforced on issue endpoints; fine-grained OWNER/MEMBER edit permissions will need consideration later. BrowserRouter deep-link deployment requires a server fallback to the frontend entry point (in addition to `/api` reverse-proxy routing).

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

## Milestone 3 — Issue Creation and Retrieval (committed as `d001601`)

- Designed and applied Flyway V4 issues table with relationships, constraints and project index.
- Added `IssueStatus` and `IssuePriority` enums, JPA `Issue` entity and `IssueRepository` with project-specific ordered query.
- Implemented `IssueCreationService` and `IssueQueryService`, each requiring an authorized project membership via existing `ProjectQueryService`.
- Added request/response DTOs and `IssueController`, exposing `POST` and `GET` on `/api/projects/{projectId}/issues`.
- Added ten focused new integration tests (five creation, five retrieval), bringing the total to **31 passing tests** with zero failures/errors, last confirmed December 19.
- Added typed `src/api/issues.ts`, `IssueList.tsx`, `CreateIssueForm.tsx`, and connected them through `ProjectDetails.tsx` using the established refresh-key/callback pattern.
- User confirmed **all six manual browser checks** December 19: project page loads, issue section displays, POST works, new issue immediately lists with TODO/MEDIUM defaults, refresh preserves issue, and issues remain isolated by project.
- **Committed to `main` as `d001601` — `Implement issue creation and retrieval`.**

## Milestone 4 — Issue Details and Editing (committed as `d70c8af`)

- Added `IssueRepository.findByIdAndProject_Id(issueId, projectId)`; `IssueQueryService.getIssueForProject()`; and `GET /api/projects/{projectId}/issues/{issueId}`.
- Added **five individual-retrieval integration tests**, growing the suite from 31 to 36.
- Added `getIssue()` in `src/api/issues.ts`, `IssueDetails.tsx`, route `/projects/:projectId/issues/:issueId` in `App.tsx`, and clickable issue title links in `IssueList.tsx`.
- User confirmed **all six browser checks** for opening issue URLs, rendering details, browser refresh, return navigation, missing IDs, and project association.
- Added `Issue.updateDetails()`, `UpdateIssueRequest`, transactional `IssueUpdateService`, and `PATCH /api/projects/{projectId}/issues/{issueId}` in `IssueController`.
- Added **seven issue-update integration tests**, growing the suite from 36 to **43 passed** (0 failures/errors) on December 19 at 19:09 PST.
- Added `UpdateIssueRequest` and `updateIssue()` to the frontend API; `IssueEditForm` and `IssueContent` to `IssueDetails.tsx`. The form supports title/description changes, status transitions (`TODO`, `IN_PROGRESS`, `DONE`), priority (`LOW`, `MEDIUM`, `HIGH`), Save/Cancel and error/success messages.
- User confirmed **all eight browser checks**: detail load, populated edit form, field/status/priority changes, successful save, persistence after refresh, transition to DONE, Cancel discarding changes, and project list reflecting updates.
- **Committed to `main` as `d70c8af` — `Implement issue details and editing`.**

## Milestone 5 — Issue Discussions (committed as `0161ecc`)

- Added Flyway V5 `issue_messages` table, `IssueMessage` entity, issue/author `@ManyToOne` relationships, ordered repository method, request/response DTOs, transactional create/query services and dedicated `IssueMessageController` with POST and GET endpoints.
- Each issue holds a **single chronological conversation**, not subthreads. Authors are derived from authentication. Project membership and issue/project matching are enforced before reads and writes. UI shows `User.displayName`.
- Added **10 integration tests** in `IssueMessageIntegrationTest`; total **53 tests passed** (0 failures/errors) on December 20, 2026.
- Added `src/api/issueMessages.ts` and `src/components/IssueDiscussion.tsx`; rendered discussion inside `IssueDetails.tsx` below issue details/edit form.
- User verified **all 7 browser checks**: empty discussion state, posting with name/timestamp, consecutive messages ordered oldest first, persistence after refresh, separate issue discussions, and issue-editing regression.
- **Committed to `main` as `0161ecc` — `Implement issue discussions`.**

## Milestone 6 — Membership and Assignments (implemented; pending final checks and commit)

- Added `AddProjectMemberRequest`, `ProjectMembershipService`, `ProjectMembershipQueryService`, `ProjectMemberResponse`, and `ProjectMembershipController` GET/POST endpoints. Extended membership repository derived queries to inspect role, check membership, and list memberships.
- **Owner-managed membership:** only owners may add registered users; new users receive MEMBER role, duplicate memberships are rejected, and all members can view the roster. Role enforcement happens on the backend, not merely by hiding UI controls.
- Added **14 membership integration tests** in `ProjectMembershipIntegrationTest`; suite rose from 53 to **67 tests passed** (0 failures/errors). Frontend added `src/api/projectMembers.ts`, `ProjectMembers.tsx` inside project details. User verified **8/8 membership browser checks** with distinct accounts, including cross-account project/discussion access and owner-only add form.
- Added Flyway V6 nullable `issues.assignee_id` FK and index, plus `Issue.assignee` and `assignTo(User)`. Extended `IssueResponse` to include nullable `assigneeId` and `assigneeName`; updated constructors in creation, retrieval and issue update paths.
- Added `IssueAssignmentService` and `AssignIssueRequest` with `PATCH /api/projects/{projectId}/issues/{issueId}/assignee`, supporting assignment to a project member and clearing to null. Both owners and members can assign at this stage. Existing fields are not modified by this endpoint.
- Added **10 assignment integration tests** in `IssueAssignmentIntegrationTest`; suite rose from 67 to **77 tests passed** (0 failures/errors) at 20:33 PST on December 20, 2026.
- Frontend extended `src/api/issues.ts` and added `IssueAssignment.tsx` to individual issue details. User verified **9/9 assignment browser checks**: initial display, member selector, assignment, immediate updates, refresh persistence, cross-account visibility, reassignment, unassignment, and editing/discussion regression.
- **Before committing:** run backend `clean verify`, frontend `npm run build` and `npm run lint` (not yet explicitly confirmed), replace `docs/PROJECT_STATUS.md` with this updated document, review staged changes, and commit with `Implement project membership and issue assignments`. Do not mark committed until a commit hash is reported.

## Next implementation tasks

1. **Close Milestone 6:** final verification, docs and clean milestone commit.
2. **Milestone 7 — First cohesive UI design pass:** begin with structural wireframes, coherent navigation, compact issue list vs. detailed issue page, and placement of discussions, assignments, membership actions, and primary create/edit controls. Design around existing real workflows; avoid premature visual polish.
3. **Later functionality:** list/board views, issue filters, member removal/invitations and role management (if needed), limited frontend automated tests, better API error handling, CI/CD and deployment, portfolio README; add nested discussion threads and real-time capabilities only if justified.

Avoid configurable workflow engines, notifications, complex automations, sprints and integrations prematurely. Keep project-membership checks alongside features, not as an afterthought.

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
