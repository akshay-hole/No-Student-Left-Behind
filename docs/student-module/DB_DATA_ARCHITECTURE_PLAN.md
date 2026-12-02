# Database-Driven Data Architecture Plan

**Document:** `docs/student-module/DB_DATA_ARCHITECTURE_PLAN.md`  
**Classification:** Target Architecture & Modernization Blueprint  
**Repository:** `akshay-hole/No-Student-Left-Behind`  
**Date:** November 5, 2026  

---

## 1. Architectural Vision

The target architecture transitions **No-Student-Left-Behind** from an application dependent on static arrays, mock fallbacks, and hardcoded legacy constants into an **enterprise-grade, database-driven system** where **PostgreSQL is the single source of truth** for all institutional, academic, assessment, and remediation workflows.

```mermaid
flowchart TD
    subgraph Frontend["React 19 + TypeScript Frontend"]
        UI_Comp["Dynamic UI Components"]
        API_Client["Strict API Client (Zero-Mock)"]
        Error_Boundary["Component Error Boundaries"]
    end

    subgraph Backend["Spring Boot 3.3.4 (Java 21)"]
        Sec["Security & StudentSecurityService (JWT Principal)"]
        Service_Layer["Dynamic Service Layer (No Fallback Mocks)"]
        Enum_Layer["Domain Enums (Closed-Set Values)"]
        Policy_Engine["Institutional Policy Engine (Thresholds & Rewards)"]
    end

    subgraph Database["PostgreSQL (Neon Cloud / Local)"]
        Schema_Tables["Academic Structure (Dept, Subject, Scheme, Component)"]
        Student_Tables["Longitudinal History (Profile, Enrollment, Record, Scores)"]
        Remedial_Tables["Remediation Engine (WeakTopic, Task, Assignment, Points)"]
        Audit_Tables["Audit & Security (AuditLog, HodAppointment)"]
    end

    UI_Comp --> API_Client
    API_Client -->|Bearer JWT| Sec
    Sec --> Service_Layer
    Service_Layer --> Enum_Layer
    Service_Layer --> Policy_Engine
    Service_Layer --> Database
```

---

## 2. Target Entity-Relationship Model (Zero Flyway / Schema Compatible)

All entity refinements will be achieved using JPA Hibernate `ddl-auto=update` without introducing Flyway or destructive schema modifications.

### 2.1 Academic Structure & Dynamic Schemes
* **`Department`**: Normalized entity representing academic departments.
  * Fields: `id`, `code`, `name`, `hodName`, `isActive`.
  * Relationship: Foreign key referenced by `StudentProfile`, `FacultyProfile`, and `Subject`.
* **`Subject`**: Academic course offering.
  * Fields: `id`, `code`, `name`, `credits`, `isActive`, `department_id (FK)`, `semester_id (FK)`.
* **`AssessmentScheme`**: Autonomous institutional scheme configuration.
  * Fields: `id`, `subject_id (FK)`, `schemeName`, `academicYear`, `calculationMethod (Enum)`, `totalMaxMarks (BigDecimal)`, `overallPassingPercentage (BigDecimal)`, `remediationThresholdPercentage (BigDecimal)`, `status (Enum)`, `publishedAt`.
* **`AssessmentComponent`**: Modular assessment components (CIE & End-Sem).
  * Fields: `id`, `scheme_id (FK)`, `componentCode (Enum/String)`, `displayName`, `category (Enum)`, `maxRawMarks (BigDecimal)`, `weightagePercent (BigDecimal)`, `passingMarks (BigDecimal)`, `sequenceOrder (int)`, `isMandatory (boolean)`, `isActive (boolean)`.

### 2.2 Student Longitudinal Evaluation & Evidence
* **`StudentProfile`**: Student identity, cohort, and cumulative standing.
  * Fields: `id`, `user_id (FK)`, `rollNumber`, `department_id (FK)`, `currentYearCode (Enum)`, `currentSemester (int)`, `division`, `admissionYear`, `graduationYearExpected`, `currentCgpa (Double)`, `totalAdvisoryPoints (int)`.
* **`SubjectEnrollment`**: Student enrollment in a subject for a specific semester.
  * Fields: `id`, `student_profile_id (FK)`, `subject_id (FK)`, `attendancePercentage (Double)`.
* **`ExamAssessmentScore`**: Authentic recorded marks per assessment component.
  * Fields: `id`, `student_profile_id (FK)`, `subject_id (FK)`, `component_id (FK, nullable)`, `examType (Enum/String)`, `evaluator_id (FK)`, `maxMarks (Double/BigDecimal)`, `obtainedMarks (Double/BigDecimal)`, `percentage (Double)`, `status (Enum)`, `isAbsent (Boolean)`, `isExempt (Boolean)`, `evaluationDate (LocalDate)`, `remarks (String)`.

