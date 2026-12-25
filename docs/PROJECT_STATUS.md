# IssueTrack — Project Status and Handoff

- **Last updated:** December 24, 2026 (PST)
- **Branch:** `main`; latest explicitly observed synchronized local/remote commit is `792f9a9` (browser title and racing flag favicon), before the README and screenshot work on December 24.
- **Current milestone:** **Milestone 12 — Deployment and Official 1.0 MVP Release (release closeout).** IssueTrack was successfully deployed publicly on the Raspberry Pi on December 23. Public HTTPS, the login page, production cookie attributes, restricted ingress, database connection privileges, and Flyway validation were verified. The application is intentionally hosted on demand; it may be offline when the Pi is powered off or Funnel is disabled.
- **Latest backend verification:** `.\mvnw.cmd clean verify` — **BUILD SUCCESS**, December 23, 2026, 19:56 PST. The new authentication rate-limiting tests independently passed **6/6** (4 unit, 2 integration; 0 failures/errors). The exact full-suite total was not supplied; the earlier confirmed baseline was 102 passing on December 21.
- **CI and frontend:** `.github/workflows/ci.yml` was reviewed on December 24; it runs backend verification and frontend tests, lint, and build on pushes, pull requests, and manual dispatch. Confirm the actual latest GitHub Actions result before tagging. Historical milestone verification remains below.
- **Immediate next action:** Verify README screenshot paths and a clean intended diff, commit the documentation, confirm both CI jobs pass, and publish the annotated `v1.0.0` Git tag and GitHub release. No major feature additions are planned. The tag has not yet been created in the supplied record.

> **Current versus historical status:** Prior milestones below retain their original implementation history and verification evidence. Milestone 12 is the active stage; do not resume work at Milestone 10 merely because an old milestone note lacks a commit hash.

> This is a maintained handoff note, not a substitute for the code. When implementation and this file disagree, inspect the repository and update this file.

## Purpose and scope

IssueTrack is a **lightweight collaborative issue tracker**, inspired primarily by Jira's structured issue tracking and informed by Asana's approachable project navigation, task lists, and eventual board view. It should support a variety of projects without becoming a wholesale clone of either product. The goal is a **small, complete, well-engineered software engineering portfolio application**. Prioritize working end-to-end features, clear separation of concerns, relational modeling, authorization, meaningful tests, and deliberate design decisions. Avoid unnecessary infrastructure and feature sprawl.

**Design decisions:** Develop **vertical slices** end to end across repository, service, controller, API/client, frontend components, and tests. Use the term **issue** for work items. Start with straightforward statuses, priorities, and assignments; include both list and board views later. Prioritize functionality before elaborate visual polish. **Each issue contains one continuous, chronological Slack-like discussion** with author, message body, and timestamp (Milestone 5). Nested reply threads and real-time chat are deferred. **Milestone 7 delivered a cohesive first UI pass**: neutral light styling, persistent app shell and project sidebar, compact lists, a two-column issue workspace, a dedicated issue creation page, and a centered login/registration experience. **Milestone 8 added a List/Board toggle and an interactive drag-and-drop Kanban board**, backed by a narrow status-update endpoint. **Milestone 9 added shared client-side title search and status, priority, and assignee filters for both views. Milestone 10 adds owner-only permanent deletion of issues and projects, with transactional cleanup, integration tests, and a reusable confirmation dialog.** Issue creation still defaults to `TODO` / `MEDIUM`; customizing those during creation was intentionally deferred.

## Stack and environment

