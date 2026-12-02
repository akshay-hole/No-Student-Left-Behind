# Student Module Implementation Plan: Zero-Defect Architecture

**Target Module:** Student Workspace (Scholar)  
**Branch:** `feature/student-module-phase-1`  
**Governing Source:** `docs/project-reference/No_Student_Left_Behind_Source_of_Truth.md` & `docs/student-module/STUDENT_MODULE_AUDIT.md`  

---

## 1. Core Principles & Non-Negotiable Constraints

1. **Continuous 4-Year Academic Memory**: Student records must span Semesters 1–8 (FE, SE, TE, BE) permanently without reset at semester boundaries.
2. **Authoritative Subject-Level Remediation**: Remediation is triggered strictly at the **Subject level** when a qualifying examination score is **< 70%**, requiring a **10-question assignment**. Micro-topic tracking is retired.
3. **Strict Separation of Official Grades & Advisory Points**: Advisory performance points are strictly motivational/advisory and must **never** modify, override, or calculate official academic grades, SGPA, or CGPA.
4. **No Flyway**: Rely entirely on clean JPA/Hibernate entity mappings and Hibernate `ddl-auto=update`. Do not introduce Flyway or database migration scripts.
5. **Elimination of Fictitious / Mock Fallbacks**: Eliminate synthetic marks generation, static UI mock fixtures, and swallowed catch blocks. Offline or error states must be explicit.
6. **Zero Duplicate Features**: Reuse and harden existing services (`TeachingAllocationService`, `FacultyAssignmentService`, `AssessmentService`, `DashboardService`, `TaskService`) rather than duplicating endpoints or tables.

---

## 2. Implementation Phasing Roadmap

```mermaid
flowchart LR
    P1["Phase 1: Security, Identity & Contract Hardening"] --> P2["Phase 2: Real Longitudinal History & Marks"]
    P2 --> P3["Phase 3: Secure Diagnostic & Remedial Loop"]
    P3 --> P4["Phase 4: Real Tasks, Points Ledger & Live Views"]
    P4 --> P5["Phase 5: PII-Safe AI Career Engine & Reports"]
```

---

### Phase 1: Security, Identity Binding & Contract Hardening (Immediate Focus)

#### Objective
Eliminate P0 security risks, enforce principal-bound authorization across all student endpoints, resolve frontend-backend contract mismatches, strip answer key leakage, and stop synthetic score generation.

#### Tasks to Execute

1. **Spring Security & Route Protection**:
   - Update `SecurityConfig.java`: Remove `permitAll()` on `/api/v1/students/**`, `/api/v1/tasks/**`, `/api/v1/assessments/**`, and `/api/v1/dashboard/**`.
   - Require `hasRole('STUDENT')` or `hasAnyRole('STUDENT', 'FACULTY', 'ADMIN', 'DEPT_ADMIN')` on appropriate paths.
   - Enable method-level security with `@PreAuthorize("hasRole('STUDENT')")` on self-service student methods.

2. **Principal-Bound Identity Resolution (Eliminate BOLA / IDOR)**:
   - In `StudentController.java`, `DashboardController.java`, `TaskController.java`, `AssessmentController.java`, and `AiController.java`:
     - Disallow caller-supplied `studentProfileId` overrides on student self-service routes.
     - Extract the student identity strictly from `@AuthenticationPrincipal UserDetails userDetails`.
     - Remove fallback to `studentProfileRepository.findAll().stream().findFirst()`. Unauthenticated or unresolved requests must throw `UnauthorizedException` (401) or `AccessDeniedException` (403).

3. **Fix Frontend-Backend Contract Mismatch & Swallowed Errors**:
   - Backend `TaskController.java`: Standardize `PATCH /api/v1/tasks/{taskId}/status` to accept both `{ "status": "COMPLETED" }` and `{ "completed": true }` to maintain backwards compatibility while enforcing clean typing.
   - Frontend `frontend/src/services/api.ts`:
     - Send `{ status: completed ? 'COMPLETED' : 'PENDING' }`.
     - Remove error-swallowing catch blocks (`return { success: true }` on failure); propagate real API errors or return `{ success: false, error }`.

