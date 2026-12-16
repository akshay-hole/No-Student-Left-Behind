# Project Brain — No Student Left Behind

## 1. Audit identity and evidence boundaries

- Canonical repository: akshay-hole/No-Student-Left-Behind
- Source baseline: main at commit ba7c450707dd73ec94f85f46c026f1b7d5d50973, dated 2026-11-02.
- Audit branch: audit/project-brain-2026-11-03. Main remains unchanged.
- Audit branch currently has 283 tracked files: the 279-file source baseline plus four audit documents.
- This is a read-only source audit from GitHub. No local build, CI run, browser test, live API request, database query, or external AI call was executed by ChatGPT.
- Historical test claims inside documents are not treated as independent evidence.
- This project brain is a living system map. Review coverage is in FILE_INVENTORY.md; the tracked text-source review is complete; the audit is not accepted until local untracked/ignored files are inventoried, binary artifacts are inspected, and runtime evidence exists.

## 2. Product purpose and non-negotiable principles

No Student Left Behind intends to maintain a four-year FE→SE→TE→BE academic memory for engineering students. Intended loop: capture academic evidence → identify subject weakness → provide explanations and targeted work → faculty review/verification → reassess → update advisory progress → use longitudinal trends for career guidance.

Official institutional grades remain faculty/institution controlled. AI guidance and advisory points must remain separate and must not alter official grades. Academic data must distinguish actual, pending, absent, exempt, simulated and AI-derived values.

Latest shared-memory decision from 2026-11-02: weak-performance detection is subject-level below 70%; eliminate micro-topic tracking as the remediation trigger; create ten-question remedial assignment per exam. Source still has topic-level remediation and 50% fallbacks, so this decision is not fully implemented.

## 3. Actual technology architecture

### Frontend
- React 19.2.8, TypeScript 6.0.2, Vite 8.3.0, Tailwind CSS, Recharts, Lucide React, Axios and react-router-dom 7.18.4 are declared in frontend/package.json.
- Correction to the initial audit: React Router dependency exists. Main DashboardLayout navigation uses a TAB_TO_PATH map with window.history.pushState and popstate; CareerGuidanceView imports Link from react-router-dom. Older docs claim React Router v6. TanStack Query is not in package metadata.
- Bootstrap: frontend/src/main.tsx → App.tsx → AuthProvider and DashboardLayout.
- Role pages: Student DashboardPage; FacultyDashboardPage; Admin and Department Admin share AdminDashboardPage.
- Student views: diagnostics/remedial quiz, tasks, progress, reassessment, learning hub, career guidance, exam assessments, academic history.
- Faculty UI: assignments, cohort, diagnostics, interventions, grades, exam tracker, longitudinal profile, assignment verification.
- Admin UI: users, departments, HOD history, Department Admin assignment, curriculum/syllabus, assessment manager, audit drawer.
- Axios client: frontend/src/services/apiClient.ts; base URL from VITE_API_BASE_URL or /api/v1; token is read from localStorage.
- Vite proxies /api to localhost:8080; Vercel uses SPA fallback to index.html.
- UI uses Option B subtle-red styling. Some starter CSS/assets remain.

### Backend
- Java 21, Spring Boot 3.3.4, Gradle, package root com.no_student_left_behind.backend.
- Layers: config, controller, dto, entity, exception, repository, security, service and service.impl.
- API prefix /api/v1; server port 8080.
- Spring MVC, validation, Spring Security 6, stateless JWT, Spring Data JPA/Hibernate, PostgreSQL/Neon, HikariCP; H2 development/test dependency.
- Database strategy spring.jpa.hibernate.ddl-auto=update; Gradle build contains no Flyway dependency. Preserve no-Flyway/no-migration-script constraint.
- Dockerfile builds Java 21 and skips tests during bootJar; Render config sets wildcard CORS and seeding enabled.