### 2.3 Remediation Loop & Advisory Points
* **`StudentWeakTopic`**: Diagnosed gap tracking.
  * Fields: `id`, `student_profile_id (FK)`, `subject_id (FK)`, `topic_id (FK, nullable)`, `examType (String)`, `initialScore (Double)`, `remediationStatus (Enum)`.
* **`FacultyAssignment`**: Faculty remedial assignment definitions.
  * Fields: `id`, `subject_id (FK)`, `faculty_profile_id (FK)`, `examType (String)`, `title`, `description`, `questionsJson (Text)`, `pointsReward (int)`, `dueDate (LocalDate)`, `assignmentType (Enum)`.
* **`AssignedMicroTask`**: Student task assignments linked to physical notebooks.
  * Fields: `id`, `student_profile_id (FK)`, `subject_id (FK)`, `faculty_assignment_id (FK)`, `title`, `description`, `pointsReward (int)`, `dueDate (LocalDate)`, `status (Enum)`, `isPhysicallyVerified (Boolean)`, `verifiedByFacultyName (String)`, `verificationRemarks (String)`, `verifiedAt (LocalDateTime)`.
* **`AdvisoryPointsLedger`**: Audit trail of advisory points earned.
  * Fields: `id`, `student_profile_id (FK)`, `pointsEarned (int)`, `activityType (Enum)`, `activityReferenceId (Long)`, `awardedBy (String)`, `awardedAt (LocalDateTime)`, `remarks (String)`.

### 2.4 New Real Database Entity: `AuditLog`
To eliminate the client-fabricated audit logs in the admin console:
* **`AuditLog`**:
  * `Long id`: Primary key.
  * `String actorUsername`: Authenticated user who performed the action.
  * `String role`: Role of the actor (`ADMIN`, `DEPT_ADMIN`, `FACULTY`, `STUDENT`).
  * `String action`: Discrete system action (`USER_CREATED`, `USER_DEACTIVATED`, `USER_RESTORED`, `MARKS_RECORDED`, `ASSIGNMENT_VERIFIED`, `HOD_APPOINTED`).
  * `String entityType`: Entity modified (`User`, `StudentProfile`, `ExamAssessmentScore`, `FacultyAssignment`).
  * `String entityId`: ID of the target record.
  * `String ipAddress`: Client IP address extracted from `HttpServletRequest`.
  * `LocalDateTime timestamp`: Event timestamp.
  * `String details`: JSON or textual description of the action.

---

## 3. Dynamic Assessment Scheme & Component Architecture

### 3.1 Scheme Lifecycle
```mermaid
stateDiagram-v2
    [*] --> DRAFT: Faculty / Dept Admin Creates Scheme
    DRAFT --> UNDER_REVIEW: Components Added & Validated
    UNDER_REVIEW --> PUBLISHED: Total Max Marks & Weightages Validated (100%)
    PUBLISHED --> ARCHIVED: Superseded by New Academic Year Scheme
    ARCHIVED --> [*]
```

1. **Strict Server-Side Validation**:
   * Total component `weightagePercent` must sum to **100.00%**.
   * Total component `maxRawMarks` must match scheme `totalMaxMarks` (when method is `RAW_SUM`).
   * Published schemes are **immutable** for historical terms; modifications create a new version tag.
