# IssueTrack — Project Status and Handoff

- **Last updated:** December 21, 2026
- **Branch:** `main`
- **Latest confirmed commit:** `1a5fdc7` — `Implement issue filtering and search` (Milestone 9). Previous: `84d1fa4` (Milestone 8); `fed8410` (Milestone 7 auth follow-up); `c2af669` (Milestone 7); `778e114` (Milestone 6); `0161ecc` (Milestone 5); `d70c8af` (Milestone 4); `d001601` (Milestone 3); `d916179` (Milestone 2.5); `fd2288f` (Milestone 2).
- **Current milestone:** **Milestone 10 — Issue and Project Deletion**: backend and frontend implemented; backend passed 102 tests. Browser testing confirmed issue deletion and custom confirmation modal, and the user reports project deletion looks good. **Final frontend build/lint, project-sidebar refresh check, documentation replacement, and milestone commit are pending verification.**
- **Latest backend verification:** `.\mvnw.cmd test` — **102 tests passed**, 0 failures/errors, `BUILD SUCCESS` (December 21, 2026, 19:51 PST). This includes 8 `IssueDeletionIntegrationTest` and 8 `ProjectDeletionIntegrationTest` cases beyond the previous 86-test baseline. A separate `clean verify` result has not been supplied.
- **Latest frontend verification:** Milestone 9 `npm run build`, `npm run lint` and all 10/10 manual checks passed before commit. During Milestone 10, the user verified issue deletion redirects correctly and the custom issue confirmation dialog works, then reported the project-deletion UI looks good. **Milestone 10 final build/lint and full regression checklist are not yet explicitly confirmed.** No frontend automated tests have been added yet.

> This is a maintained handoff note, not a substitute for the code. When implementation and this file disagree, inspect the repository and update this file.

## Purpose and scope

IssueTrack is a **lightweight collaborative issue tracker**, inspired primarily by Jira's structured issue tracking and informed by Asana's approachable project navigation, task lists, and eventual board view. It should support a variety of projects without becoming a wholesale clone of either product. The goal is a **small, complete, well-engineered software engineering portfolio application**. Prioritize working end-to-end features, clear separation of concerns, relational modeling, authorization, meaningful tests, and deliberate design decisions. Avoid unnecessary infrastructure and feature sprawl.

**Design decisions:** Develop **vertical slices** end to end across repository, service, controller, API/client, frontend components, and tests. Use the term **issue** for work items. Start with straightforward statuses, priorities, and assignments; include both list and board views later. Prioritize functionality before elaborate visual polish. **Each issue contains one continuous, chronological Slack-like discussion** with author, message body, and timestamp (Milestone 5). Nested reply threads and real-time chat are deferred. **Milestone 7 delivered a cohesive first UI pass**: neutral light styling, persistent app shell and project sidebar, compact lists, a two-column issue workspace, a dedicated issue creation page, and a centered login/registration experience. **Milestone 8 added a List/Board toggle and an interactive drag-and-drop Kanban board**, backed by a narrow status-update endpoint. **Milestone 9 added shared client-side title search and status, priority, and assignee filters for both views. Milestone 10 adds owner-only permanent deletion of issues and projects, with transactional cleanup, integration tests, and a reusable confirmation dialog.** Issue creation still defaults to `TODO` / `MEDIUM`; customizing those during creation was intentionally deferred.

## Stack and environment

- **Backend:** Java (Maven target 21), Spring Boot **4.1.2**, Spring MVC, Spring Security, Spring Data JPA, Hibernate, Maven wrapper.
- **Database:** PostgreSQL **17** running in Docker Compose, Flyway versioned migrations.
- **Frontend:** React + TypeScript + Vite **8.4.4**, ESLint, npm; **React Router** (`react-router`, Declarative Mode with `BrowserRouter`); **dnd-kit** (`@dnd-kit/react`, `@dnd-kit/dom`, plus collision utilities) for Kanban dragging. Vite project scaffolded with `react-ts`; Vite DevTools was declined.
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
- Controllers/services/repositories follow existing separation of concerns. Individual issue detail/edit operations were added in Milestone 4 (below). Discussion was implemented in Milestone 5, assignment in Milestone 6, and owner-only deletion is implemented in Milestone 10.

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

### Project membership management — Milestone 6 committed as `778e114`

