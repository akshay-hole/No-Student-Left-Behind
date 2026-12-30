# Project Presentation & Architecture Guide

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking, Subject Remediation & Career Guidance System**  
**Target Domain:** 4-Year Engineering Degree Programs (`FE` → `SE` → `TE` → `BE`, Semesters 1–8)  
**Local Endpoints:** Frontend `http://localhost:5173` · Backend `http://localhost:8080` · Health `http://localhost:8080/api/v1/health`

---

## 1. Executive Summary (Slide 1 – Title & Hook)

**"No Student Left Behind"** is a full-stack academic governance, longitudinal progress tracking, and AI-assisted mentorship platform designed for 4-year engineering institutions.

- **Core Problem ("Academic Amnesia"):** In conventional college workflows, a student's Continuous Internal Evaluation (CIE) marks, conceptual struggles, and remedial follow-ups are siloed inside a single semester and forgotten once the term ends.
- **Core Solution:** A continuous, 4-year longitudinal academic memory across **First Year (FE), Second Year (SE), Third Year (TE), and Final Year (BE)** that automatically detects subject-level performance gaps (`< 70%`), dispatches **10-question remedial assignments**, verifies physical notebook work via faculty inspection, and synthesizes **BE elective & career roadmaps** grounded in verified multi-semester grades.

---

## 2. System Architecture & Diagrams

### 2.1 High-Level System Architecture

```mermaid
flowchart TD
    subgraph Client["Frontend Layer (http://localhost:5173)"]
        UI["React 19 + TypeScript + Tailwind CSS"]
        Charts["Recharts Visualizations"]
        Axios["Axios Client (JWT Bearer + 401 Auto-Recovery)"]
        Proxy["Vite Dev Proxy (/api -> :8080)"]
        UI --> Charts
        UI --> Axios
        Axios --> Proxy
    end

    subgraph Backend["Backend Layer (Spring Boot 3.3.4 / Java 21 - :8080)"]
        Sec["Spring Security 6 + JwtAuthenticationFilter"]
        Scope["DepartmentScopeService & StudentSecurityService"]
        Ctrl["14 REST Controllers (/api/v1/*)"]
        Svc["15+ Domain Services (Admin, Dept, Faculty, Academic, Assessment, Audit)"]
        AISvc["AiServiceImpl (CompletableFuture Deduplication)"]

        Proxy --> Sec
        Sec --> Scope
        Scope --> Ctrl
        Ctrl --> Svc
        Ctrl --> AISvc
    end

    subgraph Data["Persistence & External AI"]
        DB[("PostgreSQL / Neon DB (29 JPA Entities, ddl-auto=update)")]
        Gemini["Google Gemini API (gemini-flash-lite-latest)"]
        Groq["Groq Fallback (llama-3.3-70b-versatile)"]
        Heuristics["Deterministic Heuristic Fallback"]

        Svc --> DB
        AISvc --> Gemini
        AISvc --> Groq
        AISvc --> Heuristics
    end
```

### 2.2 End-to-End `< 70%` Subject Remediation Workflow

```mermaid
sequenceDiagram
    actor Admin as Admin / Dept Admin
    actor Faculty as Course Faculty
    actor Student as Student
    participant API as Spring Boot API
    participant DB as PostgreSQL
    participant AI as Gemini / Groq AI

    Admin->>API: Create Subject & Publish Assessment Scheme
    API->>DB: Save Subject, SyllabusTopics, AssessmentComponents
    Faculty->>API: POST /api/v1/faculty/marks (CIE Score < 70%)
    API->>DB: Save ExamAssessmentScore (Raw + Normalized + Weighted)
    API->>DB: Auto-create 10-Question Remedial Task (PENDING)
    Student->>API: GET /api/v1/students/exam-assessments
    API-->>Student: Shows < 70% Flag + Remedial Assignment
    Student->>API: GET /api/v1/ai/study-guide
    API->>AI: Generate 5-Minute Conceptual Study Guide
    AI-->>Student: Intuition, Key Concepts, Code/Visual Example
    Student->>API: Submit Physical Assignment Notes
    Faculty->>API: POST /api/v1/faculty/assignments/{taskId}/verify-physical
    API->>DB: Mark Verified + Award +100 Advisory Points (SGPA Untouched)
```

