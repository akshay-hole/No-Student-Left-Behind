# System Architecture Document

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**Architectural Pattern:** 5-Layer Decoupled Enterprise Web Application  

---

## 1. High-Level Architectural Model

As defined in the project source of truth (`AI_Academic_Progress_Tracker.pdf`), the system is structured into **Five Cohesive Architectural Layers**:

```mermaid
graph TD
    subgraph Layer1 ["Layer 1: Users & Personas"]
        U1["Student<br/>(Longitudinal Learner)"]
        U2["Faculty / Advisor<br/>(Intervention & Mentor)"]
        U3["Admin<br/>(Governance & Oversight)"]
    end

    subgraph Layer2 ["Layer 2: Web Application (React + Vite + Tailwind)"]
        FE_Auth["Auth & Session Manager<br/>(JWT Storage, Role Router)"]
        FE_Student["Student Portal<br/>(Radar Chart, Tasks, Opportunities)"]
        FE_Faculty["Faculty Portal<br/>(At-Risk Alerts, Topic Clusters, Mentee Roster)"]
        FE_Admin["Admin Console<br/>(User CRUD, Soft Deactivation, Audits)"]
    end

    subgraph Layer3 ["Layer 3: Backend Core Services (Spring Boot 3.x / Java 21)"]
        SEC["Spring Security & JWT Filter<br/>(Role Authorization Guard)"]
        DIAG["Diagnostic Engine<br/>(Topic Deficit Analyzer)"]
        TASK["Micro-Task Manager<br/>(Daily Assignment & State)"]
        PTS["Points Engine<br/>(Advisory Metric Calculator)"]
        OPP["Opportunity Recommender<br/>(Bootcamp/Course Matcher)"]
        CAREER["Career Guidance Engine<br/>(4-Year Longitudinal Synthesizer)"]
    end

    subgraph Layer4 ["Layer 4: AI Engine (Pluggable Generative AI / LLM Engine)"]
        SAN["PII Sanitization & Anonymizer"]
        AI_CLIENT["AI Client Service<br/>(JSON Schema Structured Output)"]
        FALLBACK["Deterministic Fallback Engine<br/>(Rule-Based Curricula Templates)"]
    end

    subgraph Layer5 ["Layer 5: PostgreSQL Database & Flyway"]
        DB[(PostgreSQL 16 Database<br/>- Users & Roles<br/>- 4-Year Academic Transcripts<br/>- Quizzes & Topic Diagnostics<br/>- Tasks & Points History<br/>- Audit Event Logs)]
    end

    U1 --> FE_Student
    U2 --> FE_Faculty
    U3 --> FE_Admin

    FE_Student --> FE_Auth
    FE_Faculty --> FE_Auth
    FE_Admin --> FE_Auth

    FE_Auth -->|HTTPS / REST + JWT| SEC
    SEC --> DIAG
    SEC --> TASK
    SEC --> PTS
    SEC --> OPP
    SEC --> CAREER

    DIAG --> SAN
    TASK --> SAN
    CAREER --> SAN

    SAN --> AI_CLIENT
    AI_CLIENT -.->|Timeout / Error| FALLBACK

    DIAG --> DB
    TASK --> DB
    PTS --> DB
    OPP --> DB
    CAREER --> DB

    classDef l1 fill:#FDF2F2,stroke:#A51E17,stroke-width:1.5px,color:#1E1F20;
    classDef l2 fill:#FFFFFF,stroke:#E2E2DE,stroke-width:1.5px,color:#1E1F20;
    classDef l3 fill:#F0F7E6,stroke:#285B36,stroke-width:1.5px,color:#1E1F20;
    classDef l4 fill:#F8D7DA,stroke:#A51E17,stroke-width:1.5px,color:#1E1F20;
    classDef l5 fill:#E5E5E2,stroke:#454746,stroke-width:1.5px,color:#1E1F20;

    class U1,U2,U3 l1;
    class FE_Auth,FE_Student,FE_Faculty,FE_Admin l2;
    class SEC,DIAG,TASK,PTS,OPP,CAREER l3;
    class SAN,AI_CLIENT,FALLBACK l4;
    class DB l5;
```

---

## 2. Layer-by-Layer Technical Specification

