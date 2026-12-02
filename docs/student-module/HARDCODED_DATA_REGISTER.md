# Comprehensive Hardcoded Data Register

**Document:** `docs/student-module/HARDCODED_DATA_REGISTER.md`  
**Classification:** Technical Registry & Refactoring Specifications  
**Repository:** `akshay-hole/No-Student-Left-Behind`  
**Date:** November 5, 2026  

---

## 1. Registry Overview

This register provides a granular, line-by-line inventory of hardcoded institutional data, static constants, fallback fixtures, and missing enums identified across the backend and frontend.

### Source Classification Legend
* **`PG_ENTITY`**: Must be queried dynamically from a PostgreSQL entity/table.
* **`ENUM`**: Closed set of discrete values that must be formalized as a Java/TypeScript Enum.
* **`POLICY_CFG`**: Institutional policy or rule that should reside in `application.yaml` or a dedicated college configuration table.
* **`LEGIT_CONST`**: Legitimate code/UI presentation constant that is safe to retain in code.

---

## 2. Section A: Backend Services & Controllers

| ID | File Path | Class & Method | Line | Current Hardcoded Value | Feature Using It | Source Classification | Entity / Repository Available | Recommended Refactoring |
|---|---|---|---|---|---|---|---|---|
| **BE-01** | `FacultyAssignmentServiceImpl.java` | `uploadAssignment()` | 50 | `facultyProfileRepository.findAll().stream().findFirst().orElse(null)` | Faculty Assignment Upload | `PG_ENTITY` | `FacultyProfileRepository.findByUserUsername()` | Resolve acting faculty strictly from authenticated JWT principal (`authentication.getName()`). Throw 401/403 if unauthenticated. |
| **BE-02** | `FacultyAssignmentServiceImpl.java` | `generateDefaultQuestionsForSubject()` | 742–790 | 40 hardcoded question strings for OS, CN, DBMS, DSA | Faculty Remedial Assignment Upload & Evaluation | `PG_ENTITY` | `DiagnosticQuestionRepository` / `faculty_assignments.questions_json` | Store uploaded questions in `faculty_assignments.questions_json`. Fall back to querying `diagnostic_questions` where `subject_id = ?`. Remove static question generator. |
| **BE-03** | `FacultyAssignmentServiceImpl.java` | `uploadAssignment()`, `getExamTracker()` | 73, 266, 601 | `LocalDate.now().plusDays(5)` | Task Due Date Calculation | `POLICY_CFG` | Institutional Calendar Policy | Read due date offset from institutional policy configuration (`app.remedial.default-due-days = 5`) or require faculty to supply explicit due date. |
| **BE-04** | `FacultyAssignmentServiceImpl.java` | `uploadAssignment()`, `verifyPhysicalAssignment()` | 74, 372, 404, 558 | `pointsReward = 100` | Advisory Points Reward for Physical Work | `POLICY_CFG` | `AdvisoryPointsLedger` / Policy Table | Read points reward from college policy (`app.remedial.physical-verification-points = 100`) or from `faculty_assignments.points_reward`. |
| **BE-05** | `FacultyAssignmentServiceImpl.java` | `getAssignments()` | 154 | `facultyAssignmentRepository.findAll()` | Faculty Assignment Listing | `PG_ENTITY` | `FacultyAssignmentRepository.findByFacultyProfileId()` | Scope assignments by acting faculty ID rather than retrieving college-wide assignments. |
| **BE-06** | `FacultyAssignmentServiceImpl.java` | `verifyPhysicalAssignment()` | 393 | `"Prof. Kulkarni (Course Faculty)"` | Verifier Name Fallback | `PG_ENTITY` | `FacultyProfile` linked to authenticated User | Extract faculty first and last name from the authenticated user principal. |
| **BE-07** | `FacultyAssignmentServiceImpl.java` | `getStudentExamAssessments()` | 533–537 | UT1 (30), InSem (30), UT2 (30), TW (25), Prelim (70) | Fallback CIE Assessment Components | `PG_ENTITY` | `AssessmentComponentRepository.findBySchemeIdOrderBySequenceOrderAsc()` | Load components exclusively from subject's published `AssessmentScheme`. If no scheme exists, return empty components list with status `UNCONFIGURED`. |
| **BE-08** | `FacultyAssignmentServiceImpl.java` | `formatDisplayName()` | 650–653 | `"Unit Test 1 (UT1)"`, `"In-Semester Examination"`, `"Unit Test 2 (UT2)"` | Exam Display Name Formatting | `PG_ENTITY` | `AssessmentComponent.getDisplayName()` | Retrieve display name directly from the persisted `AssessmentComponent.displayName` field. |
| **BE-09** | `TeachingAllocationServiceImpl.java` | `recordExamMarks()` | 161 | `remediationThreshold = 50.0` | Gap Remediation Trigger | `POLICY_CFG` / `PG_ENTITY` | `AssessmentScheme.remediationThresholdPercentage` | Align strictly to authoritative decision: subject-level remediation threshold is 70.0%. Retrieve from published scheme or default to 70.0%. |
| **BE-10** | `TeachingAllocationServiceImpl.java` | `recordExamMarks()` | 178 | `maxMarks = 25.0` | Fallback Maximum Marks | `PG_ENTITY` | `AssessmentComponent.getMaxRawMarks()` | Validate that `componentId` exists and has `maxRawMarks`. Reject mark submission exceeding server-defined maximum marks. |
| **BE-11** | `TeachingAllocationServiceImpl.java` | `getSubjectCohort()` | 374 | `academicYear = "AY 2025-2026"` | Academic Year Label | `PG_ENTITY` | `AcademicYear.getName()` | Query academic year dynamically from the subject's semester relationship. |
| **BE-12** | `TeachingAllocationServiceImpl.java` | `getCourseGradeSheet()` | 410–414 | `ut1Max = 30.0`, `inSemMax = 30.0`, `ut2Max = 30.0`, `twMax = 25.0`, `prelimMax = 70.0` | Fixed Grade Sheet Legacy Columns | `PG_ENTITY` | `AssessmentComponentRepository` | Refactor `CourseGradeSheetResponse` to return dynamic `List<AssessmentComponentScoreDto>` derived from the subject's published scheme. |
| **BE-13** | `AssessmentServiceImpl.java` | `getQuizQuestions()` | 323–385 | Fallback questions for OS (paging, TLB), DBMS (normalization, 2PL), DSA (DP, AVL) | Quiz Question Retrieval Fallback | `PG_ENTITY` | `DiagnosticQuestionRepository.findByTopicId()` | Remove static Java fallback question blocks. Return empty question list or trigger on-demand AI synthesis if questions are unseeded. |
| **BE-14** | `AssessmentServiceImpl.java` | `submitDiagnosticQuiz()` | 117, 172 | `70.0` | Diagnostic Remediation Benchmark | `POLICY_CFG` | Institutional Policy / Scheme | Centralize the 70.0% remediation threshold into institutional configuration constant. |
| **BE-15** | `AssessmentServiceImpl.java` | `submitDiagnosticQuiz()` | 156 | `dueDate = LocalDate.now().plusDays(3)` | Remedial Assignment Due Date | `POLICY_CFG` | Institutional Policy | Use institutional parameter `app.remedial.quiz-due-days = 3`. |
| **BE-16** | `AiServiceImpl.java` | `fallbackCareerRecommendation()` | 438–454 | Strengths: `"DSA (CS201) 82%"`; Electives: `"HPC & GPU"`, `"Cloud Native"` | Fallback Career Recommendations | `PG_ENTITY` | `AcademicRecordRepository` / `SubjectRepository` | Build fallback recommendations from student's actual cleared courses with highest marks and department BE elective offerings. |
| **BE-17** | `AiServiceImpl.java` | `fallbackQuizQuestions()` | 588–720 | 40 multiple-choice questions hardcoded in Java arrays | Fallback Quiz Generation | `PG_ENTITY` | `DiagnosticQuestionRepository` | Remove static fallback array. Rely on external AI provider failover (Gemini -> Groq) or throw clean service exception. |
| **BE-18** | `DashboardServiceImpl.java` | `buildFallbackDashboardDto()` | 165–186 | `"Ananya Sharma"`, `"23CS1042"`, `"Computer Science & Engineering"`, `"TE"`, `680 points` | Student Dashboard Fallback | `PG_ENTITY` | `StudentProfileRepository` | Delete `buildFallbackDashboardDto()`. Return 404/Empty Dashboard State when student profile has no records. |
| **BE-19** | `DashboardServiceImpl.java` | `getCuratedRadarSkills()` | 234–243 | DSA (78%), DBMS (62%), OS (71%), CN (55%), Math (66%), Problem Solving (82%) | Dashboard Skill Radar Chart | `PG_ENTITY` | `ExamAssessmentScoreRepository` | Aggregate actual student assessment scores grouped by course/subject categories. |
| **BE-20** | `DashboardServiceImpl.java` | `getCuratedImprovementAreas()` | 245–252 | Virtual Memory (42%), Dynamic Memory (48%), Deadlock Avoidance (52%), Cache Locality (58%) | Dashboard Improvement Areas | `PG_ENTITY` | `StudentWeakTopicRepository.findByStudentProfileId()` | Query persisted weak topics identified from actual exam scores < 70%. |
| **BE-21** | `DashboardServiceImpl.java` | `getCuratedTasks()` | 254–261 | Virtual Memory quiz, B-Tree indexing, LeetCode DP, TCP/IP handshake | Dashboard Upcoming Tasks | `PG_ENTITY` | `AssignedMicroTaskRepository.findByStudentProfileId()` | Query actual assigned tasks from database. |
| **BE-22** | `DashboardServiceImpl.java` | `getCuratedOpportunities()` | 263–270 | NPTEL Advanced OS, Microsoft AZ-900, Google Cloud Career Track | Dashboard Learning Opportunities | `PG_ENTITY` | `LearningOpportunityRepository.findActiveOpportunities()` | Query live opportunities filtered by student's department and diagnosed gaps. |
| **BE-23** | `DashboardServiceImpl.java` | `getCuratedActivities()` | 271–278 | "Micro Task Completed (+50)", "Re-assessment Passed (+75)", "Certification Enrolled (+100)" | Dashboard Recent Activities | `PG_ENTITY` | `AdvisoryPointsLedgerRepository.findByStudentProfileId()` | Query chronological ledger entries awarded by faculty verification and reassessment. |
| **BE-24** | `AuthServiceImpl.java` | `registerStudent()` | 105–112 | `admissionYear = 2023`, `graduationYearExpected = 2027`, `yearCode = "FE"`, `semester = 1`, `division = "Div A"` | Self-Registration Profile Defaults | `PG_ENTITY` | User Registration Request DTO | Read admission year and branch from the registration request DTO. Require administrative confirmation before setting active cohort. |