- **Backend:** Java (Maven target 21), Spring Boot **4.1.2**, Spring MVC, Spring Security, Spring Data JPA, Hibernate, Maven wrapper.
- **Database:** PostgreSQL **17** running in Docker Compose, Flyway versioned migrations.
- **Frontend:** React + TypeScript + Vite **8.4.4**, ESLint, npm; **React Router** (`react-router`, Declarative Mode with `BrowserRouter`); **dnd-kit** (`@dnd-kit/react`, `@dnd-kit/dom`, plus collision utilities) for Kanban dragging. Vite project scaffolded with `react-ts`; Vite DevTools was declined.
- **Local tooling:** Windows PowerShell, VS Code, Node.js **26.15.1**, npm **11.21.3**, IntelliJ IDEA. Prefer VS Code for source edits; use the console for builds, tests, Git, and Raspberry Pi administration.
- **Repository root:** `D:\projects\IssueTrack`.
- **Backend directory:** `issuetrack-backend`; dev API `http://localhost:8080`.
- **Frontend directory:** `issuetrack-frontend`; Vite dev app `http://localhost:5173`.
- **Databases:** normal development DB `issuetrack`; separate automated test DB `issuetrack_test` on the same Postgres container.
- **Secrets:** repo-root `.env` is recorded as Git-ignored and defines `ISSUETRACK_DB_PASSWORD`. Do **not** commit or paste real secrets into source files. Recheck ignore rules and tracked files before release. The Pi has its own `.env` containing distinct `ISSUETRACK_DB_PASSWORD` (database administration) and `ISSUETRACK_APP_DB_PASSWORD` (application role) values. Use local development credentials in the Windows test environment.
- **Production host:** Raspberry Pi `homelab` (ARM64), Docker Compose project `issuetrack-prod`; PostgreSQL data bind-mounted under `/mnt/ssd/issuetrack/postgres`; Spring Boot backend and Caddy-served frontend. Frontend host port is bound to `127.0.0.1:8088` only; public HTTPS via Tailscale Funnel is available on demand. See Milestone 12 below.

### PowerShell: load the backend's database password

From `D:\projects\IssueTrack\issuetrack-backend`, load the local Compose environment without printing credentials:

```powershell
Remove-Item Env:ISSUETRACK_DB_PASSWORD -ErrorAction SilentlyContinue

$entry = docker compose -f ..\compose.yaml --env-file ..\.env config --environment |
    Where-Object { $_ -like 'ISSUETRACK_DB_PASSWORD=*' } |
    Select-Object -First 1

if ($entry -and $entry.Length -gt 'ISSUETRACK_DB_PASSWORD='.Length) {
    $env:ISSUETRACK_DB_PASSWORD = ($entry -split '=', 2)[1]
    Write-Host "Database password loaded."
} else {
    Write-Error "Database password not found."
}
```

Maven does not automatically load Compose's `.env` file. Environment variables are per-process; use the same console to run Maven, or reload the variable in a new console. Do not run the Compose environment-printing command unfiltered or paste its raw output. This procedure resolved a PostgreSQL `28P01` authentication failure while running the new integration tests on December 23. It did not require changing database credentials.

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

`issuetrack-backend/src/test/resources/application.properties` targets `jdbc:postgresql://localhost:5432/issuetrack_test`. Confirm this destination in Flyway/Hibernate startup output after changes to test configuration. Integration tests use unique user emails to avoid collisions; confirm test-data cleanup/rollback behavior from the test source before assuming records are removed between runs. **Historical verification:** at the December 21 snapshot, frontend workflows had been tested manually in the browser, plus build/lint; the December 24 CI workflow review confirms automated frontend tests run via `npm test`, alongside lint and build; the latest run result and test count have not been independently confirmed in this handoff. The full backend `clean verify` passed on December 23 after authentication hardening.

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

- `POST /api/auth/register` is public and deliberately CSRF-exempt. During Milestone 12 review, the exemption was retained: registration accepts a JSON request, creates an unprivileged account, does not log the user in, and does not modify existing authenticated users' resources. Automated account creation is addressed by the new registration rate limiter; CSRF protection is not a bot defense.
- Validates email (required, email format, max 320 characters), display name (required, max 100 characters), and password (required, min 12 characters); normalizes email; rejects duplicate email with HTTP 409. The 12-character minimum is unchanged in this release work; a potential increase to 15 was discussed but not implemented.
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
- Milestone 12 explicitly configures HttpOnly, SameSite=Lax, 30-minute inactivity timeout and cookie-only session tracking in `application.properties`. `application-prod.properties` requires Secure session cookies when the `prod` profile is active. The production profile is now active on the Pi. HTTPS access and `Secure; HttpOnly; SameSite=Lax` were verified via Tailscale Serve before enabling Funnel.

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

### Issue and project deletion — Milestone 10 implemented (later commit not verified here)