### Layer 1: Users & Access Scopes
- **Student Persona:** Access constrained to their personal longitudinal record (`FE` to `BE`). No ability to inspect peers or modify institutional taxonomies.
- **Faculty Persona:** Granted access to students enrolled in their assigned department or course section. Can assign interventions, register students, and submit official course grades.
- **Admin Persona:** System-wide governance, user registration (Faculty and Students), department structure configuration, and account deactivation.

### Layer 2: Frontend Web Application
- **Framework:** React 18+ with TypeScript 5.x, bundled via Vite.
- **Styling:** Vanilla CSS design tokens encapsulated via Tailwind CSS (`jit-red`, `academic-bg`, `academic-green`).
- **Data Visualizations:** Recharts for Academic Skill Radar charts, longitudinal line charts, and at-risk bar distributions.
- **State & Networking:** TanStack React Query / Axios with JWT interceptor for token refresh and error handling.
- **Routing:** React Router v6 with `ProtectedRoute` wrappers validating authenticated claims against required roles (`ROLE_STUDENT`, `ROLE_FACULTY`, `ROLE_ADMIN`).

### Layer 3: Backend Services (Spring Boot 3.x / Java 21)
- **Runtime Environment:** Java 21 LTS with Virtual Threads enabled (`spring.threads.virtual.enabled=true`).
- **Security:** Spring Security 6.x configuring stateless session policy, BCrypt password hashing, and token authorization via custom `JwtAuthenticationFilter`.
- **Core Domain Modules:**
  1. `DiagnosticService`: Evaluates quiz submissions against topic question mappings and flags mastery deficiencies.
  2. `MicroTaskService`: Generates and manages daily drills, maintaining completion states.
  3. `PerformancePointsService`: Computes advisory points based on transparent, non-grade scoring algorithms.
  4. `OpportunityService`: Recommends academic bootcamps, webinars, and certifications mapped to active weak topics.
  5. `CareerGuidanceService`: Synthesizes 4-year academic strengths, recurring topic weaknesses, and domain aptitudes to generate career trajectories.
  6. `UserManagementService`: Coordinates user lifecycles, role assignments, and safe soft-deactivations.

### Layer 4: AI Services (Pluggable Generative AI / LLM Engine)
- **Service Integration:** Encapsulated in backend AI client services using Spring `RestClient`, with support for pluggable LLM API providers.
- **Data Sanitization Boundary:** Personal identifiers (names, emails, roll numbers) are stripped. The payload contains only:
  ```json
  {
    "academicYear": "TE",
    "subject": "Operating Systems",
    "diagnosedWeakTopic": "Page Replacement Algorithms",
    "masteryScore": 38,
    "historicalPrerequisiteGaps": ["Pointers", "Memory Allocation"]
  }
  ```
- **Schema Enforcement:** Strict JSON schema constraint ensures predictable, parseable responses.
- **Fail-Safe Fallback:** If the external API fails (HTTP 429, 500, or timeout > 5000ms), the system falls back to predefined deterministic academic templates without disrupting the user experience.

### Layer 5: Relational Database (PostgreSQL 16)
- **Database Engine:** PostgreSQL 16 utilizing connection pooling via HikariCP.
- **Schema Migrations:** Flyway-managed migration scripts (`V1__...` to `V6__...`) ensuring reproducible environments across development, testing, and production.
- **Referential Integrity:** Foreign keys enforce cohort structures, cascade rules are strictly controlled, and multi-year soft-deactivation flags (`is_active`, `deactivated_at`) prevent data loss.

---

## 3. End-to-End Data Flow Architecture

