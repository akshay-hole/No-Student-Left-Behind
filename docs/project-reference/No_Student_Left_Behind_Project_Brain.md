DOCUMENT TRANSFER TO ANTIGRAVITY
Filename: No_Student_Left_Behind_Project_Brain.md
Purpose: Architecture and evidence-based project overview for the No Student Left Behind implementation agent.
Preserve this document as a project reference. Snapshot metadata is historical; inspect current repository and branch before acting.

--- BEGIN DOCUMENT ---

# No Student Left Behind — Project Brain (Audit Snapshot)

**Repository:** `akshay-hole/No-Student-Left-Behind` (private)  
**Branch:** `main`  
**Audited commit:** `ba7c450707dd73ec94f85f46c026f1b7d5d50973`  
**Commit date:** 2026-11-02  
**Audit date:** 2026-11-03  
**Scope:** Git-tracked GitHub snapshot only. Local uncommitted, ignored, and untracked files are not visible through this audit.

> This is an evidence-based working project brain, not a declaration that every file has completed deep line-by-line review or that the application is production-ready. The repository tree is fully inventoried; content review depth varies by file and is recorded separately in the companion tracker.

## 1. Product intent

No Student Left Behind is intended to provide continuous academic tracking across FE, SE, TE, and BE; detect subject-level gaps; create remedial assignments; track faculty verification of physical work; monitor advisory points; and turn academic trends into career and elective guidance. Its four workspaces are Student, Faculty, Institutional Admin, and Department Admin.

Official marks/grades must remain separate from advisory points and AI recommendations. Faculty/institutional rules remain authoritative; AI outputs are advisory.

## 2. Actual repository architecture observed

### Frontend

- React **19.2.8**, TypeScript, Vite **8.3.0**, Tailwind CSS, Lucide React, Recharts, Axios.
- React Router **7.18.4** is listed in dependencies, though the UI shell primarily uses `DashboardLayout` tab/path state.
- Entrypoints: `frontend/src/main.tsx` → `App.tsx` → `AuthProvider` + `DashboardLayout`.
- Dev server: `localhost:5173`; Vite `/api/v1` proxy targets `localhost:8080` with a 120-second proxy timeout.
- Auth token and current user are stored in browser `localStorage` (`nslb_token`, `nslb_user`).
- `apiClient.ts` sets the `/api/v1` base path (or `VITE_API_BASE_URL`) and attaches the Bearer token.
- `api.ts` contains API wrappers plus mock-data fallback behavior.

### Backend

- Java **21**, Spring Boot **3.3.4**, Gradle wrapper **9.7.1**.
- Main class: `com.no_student_left_behind.backend.BackendApplication`.
- HTTP port: `8080`; API prefix: `/api/v1`.
- Spring Web, Spring Data JPA, Spring Security 6, JWT, validation, PostgreSQL driver, H2 option, HikariCP.
- Persistence setting is Hibernate `ddl-auto=update`; no Flyway dependency was found in `build.gradle`.
- PostgreSQL is configured for hosted Neon use; H2 is available for development/testing.

### AI integration

- Providers configured: Google Gemini (`gemini-flash-lite-latest`) and Groq (`llama-3.3-70b-versatile`).
- `AiServiceImpl` uses Java `HttpClient` for provider requests and contains heuristic fallback generators for diagnosis, study guides, quiz questions, and career recommendations.
- Career guidance has an in-memory `ConcurrentHashMap` result cache and a `CompletableFuture` in-flight deduplication map.
- The implementation selects a configured provider and falls back to heuristics on failure; it does not clearly perform live-provider failover to the alternate provider for each failed request.

### Hosting/build

- Frontend: Vercel SPA rewrite (`frontend/vercel.json`).
- Backend: Render Docker service (`render.yaml`, `backend/Dockerfile`), free plan, Oregon region, health check `/api/v1/health`.
- Docker build uses Java 21 and a constrained JVM heap; both Dockerfile and CI build backend with tests excluded.
- Render manifest currently sets wildcard CORS and enables seed initialization.

## 3. Domain model observed

Core entities include:

- Identity/access: `User`, `Role`, `RoleName`.
- Academic structure: `Department`, `AcademicYear`, `Semester`, `Subject`, `SyllabusTopic`, `SubjectEnrollment`, `AcademicRecord`.
- People/teaching: `StudentProfile`, `FacultyProfile`, `FacultySubjectAssignment`, `HodAppointment`, `DepartmentAdminAssignment`.
- Assessment: `AssessmentScheme`, `AssessmentComponent`, `ExamAssessmentScore`, `DiagnosticQuiz`, `DiagnosticQuestion`, `ReassessmentRecord`.
- Remediation/advisory: `StudentWeakTopic`, `AssignedMicroTask`, `FacultyAssignment`, `AdvisoryPointsLedger`.
- Career/opportunities: `LearningOpportunity`, `StudentOpportunityRecommendation`, `CareerGuidanceRecord`.

Important model limitations observed:

1. `StudentProfile.branch`, `FacultyProfile.department`, and `Subject.department` are stored as strings rather than normalized foreign keys to `Department`.
2. There is no dedicated `SyllabusVersion` entity. `SyllabusTopic.versionTag` is a string; subject topic updates can mutate current rows rather than preserve immutable syllabus history.
3. `AssessmentScheme` and `AssessmentComponent` use `BigDecimal`, but `ExamAssessmentScore` uses `Double` and is not explicitly linked to the exact scheme/component version used for a recorded score.
4. `SubjectEnrollment` and grade DTOs still carry fixed assessment columns (UT1, In-Sem, UT2, Term Work, Prelim), despite the dynamic scheme feature.
5. HOD history is represented separately by `HodAppointment`; `Department.hodName` is a display/cache field.
6. `DepartmentAdminAssignment` has active/revoked state, but a database-level unique-active-assignment constraint was not observed.
7. There is no real `AuditLog` entity/repository in the tracked backend source; the admin audit drawer is populated with mock events.

## 4. Main workflows as currently wired

### Authentication and role routing

`AuthController` handles login, student registration, admin registration, and current-user behavior. The frontend persists a JWT in local storage. `DashboardLayout` shows Student/Faculty/Admin workspaces and routes `DEPT_ADMIN` into the same `AdminDashboardPage` as `ADMIN`; separation therefore depends on backend scoping, not a distinct page.

### Department administration

`DepartmentController` and `DepartmentServiceImpl` support department CRUD/archive, HOD appointment and tenure history, and Department Admin assignment. Old HOD appointments are marked superseded and retained. Department Admin assignment grants `ROLE_DEPT_ADMIN` and adds an active department assignment.

### Curriculum and assessment schemes

`SubjectController` / `SubjectServiceImpl` manage subjects, semester, category, credits, and syllabus topics. `AssessmentSchemeController` / `AssessmentSchemeServiceImpl` manage schemes and components. The admin UI has curriculum and assessment scheme managers. The current scheme defaults and edit lifecycle do not fully enforce the documented draft/publish/version/immutability rules.

### Faculty and marks

Faculty APIs support assigned subjects, cohort lists, grade sheets, mark entry, assignments, exam tracker, and physical verification. `RecordExamMarksModal` fetches published assessment components dynamically. However, `FacultyGradesView` and related DTOs still render fixed assessment columns, and backend marks logic remains coupled to `topicId` and topic-based remediation.

### Student diagnostics and remediation

`AssessmentServiceImpl.submitDiagnosticQuiz` calculates a score and uses a **70%** subject threshold; failed attempts can create a pending 10-question remedial assignment. Separately, `TeachingAllocationServiceImpl.recordExamMarks` uses the scheme remediation threshold (and fallback defaults) while creating `StudentWeakTopic` and topic-based tasks. These are two different remediation pipelines with conflicting rules.

### Physical work/advisory points

Faculty verification of physical work can mark a task verified and award advisory points (the intended reward is +100). The task and ledger paths require idempotency/ownership controls before production use.

### Career guidance

The student transcript is sent to `AiServiceImpl` to generate role recommendations, strengths, skill gaps, and elective suggestions. Current transcript services can synthesize missing assessment values from CGPA, which means the AI prompt may receive inferred values presented as if they were recorded scores.