- `DELETE /api/projects/{projectId}/issues/{issueId}` calls `IssueDeletionService.deleteIssue`. In a transaction, it verifies the requesting user's `ProjectMembership` role is `OWNER`, confirms the issue belongs to the given project, bulk-deletes issue discussion messages, and removes the issue. Success returns HTTP 204. Members get 403, nonmembers get 404, and cross-project issue IDs cannot be used for deletion.
- `DELETE /api/projects/{id}` calls `ProjectDeletionService.deleteProject`. In a transaction, it verifies `OWNER` and then deletes issue messages for that project, all its issues, all project memberships, and finally the project. This preserves user accounts and unrelated projects. Success returns HTTP 204; MEMBER gets 403, nonmember gets 404.
- Added `IssueMessageRepository.deleteForIssue` and `deleteForProject`, `IssueRepository.deleteForProject`, and `ProjectMembershipRepository.deleteForProject` using explicit JPQL bulk-delete queries in dependency order. Existing Flyway foreign keys have no automatic `ON DELETE CASCADE`; no migration or entity relationship cascade was added.
- Existing Spring Security authentication and CSRF apply to both DELETE endpoints.
- `IssueDeletionIntegrationTest` adds **8** integration tests covering successful issue/message cleanup and unrelated record preservation, empty discussions, owner/member/nonmember, wrong-project ID, missing issue, authentication and CSRF.
- `ProjectDeletionIntegrationTest` adds **8** integration tests covering related records and user preservation, empty projects, owner/member/nonmember, owner of unrelated project, missing project, authentication and CSRF.
- The full suite passed **102/102 tests**, 0 failures/errors, on December 21, 2026, 19:51 PST.

### Authentication rate limiting — Milestone 12 (implemented, tested, and deployed)

- Added Bucket4j (`com.bucket4j:bucket4j_jdk17-core:8.23.0`) and Caffeine (Spring Boot-managed version) to `issuetrack-backend/pom.xml`. No database migration, Redis, or additional container is required.
- `AuthenticationRateLimiter` uses in-memory token buckets for login per normalized email, global login, and global registration. All attempts reaching the limiter count, not just unsuccessful attempts. A denied account-level request refunds the consumed global login token.
- `AuthenticationRateLimitFilter` is explicitly registered by `SecurityConfig` before `UsernamePasswordAuthenticationFilter`; it applies to POST `/api/auth/login` and POST `/api/auth/register`. Existing login/logout CSRF and resource authorization remain unchanged. Registration retains its existing CSRF exemption.
- Allowed requests continue through normal authentication or registration. Excess requests receive HTTP 429 with a JSON error message and `Retry-After` header; blocked registration is rejected before database persistence.
- Initial configuration in `application.properties`: account login capacity 5, greedy refill 5 per 5 minutes; global login capacity 30, refill 30 per minute; global registration capacity 5, refill 5 per 5 minutes. Configuration keys are under `issuetrack.security.rate-limit.*`, and the filter is enabled by default.
- Caffeine bounds account buckets to 10,000 entries and expires inactive buckets after twice the configured account window (10 minutes at defaults). State is temporary, resets on restart, and suits the single-instance deployment. Shared global quotas may temporarily affect legitimate users when exhausted; there is no permanent account lockout. This is targeted authentication throttling, not a full DDoS defense; per-client/IP limits require verification of the trusted Funnel/Caddy forwarding chain before reliance.
- `src/test/resources/application.properties` disables shared authentication quotas for unrelated integration tests. `AuthenticationRateLimitIntegrationTest` explicitly enables throttling and uses smaller quotas with independent login and registration budgets.
- `AuthenticationRateLimiterTest` (4 tests) covers normalized email/account limit, global login limit, refund behavior, and independent registration quota. `AuthenticationRateLimitIntegrationTest` (2 tests) verifies 401 within allowance, account/global 429 including retry headers, another account's successful login, CSRF rejection, unaffected token retrieval, registration success and throttling, and no persistence on rejected registration.
- Both new test classes passed together (6/6, 0 failures/errors) December 23, 19:55 PST; full `clean verify` returned BUILD SUCCESS at 19:56 PST. The security changes were committed in `f345d2c` and subsequently rebuilt and deployed on the Pi; production throttling was not separately exercised against the public URL.

### Backend automated tests — historical baseline and latest verification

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

- `AuthenticationRateLimiterTest`: 4 unit tests for rate-limit logic.
- `AuthenticationRateLimitIntegrationTest`: 2 integration tests exercising the live Spring Security request path, login/account/global allowances, CSRF, HTTP 429, retry headers, and rejected registration without persistence.

