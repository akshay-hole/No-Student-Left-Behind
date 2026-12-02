# Comprehensive Repository-Wide Data Source & Hardcoded Data Audit

**Document:** `docs/student-module/DATA_SOURCE_AUDIT.md`  
**Classification:** Institutional Architecture & Security Review  
**Repository:** `akshay-hole/No-Student-Left-Behind`  
**Audit Scope:** Entire Backend (`backend/src/main/java`, 163 files), Frontend (`frontend/src`, 68 files), Database Seeding (`DataInitializerServiceImpl.java`), and Application Configuration.  
**Execution Mode:** Strictly READ-ONLY (No application code or database records modified).  
**Date:** November 5, 2026  

---

## 1. Executive Summary

A comprehensive architectural investigation of the **No-Student-Left-Behind** platform was performed to locate and catalog hardcoded institutional, academic, and operational data across both backend services and frontend components.

The platform was intended to serve as a **continuous, 4-year longitudinal engineering academic progress tracking and AI guidance system** grounded in a single source of truth: **PostgreSQL**. However, substantial layers of **static constants, hardcoded exam types, mock data fixtures, fabricated defaults, and client-side simulation fallbacks** permeate the codebase.

### Key Audit Findings
1. **Pervasive Mock Fallbacks Swallowing Errors**: The frontend API gateway ([api.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/api.ts)) uses `fetchWithFallback()` across core student endpoints. When backend endpoints fail or return empty states, the UI silently falls back to 4 static mock data files ([mockOptionBData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockOptionBData.ts), [mockData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockData.ts), [mockFacultyData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockFacultyData.ts), and [mockAdminData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockAdminData.ts)) comprising **921 lines of synthetic academic data**, presenting an illusion of functionality without database persistence.
2. **Backend Heuristic & Fallback Generators**: When external AI APIs or database queries fail or lack records, services such as [AiServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AiServiceImpl.java) and [DashboardServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java) return extensive hardcoded subject questions, radar skills, improvement areas, electives, and even a completely synthetic student profile ("Ananya Sharma", 23CS1042, 680 points).
3. **Hardcoded Assessment Schemes & Components**: Multiple services and views assume a rigid legacy scheme (`UNIT_TEST_1`, `IN_SEM`, `UNIT_TEST_2`, `TERM_WORK`, `PRELIM` with fixed 25, 30, and 70 max marks totaling 185), bypassing published autonomous database schemes ([AssessmentScheme](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/entity/AssessmentScheme.java) and [AssessmentComponent](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/entity/AssessmentComponent.java)).
4. **Hardcoded Subject Question Banks**: [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java), [AssessmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AssessmentServiceImpl.java), and [AiServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AiServiceImpl.java) maintain over **120 hardcoded question strings** in Java code instead of querying [DiagnosticQuestion](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/entity/DiagnosticQuestion.java) or a dedicated database question bank.
5. **Zero-API Presentational Views**: Critical views such as [ProgressView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/ProgressView.tsx) and [ReassessmentView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/ReassessmentView.tsx) make **zero HTTP API calls**, directly rendering mock fixtures from local files or local React state.
6. **Client-Side Data Fabrication**: [DiagnosticsView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/DiagnosticsView.tsx) calculates a synthetic score (`Math.round((count / totalQ) * 50)`) on submission error to fake a low score and simulate a remedial assignment, while [RecordExamMarksModal.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/RecordExamMarksModal.tsx) provides a "Simulate Demo Marks" button that injects pseudo-random marks into actual student entry forms.

---

## 2. Investigation Across the 12 Search Dimensions

### Dimension 1: Hardcoded Exam Names and Exam Types
* **Backend Findings (48 instances)**:
  * [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java): Default fallback component definitions inject `"UNIT_TEST_1"`, `"IN_SEM"`, `"UNIT_TEST_2"`, `"TERM_WORK"`, and `"PRELIM"` (lines 533–537, 650–653).
  * [TeachingAllocationServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java): Exam score mapping directly tests string literals `"UNIT_TEST_1"` and `"UNIT_TEST_2"` (lines 417, 423).
  * [StudentAcademicServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/StudentAcademicServiceImpl.java): Carries legacy mapping variables `ut1`, `inSem`, `ut2`, `tw`, `prelim` (lines 424–428).