### AI
- AiServiceImpl calls Gemini and Groq-compatible HTTP APIs via Java HttpClient.
- Gemini is default. Groq is selected only if provider=groq and a Groq key is configured. No automatic Gemini failure→Groq retry was found; failure uses deterministic heuristic response.
- Career generation uses process-local cache/in-flight futures keyed by student profile ID; TTL, invalidation and distributed behavior are not evident.
- Career prompt contains student name and academic fields, contradicting documentation saying identifiers are stripped before external AI calls.

## 4. Main data model

### Identity and governance
- User, Role, RoleName, StudentProfile, FacultyProfile.
- Roles in source: ROLE_STUDENT, ROLE_FACULTY, ROLE_ADMIN, ROLE_DEPT_ADMIN.
- DepartmentAdminAssignment and HodAppointment entities provide administrative scope/appointment history.
- JWT principal is built from user record and authorities; account active state reaches UserPrincipal.isEnabled().

### Academic structure
- Department, AcademicYear, Semester, Subject, SyllabusTopic, SubjectEnrollment, AcademicRecord.
- SyllabusTopic links directly to Subject. No SyllabusVersion entity is present though the data model document specifies versioned syllabus.
- Attendance appears only as aggregate attendancePercentage on AcademicRecord and SubjectEnrollment. StudentProfile has no attendance field; no lecture-level/remedial attendance event model or API was found.
- SubjectEnrollment stores official grade/mark fields separately from AdvisoryPointsLedger, but other paths synthesize marks/transcript values.

### Assessment and remediation
- DiagnosticQuiz, DiagnosticQuestion, StudentWeakTopic, AssignedMicroTask, ReassessmentRecord, FacultyAssignment, ExamAssessmentScore and AdvisoryPointsLedger.
- No persistent diagnostic attempt/result entity/repository was found. Quiz submission computes a score and may generate a task, but does not persist an attempt history.
- AssessmentServiceImpl includes correctIndex in remedial question responses; GET assessment routes are publicly permitted, so answer keys are exposed before submission.
- No remedial-attendance controller, endpoint, or dedicated entity was found in tracked source; code searches for remedialAttendance, recordRemedialAttendance and attendanceStatus produced no matches.

### Assessment schemes
- AssessmentScheme and AssessmentComponent use BigDecimal.
- Other mark-bearing entities and service calculations still use Double/double.
- Status defaults to PUBLISHED in request/entity/service paths. Published components can be modified and marks may use fallback thresholds/max marks when a scheme/component is absent.
- Marks are not safely tied to a versioned scheme/component snapshot.

### Audit/compliance
- No backend AuditLog entity/repository/service/controller was found in tracked source.
- Database and role documents describe AUDIT_LOGS, but UI AuditLogDrawer uses mockAdminData and AdminDashboardPage local state. No persisted admin audit trail was observed.

## 5. Workflows as implemented (and divergence)

### Authentication
1. AuthController exposes login, student registration, admin registration and profile APIs.
2. AuthServiceImpl authenticates and returns a JWT for login.
3. Public student signup creates a profile but hardcodes demo admission/graduation year, CGPA and advisory points.
4. Public /auth/register-admin calls registerAdmin. DTO contains adminKey but service never validates it before assigning ROLE_ADMIN. Critical privilege escalation.
5. AuthContext also offers demo login/switchRole using a static demo_mock_jwt_token; UI demo state is not backend authorization.

### Student
1. Dashboard reads profile, tasks, weak topics, ledger, opportunities and radar skills.
2. Missing IDs can fall back to demo Ananya or first student; fallback dashboard returns fictitious identity/metrics.
3. Diagnostic UI has hardcoded quiz/question fallback; failed submission can synthesize score based on number of answered questions.
4. Backend quiz submission calculates a score and below-70 state; can generate ten-question remedial task but no attempt-result history is saved.
5. Remedial endpoints expose correctIndex.
6. Task completion can be locally displayed as success after API failure.
7. Career guidance calls external LLM and may include student identity.
8. Academic history uses fixed CIE columns and fallback CGPA/points/static four-year events; backend transcript can synthesize scores from CGPA.