---

## 3. Section B: Backend Entities & Missing Enums

| ID | File Path | Field / Variable | Current String Literal | Proposed Domain Enum | Enum Values |
|---|---|---|---|---|---|
| **BE-25** | `ExamAssessmentScore.java`, `FacultyAssignment.java` | `examType` | String literal | `ExamType` | `UNIT_TEST_1`, `IN_SEM`, `UNIT_TEST_2`, `TERM_WORK`, `PRELIM`, `PRACTICAL`, `ORAL_VIVA`, `CONTINUOUS_INTERNAL` |
| **BE-26** | `AssessmentComponent.java` | `category` | String literal (`"THEORY_INTERNAL"`, `"PRACTICAL_VIVA"`, `"TERM_WORK"`) | `AssessmentCategory` | `THEORY_INTERNAL`, `PRACTICAL_VIVA`, `TERM_WORK`, `END_SEM_THEORY`, `CONTINUOUS_EVALUATION` |
| **BE-27** | `AssessmentScheme.java` | `status` | String literal (`"PUBLISHED"`, `"DRAFT"`, `"ARCHIVED"`) | `SchemeStatus` | `DRAFT`, `UNDER_REVIEW`, `PUBLISHED`, `ARCHIVED`, `DEPRECATED` |
| **BE-28** | `AssessmentScheme.java` | `calculationMethod` | String literal (`"RAW_SUM"`, `"WEIGHTED_AVERAGE"`) | `CalculationMethod` | `RAW_SUM`, `WEIGHTED_AVERAGE`, `BEST_OF_TWO`, `DIRECT_PERCENTAGE` |
| **BE-29** | `ExamAssessmentScore.java` | `status` | String literal (`"SUBMITTED"`, `"RECORDED"`, `"PENDING"`, `"ABSENT"`, `"EXEMPT"`) | `EvaluationState` | `RECORDED`, `PENDING`, `ABSENT`, `EXEMPT` |
| **BE-30** | `AcademicRecord.java` | `status` | String literal (`"CLEARED"`, `"ATKT"`, `"IN_PROGRESS"`, `"UPCOMING"`) | `SemesterStatus` | `CLEARED`, `ATKT`, `IN_PROGRESS`, `UPCOMING` |
| **BE-31** | `AssignedMicroTask.java` | `status` | String literal (`"PENDING"`, `"SUBMITTED_FOR_REVIEW"`, `"COMPLETED"`, `"COMPLETED_VERIFIED"`, `"OVERDUE"`) | `TaskStatus` | `PENDING`, `SUBMITTED_FOR_REVIEW`, `COMPLETED`, `COMPLETED_VERIFIED`, `OVERDUE` |
| **BE-32** | `FacultyAssignment.java` | `assignmentType` | String literal (`"TEST_LINKED"`, `"TOPIC_DRILL"`) | `AssignmentType` | `TEST_LINKED`, `TOPIC_DRILL`, `REMEDIAL_EXAM`, `FACULTY_CUSTOM` |
| **BE-33** | `AdvisoryPointsLedger.java` | `activityType` | String literal (`"PHYSICAL_VERIFICATION"`, `"REASSESSMENT"`, `"MICRO_TASK"`) | `PointsActivityType` | `PHYSICAL_VERIFICATION`, `REASSESSMENT`, `MICRO_TASK_COMPLETION`, `OPPORTUNITY_ENROLL`, `ENROLLMENT_BONUS` |
| **BE-34** | `StudentProfile.java` | `currentYearCode` | String literal (`"FE"`, `"SE"`, `"TE"`, `"BE"`) | `AcademicYearCode` | `FE`, `SE`, `TE`, `BE` |
| **BE-35** | `StudentProfile.java`, `FacultyProfile.java`, `Subject.java` | `branch`, `department` | Plain String (e.g. `"Computer Engineering"`) | `Department` (Foreign Key) | Normalize to `@ManyToOne @JoinColumn(name = "department_id") private Department department;` |

