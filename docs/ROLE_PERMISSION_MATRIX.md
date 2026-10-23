# Role & Permission Matrix (RBAC Specification)

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**Security Standard:** Principle of Least Privilege & Defense-in-Depth  

---

## 1. User Roles Overview

The system establishes three primary mutually exclusive roles:

```mermaid
graph TD
    subgraph Roles ["System Role Hierarchy"]
        Admin["<b>ADMIN</b><br/>System Governance & Oversight"]
        Faculty["<b>FACULTY</b><br/>Academic Mentorship & Intervention"]
        Student["<b>STUDENT</b><br/>Longitudinal Learning Journey"]
    end

    Admin -->|"Creates & Manages"| Faculty
    Admin -->|"Creates & Manages"| Student
    Faculty -->|"Registers & Mentors"| Student
    Student -.->|"No Administrative Authority"| Student

    classDef rAdmin fill:#FDF2F2,stroke:#A51E17,stroke-width:2px,color:#1E1F20;
    classDef rFaculty fill:#F0F7E6,stroke:#285B36,stroke-width:2px,color:#1E1F20;
    classDef rStudent fill:#FFFFFF,stroke:#454746,stroke-width:2px,color:#1E1F20;
    class Admin rAdmin;
    class Faculty rFaculty;
    class Student rStudent;
```

1. **STUDENT (`ROLE_STUDENT`):** Represents an engineering student progressing through the four-year degree (FE, SE, TE, BE). Access is strictly scoped to the student's own longitudinal records.
2. **FACULTY (`ROLE_FACULTY`):** Represents professors, class advisors, and academic mentors. Permitted to review authorized student cohorts, diagnose class-wide weaknesses, assign learning interventions, register students, and submit official course grades.
3. **DEPARTMENT ADMIN (`ROLE_DEPT_ADMIN`):** Represents departmental administrators. Granted administrative control strictly scoped to assigned department(s), including managing departmental subjects, syllabus drafts, student profiles, and assessment schemes. Cannot alter cross-department records or system-wide settings.
4. **SUPER ADMIN (`ROLE_ADMIN`):** Represents institutional administrative personnel. Holds institution-wide oversight, user account lifecycle management (creation, update, soft deactivation), department & HOD appointments, academic taxonomy configuration, and audit log inspection.

---

## 2. Granular Resource Permission Matrix

