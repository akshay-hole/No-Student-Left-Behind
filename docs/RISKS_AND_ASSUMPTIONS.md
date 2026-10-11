# Risks, Assumptions, Dependencies & Client Clarifications

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**Status:** Architectural Risk Assessment  

---

## 1. Questions & Decision Points for Client Alignment

Before Phase 3 backend implementation begins, the engineering team requests formal client alignment on the following specific operational questions:

### Question 1: Faculty-Student Assignment Model
* *Context:* In large engineering colleges, students take courses from multiple professors across semesters, while also having a designated Class Advisor or Mentor.
* *Question:* Should a faculty member's dashboard display **(A)** Only students in their assigned advisory batch/division (e.g. TE Comp Div B), or **(B)** All students currently enrolled in their specific subject course (e.g. all 180 students taking Operating Systems across Div A, B, and C)?
* *Architectural Recommendation:* Implement a dual-scope model where faculty can toggle between "My Mentorship Batch" (for 4-year longitudinal advising) and "Subject Cohort" (for semester-specific diagnostic quizzes and grade submissions).

### Question 2: Account Lifecycle & Public Self-Registration
* *Context:* College student information is generally managed through official university admissions rosters.
* *Question:* Should public self-registration be enabled on the website, or should student and faculty accounts be created **strictly by Administrators and authorized Faculty** via roster import?
* *Architectural Recommendation:* Keep user creation restricted to Admin/Faculty management by default to prevent unauthorized accounts, while providing a strictly hardened public registration endpoint assigning only `ROLE_STUDENT` if requested.

### Question 3: Official Grade Revision Window
* *Context:* Faculty members enter official grades, but universities have strict re-evaluation policies.
* *Question:* After faculty submit official grades, what is the lock policy? Is there a 14-day editing grace window before administrative lock, or must every post-submission modification require Admin approval?
* *Architectural Recommendation:* Implement a 14-day draft window before automated lock. Any subsequent change generates an audit record and requires Administrative co-signing.

### Question 4: External LMS / ERP Integration Scope
* *Context:* The project source of truth identifies integration with university LMS (Moodle, Google Classroom) and ERP systems as a future enhancement.
* *Question:* Should Phase 1–7 focus on standalone PostgreSQL data persistence, or is live bi-directional sync with Moodle/ERP required for the initial production deployment?
* *Architectural Recommendation:* Build standalone PostgreSQL persistence with CSV import/export capabilities first; expose standard REST endpoints that ERP adapters can interface with in future phases.

---

## 2. Business & Academic Assumptions

1. **Four-Year Engineering Taxonomy:** The curriculum adheres to the standard 4-year engineering framework: First Year (FE), Second Year (SE), Third Year (TE), Final Year (BE), spanning 8 academic semesters.
2. **Advisory Scoring Decoupling:** Institutional leadership agrees that system performance points are advisory and will not be calculated into official University Grade Point Averages (CGPA) without separate regulatory accreditation.
3. **Question Bank Curation:** Faculty and departments will provide high-quality diagnostic question banks mapped to syllabus units; the quality of knowledge tracing depends on curriculum-aligned question inputs.
4. **Student Participation:** Students are expected to complete daily micro-tasks (10–15 minutes) as part of their academic coursework to ensure meaningful longitudinal tracking data.

---

## 3. Engineering & Technical Assumptions

1. **Hosting Environment:** Target deployment is Linux/Docker on institutional servers or managed cloud infrastructure (AWS/GCP/Azure) with outbound HTTPS access to Google Gemini APIs.
2. **Database Engine:** PostgreSQL 16 is selected for its robust JSONB support, relational integrity, and high-performance B-tree indexing across multi-year foreign keys.
3. **Backend Stack:** Java 21 LTS with Spring Boot 3.x and Gradle; virtual threads enabled to handle concurrent student diagnostic traffic efficiently.
4. **Frontend Architecture:** Single Page Application (SPA) built using React 18, TypeScript, and Vite, packaged behind Nginx for production delivery.
5. **LLM Model Tier:** Google Gemini 1.5 Flash / 2.0 Flash is selected for its rapid inference latency (<1.5s) and cost-effective JSON schema output compliance.

---

## 4. Architectural Risk Matrix & Mitigation Strategies

| Risk Description | Severity | Likelihood | Impact Area | Proactive Mitigation Strategy |
| :--- | :---: | :---: | :--- | :--- |
| **R-01: AI Latency & API Quota Exhaustion**<br/>External Gemini API experiences network latency, rate limiting (HTTP 429), or temporary outages during peak exam periods. | High | Medium | Micro-task generation & diagnostics | **Deterministic Fallback Engine:** Implement a backend circuit breaker. If Gemini fails or times out (>5s), serve pre-approved, syllabus-mapped micro-tasks stored directly in PostgreSQL. |
| **R-02: Accidental Academic History Loss**<br/>Administrative user accidentally deletes a student, wiping 4 years of longitudinal diagnostics and audit history. | Critical | Low | Data integrity & compliance | **Soft Deactivation Protocol:** Hard SQL `DELETE` queries are strictly prohibited on user and academic entities. Accounts are soft-deactivated (`is_active = false`), preserving all records indefinitely. |
| **R-03: Student PII Leakage to External AI**<br/>Personally identifiable information (names, emails, roll numbers) transmitted to third-party LLM providers. | High | Low | Privacy compliance (FERPA / DPDP) | **PII Sanitization Layer:** Backend sanitization strips all student identifiers before dispatching prompts; only anonymized curriculum codes and numerical mastery scores are transmitted. |
| **R-04: Broken Object Level Authorization (BOLA)**<br/>Student manipulates REST API path variables (`/students/{id}/progress`) to inspect peer grades and diagnostic gaps. | Critical | Medium | Security & confidential records | **Defense-in-Depth Spring Security:** Enforce server-side checks comparing authenticated JWT claims directly with path variables (`#studentId == principal.studentId`). |
| **R-05: Faculty Grading Authority Pushback**<br/>Faculty resist adoption fearing that AI performance points or system metrics undermine their professional grading authority. | High | High | User adoption & change management | **Explicit UI & Policy Separation:** Advisory points are visually separated from official course grades in all views; official grade sheets remain 100% under faculty sovereignty. |
| **R-06: Longitudinal Data Staleness**<br/>Students fail to complete daily tasks between semesters, resulting in sparse data for final-year career guidance. | Medium | Medium | Career recommendation fidelity | **Gamification & Progress Milestones:** Integrate micro-badges, semester completion progress bars, and advisor check-in notifications to encourage consistent engagement. |