---

## 4. Section C: Database Seeder (`DataInitializerServiceImpl.java`)

| ID | Line(s) | Seeded Hardcoded Element | Flaw / Conflict with Institutional Policy | Recommended Architectural Refactoring |
|---|---|---|---|---|
| **SEED-01** | 980–1110 | 137 hardcoded users in static 2D arrays | Usernames, plain-text passwords (`password123`), initial points, and demo CGPAs embedded in code. | Replace with an external, environment-gated JSON or CSV seed dataset loaded only in staging/test environments (`src/main/resources/seed/users.json`). |
| **SEED-02** | 1290–1373 | Fixed 6 assessment components per subject: UT1 (25), In-Sem (30), UT2 (25), Practical (25), Oral (25), TW (25) | Max marks sum to **155.00** and weightages sum to **120.00%**, violating the declared `totalMaxMarks = 100.00` rule. | Redesign seed schemes to ensure components sum mathematically to exactly 100 max marks and 100% weightage per syllabus department. |
| **SEED-03** | 1292 | `remediationThresholdPercentage = 50.00` | Violates latest authoritative institutional decision requiring a strictly **70.0%** subject-level remediation benchmark. | Update seed value to `java.math.BigDecimal.valueOf(70.00)`. |
| **SEED-04** | 1486–1501 | CGPA-derived pseudo-random score formulas (`rUT1 = baseRatio + delta1`, etc.) | Violates zero-fabrication principle: generates artificial student scores based on mathematical ratios rather than authentic evaluations. | Exclude synthetic marks generation. Leave student scores in genuine `PENDING` state until recorded by faculty or seeded from authentic college archives. |
| **SEED-05** | 1546–1650 | Special case `seedAnanya4YearScores()` with 15 hardcoded subject exam blocks | Hardcodes student username `"ananya"` and static exam remarks inside generic service logic. | Move benchmark student historical transcripts to external JSON archive files mapped cleanly through `dataInitializerService.seedStudentScoresFromJson()`. |