2. **Dynamic Frontend Rendering**:
   * Frontend views ([FacultyGradesView.tsx](file:///frontend/src/components/faculty/FacultyGradesView.tsx), [AcademicHistoryView.tsx](file:///frontend/src/components/views/AcademicHistoryView.tsx)) query published components for the subject:
     ```http
     GET /api/v1/faculty/subjects/{subjectId}/components
     ```
   * The UI renders grade sheet columns, CSV headers, and mark entry inputs dynamically based on the returned component list.
   * Total marks are calculated as $\sum \text{component.maxRawMarks}$ rather than hardcoded 185.

---

## 4. Institutional Policy & Rules Configuration Engine

Instead of scattering magic numbers (`70.0%`, `50.0%`, `+100 Points`, `plusDays(5)`) throughout Java classes and React files, centralize them into a structured Spring `@ConfigurationProperties` class:

```java
@Configuration
@ConfigurationProperties(prefix = "app.institutional-policy")
@Getter
@Setter
public class InstitutionalPolicyProperties {
    private Double gapRemediationThresholdPercentage = 70.0;
    private Double attendanceDeficitThresholdPercentage = 75.0;
    private Double standardPassingPercentage = 40.0;
    private Integer remedialPhysicalVerificationPoints = 100;
    private Integer reassessmentPassPoints = 50;
    private Integer microTaskCompletionPoints = 25;
    private Integer defaultRemedialDueDays = 5;
    private Integer defaultQuizDueDays = 3;
}
```

This ensures:
* Institutional policies can be adjusted per environment without code recompilation.
* The 70.0% subject-level remediation rule is enforced uniformly across mark recording, diagnostic quizzes, and student alerts.
* Advisory points awards are uniform and idempotent.

---

## 5. Domain Enum Strategy

Replace loose string literals across the platform with strongly-typed Enums:

### Backend Enums (`com.no_student_left_behind.backend.entity.enums`)
```java
public enum ExamType {
    UNIT_TEST_1, IN_SEM, UNIT_TEST_2, TERM_WORK, PRELIM, PRACTICAL, ORAL_VIVA, CONTINUOUS_INTERNAL
}

public enum AssessmentCategory {
    THEORY_INTERNAL, PRACTICAL_VIVA, TERM_WORK, END_SEM_THEORY, CONTINUOUS_EVALUATION
}

public enum CalculationMethod {
    RAW_SUM, WEIGHTED_AVERAGE, BEST_OF_TWO, DIRECT_PERCENTAGE
}

public enum SchemeStatus {
    DRAFT, UNDER_REVIEW, PUBLISHED, ARCHIVED, DEPRECATED
}

public enum EvaluationState {
    RECORDED, PENDING, ABSENT, EXEMPT
}

public enum SemesterStatus {
    CLEARED, ATKT, IN_PROGRESS, UPCOMING
}

public enum TaskStatus {
    PENDING, SUBMITTED_FOR_REVIEW, COMPLETED, COMPLETED_VERIFIED, OVERDUE
}

public enum AssignmentType {
    TEST_LINKED, TOPIC_DRILL, REMEDIAL_EXAM, FACULTY_CUSTOM
}

public enum PointsActivityType {
    PHYSICAL_VERIFICATION, REASSESSMENT, MICRO_TASK_COMPLETION, OPPORTUNITY_ENROLL, ENROLLMENT_BONUS
}

public enum AcademicYearCode {
    FE, SE, TE, BE
}
```

### Matching Frontend TypeScript Types (`frontend/src/types/domainEnums.ts`)
```typescript
export type ExamType = 'UNIT_TEST_1' | 'IN_SEM' | 'UNIT_TEST_2' | 'TERM_WORK' | 'PRELIM' | 'PRACTICAL' | 'ORAL_VIVA' | 'CONTINUOUS_INTERNAL';
export type AssessmentCategory = 'THEORY_INTERNAL' | 'PRACTICAL_VIVA' | 'TERM_WORK' | 'END_SEM_THEORY' | 'CONTINUOUS_EVALUATION';
export type EvaluationState = 'RECORDED' | 'PENDING' | 'ABSENT' | 'EXEMPT';
export type SemesterStatus = 'CLEARED' | 'ATKT' | 'IN_PROGRESS' | 'UPCOMING';
export type TaskStatus = 'PENDING' | 'SUBMITTED_FOR_REVIEW' | 'COMPLETED' | 'COMPLETED_VERIFIED' | 'OVERDUE';
```

---

## 6. Removal of Client-Side Fabrication & Mock Swallowing

### 6.1 Eliminate `fetchWithFallback` in [api.ts](file:///frontend/src/services/api.ts)
* Replace all `fetchWithFallback` wrappers with standard async Axios calls that propagate responses and reject on error.
* Components must handle loading, error, and empty states explicitly.

### 6.2 Retire All 4 Mock Data Files
* Remove `mockOptionBData.ts`, `mockData.ts`, `mockFacultyData.ts`, and `mockAdminData.ts`.
* Connect views directly to real backend REST endpoints:
  * [ProgressView.tsx](file:///frontend/src/components/views/ProgressView.tsx) -> `/api/v1/students/academic-history`
  * [TasksView.tsx](file:///frontend/src/components/views/TasksView.tsx) -> `/api/v1/tasks/my`
  * [LearningHubView.tsx](file:///frontend/src/components/views/LearningHubView.tsx) -> `/api/v1/recommendations/opportunities`
  * [ReassessmentView.tsx](file:///frontend/src/components/views/ReassessmentView.tsx) -> `/api/v1/assessments/weak-topics`
  * [AdminDashboardPage.tsx](file:///frontend/src/pages/AdminDashboardPage.tsx) -> `/api/v1/admin/audit-logs`

### 6.3 Remove Client-Side Mark Simulation
* Remove `handleSimulateClass()` from [RecordExamMarksModal.tsx](file:///frontend/src/components/faculty/RecordExamMarksModal.tsx).
* Remove the fake score calculation (`Math.round((count / totalQ) * 50)`) from [DiagnosticsView.tsx](file:///frontend/src/components/views/DiagnosticsView.tsx).

---

## 7. Phased Implementation Roadmap

```mermaid
gantt
    title PostgreSQL Single Source of Truth Implementation
    dateFormat  YYYY-MM-DD
    section Phase A: Enums & Policies
    Create Domain Enums & Policy Config :done, a1, 2026-11-05, 1d
    Add AuditLog Entity & Repository    :a2, after a1, 1d
    section Phase B: Backend Refactor
    FacultyAssignmentServiceImpl Cleanups:b1, after a2, 1d
    TeachingAllocation & Marks Decoupling:b2, after b1, 1d
    Dashboard & AI Heuristic Alignment   :b3, after b2, 1d
    section Phase C: Frontend Modernization
    Delete Mock Files & fetchWithFallback:c1, after b3, 1d
    Dynamic Grades, Tracker & Tasks Views:c2, after c1, 2d
    section Phase D: Validation
    Execute Automated Test Suites & Build:d1, after c2, 1d
```

### Phase A: Domain Enums & Institutional Policy Configuration
* Introduce the 10 Java enums in `backend/src/main/java/com/no_student_left_behind/backend/entity/enums/`.
* Introduce matching TypeScript union types in `frontend/src/types/domainEnums.ts`.
* Create `InstitutionalPolicyProperties.java` for centralizing 70.0% threshold, 75.0% attendance, and points rewards.
* Create persistent `AuditLog` entity, repository, and controller.

### Phase B: Backend Services Data-Binding Refactoring
* In `FacultyAssignmentServiceImpl.java`:
  * Remove `generateDefaultQuestionsForSubject()`; bind to `faculty_assignments.questions_json` and `diagnostic_questions`.
  * Eliminate acting faculty fallback `findAll().findFirst()`.
  * Eliminate fallback CIE components; require published scheme.
* In `TeachingAllocationServiceImpl.java`:
  * Decouple mark entry from syllabus `topicId`; bind directly to `componentId` / `subjectId`.
  * Update remediation trigger to institutional policy 70.0% threshold.
* In `DashboardServiceImpl.java`:
  * Remove `buildFallbackDashboardDto()` and static `List.of()` mock methods.
  * Query live data from `StudentWeakTopic`, `AssignedMicroTask`, `LearningOpportunity`, and `AdvisoryPointsLedger`.

### Phase C: Frontend Contract Alignment & Mock Elimination
* Remove `mockOptionBData.ts`, `mockData.ts`, `mockFacultyData.ts`, and `mockAdminData.ts`.
* In `api.ts`, remove `fetchWithFallback()`; throw and handle genuine HTTP errors.
* Refactor [ProgressView.tsx](file:///frontend/src/components/views/ProgressView.tsx), [TasksView.tsx](file:///frontend/src/components/views/TasksView.tsx), [LearningHubView.tsx](file:///frontend/src/components/views/LearningHubView.tsx), and [ReassessmentView.tsx](file:///frontend/src/components/views/ReassessmentView.tsx) to fetch live data from REST APIs.
* Refactor [FacultyGradesView.tsx](file:///frontend/src/components/faculty/FacultyGradesView.tsx) and [FacultyExamTrackerView.tsx](file:///frontend/src/components/faculty/FacultyExamTrackerView.tsx) to render dynamic component columns.
* Remove client-side data simulation from [RecordExamMarksModal.tsx](file:///frontend/src/components/faculty/RecordExamMarksModal.tsx) and [DiagnosticsView.tsx](file:///frontend/src/components/views/DiagnosticsView.tsx).

### Phase D: Seeder Modernization & Validation
* Correct `DataInitializerServiceImpl.java` seed schemes to sum to 100 max marks and 100% weightage.
* Update seeder default remediation threshold to 70.0%.
* Eliminate synthetic CGPA-derived student marks generation.
* Run full backend regression test suite and frontend type-check to confirm zero regressions.

---

## 8. Verification Strategy & Acceptance Criteria

1. **Zero Mock Imports**: A repository-wide grep for `mockData`, `mockOptionBData`, `mockFacultyData`, `mockAdminData`, and `fetchWithFallback` must return **0 results**.
2. **Zero Fixed Grade Columns**: In `FacultyGradesView` and `AcademicHistoryView`, table headers must adapt automatically to any published subject scheme.
3. **Database Provenance for All Data**: Every student metric, radar skill, task, and opportunity rendered on screen must trace directly to a row in PostgreSQL.
4. **Audit Trail Completeness**: Every administrative user status update and faculty verification must persist an unmodifiable row in `audit_logs`.
5. **Automated Testing Gate**: All unit and security tests must execute and pass without skipping (`./gradlew test`).