## 5. Critical verified findings

### P0 — security / data integrity

1. **Public admin self-registration:** `/api/v1/auth/register-admin` is inside a public auth route group. `RegisterAdminRequest` has an `adminKey`, but `AuthServiceImpl.registerAdmin()` does not verify it before creating `ROLE_ADMIN`.
2. **Public destructive reset:** `/api/v1/admin/reset-and-seed` has no method-level role guard. `DataInitializerServiceImpl.resetAndSeedAllData()` runs `TRUNCATE TABLE ... CASCADE` and reseeds core data.
3. **Public sensitive admin data:** `/api/v1/admin/users` has no method guard. `AdminServiceImpl.getAllUsers(null)` defaults to super-admin mode when no principal is supplied, so an unauthenticated request can enumerate users.
4. **Unprotected faculty/student/assessment/task APIs:** `SecurityConfig` permits broad `/faculty/**`, `/students/**`, `/assessments/**`, `/tasks/**`, `/dashboard/**`, `/recommendations/**`, `/ai/**` route groups; several controllers have no method-level authorization.
5. **Cross-user ID trust:** transcript/dashboard/exam-assessment/quiz/reassessment/task APIs accept client-supplied student/task IDs without consistently binding them to the authenticated user. Some service paths fall back to the first student when no ID is provided.
6. **Hard-coded fallback credentials/secrets:** database credentials, AI API key material, and JWT signing fallback material exist in tracked configuration/source. Values are deliberately not reproduced here. Rotate them, remove all defaults, and review Git history and deployed environments.
7. **Faculty marks and physical verification lack adequate ownership authorization:** faculty route group is public and the service paths do not consistently verify that the acting faculty member owns the subject, cohort, or task. Physical verification can award points.

### P1 — incorrect records / false success

1. Task completion API sends `{completed: boolean}` from `frontend/src/services/api.ts`, while backend `TaskStatusUpdateRequest` expects `status`; the frontend catch path returns `{success: true}` even when the server update failed.
2. `TaskServiceImpl` can list all tasks when no student ID is provided and updates a task by ID without verifying actor ownership. Repeated completion can duplicate advisory rewards; resetting status deducts balance but does not reliably reverse the ledger history.
3. `AssessmentServiceImpl.submitReassessment` trusts client-provided student ID, topic ID, pre-score, and post-score; it can award points based on client-supplied values.
4. `TeachingAllocationServiceImpl.recordExamMarks` retains fallback mark parameters when a published scheme/component is missing, still requires a syllabus `topicId`, and uses `Double` marks. The client-supplied `maxMarks` path can undermine configured component limits.
5. `getStudentTranscript` and `getStudentExamAssessments` synthesize assessment values from CGPA when no marks exist; pending/missing evidence can appear as scores.
6. Scheme defaults are inconsistent: `AssessmentScheme` default status is `PUBLISHED` and remediation threshold is 50%; request defaults also use 50%. Published components can be updated; no immutable scheme version/snapshot was observed.
7. Department Admin scoping is inconsistent. `SubjectController` role checks allow `ROLE_DEPT_ADMIN` but subject service paths do not consistently call `DepartmentScopeService`. Name-based scope matching also has fuzzy substring fallbacks.
8. Admin and faculty create modals fall back to local-only records after API failure and may show success without persistence. Admin deactivate/restore handlers can update local state after failed API requests.
9. Dashboard APIs themselves fill empty DB responses with curated/demo opportunities, tasks, activities, and radar values. The frontend also uses mock fallback datasets.
10. No persistent audit event model exists despite the UI and docs referring to audit logs.

### P2 — product/deployment consistency

1. `frontend/src/index.html` still uses `/vite.svg` as favicon although a separate `frontend/public/favicon.svg` exists.
2. Render uses `CORS_ALLOWED_ORIGINS="*"`; code has permissive CORS configuration and should be narrowed to approved production origins.
3. Render sets `APP_SEED_ENABLED=true`; seed content includes known demo users and `password123`. Production seeding must be explicitly gated and disabled for real-college data.
4. Vercel status check for the audited commit is failed; its failure reason was not retrieved.
5. `npm ci` in CI reported two dependency audit findings (one moderate, one high); exact package advisories were not extracted in this audit.

