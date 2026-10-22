# Quality Assurance & Testing Strategy

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**Test Automation Objective:** Zero Critical Defects & Verified Role Isolation  

---

## 1. Testing Pyramid & Verification Levels

```
                   / \
                  /   \      E2E & Responsive Tests (Playwright / Cypress)
                 / E2E \     - 3-Role Dashboard Flows, Responsive Layouts
                /-------\
               /         \    Integration & Security Tests (MockMvc, Testcontainers)
              /   INTG    \   - RBAC Guards, JWT Validation, Flyway DB Migrations
             /-------------\
            /               \  Unit Tests (JUnit 5, Mockito, Vitest)
           /      UNIT       \ - Domain Logic, Points Engine, PII Sanitizer
          /-------------------\
```

---

## 2. Core Test Scenarios & Security Matrices

### 2.1 Role-Based Access Control (RBAC) & BOLA Security Tests
* **TC-SEC-01 (Student Administrative Boundary):**
  - *Action:* Student calls `POST /api/v1/admin/users/faculty` with valid student JWT.
  - *Expected Outcome:* Backend immediately responds with `403 Forbidden`. No record created in DB.
* **TC-SEC-02 (Horizontal Privilege Escalation / BOLA):**
  - *Action:* Student `A` (ID: 1042) attempts to fetch `GET /api/v1/students/1018/longitudinal-history` belonging to Student `B`.
  - *Expected Outcome:* Backend compares authenticated principal against path variable; responds with `403 Forbidden` and logs a security audit violation.
* **TC-SEC-03 (Faculty Delegation Limits):**
  - *Action:* Faculty attempts to call `PATCH /api/v1/admin/users/1042/status` to deactivate a student account.
  - *Expected Outcome:* `403 Forbidden`. Only `ROLE_ADMIN` possesses account deactivation authority.
* **TC-SEC-04 (Public Registration Role Hardening):**
  - *Action:* Malicious actor submits `POST /api/v1/auth/register-student` with payload containing `"role": "ROLE_ADMIN"`.
  - *Expected Outcome:* DTO validation rejects or drops the role property; created account is strictly forced to `ROLE_STUDENT`.

### 2.2 Academic Safety & Grading Sovereignty Tests
* **TC-ACAD-01 (Advisory Points Segregation):**
  - *Action:* Student completes 10 micro-tasks and 2 reassessments, accumulating 200 advisory performance points.
  - *Expected Outcome:* `advisory_points_ledger` records 200 points. `subject_enrollments` and `academic_records` official grades (`marks_total`, `official_grade`, `sgpa`) remain strictly unchanged and unmodified.
* **TC-ACAD-02 (Faculty Grading Immutability):**
  - *Action:* Non-authorized faculty attempts to submit grades for a course outside their assigned department.
  - *Expected Outcome:* `403 Forbidden`. Only verified course instructors can publish grades.

### 2.3 Account Deactivation & Longitudinal Preservation Tests
* **TC-DEACT-01 (Soft-Delete Authentication Guard):**
  - *Action:* Admin deactivates Student `1042` with reason "Academic Transfer". User attempts login via `POST /api/v1/auth/login`.
  - *Expected Outcome:* Authentication fails with `401 Unauthorized` / `DisabledException`.
* **TC-DEACT-02 (Longitudinal History Preservation):**
  - *Action:* Inspect database tables for deactivated Student `1042`.
  - *Expected Outcome:* All records in `academic_records`, `student_weak_topics`, and `advisory_points_ledger` remain fully intact; zero foreign key cascades or data deletions occur.

### 2.4 AI Resilience, PII Sanitization & Deterministic Fallback Tests
* **TC-AI-01 (PII Leakage Prevention):**
  - *Action:* Trigger diagnostic AI micro-task generation. Capture outbound HTTP payload sent by backend AI client service.
  - *Expected Outcome:* Payload contains zero student names, email addresses, phone numbers, or institutional roll numbers. Only anonymized course code and topic mastery percentages are present.
* **TC-AI-02 (External AI Outage Fallback):**
  - *Action:* Simulate external AI / LLM API returning HTTP 500 or timing out after 5 seconds.
  - *Expected Outcome:* Backend circuit breaker trips; system immediately serves verified deterministic curriculum micro-task from PostgreSQL template without throwing a 500 error to the frontend.

### 2.5 Frontend Dashboard & Responsive UX Tests
* **TC-UI-01 (Multi-Device Responsive Integrity):**
  - *Action:* Render Student, Faculty, and Admin dashboards at 375px (iPhone), 768px (iPad), and 1440px (Desktop).
  - *Expected Outcome:* Zero horizontal scrollbar overflows, zero overlapping text nodes, responsive navigation toggles cleanly.
* **TC-UI-02 (Option B Design Token Compliance):**
  - *Action:* Automated CSS inspection of rendered elements.
  - *Expected Outcome:* Verified usage of `#A51E17` (subtle red), `#F7F7F4` (background canvas), and `#88BD2F` (green mastery).
* **TC-UI-03 (Interactive Task State Reflection):**
  - *Action:* Click checkbox on an upcoming task in Student Dashboard.
  - *Expected Outcome:* Task state toggles between Pending and Completed; pending task counter decrements; topics mastered metric increments dynamically.

---

## 3. Automation Tooling & Test Execution Commands

| Category | Recommended Tool | Command Line Execution |
| :--- | :--- | :--- |
| **Backend Unit Tests** | JUnit 5 + Mockito | `./gradlew test` |
| **Backend Integration Tests** | Spring Boot Test + Testcontainers (PostgreSQL) | `./gradlew integrationTest` |
| **Frontend Unit & Component Tests** | Vitest + React Testing Library | `npm test` (in `/frontend`) |
| **Frontend Production Build Verification** | Vite Compiler & Oxlint | `npm run build` |
| **End-to-End User Flow Tests** | Playwright (Headless Chromium, Firefox, WebKit) | `npx playwright test` |

---

## 4. Test Acceptance Gate Criteria

Before code moves from development to staging or client demonstration:
1. **100% Pass Rate** on all security authorization unit tests.
2. **Zero High or Critical Vulnerabilities** reported during dependency audit (`./gradlew dependencyCheckAnalyze` / `npm audit`).
3. **Frontend Clean Build:** Zero TypeScript compiler errors (`tsc --noEmit`).
4. **Backend Clean Build:** Clean Gradle compilation with Java 21 toolchain.
