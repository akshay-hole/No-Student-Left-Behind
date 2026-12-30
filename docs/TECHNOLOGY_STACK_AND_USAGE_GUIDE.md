# Technology Stack & Usage Guide (Client & Technical Overview)

## Project: No Student Left Behind
**Purpose of This Document:** Explain every technology used in **No Student Left Behind** in clear, everyday language so non-technical stakeholders (college management, Deans, HODs, and clients) can easily understand *what* each tool does, *why* it matters, and *exactly where* it powers the application.

---

## Quick At-a-Glance Summary

| Layer | Technology | Plain-English Role |
| :--- | :--- | :--- |
| **User Interface (Web App)** | **React 19** + **TypeScript** | Builds the interactive screens for Students, Faculty, Dept Admins, and Super Admins |
| **Design & Charts** | **Tailwind CSS** + **Recharts** + **Lucide Icons** | Makes the portal clean, mobile-friendly, and draws academic progress graphs |
| **Speed & App Bundler** | **Vite 8** | Loads pages near-instantly during development and packages the app for fast browser loading |
| **Server Communication** | **Axios** | Safely carries requests and login passes between the browser and the backend server |
| **Backend Brain** | **Java 21** + **Spring Boot 3.3.4** | Processes all business rules (marks calculation, `< 70%` remediation, audit logging) |
| **Security & Login** | **Spring Security 6** + **JWT** + **BCrypt** | Protects every page so users only see what their role and department allow |
| **Database Bridge** | **Spring Data JPA / Hibernate** | Translates Java objects into PostgreSQL database tables automatically |
| **Database** | **PostgreSQL (Neon)** + **HikariCP** (+ **H2** for tests) | Permanently stores 4 years of marks, syllabus, schemes, and audit logs |
| **AI Engine** | **Google Gemini** + **Groq** (with Fallback) | Generates 5-minute study guides, remedial quizzes, and BE career roadmaps |

---

## 1. Frontend Technologies (What You See in the Browser)

### 1.1 React 19 (`19.2.8`)
- **What it is (Plain English):** Think of React like building with **reusable LEGO blocks**. Instead of rewriting an entire webpage from scratch for every screen, developers build smart blocks (a marks table, a student card, a modal popup) and assemble them into full dashboards.
- **Why it is useful:** Pages update smoothly without full browser reloads. When a student checks off a task or a faculty member submits marks, only that section updates immediately—making the app feel fast and modern.
- **Where we used it in our project:**
  - Powers all 4 role dashboards:
    - **Student Portal** (`DashboardPage.tsx`, `StudentExamAssessmentsView.tsx`, `AcademicHistoryView.tsx`, `CareerGuidanceView.tsx`)
    - **Faculty Portal** (`FacultyDashboardPage.tsx`, `FacultyGradesView.tsx`, `FacultyExamTrackerView.tsx`, `StudentDetailDrawer.tsx`)
    - **Admin & Dept Admin Console** (`AdminDashboardPage.tsx`, `CurriculumManagementView.tsx`, `AssessmentSchemeManagerView.tsx`)
  - Powers shared navigation (`Navbar.tsx`, `Sidebar.tsx`, `DashboardLayout.tsx`).

