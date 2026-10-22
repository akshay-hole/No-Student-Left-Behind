# Milestone Acceptance Criteria & Sign-Off Specification

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**Quality Objective:** Objective, Measurable Gates for Stakeholder Sign-Off  

---

## 1. Overview & Verification Protocol

Each engineering phase concludes with a formal review gate. A milestone is certified as **COMPLETED** only when all enumerated acceptance criteria are objectively satisfied and verified via automated test results or live demonstration.

---

## 2. Detailed Milestone Acceptance Criteria

### Milestone 1 (End of Week 4): All Three Dashboards Demonstration [CLIENT PRIORITY]
* **Sign-Off Objective:** Demonstrate a polished, navigable, interactive three-role dashboard suite (Student, Faculty, Admin) compliant with the Option B Subtle Red Accent standard.
* **Measurable Acceptance Criteria:**
  1. **Option B Visual Fidelity:**
     - Master canvas strictly uses `#F7F7F4` off-white background.
     - Primary brand highlights, active navigation markers, and alert badges use `#A51E17` subtle red.
     - Progress bars and positive mastery indicators use `#88BD2F` / `#285B36` green.
     - Typography renders Inter for body copy and Outfit for headers; zero layout shifts.
  2. **Student Dashboard Experience:**
     - Welcome header renders student name ("Ananya"), greeting, and active academic year (`TE 2025 - 26`).
     - 4 Metric cards display subjects (6), topics mastered (24/36), pending tasks (4), and overall progress (68%).
     - Academic skill radar chart renders 6 competency axes comparing student against department average.
     - Improvement areas card displays 4 diagnosed weak topics with percentage bars and root cause modal trigger.
     - Interactive task list allows toggling upcoming tasks, immediately updating the pending task count and mastery progress dynamically in the UI.
     - Learning opportunities card renders partner courses (NPTEL, Microsoft, Google) with detail modal.
  3. **Faculty Dashboard Experience:**
     - Header displays faculty identity ("Prof. Rajiv Mehta") and department/cohort scope (`TE Comp - Div B`).
     - Summary metrics render total mentees (64), at-risk alerts (7), and class attendance (84.2%).
     - At-Risk Early Warning card highlights students needing academic attention with direct intervention action.
     - Class-wide weak topics card displays aggregated topic failure clusters.
     - Authorized student roster table displays searchable list of students with attendance and status badges.
     - "Add Student" action button opens modal form for registering new students into the cohort.
  4. **Admin Dashboard Experience:**
     - System stats render total students (1,420), active faculty (78), and system health (99.8%).
     - User management table renders all registered users with role badges, status pills, and search filter.
     - "Add Faculty" and "Add Student" buttons trigger validated registration modal forms.
     - Safe Deactivate action displays confirmation dialog with mandatory reason code entry.
  5. **Cross-Role Navigation & Usability:**
     - Navigation between all three role views is accessible via seamless demo switcher or route paths.
     - Zero console errors, zero uncaught JavaScript exceptions, and zero broken image links.
     - Responsive layouts verified at 375px (mobile), 768px (tablet), and 1280px+ (desktop).

---

### Milestone 2 (End of Week 6): Backend Foundation & Authentication
* **Sign-Off Objective:** Production-ready Spring Boot 3.x backend, Flyway migrations, and stateless JWT authentication with role authorization.
* **Measurable Acceptance Criteria:**
  1. Backend compiles cleanly using Java 21 toolchain with Gradle.
  2. Flyway baseline migrations (`V1` to `V3`) execute cleanly on a fresh PostgreSQL 16 database.
  3. `POST /api/v1/auth/login` validates credentials against BCrypt hashes and returns signed JWT access tokens with role claims.
  4. Spring Security intercepts unauthorized calls: missing or expired tokens return `401 Unauthorized`; insufficient role authority returns `403 Forbidden`.
  5. Public registration endpoint strictly enforces `ROLE_STUDENT`; role escalation attempts in request payloads are rejected.
  6. Integration test suite verifies token generation, expiration, and role filtering with 100% pass rate.

---

### Milestone 3 (End of Week 8): User & Academic Management
* **Sign-Off Objective:** Live database persistence for all user management workflows across Admin and Faculty roles.
* **Measurable Acceptance Criteria:**
  1. Admin can register new Faculty and Student accounts via REST APIs, creating linked `users`, `roles`, and profile records.
  2. Faculty can register new Students restricted to their assigned department and class division.
  3. Admin account deactivation sets `is_active = false` and writes an audit event; deactivated accounts cannot authenticate.
  4. No student academic records or historical profile records are deleted from PostgreSQL during deactivation (verified soft-delete).
  5. Faculty student directory API (`GET /api/v1/faculty/students`) supports pagination, search, and cohort filtering.

---

### Milestone 4 (End of Week 10): Academic Progress & Diagnostic Engine
* **Sign-Off Objective:** End-to-end execution of the 6-step academic cycle using live relational data and deterministic scoring.
* **Measurable Acceptance Criteria:**
  1. Taking a diagnostic quiz calculates topic-level mastery scores and automatically inserts records into `student_weak_topics`.
  2. Identified weak topics automatically generate assigned micro-tasks in `assigned_micro_tasks`.
  3. Completing a micro-task updates status to `COMPLETED` and appends an entry to `advisory_points_ledger`.
  4. Reassessment quiz evaluates pre-score vs post-score delta, updating topic status to `RESOLVED` when passing threshold is met.
  5. Official course grades in `subject_enrollments` remain decoupled and completely untouched by advisory point recalculations.

---

### Milestone 5 (End of Week 11): AI Integration & Safety Services
* **Sign-Off Objective:** Secure pluggable Generative AI / LLM API integration with PII sanitization and deterministic fallback fail-safes.
* **Measurable Acceptance Criteria:**
  1. External AI API key is stored exclusively in backend environment variables (`AI_API_KEY`) and is absent from frontend client bundles.
  2. Outbound LLM prompts pass through `PIISanitizer` to ensure zero student names, emails, or roll numbers are transmitted.
  3. AI responses are validated against strict JSON schemas before being written to the database.
  4. If the external AI API is offline, times out (>5s), or encounters rate limits, the system serves curriculum-approved deterministic fallback tasks without error.
  5. Final-Year (BE) career guidance endpoint produces 4-year longitudinal synthesis with explicit "AI Advisory Guidance" labeling.

---

### Milestone 6 (End of Week 12): Final Testing, Containerization & Production Readiness
* **Sign-Off Objective:** Complete system verification, Docker Compose deployment, and client handover.
* **Measurable Acceptance Criteria:**
  1. `docker compose up --build` launches PostgreSQL, Spring Boot Backend, and Nginx/React Frontend with zero manual intervention.
  2. Seed data script automatically populates a realistic 4-year cohort (FE to BE) for demonstration.
  3. OWASP Top 10 and BOLA security tests verify that no user can access another user's private data.
  4. Automated test suites pass across both frontend (`Vitest`) and backend (`JUnit 5`).
  5. Complete documentation suite in `/docs` handed over and accepted by the client.