| Resource / Entity | Operation | Student (`ROLE_STUDENT`) | Faculty (`ROLE_FACULTY`) | Dept Admin (`ROLE_DEPT_ADMIN`) | Admin (`ROLE_ADMIN`) | Enforcement Mechanism |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| **Authentication & Profile** | Login / Refresh Token | ✅ Own | ✅ Own | ✅ Own | ✅ Own | Spring Security JWT |
| | View Own Profile | ✅ Own | ✅ Own | ✅ Own | ✅ Own | `SecurityContextHolder` |
| | Update Profile Contact Info | ✅ Own (Limited) | ✅ Own (Limited) | ✅ Own (Limited) | ✅ All Users | `@PreAuthorize` |
| **Department Management** | Create / Archive Department | ❌ | ❌ | ❌ | ✅ System-wide | Super Admin Only |
| | Edit Department Profile | ❌ | ❌ | ✅ Assigned Dept Only | ✅ All Depts | Server Scope Guard |
| | Appoint / Relieve HOD | ❌ | ❌ | ❌ (Institutional Policy) | ✅ With Audit Log | Super Admin Only |
| **User Account Management** | Register Student Account | ❌ | ✅ Assigned Cohort | ✅ Assigned Dept | ✅ System-wide | Scope Guard |
| | Register Faculty Account | ❌ | ❌ | ❌ | ✅ System-wide | Super Admin Only |
| | Deactivate/Restore Account | ❌ | ❌ | ✅ Assigned Dept Students | ✅ System-wide | Soft Deactivation Guard |
| | Assign Department Admin | ❌ | ❌ | ❌ | ✅ System-wide | Super Admin Only |
| **Subjects & Syllabi** | Create / Edit Subject | ❌ | ❌ (Read-Only) | ✅ Assigned Dept Only | ✅ System-wide | Scope Guard |
| | Manage Syllabus Units | ❌ | ❌ (Read-Only) | ✅ Assigned Dept Only | ✅ System-wide | Scope Guard |
| | Publish Syllabus Version | ❌ | ❌ | ✅ Assigned Dept (Policy) | ✅ System-wide | State Machine Lock |
| **Assessment Schemes** | Create / Edit Scheme | ❌ | ❌ | ✅ Assigned Dept Only | ✅ System-wide | Scheme Engine Guard |
| | Publish Assessment Scheme | ❌ | ❌ | ✅ Assigned Dept (Policy) | ✅ System-wide | Scheme Validation |
| | Add Custom Exam Component | ❌ | ❌ | ✅ Assigned Dept Only | ✅ System-wide | Scope Guard |
| **Academic Records & Grades** | Enter / Record Marks | ❌ | ✅ Authorized Courses | ❌ (Governance Role) | ❌ Read-Only Audit | Faculty Sovereignty |
| | View Grade Sheet | ✅ Own Grades | ✅ Assigned Cohorts | ✅ Assigned Dept Students | ✅ All Students | Scope Specification |
| | Modify Finalized Grades | ❌ | ❌ (Requires Exam Cell) | ❌ | ❌ (Immutable) | Audit Correction Workflow |
| **Diagnostics & AI Remediation** | View Weak Topics | ✅ Own Results | ✅ Class Aggregation | ✅ Department Overview | ✅ Institution Trends | Non-Grade Segregation |
| | Advisory Remedial Tasks | ✅ Self Attempt | ✅ Review Mentee Drills | ✅ Department Health | ✅ Full Monitoring | AI Pipeline Guard |

---

## 3. Workflow Diagrams

### 3.1 User Login and Role-Based Navigation Workflow
```mermaid
sequenceDiagram
    autonumber
    actor User as User (Student / Faculty / Admin)
    participant UI as React Frontend
    participant Auth as Spring Security JWT Filter
    participant Controller as AuthController
    participant DB as PostgreSQL Database

    User->>UI: Submits Credentials (Email/Roll No + Password)
    UI->>Controller: POST /api/v1/auth/login
    Controller->>DB: Query user by identifier & fetch role authorities
    DB-->>Controller: User Record + BCrypt Hash + Role (e.g. ROLE_FACULTY)
    Controller->>Auth: Validate Password via BCrypt
    Auth-->>Controller: Validated Authentication Token
    Controller-->>UI: 200 OK + JWT Access Token (Claims: sub, role, userId, tenantId)
    
    UI->>UI: Decode JWT Claims & Persist to Secure Session State
    alt Role is ROLE_STUDENT
        UI->>UI: Navigate to /student/dashboard (Student Nav Items)
    else Role is ROLE_FACULTY
        UI->>UI: Navigate to /faculty/dashboard (Faculty Cohort Nav Items)
    else Role is ROLE_ADMIN
        UI->>UI: Navigate to /admin/dashboard (Admin Governance Nav Items)
    end
```

