# Project Plan & Development Roadmap

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**Target Delivery Window:** 12 Weeks (3 Months)  
**Status:** Under Architectural Review  

---

## 1. Executive Summary & Strategy

"No Student Left Behind" addresses the phenomenon of **"Academic Amnesia"** across four-year collegiate engineering programs (First Year / FE, Second Year / SE, Third Year / TE, Final Year / BE). In traditional institutions, student performance gaps and topic-level weaknesses are forgotten when a semester ends. This platform creates a continuous, four-year longitudinal academic memory using a recursive six-step cycle:
$$\text{Diagnose} \longrightarrow \text{Assign} \longrightarrow \text{Track} \longrightarrow \text{Re-assess} \longrightarrow \text{Points Update} \longrightarrow \text{Recommend}$$

### Strategic Execution Philosophy: "Dashboards First"
Per client mandate, the primary deliverable before deep backend business logic and AI orchestration is a **fully navigable, cohesive three-role dashboard suite (Student, Faculty, Admin)** built to the **Option B (Subtle Red Accent)** design standard. This approach provides immediate stakeholder visibility, validates information architecture early, and guarantees frontend component reusability before binding to live APIs.

---

## 2. Master 12-Week Roadmap Timeline

| Phase | Title | Sprint / Weeks | Primary Objective | Key Milestone Deliverable |
| :--- | :--- | :--- | :--- | :--- |
| **Phase 1** | Requirements & Architectural Foundation | Weeks 1 – 2 | Finalize system architecture, database schema, permission matrix, and UX specifications. | Approved specification documents, architectural diagrams, API contracts. |
| **Phase 2** | Three Role Dashboards (UI/UX Milestone) | Weeks 3 – 4 | Build complete, responsive Student, Faculty, and Admin dashboards with Option B styling. | **Client Milestone 1 Demo**: Interactive, navigable 3-role dashboards with realistic mock state. |
| **Phase 3** | Backend Foundation & Authentication | Weeks 5 – 6 | Setup Spring Boot 3.x, Flyway, PostgreSQL, Spring Security, JWT, and RBAC infrastructure. | Secure authentication system, role-gated API endpoints, DB migrations baseline. |
| **Phase 4** | User & Academic Management | Weeks 7 – 8 | Admin & Faculty CRUD for users, faculty student assignments, academic cohort tracking. | Full account management, student registration, soft deactivation, audit logging. |
| **Phase 5** | Academic Progress & Diagnostic Engine | Weeks 9 – 10 | Topic-level diagnostic quiz engine, micro-task tracking, reassessment, advisory performance points. | End-to-end 6-step academic cycle working with deterministic business logic. |
| **Phase 6** | AI Integration & Safety Services | Week 11 | Backend pluggable AI / LLM API integration for adaptive micro-tasks, diagnostic explanations, and career pathing. | Structured, validated AI recommendations with fail-safe deterministic fallbacks. |
| **Phase 7** | System Testing, Hardening & Deployment | Week 12 | End-to-end role security testing, responsive polishing, load testing, Docker compose containerization. | Production-ready Docker bundle, comprehensive test suite pass, client sign-off. |

---

## 3. Detailed Phase Breakdown

```mermaid
gantt
    title No Student Left Behind - 12-Week Engineering Plan
    dateFormat  YYYY-MM-DD
    section Phase 1: Arch & Specs
    Requirements & Schemas       :p1a, 2026-10-12, 7d
    UI Tokens & API Contracts     :p1b, after p1a, 7d
    section Phase 2: All 3 Dashboards
    Design System & Shell         :p2a, after p1b, 4d
    Student Dashboard Expansion   :p2b, after p2a, 4d
    Faculty Dashboard             :p2c, after p2b, 4d
    Admin Dashboard & Milestone 1 :p2d, after p2c, 2d
    section Phase 3: Backend Core
    Spring Boot & Flyway Baseline :p3a, after p2d, 5d
    JWT Auth & Role Enforcement   :p3b, after p3a, 9d
    section Phase 4: User Mgmt
    Admin User Ops & Deactivation :p4a, after p3b, 7d
    Faculty Student Assignment    :p4b, after p4a, 7d
    section Phase 5: Progress Loop
    Diagnostic & Microtask Engine :p5a, after p4b, 8d
    Advisory Points & Reassess    :p5b, after p5a, 6d
    section Phase 6: AI Engine
    AI Backend Client & PII       :p6a, after p5b, 4d
    Structured Prompts & Fallback :p6b, after p6a, 3d
    section Phase 7: Hardening
    E2E Testing & Security Audit  :p7a, after p6b, 4d
    Docker Packaging & Handoff    :p7b, after p7a, 3d
```

