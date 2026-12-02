# Student Module Comprehensive Architecture & Codebase Audit

**Date:** 2026-11-04  
**Audit Target:** Student Workspace (Scholar)  
**Repository Branch:** `feature/student-module-phase-1`  
**Execution Type:** Read-Only Static & Data-Flow Inspection  

---

## Executive Summary

This document details an exhaustive, trace-by-trace audit of all 11 core functional features of the **Student Module** in the *No Student Left Behind* system. Every feature has been traced across the full stack:
$$\text{React Component} \longrightarrow \text{Frontend API/Service} \longrightarrow \text{Spring Controller} \longrightarrow \text{DTO} \longrightarrow \text{Service Implementation} \longrightarrow \text{Spring Data Repository} \longrightarrow \text{JPA Entity} \longrightarrow \text{Database}$$

### Summary of Audit Findings
1. **Critical Access Control Gaps (P0)**: Public `permitAll` on `/api/v1/students/**`, `/api/v1/tasks/**`, `/api/v1/assessments/**`, `/api/v1/dashboard/**`, and `/api/v1/ai/**`. Endpoints accept client-supplied `studentProfileId` or fallback to the first database student (BOLA / IDOR).
2. **Contract Mismatches & Swallowed Errors (P1)**: The frontend task toggle sends `{ completed: boolean }` while backend expects `{ status: string }`. Errors in `api.ts` catch blocks are swallowed and return `{ success: true }`.
3. **Synthetic / Mock Fallback Masking**: Missing marks are synthesized from student CGPA (`student.getCurrentCgpa() < 7.0 ? 12.0 : 22.0`). Views like `ProgressView` and `TasksView` bypass backend APIs completely and read static mock fixtures.
4. **Answer Key Exposure**: `/api/v1/assessments/**` returns `correctIndex` and `correctOption` in question payloads before submission.
5. **Decoupled 4-Year Continuity**: The database `AcademicRecord` table (semesters 1–8) is populated in seeds, but `getStudentTranscript` ignores it and builds reports only on current semester subjects with static UI cards for prior years.
6. **Decisions Reconciled**: Remediation is strictly subject-level (< 70%, 10 questions per qualifying exam); older topic-level drills and 50% thresholds still lingering in marks recording must be excised.

---

## Detailed Feature-by-Feature Traces

---