**Historical baseline:** 102 tests passed, 0 failures/errors, BUILD SUCCESS on December 21, 2026 at 19:51 PST (`.\mvnw.cmd test`). **Latest:** all 6 new rate-limiting tests passed December 23 at 19:55 PST; the subsequent full `.\mvnw.cmd clean verify` returned BUILD SUCCESS at 19:56 PST. The exact full-suite count was not included in the supplied output, so no new aggregate count is asserted. Test integration emails are unique, and tests use the separate `issuetrack_test` database.

## Implemented frontend — historical feature record through Milestone 10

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
- **First-pass visual system:** global `src/index.css`, `AppShell.css`, and per-component styles implement a restrained light background, white cards/tables, slate buttons, blue links, consistent headings and form controls, status pills, and responsive grids. The prior Vite starter theme was removed. Racing-themed branding was later added; the browser title `IssueTrack` and racing flag favicon (`public/finish-flag.png`) were deployed and confirmed visually by the user on December 23.
- **Verification:** Milestone 7 frontend build/lint and browser workflows passed; login/registration verified and committed. Milestone 8 drag/drop behavior, optimistic state updates, backend persistence, build, and lint were verified and committed as `84d1fa4`. For Milestone 9, user confirmed **all 10/10 manual browser checks**, covering case-insensitive partial title search, each status/priority filter, assignee/Unassigned, combined filters, List/Board switching, clearing, no-results state, filtered drag/drop with persistence after refresh, and **`npm run build` plus `npm run lint` passing**. No frontend automated tests had been recorded at the December 21 snapshot; the later Milestone 11 test/CI status requires reconciliation with the current repository.

**Historical scope and limitations:** direct inline issue property editing (the existing explicit Edit form was intentionally retained), richer member controls (removal/invitations/role changes/ownership transfer), message editing/deletion, realtime discussions and notifications were intentionally deferred. The assignment form uses an explicit Save action by design. New issue creation accepts title/description only and defaults to To do / Medium. Board ordering is computed, not manually persisted; verify keyboard/touch drag accessibility and mobile layout before 1.0. API error handling can be improved. Production uses Caddy with an SPA fallback and `/api/*` reverse proxy; the published host port is loopback-only, with public HTTPS provided by Tailscale Funnel on demand. The CI workflow is present and reviewed; verify its latest run before release.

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
- **Committed to `main` as `778e114` — `Implement project membership and issue assignments`.** At that milestone checkpoint, the backend suite had 77 passing tests on December 20.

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

## Milestone 10 — Issue and Project Deletion (implemented; historical verification record)

- The scope was intentionally narrowed: retain the existing Edit issue form and Save assignment button. Add permanent deletion of issues and projects, restricted to project `OWNER`.
- Backend added transactional `IssueDeletionService` and `ProjectDeletionService`, repository bulk deletes for dependent messages/issues/memberships, and DELETE endpoints returning 204. Existing schema and user records are preserved. Authorization: MEMBER 403, nonmember 404. Owner-only permissions apply server-side.
- Added **8 issue deletion** and **8 project deletion** integration tests. Full backend suite passed **102 tests, 0 failures/errors**, at 19:51 PST on December 21, 2026.
- Frontend added CSRF-protected `deleteIssue` and `deleteProject` API functions, owner-only controls on IssueDetails and ProjectDetails, and shared `DeleteConfirmationDialog` using a native modal. Issues require a basic destructive-action confirmation; projects require typing the exact project name. Successful deletion navigates back to the project or `/projects`, respectively.
- User confirmed issue deletion works and redirects; the new custom issue dialog looks and works well. User subsequently reported the project-deletion interface looks good. **At the December 21 handoff, the final M10 build/lint and deletion/sidebar-refresh regression evidence had not yet been captured.** Check the later Git/CI history for these results; do not return to M10 development merely because the historical note is incomplete.
- The exact later Milestone 10 commit hash is not present in the supplied record. Reconcile from Git history; the project has since progressed to deployment.

## Milestone 11 — Frontend Testing and CI (workflow implemented)