---

### Phase 1 — Requirements and Architecture (Weeks 1–2)
* **Objective:** Establish unambiguous requirements, security boundaries, database entities, and API specifications.
* **Features Included:**
  * Complete requirements extraction from primary source-of-truth documents.
  * Role and permission matrix definition across Student, Faculty, and Admin.
  * Relational database ER modeling with PostgreSQL indexing and constraint definitions.
  * RESTful API contract specifications with role authorization and JSON payload schemas.
  * Architectural decisions regarding pluggable AI integration, data sanitization, and deterministic fallbacks.
* **Dependencies:** Source documents (`AI_Academic_Progress_Tracker.pdf` markdown extraction).
* **Expected Deliverables:** 11 core `/docs` architectural documents, Mermaid workflow diagrams, and Flyway migration scripts outline.
* **Estimated Duration:** 2 Weeks (80 Engineering Hours).
* **Acceptance Criteria:** Unanimous sign-off from engineering and product leads on permission rules, data models, and API signatures.
* **Risks & Mitigations:**
  * *Risk:* Ambiguity in faculty-student allocation.  
  * *Mitigation:* Formalized role-based access rules supporting both department-level and course-advisor assignment models.

---

### Phase 2 — All Three Dashboards (Weeks 3–4) [HIGHEST PRIORITY MILESTONE]
* **Objective:** Implement complete, high-fidelity, interactive dashboards for Student, Faculty, and Admin roles adhering to the Option B design system.
* **Features Included:**
  * **Unified Design Foundation:** Implement Tailwind tokens (`#A51E17` subtle red, `#F7F7F4` academic background, `#88BD2F` green indicators, card elevation, Inter/Outfit typography).
  * **Role Switcher / Session Simulator:** Fast switching during demo phase between Student (Ananya Sharma), Faculty (Prof. Rajiv Mehta), and Admin (System Admin).
  * **Student Dashboard:**
    * Welcome header, dynamic term indicator (`TE 2025 - 26`), quick stats (CGPA 8.42, Attendance 88.5%, 24/36 Topics Mastered).
    * Academic skill radar/bar chart, topic improvement areas with root cause tags, interactive micro-task checklist, curated learning opportunities modal, recent academic activity feed.
  * **Faculty Dashboard:**
    * Authorized student overview, quick filters (academic year: FE/SE/TE/BE, semester, section).
    * "Students Requiring Academic Attention" (At-Risk Early Warning widget).
    * Class-wide weak topics aggregation and assessment breakdown.
    * Assigned task progress monitor and "Add Student" modal action.
    * Student deep-dive drawer showing longitudinal multi-year trajectory.
  * **Admin Dashboard:**
    * System-wide statistics (total students, active faculty, system health, diagnostic completion rates).
    * Student and Faculty management tables with search, filter, status toggles.
    * "Add Student" and "Add Faculty" modal forms with strict role gating.
    * Account deactivation/soft-delete workflows with confirmation modals and reason codes.
    * System activity audit logs and syllabus/subject management views.
* **Dependencies:** Phase 1 Design System & Component Inventory.
* **Expected Deliverables:** Fully functional React/Vite/Tailwind frontend running with high-fidelity mock data and comprehensive role navigation.
* **Estimated Duration:** 2 Weeks (80 Engineering Hours).
* **Acceptance Criteria:** Client visual and functional sign-off on all 3 dashboards, pixel compliance with Option B reference, clean console, zero layout shifts.
* **Risks & Mitigations:**
  * *Risk:* Frontend mock logic diverging from eventual backend schemas.  
  * *Mitigation:* Mock data interfaces mapped 1:1 to Phase 1 TypeScript API contracts (`api.types.ts`).

---