---

## 5. Section D: Frontend Services & Mock Fixtures

| ID | File Path | Mock Object / Method | Line | Hardcoded Values | UI Pages Affected | Recommended Refactoring |
|---|---|---|---|---|---|---|
| **FE-01** | `api.ts` | `fetchWithFallback()` | 25–32 | Swallows any network/HTTP error and returns static fallback data | All Student Views | Delete `fetchWithFallback`. Propagate errors to React components to render clean error boundaries and offline alerts. |
| **FE-02** | `api.ts` | `getStudentProfile()` | 37 | Falls back to `CURRENT_STUDENT` ("Ananya Sharma", "23CS1042") | Student Profile Header, Navbar | Return 404 / error state if profile cannot be resolved from JWT principal. |
| **FE-03** | `api.ts` | `getAcademicProgress()` | 46 | Falls back to `MOCK_ACADEMIC_PROGRESS` | Progress View, Dashboard | Bind to `/api/v1/students/academic-history`. |
| **FE-04** | `api.ts` | `getSkillRadar()` | 50 | Falls back to `MOCK_SKILL_RADAR` | Dashboard Skill Radar | Bind to `/api/v1/dashboard/skills`. |
| **FE-05** | `api.ts` | `getImprovementAreas()` | 54 | Falls back to `MOCK_IMPROVEMENT_AREAS` | Dashboard Weak Areas | Bind to `/api/v1/assessments/weak-topics`. |
| **FE-06** | `api.ts` | `getTasks()` | 59 | Falls back to `MOCK_UPCOMING_TASKS` | Tasks View, Dashboard | Bind to `/api/v1/tasks/my`. |
| **FE-07** | `api.ts` | `getLearningOpportunities()` | 69 | Falls back to `MOCK_LEARNING_OPPORTUNITIES` | Learning Hub | Bind to `/api/v1/recommendations/opportunities`. |
| **FE-08** | `mockOptionBData.ts` | `OPTION_B_DATA` | 1–126 | Complete mock student dataset (Ananya Sharma, 680 pts, 4 tasks, 4 opportunities) | `DashboardLayout.tsx`, `DashboardPage.tsx`, `TasksView.tsx`, `LearningHubView.tsx` | Delete `mockOptionBData.ts`. Refactor `DashboardLayout` to bind to real user session from `AuthContext` and live backend APIs. |
| **FE-09** | `mockFacultyData.ts` | `MOCK_FACULTY_DASHBOARD`, `MOCK_STUDENTS` | 1–351 | Mock faculty "Prof. Ramesh Kulkarni", mock students, topic clusters, at-risk alerts | `FacultyDashboardPage.tsx`, `StudentDirectoryTable.tsx`, `StudentDetailDrawer.tsx` | Delete `mockFacultyData.ts`. Connect `FacultyDashboardPage` to `/api/v1/faculty/dashboard` and `/api/v1/faculty/cohort`. |
| **FE-10** | `mockAdminData.ts` | `MOCK_USERS`, `MOCK_AUDIT_LOGS` | 1–213 | Mock users, mock IP addresses, fake audit log events | `AdminDashboardPage.tsx`, `UserManagementTable.tsx`, `AuditLogDrawer.tsx` | Delete `mockAdminData.ts`. Connect admin tables to `/api/v1/admin/users` and `/api/v1/admin/audit-logs`. |

