# Project Brain — No Student Left Behind

## Snapshot and evidence boundary

- Repository: akshay-hole/No-Student-Left-Behind
- Source branch: main
- Source commit: ba7c450707dd73ec94f85f46c026f1b7d5d50973 (2026-11-02)
- Snapshot date: 2026-11-03
- Tree: 323 entries, 279 files, 44 directories; not truncated.
- Audit work is on branch audit/project-brain-2026-11-03; main is unchanged.
- This is a source-level architecture and risk assessment, not a runtime verification report.

## Product purpose

No Student Left Behind is intended to preserve a four-year academic memory for engineering students from FE through BE. It connects academic performance, diagnostics, interventions, progress tracking, advisory points and career guidance. Advisory points and AI recommendations must remain separate from official faculty-controlled grades.

## Frontend architecture observed

- React + TypeScript + Vite SPA, Tailwind styling, Recharts and Lucide ecosystem.
- package.json reports React 19.2.8; README and previous shared memory say React 18.
- Entry: frontend/src/main.tsx -> App.tsx -> AuthProvider -> DashboardLayout.
- DashboardLayout implements custom navigation through a TAB_TO_PATH map, window.history.pushState and popstate. It is not React Router-based; no react-router-dom dependency was observed.
- Student views: dashboard, diagnostics, tasks, progress, reassessment, learning hub, career guidance, academic history and exam assessments.
- Faculty views: overview/cohort, students, diagnostics, interventions, grades, exam tracker and longitudinal view.
- Admin and Department Admin share AdminDashboardPage with tabs for governance, curriculum and assessment scheme management.
- Axios client is in frontend/src/services/apiClient.ts; base URL defaults to /api/v1 and the JWT is attached from localStorage.
- frontend/src/services/api.ts contains mock fallbacks on API failures. Task-toggle returns success even when the PATCH request fails. This can make a broken backend look operational.
- AuthContext stores user/token in localStorage and exposes demo login and switchRole using a static demo token. These are demo-only and cannot be treated as backend security.

## Backend architecture observed

- Java 21, Spring Boot 3.3.4, Gradle, package root com.no_student_left_behind.backend.
- Layers include config, controller, dto, entity, exception, repository, security, service and service.impl.
- Spring MVC + Spring Security stateless JWT + Spring Data JPA/Hibernate + PostgreSQL configuration.
- Hibernate ddl-auto is update; the Gradle build has no Flyway dependency. Do not add Flyway under the current project constraint.
- API prefix is /api/v1.
- H2 dependency exists for development/test usage; active application configuration primarily describes PostgreSQL.

## Data-model domains found in source

- Identity and access: User, Role, RoleName, StudentProfile, FacultyProfile.
- Academic taxonomy: AcademicYear, Semester, Subject, SyllabusTopic, AcademicRecord, SubjectEnrollment.
- Assessment and marks: DiagnosticQuiz, DiagnosticQuestion, AssessmentScheme, AssessmentComponent, ExamAssessmentScore.
- Intervention and progress: StudentWeakTopic, AssignedMicroTask, FacultyAssignment, ReassessmentRecord, AdvisoryPointsLedger.
- Governance: Department, HodAppointment, DepartmentAdminAssignment.
- Career and opportunities: LearningOpportunity, StudentOpportunityRecommendation, CareerGuidanceRecord.
- Exact annotations, constraints, ownership and cascade semantics remain subject to file-by-file review.

## Major user workflows inferred from controller/service wiring

1. Authentication: AuthController delegates to AuthServiceImpl; successful login returns a JWT. Student/admin registration paths exist.
2. Student: reads dashboard/transcript/exam assessments; takes diagnostics; receives tasks; submits a physical assignment; requests career guidance.
3. Faculty: manages subject assignments, records marks, views grade sheets/exam tracker, uploads assignment questions, verifies physical submissions.
4. Institutional Admin: manages users, departments, HOD appointments, subjects/syllabus, assessment schemes and Department Admin assignments.
5. Department Admin: shares AdminDashboardPage and is intended to be server-scoped by DepartmentScopeService.
6. Remediation: diagnostic quiz below 70% generates a subject-level 10-question remedial assignment. A separate marks-entry pipeline remains topic-based and behaves differently.
7. Career: transcript data is assembled in TeachingAllocationServiceImpl and passed to AiServiceImpl.