- Reused existing `ProjectMembership` (`User`, `Project`, `MembershipRole`, `joinedAt`) and membership database model from V3; **no additional migration required for project membership**.
- Extended `ProjectMembershipRepository` with `findByProject_IdAndUser_Email` (inspect caller's role), `existsByProject_IdAndUser_Id` (prevent duplicate adds and validate assignees), and `findByProject_IdOrderByIdAsc` (ordered member roster).
- `POST /api/projects/{projectId}/members`: `AddProjectMemberRequest` accepts a validated email. `ProjectMembershipService.addMember` permits **OWNER only**, resolves an existing registered user, rejects duplicate membership (409), and creates a new `MEMBER` membership. Nonmembers get 404 and existing non-owner members get 403. Backend determines the new role rather than trusting a client-provided role. The requester's identity is obtained from authentication.
- `GET /api/projects/{projectId}/members`: `ProjectMembershipQueryService.getMembers` verifies requester membership (`OWNER` or `MEMBER`), retrieves memberships, and maps them to `ProjectMemberResponse(userId, displayName, email, role, joinedAt)` inside a read-only transaction. Unrelated users cannot see the roster.
- Dedicated `ProjectMembershipController` handles the two HTTP operations, delegating authorization and business logic to the services.
- `ProjectMembershipIntegrationTest` grew by **14 tests** total: eight for member creation and role/security cases; six more for member roster retrieval. Suite increased from **53 to 67 passing tests** before assignments.

### Issue assignment — Milestone 6 committed as `778e114`

- `Issue.assignee` is an optional lazy `@ManyToOne User` and `Issue.assignTo(User)` sets or clears it. Flyway V6 adds `assignee_id` FK and index.
- `IssueResponse` now exposes nullable `assigneeId` and `assigneeName` in addition to existing fields. Updated `IssueController`'s creation mapping, both `IssueQueryService` mappings, and `IssueUpdateService` response mapping. New issues begin unassigned; detail edits preserve the existing assignee.
- `PATCH /api/projects/{projectId}/issues/{issueId}/assignee` accepts `AssignIssueRequest(Long assigneeId)`; numeric ID assigns, `null` unassigns. `IssueAssignmentService` checks authenticated project membership, confirms issue belongs to project, and rejects a target user who is not a project member (HTTP 400). Both project OWNERS and MEMBERS may assign issues at this stage.
- `IssueAssignmentService` makes the change via `issue.assignTo(assignee)` inside `@Transactional`; JPA dirty checking persists it. Returns updated `IssueResponse` with assignee name/ID.
- `IssueAssignmentIntegrationTest` adds **10 tests** for valid assignment, persistence, member/owner behavior, unassignment, outsider assignees, wrong-project access, missing issues, CSRF and authentication. Suite grew from 67 to **77 passing tests**.

### Dedicated issue status updates — Milestone 8 committed as `84d1fa4`

- Added `UpdateIssueStatusRequest(@NotNull IssueStatus status)` and `PATCH /api/projects/{projectId}/issues/{issueId}/status` to `IssueController`, using `@Valid` and the authenticated user's email from Spring Security.
- Extended `IssueUpdateService` with `updateIssueStatus(projectId, issueId, status, email)` and refactored shared authorized issue retrieval and `IssueResponse` mapping. Both OWNER and MEMBER project participants may change status; nonmembers and wrong-project requests return 404. Unauthenticated/CSRF-invalid requests remain blocked.
- The status update changes **only** `IssueStatus` while preserving title, description, priority, creator, and assignee. It runs within `@Transactional` and uses JPA dirty checking. No migration was needed. The existing all-fields issue update endpoint continues to work.
- Added **nine** `IssueStatusUpdateIntegrationTest` tests: owner update and preservation of other fields/assignee, member update, nonmember denial, wrong-project isolation, omitted/null/invalid status (400), missing CSRF (403), and unauthenticated request (401). The suite increased from **77 to 86 passing tests**.

### Issue and project deletion — Milestone 10 implemented, pending commit

- `DELETE /api/projects/{projectId}/issues/{issueId}` calls `IssueDeletionService.deleteIssue`. In a transaction, it verifies the requesting user's `ProjectMembership` role is `OWNER`, confirms the issue belongs to the given project, bulk-deletes issue discussion messages, and removes the issue. Success returns HTTP 204. Members get 403, nonmembers get 404, and cross-project issue IDs cannot be used for deletion.
- `DELETE /api/projects/{id}` calls `ProjectDeletionService.deleteProject`. In a transaction, it verifies `OWNER` and then deletes issue messages for that project, all its issues, all project memberships, and finally the project. This preserves user accounts and unrelated projects. Success returns HTTP 204; MEMBER gets 403, nonmember gets 404.
- Added `IssueMessageRepository.deleteForIssue` and `deleteForProject`, `IssueRepository.deleteForProject`, and `ProjectMembershipRepository.deleteForProject` using explicit JPQL bulk-delete queries in dependency order. Existing Flyway foreign keys have no automatic `ON DELETE CASCADE`; no migration or entity relationship cascade was added.
- Existing Spring Security authentication and CSRF apply to both DELETE endpoints.
- `IssueDeletionIntegrationTest` adds **8** integration tests covering successful issue/message cleanup and unrelated record preservation, empty discussions, owner/member/nonmember, wrong-project ID, missing issue, authentication and CSRF.
- `ProjectDeletionIntegrationTest` adds **8** integration tests covering related records and user preservation, empty projects, owner/member/nonmember, owner of unrelated project, missing project, authentication and CSRF.
- The full suite passed **102/102 tests**, 0 failures/errors, on December 21, 2026, 19:51 PST.

### Backend automated tests — last verified 102 passing

- `IssuetrackBackendApplicationTests`: 1 startup/context test.
- `ProjectMembershipRepositoryTest`: 1 relational persistence test.
- `RegistrationIntegrationTest`: 4 registration and validation tests.
- `LoginIntegrationTest`: 4 login, session, CSRF and unauthorized tests.
- `ProjectCreationIntegrationTest`: 4 tests covering creation, persisted OWNER membership, authentication, CSRF, and validation.
- `ProjectListingIntegrationTest`: 7 project listing and individual project detail/authorization tests.
- `IssueCreationIntegrationTest`: 5 issue creation, default-value, project-authorization and validation/security tests.
- `IssueRetrievalIntegrationTest`: **10 tests** — original five for project issue lists plus five for individual issue retrieval: authorized success, nonmember denial, wrong project ID, missing issue ID, unauthenticated access.
- `IssueUpdateIntegrationTest`: **7 tests** — successful PATCH with persisted values, nonmember denial without modification, wrong-project denial, unknown status enum rejection, blank title rejection, missing CSRF rejection, unauthenticated rejection.
- `IssueStatusUpdateIntegrationTest`: **9 tests** — dedicated status PATCH, owner/member authorization, persistence and unchanged fields/assignee, wrong-project and nonmember denial, invalid/missing/null status, CSRF and authentication.
- `IssueMessageIntegrationTest`: **10 tests** — creating and retrieving messages, persistence, ordering, isolation and authorization, input validation and request security.
- `ProjectMembershipIntegrationTest`: **14 tests** — eight create-member tests and six GET member roster tests, covering owner-only writes, member reads, registration checks, duplicate prevention, authorization and CSRF.
- `IssueAssignmentIntegrationTest`: **10 tests** — assignment, reassignment/unassignment, persistence, project membership restrictions, isolation and request security.
- `IssueDeletionIntegrationTest`: **8 tests** — owner-only issue deletion, dependent message cleanup, other records preserved, access isolation, CSRF/authentication.
- `ProjectDeletionIntegrationTest`: **8 tests** — owner-only project deletion, dependent issues/messages/memberships cleanup, user preservation, isolation, CSRF/authentication.

**102 tests passed, 0 failures/errors, `BUILD SUCCESS`** on December 21, 2026 at 19:51 PST (`.\mvnw.cmd test`). The outcome of a subsequent `.\mvnw.cmd clean verify` has not been supplied. Test integration emails are unique, and tests use the separate `issuetrack_test` database.

## Implemented frontend — through Milestone 10 (Milestone 10 pending commit)

- **Application foundation:** React + TypeScript + Vite, React Router `BrowserRouter`, and ESLint. `vite.config.ts` proxies `/api` to Spring Boot at `localhost:8080` for same-origin session/CSRF behavior. If Vite reports `ECONNREFUSED` / HTTP 502, check whether Spring Boot is running; a blank proxy error body can also trigger a JSON parse error in the current auth client.
- **Authentication:** `src/api/auth.ts`, `RegisterForm.tsx`, and `LoginForm.tsx` support registration, CSRF-aware session login, current-user lookup, and logout. `App.tsx` restores sessions with `/api/auth/me`. Milestone 7 follow-up (`fed8410`) redesigned unauthenticated `/` as a centered `IssueTrack` brand + card with login shown by default and a switch to registration; `src/Auth.css` styles both forms. Registration success and sign-in were manually checked.
- **Routes (`src/App.tsx`):** authenticated `/` → `Home`; `/projects` → project overview and inline project creation; `/projects/:id` → project workspace; **`/projects/:projectId/issues/new` → dedicated issue creation**; `/projects/:projectId/issues/:issueId` → individual issue workspace. Authenticated unmatched paths redirect to `/projects`; unauthenticated users see the login/register screen at `/` and other paths redirect there. `src/main.tsx` wraps `App` with `BrowserRouter`.
- **Application shell:** `src/components/AppShell.tsx` and `.css` render a header with IssueTrack brand, current email, logout, left navigation for Home and Projects, and a persistent list of the user's projects. `SidebarProjects.tsx` loads the membership-filtered project list and highlights the current project. `projectListRefreshKey` in `App.tsx` refreshes the sidebar and overview following project creation.
- **Home:** `Home.tsx` and `.css` provide a welcome heading, a project count retrieved from the API, and a link to the Projects overview.
- **Project overview:** `src/api/projects.ts` implements authenticated create/list/get operations. `ProjectList.tsx` and `.css` display a responsive grid of linked project cards, with loading, error, and empty states. `CreateProjectForm.tsx` and `.css` retain the project creation form on `/projects`, with a success link and callback that refreshes the project list/sidebar.
- **Project workspace:** `ProjectDetails.tsx` and `.css` load the authorized project by route ID, guard against stale fetches, and display project name/description, an issue table, and a project member roster. The old inline issue creation form was **removed** in Milestone 7; the issue table heading now has a **+ New Issue** link. The old issue-list refresh key is no longer needed for issue creation because returning from the separate route remounts the project view.
- **Issue list and board:** `IssueList.tsx` and `.css` own a single project issue fetch and a List/Board toggle. List renders compact columns for issue title, status, priority and assignee with clickable titles; Board receives the same data. The header retains `/projects/${projectId}/issues/new`. `IssueBoard.tsx` and `.css` show To do / In progress / Done columns and issue counts. Each column sorts by **HIGH → MEDIUM → LOW**, then **oldest creation date first**, then issue ID; there is no persisted custom ordering.
- **Drag-and-drop:** `IssueBoard.tsx` uses dnd-kit `DragDropProvider`, `useDraggable`, and `useDroppable`; Firefox pointer interaction uses a small activation distance, drop targeting uses `closestCenter`, and the default drop animation is disabled to avoid visual snap/fly-off. A custom `DragOverlay` was attempted but caused missing drop targets, so the working implementation uses dnd-kit default feedback. Cards remain linked to issue details; the redundant per-card Move to dropdown was removed. The board delegates status changes to `IssueList`, rather than fetching/updating on its own.
- **Optimistic status updates:** `src/api/issues.ts` provides `updateIssueStatus()` with same-origin credentials and CSRF header. `IssueList` immediately moves the issue in React state on drop, then replaces it with the server response. Failed requests roll back to the prior issue and display an error. Status changes are blocked while a save is pending. Other fields are not sent to the status endpoint.
- **Milestone 9 shared filters:** `IssueList.tsx` maintains controlled search text and status/priority/assignee selections and derives `filteredIssues` from the same loaded project issue array. Title search is trimmed and case-insensitive, supporting partial matches. Each filter is combined with the others; the same `filteredIssues` array is passed to the List table or `IssueBoard`. Assignees are filtered by numeric `assigneeId` (including Unassigned); dropdown options are derived from assignees already present among loaded issues, rather than the full project roster. `IssueList.css` styles the responsive filter panel, summary count, and Clear filters action. Active status filters may intentionally hide an issue immediately after it is moved into a nonmatching column. No backend endpoints, database changes, or new automated tests were required for this milestone.

- **Dedicated issue creation:** `CreateIssuePage.tsx` and `.css` render a page header, Back to project link, and a white form card. `CreateIssueForm.tsx` and `.css` retain the authenticated create API, required title, optional description, validation/loading/error behavior, and `onIssueCreated()` callback. Its Create issue and Cancel controls share a row; successful creation navigates back to `/projects/${projectId}`, where the issue appears in the table.
- **Issue details:** `src/api/issues.ts` provides typed issue list/detail/create/update/assignment operations, including nullable `assigneeId` and `assigneeName`; writes use CSRF headers. `IssueDetails.tsx` and `.css` organize the page into a header and responsive **two-column workspace**. Main column: description/edit controls and issue discussion in separate cards. Right panel: status, priority, assignment, creator, and creation timestamp. `IssueEditForm` retains title, description, status, priority editing with Save/Cancel and server error handling; response state updates without reload. Route-specific keys/state prevent stale issue content when navigating.
- **Issue discussions:** `src/api/issueMessages.ts` and `IssueDiscussion.tsx` fetch and render issue-specific chronological messages with display names, timestamps and multiline content, and support posting new messages; successful POST appends without a full refetch. The discussion now appears within the left column of the issue workspace. No realtime feed or nested threads.
- **Project membership:** `src/api/projectMembers.ts`, `ProjectMembers.tsx`, and `.css` display a styled member table (name, email, OWNER/MEMBER role). The add-member form is visible only to an owner, while server-side authorization remains authoritative. **8/8 Milestone 6 membership browser checks passed**, including distinct accounts and cross-account access.
- **Issue assignment:** `IssueAssignment.tsx` loads project members, displays the current assignee, and offers a member/unassigned dropdown with a Save assignment button. It lives inside the properties panel, calls the assignment API, and updates the parent issue state. **9/9 Milestone 6 assignment browser checks passed**, covering persistence, cross-account visibility, reassignment, unassignment, and existing features.
- **Milestone 10 deletion UI:** `src/api/issues.ts` and `src/api/projects.ts` include CSRF-protected `deleteIssue()` and `deleteProject()` functions that expect 204 with no JSON response body. The issue details Properties panel contains an owner-only Delete issue control, confirmed using project memberships and `/api/auth/me`; successful deletion navigates back to its project. `ProjectDetails.tsx` adds an owner-only Delete project section, then navigates to `/projects` on success. Both use a shared `DeleteConfirmationDialog.tsx` and `.css` built around the native `<dialog>` element. The issue modal provides Cancel/Delete issue; the project modal requires exact project-name entry before enabling Delete project. Both disable submission while busy, surface errors, and allow canceling/Escape outside an active deletion. Backend authorization is authoritative even if the control is hidden client-side.
- **First-pass visual system:** global `src/index.css`, `AppShell.css`, and per-component styles implement a restrained light background, white cards/tables, slate buttons, blue links, consistent headings and form controls, status pills, and responsive grids. The prior Vite starter theme was removed. No racing-themed logo has been incorporated into the application yet.
- **Verification:** Milestone 7 frontend build/lint and browser workflows passed; login/registration verified and committed. Milestone 8 drag/drop behavior, optimistic state updates, backend persistence, build, and lint were verified and committed as `84d1fa4`. For Milestone 9, user confirmed **all 10/10 manual browser checks**, covering case-insensitive partial title search, each status/priority filter, assignee/Unassigned, combined filters, List/Board switching, clearing, no-results state, filtered drag/drop with persistence after refresh, and **`npm run build` plus `npm run lint` passing**. No frontend automated tests have been added yet.

**Current limitations:** direct inline issue property editing (the existing explicit Edit form was intentionally retained), richer member controls (removal/invitations/role changes/ownership transfer), message editing/deletion, realtime discussions, notifications, and frontend automated tests remain unimplemented. The assignment form still requires an explicit Save action by deliberate choice. New issue creation currently accepts title/description only and defaults to To do / Medium by design. Board ordering is computed, not manually persisted; keyboard/touch drag accessibility and mobile layout need dedicated verification before 1.0. API error handling can be improved; BrowserRouter production deployment requires SPA fallback routing in addition to the `/api` proxy.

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

## Milestone 6 — Membership and Assignments (committed as `778e114`)

- Added `AddProjectMemberRequest`, `ProjectMembershipService`, `ProjectMembershipQueryService`, `ProjectMemberResponse`, and `ProjectMembershipController` GET/POST endpoints. Extended membership repository derived queries to inspect role, check membership, and list memberships.
- **Owner-managed membership:** only owners may add registered users; new users receive MEMBER role, duplicate memberships are rejected, and all members can view the roster. Role enforcement happens on the backend, not merely by hiding UI controls.
- Added **14 membership integration tests** in `ProjectMembershipIntegrationTest`; suite rose from 53 to **67 tests passed** (0 failures/errors). Frontend added `src/api/projectMembers.ts`, `ProjectMembers.tsx` inside project details. User verified **8/8 membership browser checks** with distinct accounts, including cross-account project/discussion access and owner-only add form.
- Added Flyway V6 nullable `issues.assignee_id` FK and index, plus `Issue.assignee` and `assignTo(User)`. Extended `IssueResponse` to include nullable `assigneeId` and `assigneeName`; updated constructors in creation, retrieval and issue update paths.
- Added `IssueAssignmentService` and `AssignIssueRequest` with `PATCH /api/projects/{projectId}/issues/{issueId}/assignee`, supporting assignment to a project member and clearing to null. Both owners and members can assign at this stage. Existing fields are not modified by this endpoint.
- Added **10 assignment integration tests** in `IssueAssignmentIntegrationTest`; suite rose from 67 to **77 tests passed** (0 failures/errors) at 20:33 PST on December 20, 2026.
- Frontend extended `src/api/issues.ts` and added `IssueAssignment.tsx` to individual issue details. User verified **9/9 assignment browser checks**: initial display, member selector, assignment, immediate updates, refresh persistence, cross-account visibility, reassignment, unassignment, and editing/discussion regression.
- **Committed to `main` as `778e114` — `Implement project membership and issue assignments`.** The latest specifically documented backend test run is 77 passed on December 20; no later `clean verify` result is asserted here.

## Milestone 7 — First UI Design Pass (committed as `c2af669`, with auth follow-up `fed8410`)

- Introduced `AppShell` with consistent top bar, Home/Projects navigation, persistent project shortcuts, and selected-state styling.
- Added a simple Home dashboard with project count; redesigned the `/projects` listing into responsive project cards while retaining inline project creation.
- Simplified the individual project page to a clear project header, compact issue table (status/priority/assignee), and styled project membership table/form.
- Converted individual issue details into a two-column workspace: description + chronological discussion on the left; status, priority, member assignment and creator metadata on the right. Existing edit, assignment and posting APIs and behavior were retained.
- Moved issue creation out of `ProjectDetails` to `/projects/:projectId/issues/new`. The issue list now has a **+ New Issue** button; the dedicated page reuses `CreateIssueForm`, offers Back/Cancel navigation, and redirects to the project after successful creation.
- Added component-specific styles and mobile-responsive layouts. Visual direction: neutral white/light-gray surfaces, restrained slate buttons, blue links, and uncluttered form/table presentation.
- **Verification confirmed by user:** frontend build and lint pass; new issue creation/redirect and table appearance work; existing issue editing, assignment and discussion remain functional. This was a frontend-only milestone; existing backend test baseline remains 77 passing.
- **Committed:** `c2af669` — `Complete first UI design pass` (25 files changed; clean working tree reported). Follow-up `fed8410` — `Redesign authentication pages` implemented a login-first centered card, shared `Auth.css`, and registration toggle; user verified both views and login. Both commits are on `main`.

## Milestone 8 — Interactive Kanban Board (committed as `84d1fa4`)

- Added a List/Board toggle using one set of issues retrieved by `IssueList.tsx`; `IssueBoard.tsx` groups cards by their existing status (`TODO`, `IN_PROGRESS`, `DONE`) with counts and links to issue details.
- Board sorts each status column by High, Medium, Low; ties are ordered oldest first by `createdAt`, with ID as the final tiebreaker. No manual within-column ordering is stored.
- Implemented a dedicated CSRF-protected, authenticated `PATCH /api/projects/{projectId}/issues/{issueId}/status` endpoint. `UpdateIssueStatusRequest` validates required enum input, and `IssueUpdateService` enforces the same project membership and issue/project isolation as full editing, without overwriting other issue fields.
- Added **nine** status endpoint integration tests; the full backend suite passed **86/86** on December 21, 2026, 18:37 PST.
- Implemented dnd-kit drag/drop across status columns with visual target highlighting, controlled status updates, and no dependency on stored column order. After testing and debugging the built-in feedback and custom overlay approaches in Firefox, retained the **working default-feedback** implementation and disabled its drop animation.
- Added **optimistic UI updates** in `IssueList.tsx`: card changes column immediately, backend confirms, and errors restore the original issue and display a message. Users reported the final interaction worked correctly. The per-card status dropdown was removed to keep the board clean; issue details still support status editing.
- **Final cleanup and commit:** removed temporary debug logging and plugin; frontend build/lint passed; later browser regression testing confirmed filtered drag/drop and status persistence. **Committed to `main` as `84d1fa4` — `Implement interactive Kanban board`.**

## Milestone 9 — Issue Filtering and Search (committed as `1a5fdc7`)

- Added shared **client-side** filtering in `IssueList.tsx` for both List and Board. One fetch via `getIssues(projectId)` remains the source of truth; filter changes do not make additional API requests.
- **Title search:** case-insensitive partial match after trimming search text. **Status:** All / To do / In progress / Done. **Priority:** All / High / Medium / Low. **Assignee:** All / Unassigned / current assignee IDs found in the loaded issue data. Filters combine with logical AND.
- Added `IssueList.css` styles for a responsive filter panel and search/select controls, a `Showing X of Y issues` count, a Clear filters action, and a dedicated no-matches message.
- Preserved List/Board switching and Milestone 8's optimistic drag-and-drop status workflow. When a status filter is active, moving an issue to a different status may remove it from visible results; that is expected, not data loss. Persisted changes were confirmed after refreshing.
- **User confirmed all 10/10 functional verification checks passed:** title search with partial/case-insensitive matching; status filtering; priority filtering; assignee including Unassigned; combining filters; switching List/Board; clearing filters; no-results message; drag/drop while filters are active with persisted status after refresh; and frontend `npm run build` and `npm run lint`.
- **No backend changes or migrations.** Backend test baseline remains the previous **86 passing tests** from Milestone 8 (December 21). New frontend automated tests remain part of Milestone 11. **Committed to `main` as `1a5fdc7` — `Implement issue filtering and search`.**

## Milestone 10 — Issue and Project Deletion (implemented; pending final checks and commit)

- The scope was intentionally narrowed: retain the existing Edit issue form and Save assignment button. Add permanent deletion of issues and projects, restricted to project `OWNER`.
- Backend added transactional `IssueDeletionService` and `ProjectDeletionService`, repository bulk deletes for dependent messages/issues/memberships, and DELETE endpoints returning 204. Existing schema and user records are preserved. Authorization: MEMBER 403, nonmember 404. Owner-only permissions apply server-side.
- Added **8 issue deletion** and **8 project deletion** integration tests. Full backend suite passed **102 tests, 0 failures/errors**, at 19:51 PST on December 21, 2026.
- Frontend added CSRF-protected `deleteIssue` and `deleteProject` API functions, owner-only controls on IssueDetails and ProjectDetails, and shared `DeleteConfirmationDialog` using a native modal. Issues require a basic destructive-action confirmation; projects require typing the exact project name. Successful deletion navigates back to the project or `/projects`, respectively.
- User confirmed issue deletion works and redirects; the new custom issue dialog looks and works well. User subsequently reported the project-deletion interface looks good. **Final M10 `npm run build`, `npm run lint`, and deletion/sidebar-refresh regression checks need explicit confirmation before milestone commit.**
- **No Milestone 10 Git commit reported yet.**

## Roadmap to IssueTrack 1.0

1. **Close Milestone 10:** confirm frontend build/lint and project deletion refresh behavior, replace this handoff document, inspect/stage changes, and commit. Do not assert a hash until reported.
2. **Milestone 11 — Frontend Testing and CI:** meaningful automated UI tests for critical workflows, plus GitHub Actions for backend tests, frontend build, and lint.
3. **Milestone 12 — Deployment and Official 1.0 MVP Release:** production configuration/security, deployable instance, README/architecture/screenshots, release verification, and tag `v1.0.0`. This is the planned endpoint of primary IssueTrack development; enhancements afterward are optional.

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