4. **Remediate Answer Key Exposure**:
   - Backend `AssessmentServiceImpl.java` and `AssessmentController.java`:
     - In `getQuizQuestionsDto`, `getRemedialQuestionsForTopic`, and `getRemedialQuestionsForSubject`, remove `correctOption` and `correctIndex` from response maps returned to students.
     - Maintain answer evaluation strictly server-side inside `submitDiagnosticQuiz`.

5. **Eliminate Synthetic Marks Fabrication**:
   - In `TeachingAllocationServiceImpl.java` (lines 556-560) and `FacultyAssignmentServiceImpl.java` (lines 499-507):
     - Remove the `student.getCurrentCgpa() < 7.0 ? 12.0 : 22.0` score injection.
     - When marks are absent in `ExamAssessmentScore`, preserve them as `null` or explicit status `PENDING`. Do not calculate fake totals.

6. **Add Missing Dedicated Profile Endpoint**:
   - Add `GET /api/v1/students/profile` in `StudentController.java` returning the authenticated student's profile, roll number, department, semester, and current standing.
   - Point `apiService.getStudentProfile()` to `/students/profile`.

---

### Phase 2: Real Longitudinal History & Dynamic Marks Ledger

#### Objective
Provide genuine 4-year multi-semester academic history (Semesters 1–8) from `AcademicRecord` and dynamic assessment scheme components, without static UI cards or fixed 5-column schemas.

#### Tasks to Execute
1. Query `AcademicRecord` by `studentProfileId` ordered by `semesterNumber` ascending to build real SGPA/CGPA historical curves.
2. Replace hardcoded `years` array in `AcademicHistoryView.tsx` with dynamic response data.
3. Align student grade calculations to dynamic assessment components configured by `DEPT_ADMIN`, using `BigDecimal` arithmetic.
4. Support distinct states: `RECORDED`, `PENDING`, `ABSENT`, and `EXEMPT`.

---

### Phase 3: Secure Diagnostic Assessment & Remedial Loop Hardening

#### Objective
Solidify the 10-question remedial loop triggered at the Subject level (< 70%), persist genuine quiz submission records, and replace client-spoofed reassessments with server-evaluated tests.

#### Tasks to Execute
1. Introduce a lightweight `DiagnosticAttempt` entity to record quiz submission timestamps, student answers, and raw scores.
2. Enforce the strict 70.0% subject-level threshold across all marks entry and diagnostic checks.
3. Deprecate client-supplied scores on `POST /api/v1/assessments/reassess`; require students to submit actual question answers that are scored server-side before awarding advisory points.
4. Verify that physical inspection by `FACULTY` remains the sole mechanism to award the full +100 points reward for 10-question assignments.

---

### Phase 4: Real Tasks, Points Ledger & Live Views Integration

#### Objective
Connect `TasksView`, `ProgressView`, and `LearningHubView` to live backend APIs, eliminating mock data fallbacks and enabling full advisory points auditability.

#### Tasks to Execute
1. Refactor `TasksView.tsx` to call `apiService.getMicroTasks()` on mount and use `apiService.toggleTaskCompletion()` with real error handling.
2. Refactor `ProgressView.tsx` to consume live longitudinal data from `AcademicRecord`.
3. Add `GET /api/v1/students/points-ledger` in `StudentController.java` returning the complete `AdvisoryPointsLedger` history with pagination.
4. Connect `LearningHubView.tsx` to `apiService.getLearningOpportunities()` with an interactive modal linking to external learning resources.

---

### Phase 5: PII-Safe AI Career Engine & Verifiable Progress Reports

#### Objective
Ensure data minimization in external AI prompts, cache recommendations in `CareerGuidanceRecord`, and provide authentic PDF progress report generation.

#### Tasks to Execute
1. Anonymize career guidance prompts: strip student name, roll number, and personal identifiers. Transmit only branch, semester, course scores, and skill metrics to Gemini.
2. Cache career recommendations in `CareerGuidanceRecord` to reduce redundant external AI calls.
3. Build `GET /api/v1/students/progress-report` to generate verifiable, printable student progress summaries.
4. Comprehensive automated integration and unit test suite covering the entire Student Module.