### Phase 3 — Backend Foundation and Authentication (Weeks 5–6)
* **Objective:** Establish the production-grade Java 21 / Spring Boot 3.x backend, PostgreSQL database, Flyway migrations, and stateless JWT authentication with Spring Security.
* **Features Included:**
  * Spring Boot 3.x Gradle project initialization with Java 21 toolchain.
  * Flyway migration pipeline (`V1__initial_schema.sql`).
  * Spring Security configuration: BCrypt password hashing (strength 12), stateless `JwtAuthenticationFilter`, custom `UserDetailsService`.
  * Auth endpoints: `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`, `GET /api/v1/auth/me`.
  * Public registration endpoint restricted: public self-registration assigns ONLY `ROLE_STUDENT`; admin roles cannot be self-selected.
  * Method-level security via `@PreAuthorize("hasRole('ADMIN')")`, `@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")`.
* **Dependencies:** Phase 1 API contracts and database schema.
* **Expected Deliverables:** Running Spring Boot backend, Flyway migration scripts, Swagger/OpenAPI documentation, working JWT login wired to frontend.
* **Estimated Duration:** 2 Weeks (80 Engineering Hours).
* **Acceptance Criteria:** Automated integration tests passing for valid login, expired token rejection, unauthorized role rejection (403 Forbidden).
* **Risks & Mitigations:**
  * *Risk:* JWT leakage or stale sessions.  
  * *Mitigation:* Short-lived access tokens (15 minutes) with HTTP-only refresh tokens and token invalidation on password change.

---

### Phase 4 — User and Academic Management (Weeks 7–8)
* **Objective:** Deliver robust administrative and academic management workflows, enabling Admins and Faculty to manage user accounts, enrollments, and academic scopes.
* **Features Included:**
  * Admin APIs: Create faculty, create students, edit profiles, toggle account active/inactive, soft deactivation with audit log.
  * Faculty APIs: Register student within authorized department/class, search students, list assigned mentees.
  * Student Profile API: View own profile, academic semester enrollments, historical roll numbers.
  * Frontend integration: Replace Phase 2 mock data for user management tables and modals with live Spring Boot REST endpoints.
  * Input validation using Bean Validation (`@NotBlank`, `@Email`, `@Pattern`) with unified error response handler (`ProblemDetails` RFC 7807).
* **Dependencies:** Phase 3 Authentication & Security.
* **Expected Deliverables:** Fully operational Admin & Faculty management workflows with PostgreSQL persistence and UI feedback.
* **Estimated Duration:** 2 Weeks (80 Engineering Hours).
* **Acceptance Criteria:** Admins can create faculty and students; Faculty can create students; Students cannot access creation endpoints; Deactivated accounts cannot authenticate.
* **Risks & Mitigations:**
  * *Risk:* Accidental permanent deletion of student academic records.  
  * *Mitigation:* Hard deletion is strictly forbidden; all deletion actions execute soft-deactivation (`is_active = false`, `deactivated_at = NOW()`) to preserve academic records.

---

### Phase 5 — Academic Progress and Diagnostics (Weeks 9–10)
* **Objective:** Implement the core educational loop: topic diagnostics, micro-task assignments, tracking, reassessment, and advisory performance points.
* **Features Included:**
  * Four-year longitudinal schema implementation: Academic Years (FE, SE, TE, BE), Semesters (1–8), Subjects, Syllabus Topics.
  * Diagnostic Engine: Subject-wise multi-choice quizzes evaluating granular topic mastery.
  * Micro-Task Tracking: Daily personalized drills, readings, and exercises; completion state management.
  * Reassessment Workflow: Retesting weak topics to calculate delta improvement.
  * Performance Points Engine: Transparent point calculation algorithm reflecting task completion and reassessment gains.
  * Strict Grading Separation: Advisory points stored distinctly from official course grades; faculty retains absolute grading authority.
* **Dependencies:** Phase 4 User & Academic entities.
* **Expected Deliverables:** Functional diagnostic quiz taking, task checklist with database sync, progress charts driven by live PostgreSQL queries.
* **Estimated Duration:** 2 Weeks (80 Engineering Hours).
* **Acceptance Criteria:** Diagnostic submission generates identified weak topics; completed microtasks increment advisory points; faculty grades remain immutable to system points.
* **Risks & Mitigations:**
  * *Risk:* Confusing advisory points with University GPA/marks.  
  * *Mitigation:* Prominent UI disclaimers and backend data segregation preventing any write operations to official grade tables.

