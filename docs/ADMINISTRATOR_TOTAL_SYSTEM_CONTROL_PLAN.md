# Administrator Total System Control Architecture & Implementation Plan
## Project: No Student Left Behind
**Document Version:** 1.0.0  
**Domain Scope:** Higher Education / Autonomous & Affiliated Engineering Institutions  
**Target Roles:** Super Administrator (`ROLE_ADMIN`), Department Administrator (`ROLE_DEPT_ADMIN`), Faculty (`ROLE_FACULTY`), Student (`ROLE_STUDENT`)

---

## 1. Executive Summary & Objective

The **Administrator Total System Control** module transforms the system from a demo academic tracking interface into a production-grade **Academic Governance, Curriculum & Assessment Management Engine** for collegiate institutions.

It enables institution-level and department-level administrators to govern:
1. **Academic Structure & Departments**: Full lifecycle of departments (intake, codes, status, archiving) and official H.O.D. appointments with immutable historical auditing.
2. **Curriculum Schemes & Subjects**: Semester-wise course definition (Semesters 1 through 8), credit allocations, multi-versioned syllabus units (5–6 units default, dynamically customizable), and prerequisite mappings.
3. **Dynamic Assessment Schemes & Evaluation Engine**: Flexible, user-configurable marks weightage components—including Unit Tests (UT1, UT2, UT3, CAT), Mid-Semester/In-Sem, End-Semester Prelims, Lab Practicals, Oral / Viva Voce Examinations, and Term Work (TW). Eliminates all hardcoded exam rules.
4. **Role Hierarchy with Department-Level Administration**: Introduces `ROLE_DEPT_ADMIN` with strict server-side scoping restricted to assigned department(s), while preserving the Super Admin's (`ROLE_ADMIN`) institution-wide purview.
5. **Seamless Pipeline Integration**: Feeds dynamically into the Faculty Grade Sheet and marks entry modal, while routing low-score assessments (under 50%) into the AI Remediation Pipeline without altering authoritative historical records.

---

## 2. Core Architectural Principles

- **Database Strategy (NO Flyway)**: Operates strictly via Spring Data JPA and Hibernate `ddl-auto: update` on PostgreSQL 16+. Forward-compatible schema updates preserve all 136 seeded accounts, historical marks, and relationships without destructive operations or migration scripts.
- **High-Precision Calculations**: All component marks, maximum thresholds, passing percentages, and weightages use Java `BigDecimal` and PostgreSQL `NUMERIC(7,2)` to prevent floating-point rounding errors.
- **Strict Scheme Publishing Requirement**: The marks-entry engine requires an explicitly published assessment scheme. The system **never** silently falls back to a phantom default scheme when recording marks.
- **Configurable Remediation Threshold**: Weak-topic detection is governed by a configurable threshold (e.g. 50.00%) stored in the assessment scheme rather than an unchangeable hardcoded constant.
- **Zero Hard-Deletion Policy**: Academic institutions require longitudinal memory. Departments, subjects, users, and assessment schemes are soft-archived to maintain 4-year transcript integrity.
- **Published vs. Draft State Machine**: Academic configurations follow `DRAFT -> UNDER_REVIEW -> PUBLISHED -> ARCHIVED`. Once an assessment scheme or syllabus version is published and used for marks entry, its rules are frozen to prevent retroactively mutating historical marks.
- **Defense-in-Depth Department Scoping**: Department administrators (`ROLE_DEPT_ADMIN`) cannot read, modify, or cross-assign students, faculty, or subjects from unauthorized departments, verified server-side on every request.
- **Advisory AI Decoupling**: AI remediation recommendations remain purely diagnostic. AI never alters official grades or calculates final academic outcomes.

---

## 3. High-Level System Architecture & Flow