### 2.3 Six-Step Continuous Learning Loop

```mermaid
flowchart LR
    S1["1. Diagnose (< 70% CIE / Quiz)"] --> S2["2. Assign (10-Q Remedial Task)"]
    S2 --> S3["3. Track (Student Portal & Micro-Tasks)"]
    S3 --> S4["4. Re-assess (Practice & Physical Notebook)"]
    S4 --> S5["5. Points Update (+100 Advisory Pts)"]
    S5 --> S6["6. Recommend (AI BE Electives & Career Path)"]
```

---

## 3. Technology Stack & Engineering Decisions

| Layer | Technology / Version | Purpose & Key Design Choice |
| :--- | :--- | :--- |
| **Frontend** | **React 19.2**, **TypeScript ~6.0**, **Vite 8.3** | Fast SPA with role-aware routing (`DashboardLayout.tsx`) and independent sidebar/content scrolling |
| **Styling & Charts** | **Tailwind CSS 3.4**, **Recharts 3.10**, **Lucide React** | "Option B" academic design system (`#F7F7F4` canvas, `#A51E17` primary red, `#285B36` green) |
| **HTTP & Auth** | **Axios 1.20**, **JWT Bearer (`localStorage`)** | Centralized `apiClient.ts` with 120s AI timeout and automatic `401 Unauthorized` session eviction |
| **Backend** | **Java 21**, **Spring Boot 3.3.4**, **Gradle** | Modular Controller → Service → Repository → Entity architecture |
| **Security** | **Spring Security 6**, **JJWT 0.12.6**, **BCrypt** | Stateless JWT filter, `@PreAuthorize`, `StudentSecurityService`, `DepartmentScopeService` |
| **Database** | **PostgreSQL (Neon)** + **Hibernate `ddl-auto=update`** | 29 JPA entities & 28 repositories; **no Flyway migrations** by architectural mandate; H2 bundled for tests |
| **AI Engine** | **Google Gemini** (`gemini-flash-lite-latest`) + **Groq** (`llama-3.3-70b-versatile`) | Pluggable LLM provider with `CompletableFuture` deduplication and deterministic fallback heuristics |

---

## 4. Detailed 12-Slide Presentation Deck Content

### Slide 1: Title Slide
- **Title:** No Student Left Behind
- **Subtitle:** Four-Year AI-Assisted Academic Progress Tracking, Remediation & Career Guidance System
- **Presenter / Team Details:** *(Add your names, roll numbers, guide name, and department)*
- **Talking Point:** Open by framing the core challenge in 4-year engineering education: we track grades per semester, but lose institutional memory of *why* a student struggled across years.

### Slide 2: Problem Statement ("Academic Amnesia")
- **Disjointed Semester Silos:** Marks from FE/SE are archived without feeding into TE/BE mentorship.
- **Delayed Remediation:** Weaknesses in CIE (Unit Tests, In-Sem, Practicals) are discovered too late—often after end-semester failure.
- **Manual Tracking Burden:** Faculty have no unified ledger to see who scored `< 70%`, assign remedial work, and verify notebook submissions.
- **Generic Career Advice:** Electives and career tracks are chosen without quantitative mapping to 4-year subject strengths.

### Slide 3: Objectives & Key Principles
1. **Continuous 4-Year Memory:** Track every student across Semesters 1–8 (`FE`, `SE`, `TE`, `BE`) with zero hard-deletion.
2. **Authoritative Subject-Level `< 70%` Rule:** Trigger remediation deterministically at the subject level when exam percentage `< 70%`.
3. **Strict Grade Separation:** Advisory performance points (`+100 pts` on physical verification) motivate effort and **never** alter official University SGPA/CGPA.
4. **Multi-Tier Governance:** Separate Super Admin, Department Admin (strictly department-scoped), Faculty, and Student workspaces.