### Faculty
1. Faculty subject and cohort APIs supply course/student lists.
2. Some services default to a hardcoded faculty username, fall back to first faculty, or return broad department/all-student results when identity or assignment is missing.
3. Marks modal loads scheme components/roster, but still sends topicId and client maxMarks; simulate-class control fabricates marks.
4. Grade sheet keeps fixed component labels/thresholds instead of fully dynamic columns.
5. Exam tracker can synthesize marks and create remedial tasks as a side effect of reading tracker data.
6. Physical verification trusts request task/student/subject IDs and repeated confirmation may award points more than once unless guarded.

### Admin / Department Admin
1. Admin dashboard calls dashboard/users/departments endpoints; several routes lack role protection; null username handling can return system-wide data.
2. HOD appointment entity and history exist; service must verify appointed faculty is active member of same department.
3. Department Admin scope service exists but is not consistently applied through every endpoint/service.
4. Curriculum UI edits subjects/topics; true syllabus versioning not present.
5. Assessment UI loads published scheme, creates/updates components; backend creates published scheme by default and does not fully freeze published versions.
6. Admin UI exposes destructive Reset & Seed action.

## 6. Critical security and privacy findings (confirmed by source, not live-exploited)

1. Secrets: database password, JWT secret, Gemini key/defaults appear in committed config/source; DB fallback is duplicated in DataSourceSanitizerConfig. Rotate, remove from source, inspect Git history. Never paste values into issue/docs.
2. Broad permitAll: SecurityConfig permits broad admin/faculty/department/subject/student/AI groups, plus task/assessment/dashboard reads and task PATCH. Several methods lack complete method guards. Default-deny and explicit role/owner/course/department checks required.
3. Public destructive reset: AdminController POST /admin/reset-and-seed calls TRUNCATE ... CASCADE. No request made during audit.
4. Public admin registration: /auth/register-admin ignores adminKey before ROLE_ADMIN provision.
5. BOLA: tasks, dashboard, transcript, assessment, marks and faculty methods accept caller IDs without consistent owner/assignment binding; null identities can become global/first-student fallbacks.
6. Answer key leak: remedial question response contains correctIndex; GET assessment paths are public.
7. Faculty scope: several operations accept caller/default faculty username without verifying assigned subject/cohort.
8. CORS wildcard with credentials: SecurityConfig ignores explicit configured origin property; Render sets wildcard.
9. External AI PII: career prompt includes student name and academic fields.
10. Demo passwords: seed/admin/faculty/student creation flows can default to common password and seed logs may expose credentials.

## 7. Academic/data-integrity issues

- Subject diagnostic path uses 70%; marks entry still topic-centric and falls back to 50%/default max when no published scheme/component.
- TeachingAllocationServiceImpl requires topicId and creates StudentWeakTopic/micro-drill, contradicting subject-level decision.
- Marks use double, accept client max, clamp out-of-range scores instead of reject, overwrite/repeat records, lack stable versioned scheme-component reference.
- Transcript can infer marks from CGPA and spread synthetic scores across subjects/semesters. Do not label this official.
- Faculty exam tracker read path creates tasks/synthetic scores; GET must be side-effect free.
- Physical verification may award advisory points repeatedly.
- Reassessment uses different mastery/resolution thresholds; award minimum points even when score delta does not increase.
- Dashboard stats/activities/skills/opportunities/at-risk clusters use static mock fallbacks; frontend api.ts masks some errors.
- Diagnostic frontend can simulate quiz scores when API fails.
- No attempt-level quiz history, remedial attendance, event-level attendance or persisted backend audit logs.

## 8. Test/deployment reality

- Backend JUnit tree only contains BackendApplicationTests.contextLoads().
- CI executes bootJar -x test, skipping backend tests. Frontend workflow does npm ci + npm run build; no frontend test script in package.
- Root scripts are hand-run test harnesses, not CI. The audit suite has weak/misaggregated assertions; scripts mutate seeded users/marks/tasks and must only run against disposable test data.
- Existing FINAL_IMPLEMENTATION_AUDIT_REPORT claims ACCEPT and all 12 tests verified but no independent runtime evidence was available. It conflicts with current source and dependencies.
- No local Gradle build, npm build, API, database or browser test was performed by ChatGPT because only remote GitHub source access was available.