## 6. Product-rule conflicts requiring one authoritative decision

- React version: repository is React 19.2.8; older README/docs say React 18.
- Remediation policy: latest shared decision says subject-only, below 70%, ten questions per exam; older specs and current marks pipeline still use topic-level flows and/or 50% threshold.
- Scheme lifecycle: specs discuss draft/review/published/archived and immutable published rules; implementation defaults to published and allows component updates.
- Academic history: requirements emphasize a complete four-year trend; current data model and screens contain current profile data, seed history, and some hard-coded FE/SE/TE/BE content rather than a consistently immutable longitudinal record.
- AI data handling: docs indicate no personally identifiable data should be sent to the external provider; career prompt composition includes student name/branch and transcript information.
- “All tests passing” in the checklist/report conflicts with CI's `bootJar -x test` and the single JUnit context-load test.

## 7. Verified build/test evidence

- GitHub Actions run for the audited commit completed successfully.
- Backend job ran `./gradlew bootJar -x test --no-daemon`: successful build, **tests explicitly skipped**.
- Frontend job ran `npm ci` and `npm run build` (`tsc -b && vite build`): successful build; Vite transformed 2,603 modules; emitted a bundle-size warning and npm reported two dependency advisories (moderate/high).
- Only checked-in JUnit test found is `BackendApplicationTests.contextLoads()`.
- Scratch scripts and `.system_audit_suite.py` are not CI gates. Some audit pass conditions are too weak: one department-scope result is determined from the final assertion only; marks tests mainly check HTTP status; scripts perform destructive/mutating calls and must not be run against production data.
- No ChatGPT-executed local build, DB migration, API integration test, or live runtime test was performed. Source inspection is not runtime proof.

## 8. Immediate remediation order

1. Disable public admin registration and add a one-time, verified, out-of-band bootstrap flow; test unauthenticated 401/403.
2. Remove/disable public reset endpoint. Require institutional ADMIN, confirm environment, use explicit seed flags, and prohibit production destructive reset.
3. Apply deny-by-default Spring Security; protect every route; derive actor identity from JWT principal; remove request-controlled identity for student/faculty self-service paths.
4. Add object-level ownership and department-scope checks for marks, HOD, subjects, assignment uploads/verification, task updates, transcripts, assessment and AI routes.
5. Rotate DB/AI/JWT secrets, remove committed defaults, inspect Git history, set deployment secret values, enforce strong JWT secret and expiry.
6. Remove synthetic transcript scores. Model `PENDING`, `ABSENT`, `EXEMPT`, and recorded marks as distinct evidence states. AI must receive only verified records and anonymized/minimized context.
7. Reconcile single remediation policy (subject-level 70% + ten questions per current decision) across mark entry, quizzes, tasks, faculty views, and student views; retire topic flow only after product decision is confirmed.
8. Enforce published scheme immutability/version snapshots and server-controlled component maximums; use `BigDecimal` through score persistence and calculation.
9. Replace mock fallback success with explicit offline/error states; align frontend API routes/payloads to actual controller contracts.
10. Add automated backend security/service/repository tests and integration tests using isolated test DB; remove `-x test` from CI and Docker build gates.
11. Add real audit logging, idempotent advisory ledger, and audit review screen.
12. Disable demo seed in production, restrict CORS, fix favicon link, and investigate Vercel deployment check failure.

## 9. Audit boundary

This report describes the tracked GitHub snapshot at the commit above. It cannot see current local workspace modifications, untracked/ignored files, environment variables, actual Neon data, Render logs/secrets, or the reason Vercel failed. Those need an Antigravity/local audit and deployment access. No production data was modified by this read-only repository review.

--- END DOCUMENT ---

Important reconciliation note: the repository snapshot and its findings are dated 2026-11-03. Verify the current branch/commit and local workspace before applying any finding. Later project decisions, especially subject-level remediation (<70%, 10 questions per exam), supersede contradictory older implementation details.