### Slide 4: System Architecture
- *(Embed Diagram 2.1 above on this slide)*
- **Highlights:**
  - Single-page React frontend communicating via REST JSON over `/api/v1/*`.
  - Stateless Spring Security 6 JWT filter chain protecting every role-specific route.
  - PostgreSQL persistence with HikariCP connection pooling and 29 relational entities.
  - Dual-provider AI layer with circuit-breaker fallbacks.

### Slide 5: 4-Tier Role-Based Access Control (RBAC)
- **`ROLE_ADMIN` (Super Admin):** Full institutional control across all departments, users, HODs, curriculum, assessment schemes, and audit logs.
- **`ROLE_DEPT_ADMIN` (Department Admin):** Scoped strictly to authorized department(s) via `DepartmentScopeServiceImpl`; cross-department mutations return `403 Forbidden`.
- **`ROLE_FACULTY` (Faculty Mentor):** Cohort management, CIE marks entry, grade sheets, remedial tracking, and physical notebook verification.
- **`ROLE_STUDENT` (Scholar):** Personal dashboard, exam marks & remedial portal, diagnostic tests, micro-tasks, 4-year transcript, and AI career guidance.

### Slide 6: Admin & Department Governance Module
- **User Lifecycle (`/admin/students`, `/admin/faculty`):** Create, edit, soft-deactivate (`isActive = false`), and restore accounts while preserving transcripts.
- **Departments & HOD Leadership (`/admin/departments`):** Manage branch intake capacities and appoint HODs while retaining `SUPERSEDED` historical tenures.
- **Curriculum & Syllabus (`/admin/curriculum`):** Create/edit/archive Sem 1–8 courses with 5–6 dynamic syllabus units and Active/Archived filtering.
- **Dynamic Assessment Schemes (`/admin/assessments`):** Configure custom exam components (`UT-1`, `In-Sem`, `UT-2`, `Practical`, `Oral/Viva`, `Surprise Quiz`) with `BigDecimal` max marks, weightages, and `DRAFT → PUBLISHED → ARCHIVED` lifecycle.
- **Persisted Security & Audit Logs (`/admin/audit`):** Backed by `audit_logs` (`SystemAuditLog`) recording user, department, action, target, IP, and timestamp.

### Slide 7: Faculty Mentorship & Dynamic CIE Grading
- **Cohort & Teaching Allocations (`/faculty/students`):** Department-filtered cohort roster and assigned subject portfolios.
- **Dynamic CIE Marks Modal (`RecordExamMarksModal.tsx`):** Fetches published scheme components, locks max marks, and supports explicit **`SUBMITTED`**, **`ABSENT`**, **`EXEMPT`**, and **`PENDING`** states.
- **Official Grade Sheet (`/faculty/grades`):** Computes real class average, total evaluated students, and `< 70%` at-risk flags.
- **Exam Remedial Tracker (`/faculty/assignments`):** Tracks students requiring 10-question assignments and lets faculty mark physical notebooks verified (`+100 pts`).
- **4-Year Student Inspection Drawer (`StudentDetailDrawer.tsx`):** Displays live transcript + 4-year `FE → SE → TE → BE` progression from PostgreSQL.

### Slide 8: Student Learning & Recovery Portal
- **Dashboard (`/student/dashboard`):** Live academic summary, skill profile, upcoming tasks, and learning opportunities.
- **Exam Results & Remedial (`/student/exam-assessments`):** Component-wise scores, `< 70%` remedial alerts, 10-question quiz modal, 5-minute AI study guide, and physical hand-in notes.
- **4-Year Transcript (`/student/academic-history`):** Longitudinal SGPA/CGPA progression across Semesters 1–8.
- **Daily Micro-Tasks & Learning Hub (`/student/tasks`, `/student/learning-hub`):** Live task completion (`PATCH /api/v1/tasks/{id}/status`) and curated opportunities (`/api/v1/recommendations/opportunities`).

