# No Student Left Behind

### A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System

[![React](https://img.shields.io/badge/Frontend-React%2018%20%7C%20TypeScript%20%7C%20Vite-61DAFB?logo=react&logoColor=black)](#frontend-stack)
[![Tailwind CSS](https://img.shields.io/badge/Styling-Tailwind%20CSS%20(Option%20B)-38B2AC?logo=tailwindcss&logoColor=white)](#design-system)
[![Java 21](https://img.shields.io/badge/Backend-Java%2021%20%7C%20Spring%20Boot%203.x-007396?logo=openjdk&logoColor=white)](#backend-stack)
[![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL%2016%20%7C%20Flyway-336791?logo=postgresql&logoColor=white)](#database--infrastructure)
[![Google Gemini](https://img.shields.io/badge/AI%20Engine-Google%20Gemini%20API-4285F4?logo=google&logoColor=white)](#ai-integration--safety)

---

## 1. Project Overview & The Central Problem

An engineering degree spans four years (First Year / **FE**, Second Year / **SE**, Third Year / **TE**, and Final Year / **BE**), but institutional academic memory often lasts only a single semester.

### The Central Problem: "Academic Amnesia"
- In traditional collegiate workflows, a student's weak topics are known to one professor for one semester. When that term concludes, that knowledge is discarded.
- **Illustrative Example:** A student struggles with basic pointer mechanics in Second Year (SE) and memory allocation in Third Year (TE). Both are symptoms of a foundational low-level programming deficit. Without a continuous longitudinal record connecting performance across years, the persistent gap remains invisible and the student continues to receive generic advice until final-year backlog occurs.

### The Solution: Continuous Longitudinal Academic Memory
**No Student Left Behind** provides an institutional memory that persists across all four years, repeating a continuous six-step learning-improvement loop every semester:

```
[ Step 1: Diagnose ]  ──> Pinpoint exact weak topics via subject diagnostic quizzes
         │
[ Step 2: Assign ]    ──> AI-generated daily micro-tasks & curated learning opportunities
         │
[ Step 3: Track ]     ──> Record task completion & verified study hours
         │
[ Step 4: Re-assess ] ──> Retest weak topics to calculate delta improvement & growth
         │
[ Step 5: Points ]    ──> Award transparent advisory performance points (Non-grade)
         │
[ Step 6: Recommend ] ──> Synthesize 4-year longitudinal trends for BE career guidance
```

> **Non-Negotiable Academic Principle:** Performance points are **strictly advisory indicators**. The system **never overrides or replaces official grades** entered by faculty members.

---

## 2. The Three User Roles & Portals

The application implements three primary roles with role-based access control (RBAC):

### A. Student Portal (`ROLE_STUDENT`)
* **Longitudinal Memory:** Access personal 4-year academic records across FE, SE, TE, and BE without resets.
* **Academic Metric Cards:** Enrolled subjects, topics mastered (with green progress bar), pending daily tasks, and overall progress.
* **Academic Skill Profile:** Interactive Recharts radar chart comparing student competencies against departmental cohort standards (DSA, DBMS, OS, Networks, Mathematics, Problem Solving).
* **Diagnosed Improvement Areas:** Ranked weak topics with diagnostic percentage bars and a **"Detailed Root Cause Analysis"** modal.
* **Daily Micro-Tasks:** Interactive task checklist where toggling task completion updates mastery metrics dynamically in real time.
* **Curated Opportunities:** Partner bootcamps and certifications (NPTEL, Microsoft, Google, Coursera) matched to diagnosed gaps.
* **Career Guidance:** Final-Year (BE) guidance synthesizing 4-year strengths and persistent gaps.

### B. Faculty Portal (`ROLE_FACULTY`)
* **Cohort Governance:** Authorized view of student mentees scoped to assigned department and divisions (e.g., `TE Comp - Div B`).
* **Cohort Metrics:** Total mentees (64), class attendance average (84.2%), and diagnostic test completion rates (91%).
* **At-Risk Early Warning Center:** Automated alerts highlighting students with attendance <75%, failing diagnostic trends, or recurring multi-year gaps (e.g., Rohan Deshmukh's persistent pointer deficit).
* **Class-Wide Weak Topic Clusters:** Aggregated topic failure rates (DBMS Normalization: 58%, OS Memory Paging: 49%) informing lecture revision.
* **Authorized Student Directory:** Searchable roster with attendance percentages, standing badges, and an **"Add Student to Cohort"** modal.
* **Longitudinal Trajectory Drawer:** Deep-dive inspection drawer illustrating a student's full 4-year diagnostic trajectory.

### C. Admin Portal (`ROLE_ADMIN`)
* **Institutional Console:** System-wide metrics for 1,420 students and 78 faculty across 6 engineering departments.
* **Master User Lifecycle Registry:** Tabbed directory filtering across *All Accounts*, *Students*, *Faculty*, and *Archived / Inactive*.
* **User Management Actions:** **[+ Add Faculty Member]** and **[+ Enroll Student]** modals with strict role validation.
* **Safe Soft-Deactivation Protocol:** Destructive account deletion is replaced with soft deactivation (`is_active = false`), mandating an administrative Reason Code to preserve 4-year transcripts permanently.
* **System Security Audit Trail:** Live compliance log tracking account creation, deactivation, and grading events.

---

## 3. Option B Design System (`#A51E17` Subtle Red)

The visual interface is built upon the **Option B — Subtle Red Accent** aesthetic:

| Design Token | Hex Code | Purpose |
| :--- | :--- | :--- |
| **Subtle Red Accent** | `#A51E17` | Primary brand highlight, active sidebar marker, critical alert badges |
| **Red Hover** | `#8B1812` | Interactive hover state for primary action buttons |
| **Red Light Wash** | `#FDF2F2` | Subtle container background for alerts and active pills |
| **Academic Canvas** | `#F7F7F4` | Warm off-white page background providing optimal readability |
| **Card Surface** | `#FFFFFF` | Elevated card and modal backgrounds with subtle `0 1px 3px` shadow |
| **Neutral Border** | `#E2E2DE` | Clean 1px structural container divider lines |
| **Heading Typography** | `#1E1F20` | Dark charcoal for H1/H2 and metric counters (`Outfit` font family) |
| **Body Typography** | `#454746` | Readable neutral charcoal for labels and table cells (`Inter` font family) |
| **Academic Green** | `#88BD2F` | Positive mastery indicator and progress bar fill |
| **Academic Green Dark**| `#285B36` | Verified credentials and high-attendance contrast text |

---

## 4. System Architecture

The application implements a decoupled 5-layer enterprise architecture:

```
+---------------------------------------------------------------------------------------+
|  Layer 1: Users & Personas      │ Student | Faculty Advisor | System Administrator   |
+---------------------------------+-----------------------------------------------------+
|  Layer 2: Web Frontend          │ React 18 · TypeScript · Vite · Tailwind CSS · Recharts|
+---------------------------------+-----------------------------------------------------+
|  Layer 3: Backend Core Services │ Java 21 · Spring Boot 3.x · Spring Security · JPA   |
+---------------------------------+-----------------------------------------------------+
|  Layer 4: AI Services           │ Google Gemini API · PII Sanitizer · Fail-Safe Engine |
+---------------------------------+-----------------------------------------------------+
|  Layer 5: Database Persistence  │ PostgreSQL 16 · Flyway Migrations · Soft Deactivation|
+---------------------------------------------------------------------------------------+
```

### AI Safety & Privacy Guardrails:
1. **Backend Secret Management:** Google Gemini API keys are hosted strictly on the backend and are never sent to client bundles.
2. **PII Sanitization:** All student names, emails, and roll numbers are stripped before dispatching prompts to LLMs; prompts contain only curriculum codes and numeric mastery scores.
3. **Deterministic Fallbacks:** If the Gemini API experiences network timeouts or rate limits, the system serves curriculum-approved templates from PostgreSQL.

---

## 5. Complete Architectural Documentation Index

All technical planning specifications are organized in the [`/docs`](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs) directory:

1. [PROJECT_PLAN.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/PROJECT_PLAN.md) — 12-week development roadmap, sprint schedule, and governance gates.
2. [REQUIREMENTS.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/REQUIREMENTS.md) — Functional/non-functional requirements and the 6-step diagnostic loop.
3. [ROLE_PERMISSION_MATRIX.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/ROLE_PERMISSION_MATRIX.md) — Granular RBAC permissions, sequence workflows, and security guardrails.
4. [DASHBOARD_SPECIFICATION.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/DASHBOARD_SPECIFICATION.md) — Detailed layout and widget specification for all 3 dashboards.
5. [UI_DESIGN_SYSTEM.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/UI_DESIGN_SYSTEM.md) — Option B Subtle Red tokens, typography scale, and WCAG AA contrast audit.
6. [SYSTEM_ARCHITECTURE.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/SYSTEM_ARCHITECTURE.md) — 5-layer architecture, data flow sequences, and Docker setup.
7. [DATABASE_DESIGN.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/DATABASE_DESIGN.md) — PostgreSQL 16 ER diagram, table schemas, and Flyway migration sequence.
8. [API_CONTRACTS.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/API_CONTRACTS.md) — REST endpoint inventory with RFC 7807 problem details payloads.
9. [TESTING_STRATEGY.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/TESTING_STRATEGY.md) — Test pyramid, RBAC verification, AI fail-safe tests, and tooling.
10. [RISKS_AND_ASSUMPTIONS.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/RISKS_AND_ASSUMPTIONS.md) — Risk matrix, proactive mitigations, and client alignment decisions.
11. [MILESTONE_ACCEPTANCE_CRITERIA.md](file:///c:/Users/hp/Documents/Projects/SampleDashboard/no-student-left-behind/docs/MILESTONE_ACCEPTANCE_CRITERIA.md) — Objective gate criteria for all project milestones.

---

## 6. Getting Started & Local Development

### Prerequisites
- **Node.js:** v18.0.0 or higher
- **npm:** v9.0.0 or higher
- **Java:** OpenJDK 21 LTS *(for backend phase)*
- **PostgreSQL:** Version 16 *(for backend phase)*

### Running the Frontend
1. Navigate into the frontend directory:
   ```bash
   cd frontend
   ```
2. Install dependencies:
   ```bash
   npm install
   ```
3. Start the development server:
   ```bash
   npm run dev
   ```
4. Open **`http://localhost:5173/`** in your browser.

### Verifying the Production Build
```bash
npm run build
```

---

## 7. Demo Accounts & Navigation Guide

When you navigate to `http://localhost:5173/`, you will **land directly on the Authentication Portal (Login Page)**.

You can use the **1-Click Instant Demo Access** buttons to immediately test any role:

| Role | Demo Persona | Context / Division | 1-Click Action |
| :--- | :--- | :--- | :--- |
| **Student** | **Ananya Sharma** | `TE (2025 - 26)` · Computer Engineering | Click **"Student View"** on Login Page |
| **Faculty** | **Prof. Rajiv Mehta** | Class Advisor · `TE Comp - Div B` | Click **"Faculty View"** on Login Page |
| **Admin** | **Dr. Sunita Rao** | Super Admin · Office of Academic Affairs | Click **"Admin View"** on Login Page |

### In-Dashboard Navigation Controls:
- **Role Switcher Dropdown:** Click the **`Role: [ROLE]`** pill in the top Navbar to switch between Student, Faculty, and Admin dashboards without logging out.
- **Sign Out Action:** Click the user profile avatar pill in the top right and select **"Sign Out to Login Page"** to return to the login screen.

---

## 8. Academic References

The conceptual framing of this platform integrates five foundational educational data-mining and learning-analytics studies:

1. **Explainable Few-Shot Knowledge Tracing** — Li, H., Yu, J., Ouyang, Y., et al. (2025). *Discover Education*, 2, article 34.
2. **Predictive Analytics for Student Success** — Cao, W., & Mai, N. T. (2025). *Educational Research and Human Development*, 2(2), 36–48.
3. **Bringing Generative AI to Adaptive Learning in Education** — Wen, Y., et al. (2024). *arXiv:2402.14601*.
4. **A Machine Learning-Based Career Recommendation** — Nayak, V., & Vora, N. (2024). *Journal of Trends in Computer Science and Smart Technology*, 6(4).
5. **AI-Driven Career Guidance System** — Bahalkar, A., et al. (2024). *Vol. 13, Issue 3*.

---

## 9. Project Team

* **Nitisha Mandar Naigaonkar**
* **Kushal Madhukar Mohane**
* **Srushti Vinayak Mogal**
* **Madhuri Bhagwan Shinde**

*Domain: Artificial Intelligence in Education (Learning Analytics & NLP)*  
*Institution: Jawahar Institute of Technology (JIT)*