* **Frontend Findings (26 instances)**:
  * [FacultyExamTrackerView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/FacultyExamTrackerView.tsx): Dropdown `<option>` tags hardcode `UNIT_TEST_1`, `IN_SEM`, `UNIT_TEST_2`, and `PRELIM` (lines 298–301).
  * [StudentExamAssessmentsView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/student/StudentExamAssessmentsView.tsx): Filter button tabs explicitly bind to `'UNIT_TEST_1'`, `'IN_SEM'`, `'UNIT_TEST_2'`, and `'PRELIM'` (lines 195–238).
  * [FacultyGradesView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/FacultyGradesView.tsx): Fixed table headers for UT-1, In-Sem, UT-2, Term Work, and Prelim (lines 212–250).

### Dimension 2: Hardcoded Assessment Display Labels
* **Backend Findings (20 instances)**:
  * [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java#L650): `formatDisplayName()` maps codes to static strings: `"Unit Test 1 (UT1)"`, `"In-Semester Examination"`, `"Unit Test 2 (UT2)"`, `"Term Work & Continuous Evaluation"`, `"Preliminary University Exam"`.
  * [DataInitializerServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DataInitializerServiceImpl.java#L1300): Seeds identical static display names across all subjects regardless of syllabus variation.
* **Frontend Findings (11 instances)**:
  * [AcademicHistoryView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/AcademicHistoryView.tsx#L185): Hardcoded CSV export header `'UT-1,In-Sem,UT-2,Term Work,Prelim,Total'`.
  * [FacultyGradesView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/FacultyGradesView.tsx#L128): Hardcoded CSV header `'Unit Test 1 (30),In-Sem (30),Unit Test 2 (30),Term Work (25),Prelim (70),Total Marks (185)'`.

### Dimension 3: Hardcoded Subject Names and Subject-Specific Questions
* **Backend Findings (46 instances)**:
  * [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java#L742): `generateDefaultQuestionsForSubject()` contains **40 static questions** across Operating Systems (Gantt chart, TLB, Coffman conditions, Banker's algorithm, demand paging, thrashing), Computer Networks (TCP 3-way handshake, sliding window, RIP, CIDR, DNS, ARP), DBMS (ACID, BCNF, B+ Tree, 2PL, WAL/ARIES), and Data Structures (Merge vs Quick Sort, Dijkstra, 0/1 Knapsack, AVL Tree, Kruskal/Prim).
  * [AssessmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AssessmentServiceImpl.java#L323): Fallback questions for OS, DBMS, and DSA with hardcoded options and explanations.
  * [AiServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AiServiceImpl.java#L588): `fallbackQuizQuestions()` contains **40 multiple-choice questions** hardcoded in Java arrays.
  * [DataInitializerServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DataInitializerServiceImpl.java#L1548): 15 subject code blocks (`CS101`, `MA101`, `CS102`, `CS103`, `CS301`, `CS302`, `CS303`, `CS401`, `CS501`, `CS502`, `CS601`, `CS602`, `CS701`, `CS702`, `CS801`, `CS802`) with hardcoded subject questions and remarks.

### Dimension 4: Hardcoded Student Metadata (Year, Semester, Branch, Division)
* **Backend Findings (25 instances)**:
  * [AuthServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AuthServiceImpl.java#L105): Default student profile values during self-registration: `admissionYear = 2023`, `graduationYearExpected = 2027`, `currentYearCode = "FE"`, `currentSemester = 1`, `division = "Div A"`.
  * [DashboardServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java#L169): Fallback dashboard hardcodes `"Computer Science & Engineering"`, `"TE"`, `"TE 2025-26"`.
* **Frontend Findings (13 instances)**:
  * [FacultyDashboardPage.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/pages/FacultyDashboardPage.tsx#L69): Initial state hardcodes `localBatch = 'TE ' + deptCode + ' - Div B'`.
  * [FacultyGradesView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/FacultyGradesView.tsx#L61): Defaults missing student divisions to `'Div A'`.
  * [mockOptionBData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockOptionBData.ts#L6): Hardcoded profile values: `"Ananya Sharma"`, `"23CS1042"`, `"Computer Science & Engineering"`, `"TE"`, `"Div A"`.

### Dimension 5: Hardcoded Marks, Maximum Marks, CGPA, and Attendance
* **Backend Findings (15 instances)**:
  * [TeachingAllocationServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java#L178): Fallback maximum marks of `25.0` when no component is mapped.
  * [TeachingAllocationServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java#L410): Hardcoded maximums `ut1Max = 30.0`, `inSemMax = 30.0`, `ut2Max = 30.0`, `twMax = 25.0`, `prelimMax = 70.0`.
  * [AuthServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AuthServiceImpl.java#L112): New student registration previously defaulted to `currentCgpa = 8.42`.
* **Frontend Findings (8 instances)**:
  * [FacultyGradesView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/FacultyGradesView.tsx#L68): Defaults total marks to `maxTotal: r.maxTotal ?? 185`.
  * [FacultyDashboardPage.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/pages/FacultyDashboardPage.tsx#L60): Default metric `averageAttendance: 88.5`.

### Dimension 6: Hardcoded Faculty Names and Student Details
* **Backend Findings (8 instances)**:
  * [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java#L393): Fallback verifier name `"Prof. Kulkarni (Course Faculty)"`.
  * [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java#L50): Resolves acting faculty using `facultyProfileRepository.findAll().stream().findFirst().orElse(null)`.
  * [DashboardServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java#L167): Fallback student profile `"Ananya Sharma"`, roll `"23CS1042"`.
* **Frontend Findings (12 instances)**:
  * [mockFacultyData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockFacultyData.ts#L4): Hardcodes `"Prof. Ramesh Kulkarni"`, employee ID `"JIT-FAC-042"`.
  * [mockOptionBData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockOptionBData.ts#L6): Hardcodes `"Ananya Sharma"`, roll `"23CS1042"`.

### Dimension 7: Hardcoded Assignments, Tasks, and Due Dates
* **Backend Findings (6 instances)**:
  * [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java#L73): `dueDate = LocalDate.now().plusDays(5)`.
  * [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java#L266): Hardcodes `dueDate = LocalDate.now().plusDays(5)` and title `"Remedial 10-Question Assignment"`.
  * [AssessmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AssessmentServiceImpl.java#L156): `dueDate = LocalDate.now().plusDays(3)`.
  * [DashboardServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java#L256): Hardcodes tasks with strings `"Today, 5:00 PM"`, `"Tomorrow, 11:59 PM"`, `"15 Nov, 8:00 PM"`.

### Dimension 8: Hardcoded Points, Reward Policies, and Thresholds
* **Backend Findings (42 instances)**:
  * [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java#L74): `pointsReward = 100`.
  * [FacultyAssignmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java#L372): Hardcoded `pointsReward(100)` for physically verified assignments.
  * [AssessmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AssessmentServiceImpl.java#L154): Hardcoded `pointsReward(100)`.
  * [TeachingAllocationServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java#L161): Fallback remediation threshold `50.0` (conflicts with 70% institutional rule).
  * [AssessmentScheme.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/entity/AssessmentScheme.java#L47): Default `remediationThresholdPercentage = 50.00` in entity definition.
* **Frontend Findings (16 instances)**:
  * [StudentExamAssessmentsView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/student/StudentExamAssessmentsView.tsx#L340): Hardcoded badge `+100 Points`.
  * [StudentExamAssessmentsView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/student/StudentExamAssessmentsView.tsx#L327): Hardcoded label `Passing: 50% · Benchmark: 70%`.
  * [ReassessmentView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/ReassessmentView.tsx#L8): Initial local points `useState(485)`.

### Dimension 9: Static Arrays, Map.of(), Mock Objects, and Fallback Records
* **Backend Findings (103 instances)**:
  * [DashboardServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java#L193): 9 private methods returning static `List.of(...)` for radar skills, improvement areas, tasks, opportunities, and activities.
  * [AssessmentServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AssessmentServiceImpl.java#L323): Fallback questions constructed using `List.of(Map.of(...))`.
  * [AiServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/AiServiceImpl.java#L438): Static strengths and electives in `fallbackCareerRecommendation()`.
* **Frontend Findings (64 instances)**:
  * [mockOptionBData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockOptionBData.ts): 126 lines of mock dashboard objects.
  * [mockData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockData.ts): 231 lines of mock academic progress, quizzes, and opportunities.
  * [mockFacultyData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockFacultyData.ts): 351 lines of mock faculty dashboard, students, cohorts, and clusters.
  * [mockAdminData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockAdminData.ts): 213 lines of mock users, departments, and audit logs.
  * [api.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/api.ts#L25): `fetchWithFallback` wrapping all student endpoints.

### Dimension 10: Default Values Presenting Fabricated Info as Actual
* **Backend Findings (2 instances)**:
  * [DashboardServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java#L165): `buildFallbackDashboardDto()` returns synthetic scores and counts when database records are missing.
* **Frontend Findings (2 instances)**:
  * [RecordExamMarksModal.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/RecordExamMarksModal.tsx#L250): `handleSimulateClass()` generates patterned pseudo-random marks (`0.32` and `0.65 + idx * 0.08`) and enters them into the marks form.
  * [DiagnosticsView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/DiagnosticsView.tsx#L190): `const score = Math.round((count / totalQ) * 50);` fabricates a failure score when submission API fails.

### Dimension 11: String Literals Representing Closed-Set Values (Missing Enums)
* **Backend Findings (102 instances)**:
  * Exam types: `"UNIT_TEST_1"`, `"IN_SEM"`, `"UNIT_TEST_2"`, `"TERM_WORK"`, `"PRELIM"`, `"PRACTICAL"`, `"ORAL_VIVA"`.
  * Component categories: `"THEORY_INTERNAL"`, `"PRACTICAL_VIVA"`, `"TERM_WORK"`.
  * Scheme status: `"PUBLISHED"`, `"DRAFT"`, `"ARCHIVED"`.
  * Calculation methods: `"RAW_SUM"`, `"WEIGHTED_AVERAGE"`.
  * Evaluation states: `"RECORDED"`, `"PENDING"`, `"ABSENT"`, `"EXEMPT"`.
  * Semester statuses: `"CLEARED"`, `"ATKT"`, `"IN_PROGRESS"`, `"UPCOMING"`.
  * Task statuses: `"PENDING"`, `"SUBMITTED_FOR_REVIEW"`, `"COMPLETED"`, `"COMPLETED_VERIFIED"`.
  * Assignment types: `"TEST_LINKED"`, `"TOPIC_DRILL"`.
* **Frontend Findings (4 instances)**:
  * String literals for exam filters, standing badges, and task status mappings.

### Dimension 12: Database Seed Data Duplicated Across Files
* **Database Seeding (`DataInitializerServiceImpl.java`, 455 instances)**:
  * 137 users hardcoded across multiple static arrays.
  * 71 subjects and 355 syllabus topics hardcoded in Java code.
  * Hardcoded scheme: `Autonomous Academic Assessment Scheme 2024-25`, total 100 max marks, but components sum to **155 max marks** and **120% weightage**.
  * Handcrafted scores for Ananya Sharma ([DataInitializerServiceImpl.java:1546](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DataInitializerServiceImpl.java#L1546)).
  * Exact duplicates of seed opportunities, radar subjects, and student names exist in [mockData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockData.ts), [mockOptionBData.ts](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/services/mockOptionBData.ts), and [DashboardServiceImpl.java](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/backend/src/main/java/com/no_student_left_behind/backend/service/impl/DashboardServiceImpl.java).

---

## 3. Deep Dive: `FacultyAssignmentServiceImpl.java` Findings

| Item | Line(s) | Current Hardcoded / Problematic Logic | PostgreSQL Architectural Solution |
|---|---|---|---|
| **Acting Faculty Fallback** | 50 | `facultyProfileRepository.findAll().stream().findFirst().orElse(null)` | Resolve acting faculty strictly from authenticated JWT principal (`user.getUsername()`) via `FacultyProfileRepository.findByUserUsername()`. |
| **Default Questions** | 62, 242, 267, 584, 602, 742–790 | `generateDefaultQuestionsForSubject()`: 40 hardcoded question strings for OS, CN, DBMS, DSA. | Faculty-uploaded questions stored in `faculty_assignments.questions_json`, or query `diagnostic_questions` where `subject_id = ?`. |
| **Hardcoded Due Dates** | 73, 266, 601 | `LocalDate.now().plusDays(5)` | Institutional calendar policy table or faculty-specified `dueDate` in assignment creation request. |
| **Hardcoded Points Reward** | 74, 372, 404, 558, 598 | `pointsReward = 100` | Institutional policy configuration (`remedial.assignment.points-reward = 100`) or database column `faculty_assignments.points_reward`. |
| **All-Assignments Fallback** | 154 | `list = facultyAssignmentRepository.findAll()` | Query assignments filtered by acting faculty ID: `findByFacultyProfileId()`. |
| **Default Exam Fallback** | 356, 364 | `String et = (examType != null && !examType.isBlank()) ? examType : "UNIT_TEST_1"` | Reject empty exam type with 400 Bad Request; require valid `componentCode` from subject's published scheme. |
| **Hardcoded Faculty Verifier** | 393 | `facultyUsername != null ? facultyUsername : "Prof. Kulkarni (Course Faculty)"` | Record verified faculty name strictly from authenticated JWT principal: `authenticatedFaculty.getUser().getFirstName() + " " + ...`. |
| **All-Assignments Batch Query** | 484 | `facultyAssignmentRepository.findAll().stream()` | Filter assignments by enrolled subject IDs: `findBySubjectIdInAndAssignmentType(...)`. |
| **Published Schemes Batch Query** | 489 | `assessmentSchemeRepository.findAll().stream()` | Query published schemes for student's enrolled subjects: `findBySubjectIdInAndStatus(enrolledSubjectIds, "PUBLISHED")`. |
| **Fallback CIE Components** | 532–538 | Hardcoded definitions for UT1 (30.0), In-Sem (30.0), UT2 (30.0), Term Work (25.0), Prelim (70.0). | Retrieve published `AssessmentComponent` records ordered by `sequenceOrder`. If none published, return empty components list with status `SCHEME_NOT_PUBLISHED`. |
| **Fallback Display Formatter** | 650–653 | `if ("UNIT_TEST_1".equalsIgnoreCase(examType)) return "Unit Test 1 (UT1)"...` | Display name should be read directly from `AssessmentComponent.getDisplayName()`. |

---

## 4. Deep Dive: Frontend Zero-API & Mock-Swallowing Views

| View Component | File Path | Hardcoded Mock Dependency | Architectural Flaw & Refactoring |
|---|---|---|---|
| **Academic History** | [AcademicHistoryView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/AcademicHistoryView.tsx) | Fixed CSV columns (UT1, InSem, UT2, TW, Prelim), hardcoded 160 credits max. | Render columns dynamically from `courses[].components[]`; read total degree credits from `history.totalDegreeCredits`. |
| **Student Exam Assessments** | [StudentExamAssessmentsView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/student/StudentExamAssessmentsView.tsx) | Static filter buttons for UT1, InSem, UT2, Prelim; static "+100 Points" badge; static "Passing: 50% · Benchmark: 70%". | Generate filter buttons dynamically from distinct `examType` entries present in loaded assessments; read `points` from `item.pointsReward`. |
| **Faculty Grade Sheet** | [FacultyGradesView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/FacultyGradesView.tsx) | Fixed table headers, `maxTotal: 185`, fallback subject `CS502` / `Data Structures` / `Div A`. | Generate grade table headers dynamically from subject's `AssessmentComponentResponse[]`; calculate total max marks dynamically from scheme components. |
| **Faculty Exam Tracker** | [FacultyExamTrackerView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/FacultyExamTrackerView.tsx) | Fixed `<option>` dropdown for 4 exam types. | Populate exam type dropdown dynamically by querying `/faculty/subject/{id}/components` or published scheme. |
| **Exam Marks Entry** | [RecordExamMarksModal.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/faculty/RecordExamMarksModal.tsx) | `handleSimulateClass()` fakes marks (student 0 gets 32%, others get 65%+). Mandatory `selectedTopicId`. | Remove class simulation logic. Decouple exam marks entry from syllabus topic ID, binding directly to `componentId` / `subjectId` per the subject-level 70% remediation decision. |
| **Diagnostics** | [DiagnosticsView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/DiagnosticsView.tsx) | Client-side fallback fakes a low score (< 70%) on submission failure. | Remove synthetic calculation. Display clear error state with retry option on API failure. |
| **Academic Progress** | [ProgressView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/ProgressView.tsx) | Directly imports `MOCK_ACADEMIC_PROGRESS`. Makes zero API calls. | Integrate with `apiService.getAcademicHistory()` to plot genuine multi-semester SGPA/CGPA trends. |
| **Tasks View** | [TasksView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/TasksView.tsx) | Receives props typed to `mockOptionBData`. | Integrate with `/api/v1/tasks/my` or `/api/v1/tasks/student/{id}` to display genuine tasks from `assigned_micro_tasks`. |
| **Learning Hub** | [LearningHubView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/LearningHubView.tsx) | Receives props typed to `mockOptionBData`. | Integrate with `/api/v1/recommendations/opportunities` to display genuine opportunities from `learning_opportunities`. |
| **Reassessment** | [ReassessmentView.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/components/views/ReassessmentView.tsx) | Static cards for Computer Networks (42%) and OS (48%). Zero API calls. | Integrate with `/api/v1/assessments/weak-topics` and `/api/v1/assessments/reassessments/history`. |
| **Admin Console** | [AdminDashboardPage.tsx](file:///c:/Users/akshay.hole/Documents/Projects/No-Student-Left-Behind/frontend/src/pages/AdminDashboardPage.tsx) | Audit logs fabricated in local React state via `usersList.slice(0, 10)` and local button handlers. | Create persistent `AuditLog` entity, repository, and controller in PostgreSQL. |

---

## 5. Architectural Root Causes & Impact

### Root Causes
1. **Mock-First Prototyping Without Replacement**: The project was prototyped with rich UI mock objects (`mockOptionBData`, `mockFacultyData`, `mockAdminData`). When backend APIs were developed, rather than binding real entities and removing fixtures, developers introduced `fetchWithFallback()` to prevent UI errors during development.
2. **Disconnected Assessment Schemes**: An autonomous `AssessmentScheme` and `AssessmentComponent` entity model was designed and seeded in PostgreSQL, but backend marks services (`TeachingAllocationServiceImpl`, `FacultyAssignmentServiceImpl`) and frontend views (`FacultyGradesView`, `AcademicHistoryView`) retained hardcoded legacy columns (UT1, InSem, UT2, TW, Prelim).
3. **Absence of Domain Enums**: Closed sets of values (exam types, categories, evaluation states, semester statuses, standing labels) were defined as loose Java and TypeScript strings, encouraging developers to repeat ad-hoc string literals throughout services and queries.

### Impact Analysis
* **Data Integrity**: Students and faculty can view fabricated marks, synthetic attendance, and fake diagnostic results without realizing backend persistence failed.
* **Security & Compliance**: Audit logs in the admin console are purely in-memory UI artifacts that vanish on page reload, failing institutional auditing requirements.
* **Institutional Governance**: College grading rules and assessment schemes cannot be customized per department or autonomous syllabus because screens and services assume fixed 25/30/70 marks totaling 185.
* **Multi-Tenancy & Privacy**: Fallback methods return hardcoded student "Ananya Sharma" or hardcoded faculty "Prof. Ramesh Kulkarni" across different logged-in users.

---

## 6. Next Steps & Implementation Roadmap

1. Establish `docs/student-module/HARDCODED_DATA_REGISTER.md` as the definitive line-by-line inventory.
2. Formulate `docs/student-module/DB_DATA_ARCHITECTURE_PLAN.md` to define:
   - Dynamic database-driven assessment schemes.
   - Domain enums for all closed-set statuses.
   - Clean entity-backed endpoints replacing all mock fixtures.
   - Removal of `fetchWithFallback()` and client-side simulation.

