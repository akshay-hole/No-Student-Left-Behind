# System Requirements Specification (SRS)

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**Source Baseline:** `AI_Academic_Progress_Tracker.pdf` / `No_Student_Left_Behind_Source_of_Truth.md`  

---

## 1. Problem Definition & System Objectives

Traditional higher education institutions suffer from **"Academic Amnesia"**:
- Student academic history is compartmentalized by semester.
- Subject teachers only observe performance during the active term.
- Micro-level conceptual weaknesses (e.g., pointer mechanics in Second Year) vanish from institutional view once grades are submitted, only to resurface as major failures in advanced subjects (e.g., memory management and OS kernel programming in Third Year).
- University LMS systems store aggregate scores without diagnostic granularities; practice platforms (e.g., LeetCode) operate disconnected from college syllabi; career counseling relies on subjective surveys rather than longitudinal evidence.

### Core System Objective
To maintain a **continuous, four-year longitudinal academic memory** from First Year (FE) through Final Year (BE), systematically executing a **closed 6-step improvement loop** that identifies specific topic weaknesses, assigns targeted micro-tasks, tracks completion, re-evaluates mastery, awards transparent advisory performance points, and delivers evidence-based career recommendations.

---

## 2. The Continuous Six-Step Academic Improvement Loop

```mermaid
flowchart TD
    subgraph SixStepLoop ["The Continuous Longitudinal Improvement Cycle (Per Semester)"]
        S1["Step 1: DIAGNOSE<br/>Granular Subject-Wise Diagnostic Quizzes<br/>(Pinpoint Topic-Level Weaknesses)"]
        S2["Step 2: ASSIGN<br/>AI-Generated Micro-Tasks & Curated Learning<br/>(Targeted Drills, Readings, Webinars)"]
        S3["Step 3: TRACK<br/>Progress & Task Completion Monitoring<br/>(Self-Study & Practice Verification)"]
        S4["Step 4: RE-ASSESS<br/>Targeted Reassessment Tests<br/>(Evaluate Delta Mastery & Growth)"]
        S5["Step 5: POINTS UPDATE<br/>Advisory Performance Points Calculation<br/>(Encourage Improvement; Strictly Non-Grade)"]
        S6["Step 6: RECOMMEND<br/>Longitudinal Career & Skill-Gap Guidance<br/>(4-Year Trend Synthesis in Final Year / BE)"]
        
        S1 --> S2
        S2 --> S3
        S3 --> S4
        S4 --> S5
        S5 --> S6
        S6 -.->|"Continuous Across Semesters (FE → SE → TE → BE)"| S1
    end

    classDef step fill:#FFFFFF,stroke:#A51E17,stroke-width:2px,color:#1E1F20;
    classDef loop fill:#F7F7F4,stroke:#E2E2DE,stroke-width:1px,color:#454746;
    class S1,S2,S3,S4,S5,S6 step;
    class SixStepLoop loop;
```

### Non-Negotiable Academic Principle: Advisory Performance Points
1. **Advisory Separation:** Performance points earned via micro-task completion and reassessment gains are **strictly advisory indicators**.
2. **Faculty Sovereignty:** The system **must never override, alter, or replace official course grades or University marks** entered by faculty members.
3. **No Institutional Policy Overhaul:** The platform complements existing grading structures without requiring changes to academic bylaws or regulatory grading policies.

---

## 3. Functional Requirements by Role

### 3.1 Student Role Requirements
* **FR-STU-01 (Authentication & Profile):** Students shall log in securely via roll number / institutional email and view their personal academic profile, current semester, and branch.
* **FR-STU-02 (Longitudinal Academic History):** Students shall navigate academic history across all four years (FE, SE, TE, BE) without records resetting at semester ends.
* **FR-STU-03 (Performance Metrics):** Students shall view official subject-wise marks, CGPA trends, and attendance percentages alongside advisory metrics.
* **FR-STU-04 (Diagnostic Quizzes):** Students shall take syllabus-aligned diagnostic quizzes designed to identify specific topic-level knowledge deficiencies rather than generating punitive grades.
* **FR-STU-05 (Weak Topic Insights):** Students shall view a transparent breakdown of identified weak topics, including percentage mastery and diagnostic root causes.
* **FR-STU-06 (Daily Micro-Tasks):** Students shall receive personalized micro-tasks (e.g., 10-minute coding drills, reading assignments, conceptual problem sets) matched to weak topics.
* **FR-STU-07 (Task Tracking):** Students shall track, toggle, and record the completion status of assigned micro-tasks.
* **FR-STU-08 (Targeted Reassessment):** Students shall attempt reassessment quizzes focused exclusively on previously failed topics to demonstrate remediation.
* **FR-STU-09 (Advisory Performance Points):** Students shall earn and review advisory performance points calculated transparently from completed tasks and reassessment growth.
* **FR-STU-10 (Curated Learning Opportunities):** Students shall discover vetted bootcamps, technical webinars, certification pathways, and NPTEL/Coursera courses mapped directly to their diagnosed skill deficiencies.
* **FR-STU-11 (Career Guidance & Skill Gap):** Final-year (BE) students shall receive data-driven career recommendations and skill-gap analyses based on 4-year cumulative strengths, persistent weaknesses, and domain aptitudes.