### 3.2 Admin and Faculty Student-Management Workflows
```mermaid
flowchart TD
    subgraph ManagementWorkflow ["Student Registration & Lifecycle Workflows"]
        Start([Start Registration Action])
        CheckRole{Initiator Role?}
        
        AdminFlow["<b>Admin Registration Flow</b><br/>Admin selects target Department, Academic Year (FE-BE), and Section"]
        FacultyFlow["<b>Faculty Registration Flow</b><br/>Faculty constrained to their assigned Department and Course Section"]
        
        ValidateInput["Validate DTO: Roll Number uniqueness, valid email, mandatory fields"]
        CreateUser["Create User entity (ROLE_STUDENT, is_active=true)"]
        CreateProfile["Create StudentProfile entity (Year, Branch, Enrollment Date)"]
        InitAcademic["Initialize 4-Year Academic Record Shell (FE/SE/TE/BE)"]
        AuditLog["Emit Audit Event: USER_CREATED with Initiator ID"]
        
        DeactAction["<b>Admin Deactivation Action</b><br/>Triggered upon student transfer or disciplinary hold"]
        ConfirmModal["Mandatory Confirmation Modal with Reason Code"]
        SoftDelete["Execute Soft Deactivation:<br/>SET is_active = false, deactivated_at = NOW()"]
        AuditDeact["Emit Audit Event: USER_DEACTIVATED with Reason"]
    end

    Start --> CheckRole
    CheckRole -->|ADMIN| AdminFlow
    CheckRole -->|FACULTY| FacultyFlow
    CheckRole -->|STUDENT| Reject[HTTP 403 Forbidden - Unauthorized]
    AdminFlow --> ValidateInput
    FacultyFlow --> ValidateInput
    ValidateInput --> CreateUser
    CreateUser --> CreateProfile
    CreateProfile --> InitAcademic
    InitAcademic --> AuditLog

    DeactAction --> ConfirmModal
    ConfirmModal --> SoftDelete
    SoftDelete --> AuditDeact

    classDef proc fill:#FFFFFF,stroke:#A51E17,stroke-width:1.5px,color:#1E1F20;
    classDef reject fill:#FDF2F2,stroke:#A51E17,stroke-width:2px,color:#A51E17;
    class AdminFlow,FacultyFlow,ValidateInput,CreateUser,CreateProfile,InitAcademic,AuditLog,DeactAction,ConfirmModal,SoftDelete,AuditDeact proc;
    class Reject reject;
```

---

## 4. Fundamental Permission Rules & Guardrails

1. **Student Account Confinement:**
   - A student can never initiate account creation or role elevation.
   - A student attempting to query `GET /api/v1/students/{id}/progress` where `{id}` does not match the JWT principal receives an immediate `403 Forbidden` logged as an access violation.
2. **Faculty Delegation Boundaries:**
   - Faculty members can add students to their assigned cohorts, but can never create Admin or Faculty accounts.
   - Faculty members cannot deactivate student accounts system-wide; they may only submit academic status flags (e.g., "At-Risk", "Referred for Mentoring").
3. **Admin Privileges & Safe Deactivation:**
   - Administrators possess authority to create Faculty and Student accounts.
   - **No Hard Delete Principle:** Admins cannot execute hard SQL `DELETE` operations on student accounts possessing academic records. Instead, a strict **Soft Deactivation Protocol** is enforced to preserve institutional transcripts and audit chains.
4. **Public Self-Registration Safety:**
   - If an optional public self-registration endpoint is enabled, it must hard-code `ROLE_STUDENT`. The payload schema must reject any request attempting to submit a `role` field.
5. **Backend Enforcement Guarantee:**
   - Hiding navigation buttons or table rows in React is solely for user ergonomics. All business logic and database queries verify permissions using Spring Security annotations:
     ```java
     @PreAuthorize("hasRole('ADMIN')")
     @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
     @PreAuthorize("hasRole('STUDENT') and #studentId == principal.studentId")
     ```

---

## 5. Unresolved Permission Decisions for Client Confirmation

The architectural team has identified three specific operational boundary decisions requiring formal client confirmation during the planning review:

* **Decision Point 1: Cross-Departmental Visibility for Faculty**
  * *Option A (Default Proposed):* Faculty can only view students enrolled in their assigned department/classes (e.g., Computer Engineering faculty see only CE students).
  * *Option B:* Faculty can view any student across all engineering departments in read-only mode to assist multidisciplinary capstone projects.
* **Decision Point 2: Faculty Student Deactivation Authority**
  * *Option A (Default Proposed):* Only Admins can deactivate or suspend student accounts.
  * *Option B:* Class advisors (Faculty) can request student suspension, requiring one-click Admin approval.
* **Decision Point 3: Grade Modification Lock Window**
  * *Option A (Default Proposed):* Once official semester grades are published by Faculty, they become immutable and can only be altered through an Admin-approved grade revision workflow.
  * *Option B:* Faculty may adjust official grades within a 14-day post-semester grace window before records become permanently locked.