- `.github/workflows/ci.yml` (`IssueTrack CI`) was reviewed on December 24. It runs on pushes to `main`, pull requests targeting `main`, and manual dispatch, with `contents: read` permissions.
- Backend job: Ubuntu runner, PostgreSQL 17 service with a dedicated `issuetrack_test` database, non-production CI-only test credentials, Temurin Java 21, Maven cache, and `./mvnw --batch-mode --no-transfer-progress clean verify`.
- Frontend job: Ubuntu runner, Node.js 24, npm cache, `npm ci`, `npm test`, `npm run lint`, and `npm run build`.
- No CI job directly deploys production. Automated validation is distinct from production release approval.
- The exact Milestone 11 commit, frontend test count, and latest successful workflow result have not been supplied. The workflow itself is implemented; confirm both jobs are green before publishing `v1.0.0`.

## Milestone 12 — Deployment and Official 1.0 MVP Release (release closeout)

### Production deployment — public HTTPS verified December 23, 2026

- IssueTrack was deployed to Raspberry Pi `homelab` on December 22 using Docker Compose and ARM64-compatible images; Compose project `issuetrack-prod`.
- PostgreSQL 17 (`issuetrack-prod-db-1`), Spring Boot (`issuetrack-prod-backend-1`), and Caddy/React (`issuetrack-prod-frontend-1`) were observed running on December 23. PostgreSQL reported healthy. All three use `restart: unless-stopped`; automatic container startup after a power cycle was observed before the HTTPS cutover.
- Only Caddy publishes a host port: `127.0.0.1:8088:80` (Docker Engine 29.10.2 verified). PostgreSQL 5432 and backend 8080 are internal Docker ports. Caddy serves `/srv`, reverse proxies `/api/*` to `backend:8080`, and falls back to `index.html` for frontend routes.
- PostgreSQL data binds to `/mnt/ssd/issuetrack/postgres` with `create_host_path: false`, plus a read-only `.ssd-mounted` marker bind to avoid accidentally starting against absent SSD storage. The Pi's `.env` and production Compose file were observed with owner-only permissions before later updates.
- SSH via `homelab.local` worked. The LAN IPv4 address changed from 192.168.4.28 to 192.168.4.31; verify with `hostname -I` on the Pi if necessary. SCP using the direct LAN IP worked when hostname-based SCP stalled. LAN HTTP on port 8088 is no longer the normal entry point after the loopback change. Docker commands on the Pi use `sudo` rather than widening Docker socket access.
- Tailscale was installed natively on the Pi, connected using a personal account with device name `issuetrack`, and `tailscaled` was confirmed enabled at boot. Private HTTPS was first tested using Tailscale Serve, then public HTTPS was enabled using `sudo tailscale funnel --bg http://127.0.0.1:8088`. No router port forwarding was configured for IssueTrack.
- Public demo URL: **https://issuetrack.tail3966b6.ts.net/**. The Funnel status explicitly reported `Funnel on`, and a remote browser independently displayed the IssueTrack login page over HTTPS. The user later confirmed the updated tab title and PNG racing flag favicon looked good. A complete signed-in CRUD regression on the public HTTPS deployment was not explicitly performed in the supplied record.
- The public demo is **on demand**, not an always-on commercial service. The user intends to power off the Pi when not in use. Persistent Funnel and Docker restart settings should restore access on boot if the SSD mounts, the Pi has internet connectivity, and Tailscale authentication remains valid. A public post-reboot end-to-end test has not been recorded. Use `sudo poweroff` for graceful shutdown.
- SSH, PostgreSQL and the Spring Boot port are not exposed by Funnel. Funnel is not a substitute for application security or LAN isolation; separating the Pi from personal devices remains an optional further safeguard. A certificate hostname is public, and the demo should not store confidential data.

#### On-demand public access (Pi)

```bash
# Enable public HTTPS when demonstrating IssueTrack
sudo tailscale funnel --bg http://127.0.0.1:8088

# Confirm the proxy status
sudo tailscale funnel status

# Take the public demo offline without stopping Docker
sudo tailscale funnel --https=443 off

# Check host services and the application
systemctl is-enabled docker tailscaled
cd ~/IssueTrack
sudo docker compose -f compose.prod.yaml ps
```

### PostgreSQL backup and recovery — implemented and tested December 23, 2026