---

## 3. Phase 1 Execution Scope: Sequence & Exact Files

### Execution Sequence

1. **Security & Controller Identity Binding**:
   - `backend/src/main/java/com/no_student_left_behind/backend/config/SecurityConfig.java`
   - `backend/src/main/java/com/no_student_left_behind/backend/controller/StudentController.java`
   - `backend/src/main/java/com/no_student_left_behind/backend/controller/TaskController.java`
   - `backend/src/main/java/com/no_student_left_behind/backend/controller/DashboardController.java`
   - `backend/src/main/java/com/no_student_left_behind/backend/controller/AssessmentController.java`
   - `backend/src/main/java/com/no_student_left_behind/backend/controller/AiController.java`

2. **Service Hardening (Data Integrity & Answer Leak Prevention)**:
   - `backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java`
   - `backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java`
   - `backend/src/main/java/com/no_student_left_behind/backend/service/impl/AssessmentServiceImpl.java`
   - `backend/src/main/java/com/no_student_left_behind/backend/service/impl/TaskServiceImpl.java`
   - `backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java`

3. **Frontend API & Contract Alignment**:
   - `frontend/src/services/api.ts`
   - `frontend/src/context/AuthContext.tsx`
   - `frontend/src/components/views/TasksView.tsx`
   - `frontend/src/layouts/DashboardLayout.tsx`

4. **Automated Verification Tests**:
   - `backend/src/test/java/com/no_student_left_behind/backend/controller/StudentControllerSecurityTest.java`

---

### Exact Files Expected to Change in Phase 1

| Component | File Path | Action | Description |
|---|---|:---:|---|
| **Backend Config** | `backend/src/main/resources/application.yaml` | Maintain | Keep secrets externalized via env vars |
| **Backend Security** | `backend/src/main/java/com/no_student_left_behind/backend/config/SecurityConfig.java` | Modify | Secure student, task, assessment, and dashboard routes |
| **Backend Controller**| `backend/src/main/java/com/no_student_left_behind/backend/controller/StudentController.java` | Modify | Add `/profile` endpoint; bind principal to transcript and assignments |
| **Backend Controller**| `backend/src/main/java/com/no_student_left_behind/backend/controller/TaskController.java` | Modify | Add principal extraction; accept both status and completed |
| **Backend Controller**| `backend/src/main/java/com/no_student_left_behind/backend/controller/DashboardController.java` | Modify | Bind principal to dashboard summary |
| **Backend Controller**| `backend/src/main/java/com/no_student_left_behind/backend/controller/AssessmentController.java` | Modify | Secure quiz submission and reassessment; bind student |
| **Backend Controller**| `backend/src/main/java/com/no_student_left_behind/backend/controller/AiController.java` | Modify | Bind career guidance to authenticated principal |
| **Backend Service** | `backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java` | Modify | Remove synthetic CGPA-based mark fabrication |
| **Backend Service** | `backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java` | Modify | Remove synthetic mark fabrication; enforce task ownership |
| **Backend Service** | `backend/src/main/java/com/no_student_left_behind/backend/service/impl/AssessmentServiceImpl.java` | Modify | Strip `correctOption` and `correctIndex` from student quiz DTOs |
| **Backend Service** | `backend/src/main/java/com/no_student_left_behind/backend/service/impl/TaskServiceImpl.java` | Modify | Restrict task listing to student scope; fix ledger reversals |
| **Frontend API** | `frontend/src/services/api.ts` | Modify | Align task status payload; remove silent error swallowing |
| **Frontend Context** | `frontend/src/context/AuthContext.tsx` | Modify | Ensure student auth token and profile ID are properly synchronized |
| **Frontend Layout** | `frontend/src/layouts/DashboardLayout.tsx` | Modify | Wire `TasksView` task toggle to `apiService` |
| **Frontend View** | `frontend/src/components/views/TasksView.tsx` | Modify | Make TasksView interact directly with live task state |
| **Backend Test** | `backend/src/test/java/com/no_student_left_behind/backend/StudentModulePhase1Test.java` | Create | Automated tests for security, BOLA prevention, and contracts |

---

*End of Implementation Plan.*