---

## 6. Section E: Frontend UI Views & Modals

| ID | File Path | Code Section | Line | Hardcoded Element | Recommended Refactoring |
|---|---|---|---|---|---|
| **FE-11** | `ProgressView.tsx` | `const data = MOCK_ACADEMIC_PROGRESS;` | 12, 15 | Direct import and rendering of mock academic progress with zero API calls | Connect component to `apiService.getAcademicHistory()`. Map `semesters[].sgpa` and `cumulativeCgpa` to the AreaChart. |
| **FE-12** | `TasksView.tsx` | `OptionBDashboardData['upcomingTasks']` | 6 | Presentational view receiving static props from `mockOptionBData` | Fetch student tasks from `/api/v1/tasks/my`. Provide live state management with optimistic UI updates. |
| **FE-13** | `LearningHubView.tsx` | `OptionBDashboardData['learningOpportunities']` | 6 | Presentational view receiving static props from `mockOptionBData` | Fetch opportunities from `/api/v1/recommendations/opportunities`. Bind explore button to external URL. |
| **FE-14** | `ReassessmentView.tsx` | `useState(485)`, static CN & OS cards | 8, 34–60 | Hardcoded initial points `485`; hardcoded cards for Computer Networks and Operating Systems; zero API calls | Fetch active weak topics from `/api/v1/assessments/weak-topics`. Render retest cards dynamically for topics where `masteryResolved = false`. |
| **FE-15** | `DiagnosticsView.tsx` | `Math.round((count / totalQ) * 50)` | 186–206 | Fabricates a low score (< 70%) on submission error to simulate remedial assignment trigger | Remove client-side score fabrication. Display a proper error banner: "Submission failed. Please check network connection and retry." |
| **FE-16** | `RecordExamMarksModal.tsx` | `handleSimulateClass()` | 250–266 | Injects synthetic marks (`0.32` and `0.65 + idx * 0.08`) into entry inputs | Remove `handleSimulateClass()` button and method. Faculty must enter real marks or upload grade sheet CSV. |
| **FE-17** | `RecordExamMarksModal.tsx` | `if (!selectedTopicId) setErrorMessage(...)` | 270 | Enforces syllabus topic selection for exam mark entry | Decouple exam marks entry from syllabus topic ID, binding directly to `componentId` / `subjectId` per the subject-level remediation decision. |
| **FE-18** | `FacultyGradesView.tsx` | `maxTotal ?? 185`, fixed columns (UT1, InSem, UT2, TW, Prelim) | 68, 128, 212 | Hardcoded 185 max marks; fixed table headers; hardcoded CSV export format | Query subject components from `/api/v1/faculty/subjects/{id}/components`. Render columns and calculate max total dynamically. |
| **FE-19** | `FacultyExamTrackerView.tsx` | `<option value="UNIT_TEST_1">...` | 298–301 | Hardcoded static dropdown options for 4 exam types | Populate dropdown dynamically from the subject's published `AssessmentComponent`s. |
| **FE-20** | `StudentExamAssessmentsView.tsx` | `selectedExamFilter === 'UNIT_TEST_1' ...` | 195–238 | Hardcoded exam type filter buttons | Generate filter tabs dynamically from unique `examType` values present in the loaded assessments payload. |
| **FE-21** | `AdminDashboardPage.tsx` | `liveAuditLogs = usersList.slice(0, 10).map(...)` | 113, 161, 187, 230 | Fabricates audit log records from user list slice and button clicks in local state | Build persistent backend audit log API (`GET /api/v1/admin/audit-logs`) and render genuine system event logs. |