### Slide 9: Pluggable AI Engine & Guardrails
- *(Embed Diagram 2.2 or 2.3 on this slide)*
- **4 REST Endpoints (`/api/v1/ai/*`):**
  1. `GET /api/v1/ai/diagnose` — Cognitive root-cause classification.
  2. `GET /api/v1/ai/study-guide` — 5-minute remedial guide (intuition, key concepts, code/visual example, pitfalls).
  3. `GET /api/v1/ai/quiz` — Dynamic MCQ generation (used internally by `AssessmentServiceImpl`).
  4. `GET /api/v1/ai/career-guidance` — 4-year transcript-grounded career role & BE elective recommendations.
- **Deduplication & Resilience:** `CompletableFuture` prevents duplicate concurrent Gemini calls; Groq + deterministic heuristics guarantee 100% uptime.

### Slide 10: Security, Ownership & Data Integrity
- **Authentication:** `POST /api/v1/auth/login` validates BCrypt password hashes and issues signed JWT tokens (`24h` expiration).
- **BOLA / IDOR Prevention:** `StudentSecurityService` resolves the acting student from `@AuthenticationPrincipal` and blocks cross-student access (`403 Forbidden`).
- **Tenant Scoping:** `DepartmentScopeService` prevents Department Admins from mutating other departments or editing Super Admin accounts.
- **Zero Hard-Deletion:** Deactivating users, archiving subjects, or superseding HODs preserves historical academic integrity.

### Slide 11: Live Local Demo Script (Step-by-Step)
- **URLs:** Frontend `http://localhost:5173` · Backend `http://localhost:8080`
- **Step 1 (Admin):** Log in at `/login` → create a course in Sem 5 → publish its Assessment Scheme → check `Security & Audit Logs` to show the persisted `SUBJECT_CREATED` / `SCHEME_PUBLISHED` rows.
- **Step 2 (Faculty):** Log in as faculty → open `Record CIE Marks` → enter a score `< 70%` (e.g., `12 / 25`) → show `Exam Results & Remedial Tracker` automatically flagging the student.
- **Step 3 (Student):** Log in as student → open `Exam Results & Remedial` → open the 5-Minute AI Study Guide → submit the 10-question drill → open `Career Guidance (BE)` to show Gemini-generated BE electives.
- **Step 4 (Faculty Verification):** Verify the physical assignment → show `+100` advisory points added without changing official exam marks.

### Slide 12: Project Status & Future Enhancements
- **Current Completion (~80% Overall / ~85% Core Features):**
  - 4-role RBAC, Admin & Dept-Admin governance, persisted audit logs, dynamic CIE grading, `< 70%` remediation loop, 4-year transcript, and live Gemini AI endpoints are operational.
- **Planned Hardening & Next Steps:**
  - Wire the final 3 static UI sub-views (`ProgressView`, `ReassessmentView`, `FacultyLongitudinalView`) and server-scored reassessment.
  - Strip student name from the outbound AI career prompt (`PII Sanitization`) and persist AI career cache in `CareerGuidanceRecordRepository`.
  - Remove fallback credentials in `application.yaml`, fix isolated JUnit test profile, and add `docker-compose.yml` + CI test execution.

---

## 5. Anticipated Viva / Jury Questions & Answers

1. **Why is there no Flyway in the backend?**
   - By architectural decision, schema evolution uses clean JPA/Hibernate entity mappings with `spring.jpa.hibernate.ddl-auto: update` on PostgreSQL.
2. **Can advisory points inflate a student's official SGPA or CGPA?**
   - **No.** Advisory points are stored separately (`total_advisory_points` and `advisory_points_ledger`) and never modify `exam_assessment_scores` or `academic_records`.
3. **What happens if the Gemini API key is rate-limited or offline?**
   - `AiServiceImpl` automatically falls back to Groq (`llama-3.3-70b-versatile` if configured) and then to deterministic heuristic responses so student workflows never break.
4. **How do you prevent a Department Admin from editing another department's data?**
   - Every mutation passes through `DepartmentScopeServiceImpl.validateDepartmentAccess(...)` on the backend, returning `HTTP 403 Forbidden` on unauthorized cross-department requests.