### 1.2 TypeScript (`~6.0.2`)
- **What it is (Plain English):** TypeScript is **JavaScript with a spell-checker and rulebook**. Before the app even runs, it checks that every piece of data (like a student's roll number, marks, or role) has the exact expected shape.
- **Why it is useful:** Prevents silly but costly bugs (like trying to do math on empty marks or misspelling a field name) before the code ever reaches users.
- **Where we used it in our project:**
  - Every `.ts` and `.tsx` file across `frontend/src/`.
  - Shared data contracts like `AdminUserRecord` (`mockAdminData.ts`), `domainEnums.ts`, and `SubjectItem` (`CurriculumManagementView.tsx`).

### 1.3 Vite (`8.3.0`)
- **What it is (Plain English):** Vite is the **engine and packaging workshop** for the frontend. During development, it runs the local web server (`http://localhost:5173`) and reflects code changes in milliseconds; for production, it compresses all code into fast, browser-ready files.
- **Why it is useful:** Saves engineering time during development and ensures the website loads quickly for students and faculty.
- **Where we used it in our project:**
  - `frontend/vite.config.ts`: Runs the frontend on port `5173` and forwards `/api/*` requests directly to the backend on port `8080` (with a 120-second timeout so AI synthesis never cuts off prematurely).

### 1.4 Tailwind CSS (`3.4.17`)
- **What it is (Plain English):** A **standardized design toolkit** that lets developers style spacing, colors, cards, and mobile layouts directly using consistent building-block rules.
- **Why it is useful:** Keeps the entire college portal visually consistent—matching JIT's institutional palette (`#F7F7F4` academic background, `#A51E17` subtle red accents, `#285B36` green mastery indicators)—and ensures tables and sidebars work cleanly on laptops, tablets, and phones.
- **Where we used it in our project:**
  - `frontend/src/index.css` and every UI component (e.g., independent sidebar/content scrolling in `DashboardLayout.tsx` and `Sidebar.tsx`, status pills in `UserManagementTable.tsx`).

### 1.5 Recharts (`3.10.1`) & Lucide React (`1.55.0`)
- **What they are (Plain English):** **Recharts** draws interactive graphs and charts; **Lucide React** provides clean, uniform icons (graduation caps, shields, calendars, warning badges).
- **Why they are useful:** Charts turn rows of raw numbers into instant visual insight—helping students and faculty spot trends at a glance.
- **Where we used them in our project:**
  - **Recharts:** Skill profile radar chart (`AcademicSkillProfile.tsx`) and longitudinal SGPA/CGPA trend charts.
  - **Lucide React:** All navigation icons, status badges, and action buttons across Student, Faculty, and Admin screens.

### 1.6 Axios (`1.20.0`)
- **What it is (Plain English):** Axios is the **secure messenger** between the browser and the backend server.
- **Why it is useful:** Automatically attaches the user's login pass (JWT token) to every request and detects expired sessions (`401 Unauthorized`) so the user is cleanly prompted to sign in again rather than seeing broken pages.
- **Where we used it in our project:**
  - `frontend/src/services/apiClient.ts` and `frontend/src/services/api.ts` for every `/api/v1/*` call.

---

## 2. Backend Technologies (The Server Brain)

### 2.1 Java 21 (LTS) & Spring Boot (`3.3.4`)
- **What they are (Plain English):** **Java 21** is an industry-standard, highly reliable programming language used by banks and universities worldwide. **Spring Boot** is the framework that turns Java into a structured web server (`http://localhost:8080`) with ready-made support for web APIs, security, and databases.
- **Why they are useful:** Gives the institution enterprise-grade reliability, strong error handling, and clean separation between web routes, business rules, and database storage.
- **Where we used them in our project:**
  - `backend/src/main/java/.../controller/` (**14 REST Controllers** handling auth, admin, departments, subjects, assessment schemes, faculty marks, student transcripts, tasks, and AI).
  - `backend/src/main/java/.../service/impl/` (enforces core business rules like the `< 70%` subject remediation trigger, HOD tenure history, `BigDecimal` weighted marks, and persisted audit logs).

### 2.2 Spring Security 6, JWT (`jjwt 0.12.6`), & BCrypt
- **What they are (Plain English):**
  - **BCrypt** scrambles passwords into irreversible secret codes before saving them—so even database administrators cannot read anyone's password.
  - **JWT (JSON Web Token)** works like a **tamper-proof digital ID badge** issued after login. Every time a user clicks a button, the badge proves who they are and what role they hold.
  - **Spring Security 6** is the **security guard** at every door of the backend, checking the badge before allowing any action.
- **Why they are useful:** Prevents unauthorized access. A student can never view another student's transcript or enter marks; a Department Admin cannot modify another department's courses or Super Admin accounts.
- **Where we used them in our project:**
  - `SecurityConfig.java`: Enforces role access on `/api/v1/admin/**`, `/api/v1/faculty/**`, `/api/v1/students/**`, and `/api/v1/ai/**`.
  - `StudentSecurityService.java`: Prevents students from accessing another student's ID (`403 Forbidden`).
  - `DepartmentScopeServiceImpl.java`: Restricts `ROLE_DEPT_ADMIN` strictly to their assigned department(s).

### 2.3 Spring Data JPA & Hibernate (`ddl-auto=update`)
- **What it is (Plain English):** Instead of writing repetitive raw database code for every save/search operation, **JPA/Hibernate** acts as an **automatic translator** between Java code and PostgreSQL tables.
- **Why it is useful:** Speeds up development, protects against SQL injection attacks, and keeps database tables automatically in sync with application models (`ddl-auto: update`) without requiring separate migration scripts.
- **Where we used it in our project:**
  - **29 JPA Entities** (`User`, `StudentProfile`, `FacultyProfile`, `Department`, `HodAppointment`, `Subject`, `AssessmentScheme`, `ExamAssessmentScore`, `SystemAuditLog`, etc.) and **28 Repositories** in `backend/src/main/java/.../entity/` and `repository/`.

### 2.4 Gradle
- **What it is (Plain English):** Gradle is the **automated builder** for the backend—it downloads required Java libraries, compiles the code, runs tests, and packages the server.
- **Why it is useful:** Ensures any developer on any new Windows, Mac, or Linux machine can build and run the exact same backend with one command (`.\gradlew.bat bootRun`).
- **Where we used it in our project:**
  - `backend/build.gradle`, `gradlew`, and `gradlew.bat`.

---

## 3. Database Layer (Long-Term Institutional Memory)

### 3.1 PostgreSQL (Neon Cloud Serverless) & HikariCP
- **What it is (Plain English):** **PostgreSQL** is a rock-solid relational database (like a network of strictly organized, interconnected spreadsheets that never lose data). **HikariCP** is a fast connection manager that keeps database lanes open and ready so queries don't stall.
- **Why it is useful:** Guarantees **Zero Data Loss** across all 4 engineering years (`FE` to `BE`). Soft-deactivating a user or archiving a course keeps historical transcripts and audit trails permanently intact.
- **Where we used it in our project:**
  - Stores all users, roles, departments, HOD history, Sem 1–8 courses, assessment schemes, raw/weighted CIE marks, 10-question remedial assignments, advisory points ledger, and `audit_logs`.

### 3.2 H2 In-Memory Database (`2.2.224`)
- **What it is (Plain English):** A lightweight, temporary "practice" database that runs inside computer memory.
- **Why it is useful:** Allows developers and automated tests to verify logic quickly without touching or risking live college records.
- **Where we used it in our project:**
  - Bundled in `backend/build.gradle` for local test execution and offline verification.

---

## 4. AI & Resilience Layer

### 4.1 Google Gemini (`gemini-flash-lite-latest`) & Groq (`llama-3.3-70b-versatile`)
- **What it is (Plain English):** **Generative AI (Large Language Models)** that act like an on-demand academic tutor and career counselor.
- **Why it is useful:**
  - Explains difficult concepts in a **5-minute study guide** tailored to a student's weak subject.
  - Generates conceptual multiple-choice questions for remedial drills.
  - Analyzes 4 years of verified marks to suggest realistic **Final-Year (BE) electives and career paths**.
- **Where we used it in our project:**
  - `AiController.java` & `AiServiceImpl.java`:
    - `GET /api/v1/ai/study-guide` → used in `RemedialQuizModal.tsx`.
    - `GET /api/v1/ai/career-guidance` → used in `CareerGuidanceView.tsx`.
    - `GET /api/v1/ai/quiz` & `AiService.generateRemedialAssignment(...)` → used by `AssessmentServiceImpl.java` to build 10-question remedial assignments.
    - `GET /api/v1/ai/diagnose` → root-cause classification API.

### 4.2 Smart Guardrails (`CompletableFuture` Deduplication & Deterministic Fallbacks)
- **What it is (Plain English):** Built-in safety nets so the AI never wastes money, slows down the page, or crashes the app if an external AI server is busy.
- **Why it is useful:**
  - **No duplicate AI calls:** If a page loads twice quickly, `CompletableFuture` reuses the single in-progress AI answer instead of calling Gemini twice.
  - **100% Uptime Fallback:** If Gemini is offline or rate-limited, the backend automatically switches to **Groq** or built-in curriculum rules so students never see a broken screen.
  - **No Grade Hallucination:** Subject skill gaps (`< 70%`) are calculated strictly by backend math from real database marks—the AI cannot invent fake grades.