## AI implementation observed

- AiServiceImpl uses Java HttpClient for Gemini and Groq-compatible endpoints.
- Gemini is the default. Groq is selected only when app.ai.provider=groq and a Groq key is configured. There is no observed automatic Gemini-to-Groq fallback; failures use heuristic fallback objects.
- Career generation uses an in-memory cache and in-flight CompletableFuture map keyed by student profile ID.
- The career prompt includes the student's name and academic profile details. This conflicts with documentation that claims student PII is sanitized before external LLM requests.
- Secret/default API credentials are committed in application configuration and code fallbacks. Treat all affected secrets as exposed and rotate.

## Critical security/privacy gaps found in source (not live-exploited)

1. SecurityConfig has broad permitAll matchers for admin, faculty, departments, subjects, students, AI and selected tasks/dashboard/assessment paths. Some controllers use @PreAuthorize, but many routes do not. Move to default-deny and explicit role+ownership authorization.
2. AdminController POST /api/v1/admin/reset-and-seed has no visible method-level authorization and invokes DataInitializerServiceImpl.resetAndSeedAllData(), which issues TRUNCATE ... CASCADE across core tables. This route was not invoked and must never be used for audit.
3. Public AuthController admin registration route invokes AuthServiceImpl.registerAdmin. RegisterAdminRequest has adminKey but the service does not validate it before creating ROLE_ADMIN. Critical privilege-escalation risk.
4. Task endpoints allow arbitrary task/profile ids; TaskServiceImpl lacks owner binding and can alter completion state/advisory points.
5. Student dashboard, transcript and assessment requests accept client-supplied student profile ids. Some services fall back to the first student record. Bind all records to authenticated principal.
6. Faculty endpoints are broadly public in HTTP matcher configuration; several methods allow nullable principal/default faculty identity. Marks/assignment/verification actions must check faculty profile and course/cohort authorization.
7. Public AI career endpoint accepts an arbitrary student profile ID and can send identifying information to a third-party model. Authenticate, enforce record ownership and minimize prompt data.
8. CORS config is broad and needs an approved origin allow-list.

## Academic and data-integrity mismatches

- Latest shared decision states subject-level weak detection below 70%, no micro-topic tracking, and ten questions per exam. The code still has topicId requirements, StudentWeakTopic records and topic-level remedial micro-drills in the marks pipeline.
- Diagnostic quiz logic uses 70%. Marks recording uses a configured scheme threshold but falls back to 50% when no scheme is found; it also falls back to default max marks/weightage. This violates strict published-scheme/no-fallback expectations.
- Marks are calculated with double in TeachingAllocationServiceImpl although AssessmentScheme/Component use BigDecimal.
- Pending, absent and exempt states are recorded distinctly, but aggregation/exemption behavior needs complete review.
- Reassessment awards at least ten advisory points even when no improvement occurs; outcome mastery threshold (75%) differs from task/weak-topic resolution threshold (65%).
- Transcript/exam assessment logic has default or synthesized results when stored marks are absent. Such data must never be presented as official.
- New student registration defaults include demo CGPA/advisory points and admission/graduation values; this needs separation from real institutional enrolment.
- AssessmentSchemeServiceImpl seeds fixed assessment components and default thresholds; institution-approved rules must be the actual source.

## Documentation mismatches observed

- README says React 18 and PostgreSQL/Flyway; package metadata says React 19.2.8 and the Gradle build has no Flyway.
- README/dashboard specifications show three roles; code includes DEPT_ADMIN.
- Older docs claim React Router v6 and TanStack Query; package does not show those dependencies and navigation is custom.
- API contract and final audit docs contain endpoint/verification assertions that must be compared item by item with actual code and tests.
- Existing FINAL_IMPLEMENTATION_AUDIT_REPORT says ACCEPT but cannot be used as independent evidence; it contains stale workspace paths and a HOD class name that does not match the source tree.

## Verification limitations

- This audit has read GitHub source only. No local build, live API test, database query, browser E2E, CI run or external AI call has been executed here.
- Backend test tree currently shows only a context-load test. CI workflow runs bootJar with -x test, so it skips backend tests.
- Scratch test scripts exist but their presence or authored output does not prove tests pass.
- See FILE_INVENTORY.md and PROGRESS_TRACKER.md. This project brain is an initial snapshot and must be refined as every remaining file is inspected.