### Feature 1: Student Authentication and Profile

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/pages/LoginPage.tsx` (Student login card), `frontend/src/context/AuthContext.tsx`
- **Frontend Service / API**: `apiClient.post('/auth/login', { username, password })`, `apiClient.post('/auth/register', data)`, `apiService.getStudentProfile(studentId)` in `frontend/src/services/api.ts`
- **Backend Controller**: `backend/src/main/java/com/no_student_left_behind/backend/controller/AuthController.java` (`POST /api/v1/auth/login`, `POST /api/v1/auth/register`, `GET /api/v1/auth/me`)
- **DTOs**: `AuthRequest.java`, `AuthResponse.java`, `RegisterRequest.java`
- **Backend Service**: `backend/src/main/java/com/no_student_left_behind/backend/service/impl/AuthServiceImpl.java`
- **Repositories**: `UserRepository.java`, `RoleRepository.java`, `StudentProfileRepository.java`
- **Entities**: `User.java`, `Role.java`, `StudentProfile.java`
- **Database Tables**: `users`, `roles`, `user_roles`, `student_profiles`

#### 2. Current Implementation Status
- **PARTIALLY IMPLEMENTED (Vulnerable / Demo Mode)**. Real authentication exists via JWT Bearer tokens, but the UI provides a "Login as Student" one-click button that bypasses credentials and injects `DEMO_STUDENT` (`studentProfileId: 1`, `demo_mock_jwt_token`).

#### 3. Bugs, Security Problems & Mock Behavior
- **SecurityConfig PermitAll**: `/api/v1/auth/**` and `/api/v1/students/**` are configured as `permitAll()` in `SecurityConfig.java`.
- **Missing Profile Endpoint**: `apiService.getStudentProfile` in `frontend/src/services/api.ts` requests `GET /api/v1/students/{studentId}`, but `StudentController.java` has no matching route! The frontend silently falls back to static `CURRENT_STUDENT`.
- **Synthetic Default Profile Metrics**: `AuthServiceImpl.registerStudent` hardcodes admission year (2023), graduation year (2027), initial advisory points (680), and CGPA (8.42) into newly registered student records.

#### 4. Missing Functionality & Required Tests
- Dedicated `GET /api/v1/students/me` or `GET /api/v1/students/profile` authenticated endpoint.
- Self-registration must initialize advisory points to 0 and CGPA to 0.0 or `null`.
- Unit & integration tests for JWT issuance, invalid credentials, and role verification.

#### 5. Role Dependencies
- Dependent on Institutional `ADMIN` for bulk provisioning or enrollment verification.

---

### Feature 2: Academic Records and History (FE–BE, Semesters 1–8)

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/components/views/AcademicHistoryView.tsx`
- **Frontend Service / API**: `apiClient.get<StudentTranscript>('/students/transcript')`
- **Backend Controller**: `backend/src/main/java/com/no_student_left_behind/backend/controller/StudentController.java` (`GET /api/v1/students/transcript`)
- **DTOs**: `StudentTranscriptDto.java`, `StudentCourseMarksDto.java`
- **Backend Service**: `backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java` (`getStudentTranscript`)
- **Repositories**: `StudentProfileRepository.java`, `SubjectRepository.java`, `ExamAssessmentScoreRepository.java`, `FacultySubjectAssignmentRepository.java`
- **Entities**: `StudentProfile.java`, `Subject.java`, `ExamAssessmentScore.java`, `AcademicRecord.java`, `SubjectEnrollment.java`
- **Database Tables**: `student_profiles`, `subjects`, `exam_assessment_scores`, `academic_records`, `subject_enrollments`

#### 2. Current Implementation Status
- **PARTIALLY IMPLEMENTED (Decoupled & Hardcoded)**. Returns transcript data, but multi-year longitudinal memory is hardcoded in the frontend UI (`years` array: FE 2023-24, SE 2024-25, TE 2025-26, BE 2026-27).

#### 3. Bugs, Security Problems & Mock Behavior
- **BOLA / IDOR**: `getTranscript(@RequestParam(required = false) Long studentProfileId)` accepts an unverified student ID. If omitted and principal is null, defaults to `studentProfileRepository.findAll().stream().findFirst()`.
- **Neglected `AcademicRecord` Entity**: The backend never queries `AcademicRecord` in `getStudentTranscript`, ignoring historical SGPA/CGPA rows stored in the database.
- **Fixed Component Constraints**: Frontend expects 5 hardcoded columns: UT1 (30), In-Sem (30), UT2 (30), Term Work (25), Prelim (70) totaling 185.

#### 4. Missing Functionality & Required Tests
- Dynamic longitudinal history endpoint `GET /api/v1/students/academic-history` pulling real `AcademicRecord` rows for Semesters 1 through 8.
- Principal-bound identity: extract student profile directly from authenticated JWT username.
- Tests verifying that Student A cannot view Student B's transcript.

#### 5. Role Dependencies
- Dependent on `FACULTY` entering assessment scores and `DEPT_ADMIN` configuring subjects.

---

### Feature 3: Marks, CGPA and Attendance

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/components/views/AcademicHistoryView.tsx`, `frontend/src/components/student/StudentExamAssessmentsView.tsx`
- **Frontend Service / API**: `apiService.getStudentExamAssessments()` (`/students/exam-assessments`), `/students/transcript`
- **Backend Controller**: `StudentController.java` (`GET /api/v1/students/transcript`, `GET /api/v1/students/exam-assessments`)
- **DTOs**: `StudentTranscriptDto.java`, `StudentExamAssessmentDto.java`
- **Backend Service**: `TeachingAllocationServiceImpl.java`, `FacultyAssignmentServiceImpl.java`
- **Repositories**: `ExamAssessmentScoreRepository.java`, `SubjectRepository.java`, `SubjectEnrollmentRepository.java`
- **Entities**: `ExamAssessmentScore.java`, `StudentProfile.java`, `SubjectEnrollment.java`, `AcademicRecord.java`
- **Database Tables**: `exam_assessment_scores`, `subject_enrollments`, `academic_records`

#### 2. Current Implementation Status
- **PARTIALLY IMPLEMENTED (Synthetic Data Injected)**. Real exam assessment score table exists, but service layers inject synthetic marks when real marks are absent.

#### 3. Bugs, Security Problems & Mock Behavior
- **Fabricated Scores**: In `TeachingAllocationServiceImpl.java` (lines 556-560) and `FacultyAssignmentServiceImpl.java` (lines 499-507), if scores are null, code generates synthetic marks based on `student.getCurrentCgpa() < 7.0` (12.0/22.0, 13.5/21.0).
- **Attendance Aggregation Only**: Attendance is only a scalar percentage on `AcademicRecord` and `SubjectEnrollment`. No session or event-level attendance tracking model exists.
- **Numeric Precision Risk**: Uses `Double` instead of `BigDecimal`, causing rounding jitter in GPA calculations.

#### 4. Missing Functionality & Required Tests
- Real marks must explicitly distinguish states: `RECORDED`, `PENDING`, `ABSENT`, and `EXEMPT`.
- Zero tolerance for synthetic marks generation.
- Tests ensuring `PENDING` exams do not trigger false failure remediation or synthetic marks.

#### 5. Role Dependencies
- Fully dependent on `FACULTY` marks entry via `RecordExamMarksModal`.

---

### Feature 4: Student Dashboard

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/pages/DashboardPage.tsx`, `frontend/src/components/dashboard/*`
- **Frontend Service / API**: `apiClient.get<any>('/dashboard/summary')`
- **Backend Controller**: `backend/src/main/java/com/no_student_left_behind/backend/controller/DashboardController.java` (`GET /api/v1/dashboard/summary`)
- **DTOs**: `DashboardSummaryDto.java`, `ImprovementAreaDto.java`, `SubjectSkillDto.java`, `ActivityDto.java`
- **Backend Service**: `backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java`
- **Repositories**: `StudentProfileRepository.java`, `AssignedMicroTaskRepository.java`, `StudentWeakTopicRepository.java`, `LearningOpportunityRepository.java`, `AdvisoryPointsLedgerRepository.java`
- **Entities**: `StudentProfile.java`, `AssignedMicroTask.java`, `StudentWeakTopic.java`, `LearningOpportunity.java`, `AdvisoryPointsLedger.java`
- **Database Tables**: `student_profiles`, `assigned_micro_tasks`, `student_weak_topics`, `learning_opportunities`, `advisory_points_ledger`

#### 2. Current Implementation Status
- **PARTIALLY IMPLEMENTED (Fixture-Heavy Fallbacks)**. Dashboard controller and service are operational, but heavily padded with curated fallback responses whenever data is sparse.

#### 3. Bugs, Security Problems & Mock Behavior
- **Curated Fallback Fixtures**: `DashboardServiceImpl` injects hardcoded opportunities (`getCuratedOpportunities`), curated tasks (`getInitialTasksForProfile`), and static radar scores when empty.
- **Frontend Dual-Fallback**: `DashboardPage.tsx` initializes with `OPTION_B_DATA` and falls back to it on network error.
- **Missing Identity Scoping**: Accepts unauthenticated or mismatched `studentProfileId`.

#### 4. Missing Functionality & Required Tests
- Dashboard summary must strictly reflect genuine database rows for the authenticated student.
- Clear empty-state UI widgets when tasks or weak topics are empty, rather than injecting static demo fixtures.
- Unit tests for `getDashboardByUsername`.

#### 5. Role Dependencies
- Dependent on `FACULTY` (exam marks, assignments) and `ADMIN` (system baseline).

---

### Feature 5: Diagnostics and Remedial Assignments

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/components/views/DiagnosticsView.tsx`, `frontend/src/components/student/StudentExamAssessmentsView.tsx`, `frontend/src/components/student/RemedialQuizModal.tsx`
- **Frontend Service / API**: 
  - `apiService.getDiagnosticQuizzes()` (`GET /assessments/quizzes`)
  - `apiService.getDiagnosticQuizQuestions(quizId)` (`GET /assessments/quizzes/{quizId}/questions`)
  - `apiService.submitDiagnosticQuiz(...)` (`POST /assessments/quizzes/{quizId}/submit`)
  - `apiService.getStudentExamAssessments()` (`GET /students/exam-assessments`)
  - `apiService.submitPhysicalAssignmentByStudent(...)` (`POST /students/assignments/{taskId}/submit-physical`)
- **Backend Controller**: `AssessmentController.java`, `StudentController.java`, `FacultyController.java`
- **DTOs**: `StudentExamAssessmentDto.java`, `FacultyAssignmentDto.java`, `AiQuizQuestionDto.java`
- **Backend Service**: `AssessmentServiceImpl.java`, `FacultyAssignmentServiceImpl.java`, `AiServiceImpl.java`
- **Repositories**: `DiagnosticQuizRepository.java`, `DiagnosticQuestionRepository.java`, `AssignedMicroTaskRepository.java`, `FacultyAssignmentRepository.java`, `ExamAssessmentScoreRepository.java`
- **Entities**: `DiagnosticQuiz.java`, `DiagnosticQuestion.java`, `AssignedMicroTask.java`, `FacultyAssignment.java`, `ExamAssessmentScore.java`
- **Database Tables**: `diagnostic_quizzes`, `diagnostic_questions`, `assigned_micro_tasks`, `faculty_assignments`, `exam_assessment_scores`

#### 2. Current Implementation Status
- **FUNCTIONAL WITH SECURITY FLAWS & CODE DRIFT**. The core 10-question remedial loop triggered by scores < 70% is fully implemented, but contains answer key leaks and missing persistence records.

#### 3. Bugs, Security Problems & Mock Behavior
- **Answer Key Leak**: Diagnostic questions and remedial question endpoints return `correctOption` and `correctIndex` to the client in the initial GET response.
- **No Attempt Record**: `submitDiagnosticQuiz` computes a percentage and generates a remedial task, but persists no `DiagnosticAttempt` audit record.
- **Simulated Frontend Failure**: `DiagnosticsView.tsx` (line 190) synthesizes a failure score (`score = (count / totalQ) * 50`) on API catch.
- **Unverified Submission**: `submitPhysicalAssignmentByStudent` allows arbitrary students to mark any task ID as `SUBMITTED_FOR_REVIEW`.

#### 4. Missing Functionality & Required Tests
- Server-side answer hiding: strip `correctOption` from client DTOs.
- `DiagnosticAttempt` entity to persist student timestamp, score, and answers.
- Tests verifying that students scoring < 70% receive a 10-question remedial task, while >= 70% students do not.

#### 5. Role Dependencies
- `FACULTY` uploads 10-question assignments, grades exams, and physically inspects notebooks to award +100 points.

---

### Feature 6: Student Tasks and Completion

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/components/views/TasksView.tsx`, `frontend/src/pages/DashboardPage.tsx`
- **Frontend Service / API**: `apiService.getMicroTasks()`, `apiService.toggleTaskCompletion(taskId, completed)`
- **Backend Controller**: `backend/src/main/java/com/no_student_left_behind/backend/controller/TaskController.java` (`GET /api/v1/tasks`, `PATCH /api/v1/tasks/{taskId}/status`)
- **DTOs**: `TaskDto.java`, `TaskStatusUpdateRequest.java`
- **Backend Service**: `backend/src/main/java/com/no_student_left_behind/backend/service/impl/TaskServiceImpl.java`
- **Repositories**: `AssignedMicroTaskRepository.java`, `StudentProfileRepository.java`, `AdvisoryPointsLedgerRepository.java`
- **Entities**: `AssignedMicroTask.java`, `StudentProfile.java`, `AdvisoryPointsLedger.java`
- **Database Tables**: `assigned_micro_tasks`, `student_profiles`, `advisory_points_ledger`

#### 2. Current Implementation Status
- **BROKEN / DISCONNECTED**. `TasksView` is purely presentational and manipulates local state without calling backend APIs.

#### 3. Bugs, Security Problems & Mock Behavior
- **Frontend-Backend Contract Mismatch**: `api.ts` sends `{ completed: boolean }`, while backend `TaskStatusUpdateRequest` expects `{ status: string }`.
- **Swallowed Error**: `toggleTaskCompletion` catches exceptions and returns `{ success: true }`.
- **No API Call in `TasksView`**: When toggled from the dedicated Tasks tab, `DashboardLayout.tsx` updates `OPTION_B_DATA` in memory and makes zero HTTP requests.
- **BOLA & Privacy Leak**: `GET /api/v1/tasks` with null `studentProfileId` returns every task across all students in the database.
- **Asymmetric Ledger Reversals**: Marking a task PENDING deducts profile points, but fails to insert a compensating debit entry in `AdvisoryPointsLedger`.

#### 4. Missing Functionality & Required Tests
- Wire `TasksView` directly to `apiService.getMicroTasks()` and authenticated `PATCH /api/v1/tasks/{taskId}/status`.
- Principal ownership check before updating task status.
- Integration tests ensuring task toggling updates both profile balance and ledger history.

#### 5. Role Dependencies
- Dependent on AI engine and `FACULTY` for generated and assigned remedial tasks.

---

### Feature 7: Reassessment

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/components/views/ReassessmentView.tsx`, `frontend/src/components/student/RemedialQuizModal.tsx`
- **Frontend Service / API**: Direct `apiClient.post('/assessments/reassess?...')`
- **Backend Controller**: `AssessmentController.java` (`POST /api/v1/assessments/reassess`)
- **DTOs**: Query params mapped directly in controller
- **Backend Service**: `AssessmentServiceImpl.java` (`submitReassessment`)
- **Repositories**: `ReassessmentRecordRepository.java`, `StudentProfileRepository.java`, `SyllabusTopicRepository.java`, `AdvisoryPointsLedgerRepository.java`
- **Entities**: `ReassessmentRecord.java`, `StudentProfile.java`, `SyllabusTopic.java`, `Subject.java`
- **Database Tables**: `reassessment_records`, `student_profiles`, `syllabus_topics`, `subjects`

#### 2. Current Implementation Status
- **MOCK-DRIVEN / INSECURE**. `ReassessmentView` renders a static hardcoded card for Computer Networks with mock scores. Backend endpoint blindly accepts client-supplied scores.

#### 3. Bugs, Security Problems & Mock Behavior
- **Client-Supplied Scores**: `POST /api/v1/assessments/reassess` takes `preScore` and `postScore` as client request params and blindly credits points (`delta * 1.5`). Any student can inflate points arbitrarily with a single curl call.
- **Completely Static View**: `ReassessmentView.tsx` does not fetch real eligible reassessments from the server.

#### 4. Missing Functionality & Required Tests
- Reassessments must be driven by actual completed quiz attempts and evaluated server-side.
- Endpoint `GET /api/v1/assessments/reassessments/eligible` listing real pending retests.
- Tests ensuring points are awarded only when answers are verified server-side.

#### 5. Role Dependencies
- Dependent on diagnostic test completion and syllabus topic mapping.

---

### Feature 8: Advisory Points

#### 1. Full Stack Trace
- **React Page / Component**: Displayed in `DashboardPage.tsx`, `AcademicHistoryView.tsx`, `ReassessmentView.tsx`
- **Frontend Service / API**: Extracted from `/dashboard/summary` and `/students/transcript`
- **Backend Controller**: Embedded in `DashboardController.java`, `StudentController.java`, `TaskController.java`, `FacultyController.java`
- **DTOs**: `DashboardSummaryDto.java`, `ActivityDto.java`, `StudentTranscriptDto.java`
- **Backend Service**: `TaskServiceImpl.java`, `FacultyAssignmentServiceImpl.java`, `AssessmentServiceImpl.java`
- **Repositories**: `AdvisoryPointsLedgerRepository.java`, `StudentProfileRepository.java`
- **Entities**: `AdvisoryPointsLedger.java`, `StudentProfile.java`
- **Database Tables**: `advisory_points_ledger`, `student_profiles`

#### 2. Current Implementation Status
- **PARTIALLY IMPLEMENTED (Lacks Dedicated Audit View)**. The database ledger exists, but the student has no dedicated ledger page or pagination endpoint.

#### 3. Bugs, Security Problems & Mock Behavior
- **No Dedicated Ledger API**: Students can only view their last 5 ledger entries via `/dashboard/summary`.
- **State Drift**: `StudentProfile.totalAdvisoryPoints` is an integer scalar that can drift from the sum of `pointsDelta` in `advisory_points_ledger`.
- **Duplicate Crediting**: Lacks idempotency checks; rapid duplicate requests can award points multiple times.

#### 4. Missing Functionality & Required Tests
- Dedicated endpoint `GET /api/v1/students/points-ledger` returning full ledger history.
- Idempotency guards on all points-crediting actions.
- Verification that advisory points NEVER alter academic marks or CGPA.

#### 5. Role Dependencies
- `FACULTY` physical verification awards +100 points; `STUDENT` micro-task completion awards +15 to +50 points.

---

### Feature 9: Learning Opportunities

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/components/views/LearningHubView.tsx`, `frontend/src/components/dashboard/LearningOpportunitiesCard.tsx`
- **Frontend Service / API**: `apiService.getLearningOpportunities()` (`GET /recommendations/opportunities`)
- **Backend Controller**: `backend/src/main/java/com/no_student_left_behind/backend/controller/RecommendationController.java` (`GET /api/v1/recommendations/opportunities`)
- **DTOs**: `OpportunityDto.java`
- **Backend Service**: `backend/src/main/java/com/no_student_left_behind/backend/service/impl/RecommendationServiceImpl.java`
- **Repositories**: `LearningOpportunityRepository.java`, `StudentOpportunityRecommendationRepository.java`
- **Entities**: `LearningOpportunity.java`, `StudentOpportunityRecommendation.java`, `StudentProfile.java`
- **Database Tables**: `learning_opportunities`, `student_opportunity_recommendations`

#### 2. Current Implementation Status
- **DISCONNECTED IN UI**. The backend service works, but `LearningHubView.tsx` reads static `OPTION_B_DATA` from `DashboardLayout.tsx` instead of calling `apiService`.

#### 3. Bugs, Security Problems & Mock Behavior
- **No-op Handler**: Clicking "Details" in `LearningHubView` executes `onExplore={() => {}}` in `DashboardLayout.tsx`.
- **Synthetic Match Scores**: When personalized recommendations are absent, `DashboardServiceImpl` and `RecommendationServiceImpl` assign a static 92.0% match score to generic active opportunities.

#### 4. Missing Functionality & Required Tests
- Connect `LearningHubView.tsx` directly to `apiService.getLearningOpportunities()`.
- Interactive opportunity details modal with external URL linking.
- Tests verifying opportunity recommendations map to detected subject skill gaps.

#### 5. Role Dependencies
- Dependent on `ADMIN` or seed data to populate active `learning_opportunities`.

---

### Feature 10: Career Guidance and Skill-Gap Analysis

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/components/views/CareerGuidanceView.tsx`, `frontend/src/components/dashboard/AcademicSkillProfile.tsx`
- **Frontend Service / API**: `apiService.getCareerRecommendation(profileId, refresh)` (`GET /ai/career-guidance`)
- **Backend Controller**: `backend/src/main/java/com/no_student_left_behind/backend/controller/AiController.java` (`GET /api/v1/ai/career-guidance`)
- **DTOs**: `AiCareerRecommendationDto.java`, `StudentTranscriptDto.java`
- **Backend Service**: `backend/src/main/java/com/no_student_left_behind/backend/service/impl/AiServiceImpl.java`, `TeachingAllocationServiceImpl.java`
- **Repositories**: `CareerGuidanceRecordRepository.java`, `StudentProfileRepository.java`, `ExamAssessmentScoreRepository.java`
- **Entities**: `CareerGuidanceRecord.java`, `StudentProfile.java`, `ExamAssessmentScore.java`
- **Database Tables**: `career_guidance_records`, `student_profiles`, `exam_assessment_scores`

#### 2. Current Implementation Status
- **OPERATIONAL WITH DEDUPLICATION & PII DEFECTS**. Live AI call to Gemini with in-flight request deduplication is active, but leaks student PII and consumes synthetic scores.

#### 3. Bugs, Security Problems & Mock Behavior
- **PII Exposure in AI Prompt**: Prompt sent to Gemini explicitly interpolates `studentName` and branch, violating data minimization.
- **Fictitious Inputs**: Prompt receives synthetic exam scores fabricated from CGPA rather than real recorded evidence.
- **IDOR**: Accepts arbitrary `studentProfileId` from query string.

#### 4. Missing Functionality & Required Tests
- PII anonymization: send strictly anonymized course scores, academic year, and skill metrics to external AI.
- Cache career recommendations in `CareerGuidanceRecord` to minimize redundant external API tokens.
- Tests verifying that AI recommendations fail over safely to heuristics without leaking PII.

#### 5. Role Dependencies
- Dependent on verified course scores entered by `FACULTY` across all 4 academic years.

---

### Feature 11: Student Progress Reports

#### 1. Full Stack Trace
- **React Page / Component**: `frontend/src/components/views/ProgressView.tsx`, `frontend/src/components/views/AcademicHistoryView.tsx` (Export CSV button)
- **Frontend Service / API**: None in `ProgressView`; `apiClient.get('/students/transcript')` in `AcademicHistoryView`
- **Backend Controller**: No dedicated report controller in backend.
- **DTOs**: None dedicated.
- **Backend Service**: None dedicated.
- **Repositories**: None dedicated.
- **Entities**: `AcademicRecord.java`, `StudentProfile.java`
- **Database Tables**: `academic_records`, `student_profiles`

#### 2. Current Implementation Status
- **MOCKED IN FRONTEND / ABSENT IN BACKEND**. `ProgressView.tsx` renders static `MOCK_ACADEMIC_PROGRESS`. CSV export in `AcademicHistoryView` dumps synthetic transcript rows.

#### 3. Bugs, Security Problems & Mock Behavior
- **Purely Mock Progress View**: Zero backend integration in `ProgressView.tsx`.
- **No Official Report Generation**: No capability to generate authenticated PDF student progress reports.

#### 4. Missing Functionality & Required Tests
- Backend endpoint `GET /api/v1/students/progress-report` providing longitudinal SGPA/CGPA trajectory from `AcademicRecord`.
- Official printable/downloadable PDF report generator.
- Integration tests ensuring historical CGPA curves match actual recorded semester grades.

#### 5. Role Dependencies
- Dependent on multi-semester grades submitted by `FACULTY` and semester finalization by `ADMIN`.

---

## Cross-Cutting Defect Matrix

| Feature | Implementation | BOLA / Auth | Mock Fallback | Missing Backend | Broken Contract |
|---|:---:|:---:|:---:|:---:|:---:|
| 1. Auth & Profile | Partial | Yes (permitAll) | Yes (DEMO_STUDENT) | Missing `/students/profile` | No |
| 2. Academic Records | Partial | Yes (IDOR) | Yes (Hardcoded FE-BE) | No longitudinal query | Yes (Fixed columns) |
| 3. Marks & CGPA | Partial | Yes (IDOR) | Yes (CGPA synthesis) | No attendance model | No |
| 4. Dashboard | Partial | Yes (IDOR) | Yes (OPTION_B_DATA) | No | No |
| 5. Diagnostics & Remedial | Functional | Yes (Leakage) | Yes (Simulated fail) | No DiagnosticAttempt | No |
| 6. Tasks & Completion | Broken | Yes (BOLA) | Yes (Local state) | No | Yes (completed vs status) |
| 7. Reassessment | Mocked | Yes (Spoofing) | Yes (Static card) | No server evaluation | Yes (Query params) |
| 8. Advisory Points | Partial | Yes (Duplicate) | Yes (Static 485/680) | Missing `/points-ledger` | No |
| 9. Learning Hub | Disconnected | No | Yes (Static list) | No interactive modal | Yes (No-op onExplore) |
| 10. Career Guidance | Operational | Yes (IDOR/PII) | No (Live Gemini) | No PII mask | No |
| 11. Progress Reports | Mocked | N/A | Yes (MOCK_PROGRESS)| Missing report service | No |

---
*End of Audit Report.*