### 3.2 Faculty Role Requirements
* **FR-FAC-01 (Faculty Authentication & Scope):** Faculty members shall securely log in and access only authorized student cohorts, departments, or assigned course sections.
* **FR-FAC-02 (Student Registration):** Authorized faculty members shall register new students into their designated classes and courses.
* **FR-FAC-03 (Cohort Search & Filter):** Faculty shall search and filter student records by academic year (FE, SE, TE, BE), semester, section, and academic standing.
* **FR-FAC-04 (Early Warning / At-Risk Detection):** Faculty shall receive real-time automated alerts highlighting at-risk students demonstrating low attendance (<75%), failing diagnostic trends, or multiple unresolved weak topics prior to mid-term and semester examinations.
* **FR-FAC-05 (Class-Wide Weak Topic Aggregation):** Faculty shall view aggregated topic failure rates across the class to identify syllabus units requiring lecture revision or remedial workshops.
* **FR-FAC-06 (Student Longitudinal Deep-Dive):** Faculty shall inspect an individual student's four-year progression, reviewing historical gaps (e.g., correlating past programming weaknesses with current systems engineering struggles).
* **FR-FAC-07 (Micro-Task & Intervention Oversight):** Faculty shall monitor micro-task completion rates and recommend academic interventions or peer mentoring.
* **FR-FAC-08 (Grading Authority Preservation):** Faculty retain exclusive authority to enter and publish official course grades, which remain decoupled from the system's advisory points.

### 3.3 Admin Role Requirements
* **FR-ADM-01 (Administrative Dashboard):** Administrators shall view institution-wide metrics: total students enrolled, active faculty accounts, system-wide diagnostic completion rates, and platform usage telemetry.
* **FR-ADM-02 (Faculty Account Management):** Admins shall register, update, and manage faculty member accounts, assigning department scopes and privileges.
* **FR-ADM-03 (Student Account Management):** Admins shall register, bulk-import, update, and audit student accounts across all engineering branches.
* **FR-ADM-04 (Account Status & Safe Deactivation):** Admins shall manage account activation status. To safeguard academic integrity and longitudinal auditability, account removal shall execute **soft deactivation** (`is_active = false`), preserving four-year academic transcripts from hard deletion.
* **FR-ADM-05 (Academic Structure & Syllabus Management):** Admins shall configure academic years, semesters, courses/subjects, and syllabus topic taxonomies.
* **FR-ADM-06 (Diagnostic Question Bank Management):** Admins and authorized faculty shall manage question banks for diagnostic and reassessment assessments.
* **FR-ADM-07 (Audit & Compliance Logging):** The system shall log all administrative actions, role modifications, and account status transitions.

---

## 4. Non-Functional Requirements (NFRs)

### 4.1 Security & Access Control
* **NFR-SEC-01 (Role-Based Access Control):** Permissions shall be strictly enforced on the Spring Boot backend via Spring Security and method-level `@PreAuthorize` guards; frontend UI hiding is never considered a security control.
* **NFR-SEC-02 (Authentication Mechanism):** Stateless JSON Web Tokens (JWT) using HMAC-SHA256 with 15-minute access token lifespan and secure refresh token exchange.
* **NFR-SEC-03 (Credential Hashing):** All passwords shall be hashed using BCrypt with a minimum work factor of 12.
* **NFR-SEC-04 (Data Isolation & BOLA Defense):** Students shall be strictly prevented from viewing or modifying records belonging to any other student (prevention of Broken Object Level Authorization).
* **NFR-SEC-05 (Public Registration Protection):** Public self-registration endpoints shall strictly assign `ROLE_STUDENT`; administrative or faculty roles can never be self-assigned.

### 4.2 AI Safety, Ethics & Privacy
* **NFR-AI-01 (API Key Isolation):** External AI / LLM API keys shall reside exclusively in backend environment variables and shall never be exposed to frontend code or client networks.
* **NFR-AI-02 (PII Sanitization):** Student Personally Identifiable Information (name, email, phone, college registration number) shall be stripped prior to transmitting prompt payloads to any external AI API; prompts shall reference only anonymized academic vectors.
* **NFR-AI-03 (Output Schema Enforcement):** All AI outputs shall be constrained and validated against strict backend JSON schemas before being persisted or displayed.
* **NFR-AI-04 (Deterministic Fail-Safe):** If the external AI API experiences network errors, rate limits, or schema validation failures, the system shall seamlessly fall back to deterministic, syllabus-based rules.
* **NFR-AI-05 (Advisory Labeling):** Every AI-generated prediction or career suggestion must be explicitly badged in the UI as "AI Advisory Guidance — Subject to Academic Advisor Discretion".

### 4.3 Performance & Scalability
* **NFR-PERF-01 (Dashboard Latency):** Role dashboard homepages shall load within 800ms under standard network conditions.
* **NFR-PERF-02 (Concurrent Users):** The backend shall support a minimum of 500 concurrent active users per departmental node with database connection pooling (HikariCP).
* **NFR-PERF-03 (Database Indexing):** All multi-year foreign keys (`student_id`, `academic_year_id`, `subject_id`) shall have B-Tree indexes in PostgreSQL.

### 4.4 Data Integrity & Auditability
* **NFR-INT-01 (Audit Trail):** Status changes, user creations, and deactivations shall record timestamp and modifying user ID.
* **NFR-INT-02 (Soft Deletion Protocol):** No student academic records or historical points records may be purged via SQL `DELETE` queries during standard operations.