- Created a native PostgreSQL custom-format compressed archive using `pg_dump -Fc`. Initial backup was approximately 17 KB; current storage usage is negligible.
- Successfully restored the initial dump into an isolated PostgreSQL 17 container (`issuetrack-restore-test`, `--network none`, no published ports, separate temporary storage). All six tables and their ownership restored without errors. Production remained unchanged; the temporary container was stopped after verification.
- Restored and production row counts matched: users 1, projects 1, issues 1, issue_messages 0, project_memberships 1, flyway_schema_history 6. This was an archive restoration and row-count sanity check, not a full simulated production outage.
- Installed the root-managed backup script `/usr/local/sbin/issuetrack-backup`. It performs a compressed dump, verifies archive listing readability with `pg_restore --list`, atomically moves a successful temporary archive into place, and retains the four newest **weekly** backups only. Manual backups are separate and are not automatically pruned.
- Scheduled backups are stored in `/var/backups/issuetrack` with restricted permissions (directory 700, files 600). The initial manual archive was stored in `~/issuetrack-backups`. The latter resides on the Pi's SD-card root filesystem, which had about 50 GB available during setup. Local backups on a separate physical device within the Pi are helpful but do not replace off-device copies.
- Installed `issuetrack-backup.service` and `issuetrack-backup.timer` in `/etc/systemd/system`. The service waits for the database container health check (up to 120 seconds) before dumping. The timer runs Sunday at 03:00 Pi local time, `Persistent=true` to catch missed schedules following downtime. This catches up missed timer events, not necessarily failed backup attempts.
- The script ran successfully when invoked directly and through the systemd service. Timer listing showed the next scheduled execution Sunday, December 27, 2026 at 03:00 PST. At this checkpoint, the first automatic timer-triggered execution had not yet occurred.
- Copied the original successfully restored backup to the Windows development machine at `%USERPROFILE%\IssueTrack-Backups\issuetrack-2026-12-23_185550.dump` via SCP. Its SHA-256 hash matched the Pi's original exactly. Off-device copying is currently manual; repeat occasionally and before important releases. Never commit backup archives or real user data.

#### Backup operations (Pi)

```bash
# Manual backup before a production release or migration
sudo /usr/local/sbin/issuetrack-backup

# Scheduled backup status and recent logs
sudo systemctl list-timers --all issuetrack-backup.timer
sudo journalctl -u issuetrack-backup.service -n 15 --no-pager

# List backup archives (root-managed storage)
sudo ls -lh /var/backups/issuetrack
```

For a recovery rehearsal, start a **separate** PostgreSQL 17 container with the `issuetrack` administrative role and database, fresh temporary credentials, no published ports and `--network none`. The initial verified archive predates the application ownership change. For a later archive containing objects owned by `issuetrack_app`, create the non-superuser application role in the isolated server before restoring ownership, and set the database owner to `issuetrack_app`; an ordinary `pg_dump` does not recreate cluster roles. Wait for readiness, restore the selected archive with `pg_restore --exit-on-error -U issuetrack -d issuetrack`, verify table/sequence ownership, row counts, and application connectivity, and remove the temporary container when finished. The new role-aware restoration procedure has not yet been rehearsed. Root-managed archive files must be read with appropriate permissions. Never restore a dump directly into the active production database while the application is accepting writes. A real recovery requires an explicit maintenance/rollback plan, protection of existing data, and final application verification.

### Security review and completed development changes — December 23, 2026