## 9. Priority remediation sequence

1. Rotate DB/JWT/LLM keys; remove hardcoded fallback secrets and review Git history.
2. Remove public admin registration and disable public reset; protect seed functions.
3. Replace broad permitAll with default-deny; add BOLA tests.
4. Remove correctIndex from student-facing payloads; score on backend only.
5. Remove synthetic marks/transcript/CGPA fallbacks from official views; expose unknown/pending distinctly.
6. Centralize agreed 70% subject-level remediation and ten-question policy; remove topic-based trigger and 50% fallback.
7. Freeze versioned assessment schemes on publish and tie every mark to exact component/scheme.
8. Make GET side-effect free and ledger operations idempotent.
9. Implement attendance event/remedial attendance after requirement approval.
10. Implement persisted audit log and secure read API.
11. Add explicit demo mode; never masquerade demo values as live records.
12. Add backend unit/integration/BOLA tests to CI and frontend tests.
13. Finish file-by-file review plus local filesystem scan.

## 10. Owner decisions needed

- Confirm official threshold and assessment formulas, including absent/exempt/pending behavior.
- Confirm whether topic IDs are kept as question provenance only or all topic-level remediation removed.
- Confirm Gemini/Groq processing of any identifiable student data is allowed.
- Confirm Department Admin permissions and faculty scope source (department, subject, division/cohort).
- Define remedial attendance event, actor, evidence, correction/audit requirements.
- Confirm Neon data is demo-only or real student data before any test/reset.

## Audit addendum — deeper source review (2026-11-03)

### Exact tracked-file review counts
- INSPECTED: 261
- NEEDS_REVIEW: 17
- NOT_STARTED: 0
- GENERATED_OR_VENDOR: 3
- BINARY_OR_UNREADABLE: 2
- Total tracked files: 283
- All tracked paths have been inventoried; 17 original specification documents remain in requirement-to-code cross-reference review. Binary artifacts remain to be inspected locally.

### Newly verified source findings
- `AdminServiceImpl.getAllUsers` initializes the caller as super-admin and uses `.orElse(true)` when the user record cannot be found. A null/missing acting username can bypass department filtering. `getUserById`, create/update/deactivate flows also skip scope checks when acting username is null. `ROLE_DEPT_ADMIN` is not mapped explicitly and is treated as a student in the user-list response. Department matching relies on substring matching instead of stable department IDs.
- `DataInitializerServiceImpl.run` defaults `app.seed.enabled` to true. If user count is zero it invokes `resetAndSeedAllData`, which issues `TRUNCATE ... CASCADE`; `force-reset=true` does so regardless of count. Render config sets `APP_SEED_ENABLED=true`.
- Seed source declares 89 students but the student array has 127 rows. `sameer_k` and `pallavi_s` are duplicate usernames; seedStudent skips an existing username, so the two later rows are not created. Expected distinct seeded total is 125 students + 10 faculty + 1 admin + 1 dept admin = 137, rather than the log's 100.
- Curriculum seed contains 71 subjects and five units each (355 syllabus topics). The seeded assessment scheme has totalMaxMarks=100 and RAW_SUM, while component raw max values total 155 and component weightages total 120%. The remediation threshold is seeded as 50%.
- Seeded exam scores are generated from CGPA-based ratios and persisted as ExamAssessmentScore records for all student/subject combinations; these are synthetic demonstration marks mixed into the same model as official marks. A special Ananya sample is hand-crafted. Seed assignment generation attaches all seeded assignments to the first faculty found.
- `AdminServiceImpl`, `DataInitializerServiceImpl`, backend interfaces/DTOs/entities/repositories/security/controllers, application services, frontend pages/components/services, build/deployment config and scripts have been first-pass reviewed. See issue register below.

## Specification-document review completed

All 17 original specification documents were fetched and read for their full structural/content claims, and their material data-model, roles, API, academic, design, security, deployment and testing requirements were compared against implementation. The resulting conflicts are recorded in `DECISIONS_AND_GAPS.md`. Remaining questions are institutional policy/approval decisions and runtime tests—not unread specification files.