```mermaid
sequenceDiagram
    autonumber
    actor Student as Student (Ananya Sharma)
    participant UI as React Frontend
    participant Gateway as Spring Security Filter
    participant DiagSvc as DiagnosticService
    participant AISvc as AIService
    participant AI_API as External AI / LLM API
    participant DB as PostgreSQL 16

    Student->>UI: Submits Diagnostic Quiz (DBMS Normalization)
    UI->>Gateway: POST /api/v1/diagnostics/submit (Bearer JWT)
    Gateway->>Gateway: Validate JWT claims (ROLE_STUDENT, studentId=1042)
    Gateway->>DiagSvc: Process quiz score & analyze topic answers
    DiagSvc->>DB: Store QuizSubmission & evaluate questions
    
    DiagSvc->>DiagSvc: Calculate Mastery: Normalization = 35% (Weak Topic Flagged)
    DiagSvc->>DB: Upsert StudentWeakTopic (status: ACTIVE, severity: HIGH)
    
    opt AI-Assisted Remediation Generation
        DiagSvc->>AISvc: Request micro-task & root cause (anonymized vector)
        AISvc->>AISvc: Strip student identity; structure prompt
        AISvc->>AI_API: POST prompt (JSON schema enforced)
        alt AI API Success
            AI_API-->>AISvc: Structured JSON: {rootCause, taskTitle, durationMin, drillCode}
        else AI API Timeout or Error
            AISvc->>AISvc: Activate deterministic fallback template
        end
        AISvc-->>DiagSvc: Validated Micro-Task Recommendation
    end

    DiagSvc->>DB: Insert AssignedMicroTask (DBMS 3NF Synthesis Drill, status: PENDING)
    DiagSvc-->>UI: 200 OK + DiagnosticSummary & RecommendedTasks
    UI->>Student: Displays Weak Topic Card + Micro-Task in Checkbox List
```

---

## 4. Security & Privacy Architecture

```mermaid
graph LR
    subgraph ClientZone ["Untrusted Client Zone"]
        Browser["User Browser<br/>(React UI)"]
    end

    subgraph DMZ ["Security Perimeter"]
        CORS["Strict CORS Policy<br/>Allowed Origins Only"]
        JWT_Filter["Stateless JwtAuthenticationFilter<br/>(HMAC-SHA256 Token Verification)"]
    end

    subgraph ServiceZone ["Internal Application Zone"]
        SpringCore["Spring Boot REST Controllers"]
        RBAC["Method Security Guards<br/>@PreAuthorize Verification"]
        DomainLogic["Academic Business Services"]
    end

    subgraph SecureDataZone ["Isolated Data & Secret Zone"]
        Vault["Environment Configuration<br/>(AI_API_KEY, DB_PASSWORD)"]
        Postgres["PostgreSQL Database<br/>(Encrypted at Rest)"]
    end

    Browser -->|TLS 1.3 / HTTPS| CORS
    CORS --> JWT_Filter
    JWT_Filter --> SpringCore
    SpringCore --> RBAC
    RBAC --> DomainLogic
    DomainLogic --> Postgres
    DomainLogic -.->|Injects Secrets| Vault

    classDef cz fill:#FFFFFF,stroke:#E2E2DE,stroke-width:1px;
    classDef sz fill:#FDF2F2,stroke:#A51E17,stroke-width:1.5px;
    classDef dz fill:#F0F7E6,stroke:#285B36,stroke-width:1.5px;
    class ClientZone cz;
    class DMZ,ServiceZone sz;
    class SecureDataZone dz;
```

---

## 5. Deployment & Containerization Architecture

For local development and continuous integration, the platform is orchestrated via `docker-compose.yml`:

```
+---------------------------------------------------------------------------------+
|                                Host Machine                                     |
|                                                                                 |
|   +--------------------------+  Port 3000   +-------------------------------+   |
|   | Container: frontend      |<============>| User Browser                  |   |
|   | - React 18 / Vite Build  |              |                               |   |
|   | - Nginx Reverse Proxy    |              |                               |   |
|   +------------+-------------+              +-------------------------------+   |
|                |                                                                |
|                | Proxy `/api/*` requests                                        |
|                v                                                                |
|   +--------------------------+  Port 8080   +-------------------------------+   |
|   | Container: backend       |<============>| External AI / LLM Cloud API   |   |
|   | - Spring Boot 3.x        |  (Outbound)  | (Backend-only outbound TLS)   |   |
|   | - Java 21 Toolchain      |              +-------------------------------+   |
|   +------------+-------------+                                                  |
|                |                                                                |
|                | JDBC Connection (Port 5432 internal)                           |
|                v                                                                |
|   +--------------------------+                                                  |
|   | Container: postgres      |                                                  |
|   | - PostgreSQL 16-alpine   |                                                  |
|   | - Persistent Volume data |                                                  |
|   +--------------------------+                                                  |
+---------------------------------------------------------------------------------+
```