- Reviewed `SecurityConfig`, `PasswordConfig`, `UserRegistrationService`, `RegistrationController`, `RegistrationRequest`, `DatabaseUserDetailsService`, `CsrfController` and the frontend authentication API. Password hashing with Spring Security's delegating BCrypt encoder, validation, credential retrieval, DTO response and same-origin session/CSRF design were found sound for the existing architecture.
- Reviewed `ProjectController`, `ProjectQueryService`, `ProjectMembershipRepository`, and `ProjectDeletionService`. Project identity comes from Spring Security; retrieval queries require matching membership; project deletion verifies the OWNER role before destructive operations. Previous milestone integration tests cover additional project/issue membership, association, role, authentication and CSRF boundaries. The user chose not to repeat a file-by-file review of every service; final production regression verification remains required. This is a scoped review, not an assertion of exhaustive penetration testing or absence of vulnerabilities.
- Preserved the deliberate registration CSRF exemption after evaluating the unauthenticated JSON registration flow. Prioritized automated authentication attempts and account creation rather than rewriting working security code.
- Added explicit session security to `application.properties`: `server.servlet.session.cookie.http-only=true`, `server.servlet.session.cookie.same-site=lax`, `server.servlet.session.timeout=30m`, `server.servlet.session.tracking-modes=cookie`.
- Added `application-prod.properties` with `server.servlet.session.cookie.secure=true`. The `prod` profile was activated with `SPRING_PROFILES_ACTIVE: prod` in the production backend environment. Spring startup output confirmed the active profile. The CSRF endpoint returned HTTP 200 with `JSESSIONID` attributes `Secure; HttpOnly; SameSite=Lax` on loopback and again over private Tailscale HTTPS. The protected `/api/auth/me` endpoint returned 401 without authentication. Public signed-in login/logout behavior remains an unrecorded regression check.
- Implemented and tested authentication rate limiting using Bucket4j and Caffeine, as detailed in the backend features/test sections. Default limits are 5 per-account login attempts per 5 minutes (greedy refill), 30 global login attempts per minute, and 5 global registrations per 5 minutes. The filter can be configured; production should keep it enabled. Existing general integration tests disable quotas while dedicated tests enable them.
- New rate-limiting tests: 6/6 passed, 0 failures/errors; full backend `clean verify`: BUILD SUCCESS, December 23, 19:56 PST. No new total suite count was supplied.
- Security changes committed in `f345d2c` and deployed with subsequent Compose updates. The rebuilt backend started, Hikari obtained 10 connections, Flyway successfully validated all six migrations, and Hibernate initialized. Private HTTPS smoke checks passed; an independent external browser verified public login-page accessibility. No exhaustive public penetration or load test was performed.

### PostgreSQL least-privilege role — implemented and verified December 23

- The original bootstrap user `issuetrack` was observed to have PostgreSQL superuser privileges. Retain it for administration and the existing backup script, not normal application connections.
- Created `issuetrack_app` with LOGIN, NOSUPERUSER, NOCREATEDB, NOCREATEROLE, NOREPLICATION, NOBYPASSRLS and a separate password. Verified password authentication over TCP and all five elevated privilege flags `false`.
- In a transaction with a 5-second lock timeout, transferred database ownership and the six public tables (including `flyway_schema_history`) to `issuetrack_app`; verified catalog ownership of all six tables and five dependent sequences. `public` is owned by `pg_database_owner`. No data was deleted. The existing verified backup was taken prior to the ownership change; the user declined an additional pre-change backup.
- `compose.prod.yaml` keeps `POSTGRES_USER: issuetrack` for database administration and health checks. The backend uses `SPRING_DATASOURCE_USERNAME: issuetrack_app` and maps `ISSUETRACK_DB_PASSWORD` to `${ISSUETRACK_APP_DB_PASSWORD:?Application database password is required}`. The original administrative password remains in its own environment variable. Never print either password or commit `.env`.
- Rebuilt the backend, verified all six Flyway migrations and queried `pg_stat_activity`: ten PostgreSQL JDBC connections under `issuetrack_app`. The application role deliberately owns its database and can perform Flyway DDL; it is not a strictly CRUD-only runtime role. Separate runtime and migration credentials are deferred for this portfolio scope.

### Release management and operations