---

### Phase 6 — AI Integration & Safety Services (Week 11)
* **Objective:** Integrate pluggable Generative AI / LLM APIs securely through the Spring Boot backend to power adaptive learning tasks, explainable diagnostic insights, and career pathing.
* **Features Included:**
  * AI API client encapsulated inside backend AI services with provider-agnostic interface and backend-only secret management.
  * PII Sanitization Layer: Student names, roll numbers, and contact details stripped; only anonymized performance vectors passed to LLM.
  * Structured JSON output prompts utilizing strict JSON schema mode for:
    1. Weak topic root-cause explanation.
    2. Adaptive micro-task generation matched to syllabus units.
    3. Final-year (BE) career trajectory suggestions based on 4-year longitudinal trends.
  * Resilient Fallback Engine: Deterministic rule-based task templates if external AI API encounters rate limits, timeouts, or network interruptions.
* **Dependencies:** Phase 5 Diagnostic & Academic Data.
* **Expected Deliverables:** AI Service layer with circuit breaker, prompt templates, validation pipeline, and frontend AI guidance widgets.
* **Estimated Duration:** 1 Week (40 Engineering Hours).
* **Acceptance Criteria:** LLM output validated against strict JSON schemas before database storage; zero PII sent to external APIs; deterministic fallback activates seamlessly when API key is unconfigured or offline.
* **Risks & Mitigations:**
  * *Risk:* Non-deterministic or hallucinated career advice.  
  * *Mitigation:* Schema-constrained generation with human-in-the-loop advisory notices clearly stating: "AI recommendations are advisory indicators, not academic decrees."

---

### Phase 7 — Testing, Hardening & Finalization (Week 12)
* **Objective:** Perform holistic quality assurance, security penetration checks, responsive design verification, Docker packaging, and client handoff.
* **Features Included:**
  * Comprehensive Role-Based Permission Testing (OWASP Broken Object Level Authorization / BOLA verification).
  * Frontend regression testing across Mobile (375px), Tablet (768px), and Desktop (1280px+).
  * Backend unit and integration test coverage (`JUnit 5`, `MockMvc`, `Testcontainers`).
  * Docker Compose setup orchestrating: Frontend (Nginx), Backend (Spring Boot 3.x), Database (PostgreSQL 16).
  * Seed data generation script creating a realistic 4-year engineering cohort (FE to BE) for demonstration.
* **Dependencies:** Phases 1 through 6.
* **Expected Deliverables:** Production-ready `docker-compose.yml`, environment configuration guide, automated test reports, client demonstration walkthrough.
* **Estimated Duration:** 1 Week (40 Engineering Hours).
* **Acceptance Criteria:** 100% passing automated test suite; clean zero-warning build on frontend and backend; seamless startup via `docker compose up --build`.

---

## 4. Resource Allocation & Governance

| Role | Primary Responsibilities | Allocation |
| :--- | :--- | :--- |
| **Lead Architect & PM** | Architecture, API contracts, security review, sprint planning, client alignment | 50% |
| **Senior Frontend Engineer** | React, TypeScript, Tailwind, Recharts, design system fidelity, state management | 100% |
| **Senior Backend Engineer** | Java 21, Spring Boot, Security, JPA, Flyway, PostgreSQL performance, pluggable AI service integration | 100% |
| **QA & DevOps Specialist** | Automated testing, Testcontainers, Docker Compose, CI verification, responsive validation | 50% |

---

## 5. Milestone Review Gates

Before proceeding between major development blocks, explicit approval gates must be met:
1. **Gate 1 (End of Week 2):** Architectural & Specification Approval (Plan, Schema, API, Design System).
2. **Gate 2 (End of Week 4):** Milestone 1 Demo Approval (All 3 Dashboards demonstrated to Client).
3. **Gate 3 (End of Week 8):** Core Platform Approval (Auth, Security, User & Academic Management).
4. **Gate 4 (End of Week 11):** Learning Loop & AI Safety Approval (Diagnostics, Points, Pluggable AI / LLM Engine).
5. **Gate 5 (End of Week 12):** Final Acceptance & Production Readiness Sign-off.