```mermaid
graph TB
    subgraph GovernanceTier ["Governance & Administration Tier"]
        Admin["Super Administrator (College Admin)<br/><b>ROLE_ADMIN</b>"]
        DeptAdmin["Department Administrator<br/><b>ROLE_DEPT_ADMIN</b>"]
    end

    subgraph CoreEngine ["Academic & Assessment Core Engine"]
        DeptService["Department & HOD Service"]
        CurriculumService["Subject & Versioned Syllabus Service"]
        AssessmentService["Assessment Scheme & Weightage Engine"]
        ScopeGuard["Server-Side Department Scope Guard"]
    end

    subgraph FacultyStudentTier ["Academic Delivery Tier"]
        Faculty["Faculty Member / Class Advisor<br/><b>ROLE_FACULTY</b>"]
        Student["Undergraduate Student<br/><b>ROLE_STUDENT</b>"]
        GradeSheet["Dynamic Grade Sheet & Marks Entry"]
        AIRemediation["AI Remediation & Weak Topic Drill Engine"]
    end

    Admin -->|"Full Institution Scope"| ScopeGuard
    DeptAdmin -->|"Assigned Department Scope"| ScopeGuard
    ScopeGuard --> DeptService
    ScopeGuard --> CurriculumService
    ScopeGuard --> AssessmentService

    AssessmentService -->|"Published Schemes"| GradeSheet
    CurriculumService -->|"Active Syllabus Units"| GradeSheet
    Faculty -->|"Submits Marks"| GradeSheet
    GradeSheet -->|"Verified Low Scores (<50%)"| AIRemediation
    AIRemediation -->|"Advisory Micro-Tasks"| Student
```

---

## 4. Work Breakdown Structure & Milestones

### Milestone 1: Data Model Expansion & Entities
- Update `RoleName` to include `ROLE_DEPT_ADMIN`.
- Add `HodAppointment` entity with appointment date, relief date, status, and historical tracking.
- Add `DepartmentAdminAssignment` entity for user-to-department administrative scopes.
- Enhance `Subject` with status (`DRAFT`, `PUBLISHED`, `ARCHIVED`), subject category (`THEORY`, `PRACTICAL`, `INTEGRATED`, `PROJECT`), credits, and curriculum scheme reference.
- Add `SyllabusVersion` and enhance `SyllabusTopic` with unit sequencing, outcomes, and active flags.
- Create `AssessmentScheme`, `AssessmentComponent`, and `SchemeCalculationRule` entities supporting raw and normalized weightages.

### Milestone 2: Backend Domain Services & Controllers
- `DepartmentService`: Department CRUD, archiving check (dependency validation), and HOD appointment workflow.
- `SubjectService`: Subject CRUD, syllabus unit reordering, versioning, and publishing lifecycle.
- `AssessmentSchemeService`: Scheme builder, calculation preview, validation engine, and publishing locks.
- `DepartmentAdminService`: Scoped authorization validator preventing cross-department access.

### Milestone 3: Dynamic Integration With Faculty Workflows
- Refactor `RecordExamMarksModal` to load assessment components dynamically from `/api/v1/assessments/schemes/published?subjectId=...`.
- Update `FacultyGradesView` to render dynamic columns matching the active scheme (UT1, UT2, Oral, Viva, Practical, TW).
- Wire verified marks submissions to the weak-topic analysis engine in `TeachingAllocationServiceImpl`.

### Milestone 4: Administrator Frontend Console Extension
- Dedicated **Department & HOD Management** tab with modal for HOD succession and history drawer.
- **Subject & Syllabus Controller** tab with dynamic 5–6 unit reorderable builder and curriculum version switcher.
- **Dynamic Exam & Marks Weightage Engine** tab for creating and editing assessment components (UTs, Viva, Practical) with calculation preview.
- **Department Admin Dashboard** scoped to the logged-in department admin's assigned branch.

### Milestone 5: Verification, Automated Testing & Documentation
- Automated backend integration tests for HOD replacement, multi-component grade calculation, and unauthorized cross-department rejection.
- Frontend build validation (`npm run build`) and end-to-end user scenario testing.