- Security/release commit history observed on `main`: `f345d2c` authentication hardening and deployment documentation; `5f6e1ae` Compose whitespace; `9fd4572` non-superuser production role; `c872cb5` loopback ingress and secure-session-cookie profile; `31a0c6d` correct backend profile placement; `3879773`, `eb04c21`, and `792f9a9` tab title/favicon updates. At the December 24 start, local `main` and `origin/main` both referenced `792f9a9`.
- Review any redundant `SPRING_PROFILES_ACTIVE: prod` under the `db` service if still present; only the backend needs it. The backend's profile was independently verified active.
- Manual approved pull-based deployment was successfully exercised on the Pi after pushes. Normal pushes validate through CI but do not deploy automatically. No dedicated automated approval/deployment system is necessary for the on-demand portfolio demonstration.
- Before a future release: confirm intended commit and green CI; take an explicit backup for database-affecting changes; ensure the Pi working tree is clean and SSD is mounted. Pull the approved revision using `git pull --ff-only origin main` (or checkout an explicitly approved immutable tag/commit when reproducibility matters). Validate with `sudo docker compose -f compose.prod.yaml config --quiet` to avoid printing secrets. Rebuild only changed services where appropriate (`up -d --build --no-deps backend` or `frontend`), and inspect status/logs. Do not recreate the database unnecessarily.
- If a release is faulty, disable Funnel where appropriate and identify the last known-good revision; only redeploy an earlier application version against a compatible database schema. Do not assume Flyway migrations can be reversed or restore directly over live production. Document the affected version, backup and recovery plan first. Restore-test archives in isolation before a real restore. The Pi can remain offline when not needed.
- Preserve the existing admin-role backups and retain occasional off-device copies. The first scheduled Sunday backup is due December 27; only manual script/service execution was confirmed so far. Revisit Tailscale node key expiry during future maintenance if the demo stops connecting.
- README created December 24: project overview, features, stack, public demo/on-demand note, architecture, security, local setup, CI, and production deployment. Screenshot section added with paths `docs/screenshots/kanban-board.png` and `docs/screenshots/issue-details.png`; confirm the actual assets exist and are staged before committing. No actual CI-run status or release tag is asserted here.

### Release readiness checklist

- [x] Implement core MVP features through Milestones 1–10.
- [x] Configure GitHub Actions backend and frontend verification (Milestone 11).
- [x] Deploy locally to the Pi; verify Docker restart policy and initial automatic startup.
- [x] Implement weekly PostgreSQL backups and verify isolated restoration and off-device copy.
- [x] Review core authentication, password storage, CSRF and representative authorization boundaries.
- [x] Implement and deploy explicit session security and authentication rate limiting; verify backend tests.
- [x] Create non-superuser application database role, transfer ownership and verify live JDBC connections.
- [x] Restrict frontend ingress to loopback, activate `prod` profile, verify HTTPS and session cookie flags.
- [x] Enable Tailscale Funnel and independently verify public browser login page.
- [x] Verify manual pull-based production updates and document on-demand operation.
- [x] Create portfolio README and screenshot section.
- [ ] Verify screenshot assets and final intended changes, commit documentation, confirm both latest CI jobs pass.
- [ ] Publish annotated `v1.0.0` tag and GitHub release.

**Known verification gaps / future maintenance:** full signed-in public HTTPS regression, reboot after the final HTTPS configuration, first scheduled timer-triggered backup, role-aware restoration rehearsal, and any broader dependency/security scans, proxy/header/request limit checks, and LAN isolation. These were not claimed completed; public demo access is deliberately on demand. The user chose not to pursue additional feature development, continuous deployment infrastructure, or always-on monitoring for the MVP. Consider deeper checks before expanding public use or accepting sensitive data. Current global authentication quotas can be exhausted by abusive users; no full DDoS protection or exhaustive security audit is asserted.

Avoid configurable workflow engines, notifications, complex automations, sprints and integrations prematurely. Primary IssueTrack development ends with the official 1.0 release.

## Working style and decisions

- Learn by doing, with focused explanations of architectural choices; proceed in small verified steps. Inspect actual files and current behavior before proposing changes; do not assume missing configuration means missing framework protections.
- Complete each new feature end to end (DB → API → security/tests → React → manual verification) rather than accumulating large backend-only batches.
- Keep controller, service, repository, and frontend API/component responsibilities separate.
- Let Spring Security identify authenticated users; use IssueTrack project membership logic for project-level authorization.
- Prefer meaningful integration tests over testing every trivial class/configuration method.
- Keep commits clean after working features; update this file at **major milestones** rather than every small change. Preserve historical sections when updating current status. Use VS Code for editing files and targeted console commands for tests, Git and remote operations.
- Preserve working functionality before investing in final aesthetics.

## Handoff instruction for future chats

Read this file **and inspect relevant current source files** before planning changes. If the repository is unavailable to ChatGPT, ask for current code or files as needed rather than assuming this status document is automatically synchronized with subsequent work. The active stage is Milestone 12 release closeout: the application has been publicly deployed over HTTPS and operates on demand. Resume with final CI, documentation, and the `v1.0.0` release, not early features or continuous infrastructure expansion. Confirm actual commit IDs, working-tree state, CI results, and release tag before reporting them as verified.
