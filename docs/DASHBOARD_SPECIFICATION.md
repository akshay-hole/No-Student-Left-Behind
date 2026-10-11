# Dashboard Specification: Three-Role Experience

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**Design Reference:** Option B — Subtle Red Accent (`#A51E17`) Design Standard  
**Milestone Priority:** Phase 2 (Client Milestone 1 Deliverable)  

---

## 1. Executive Summary & Design Unification

The core client mandate is to deliver an integrated, cohesive dashboard experience across **all three user roles (Student, Faculty, Admin)** before backend database integration and AI engine deployment.

All three dashboards share a unified architectural layout:
1. **Persistent Top Navigation Bar (`Navbar`):** Institution branding (`JIT - Jawahar Institute of Technology`), universal search input, notification bell with academic alerts drawer, and active user profile pill with quick-context dropdown.
2. **Role-Responsive Collapsible Sidebar (`Sidebar`):** Clean icon-driven navigation tailored strictly to the authenticated user's role, current academic year filter (FE/SE/TE/BE), and institutional motivational quote.
3. **Primary Content Viewport:** High-density, professional grid layout utilizing the **Option B Design System** (off-white `#F7F7F4` background, white elevated cards, subtle `#E2E2DE` borders, `#A51E17` subtle red accents, and `#88BD2F` green progress indicators).

---

## 2. Page & Route Architecture

| Route Path | Allowed Roles | Page / View Title | Core Functionality |
| :--- | :--- | :--- | :--- |
| `/login` | Public | Authentication Portal | Secure credentials submission, password reset link |
| `/student/dashboard` | `ROLE_STUDENT` | Student Learning Dashboard | Executive longitudinal summary, metrics, radar skill chart, microtasks |
| `/student/diagnostics` | `ROLE_STUDENT` | Diagnostic Center | Topic-level assessment taking, weak topic breakdown |
| `/student/tasks` | `ROLE_STUDENT` | Micro-Tasks & Practice | Daily assigned drills, self-study tasks, completion toggles |
| `/student/progress` | `ROLE_STUDENT` | Academic & Points Progress | Longitudinal 4-year progression, advisory points audit |
| `/student/reassessment` | `ROLE_STUDENT` | Re-assessment Hub | Topic retesting to evaluate mastery growth and delta score |
| `/student/learning-hub` | `ROLE_STUDENT` | Learning Opportunities | Matched bootcamps, NPTEL/Coursera courses, webinars |
| `/student/career` | `ROLE_STUDENT` | Career & Skill-Gap Guidance | BE 4-year trend synthesis, target role skill-gap analysis |
| `/student/history` | `ROLE_STUDENT` | Longitudinal Transcript | Semester-by-semester (Sem 1–8) grades, attendance, faculty feedback |
| `/faculty/dashboard` | `ROLE_FACULTY` | Faculty Cohort Dashboard | Class performance stats, at-risk early warnings, weak-topic aggregations |
| `/faculty/students` | `ROLE_FACULTY` | Authorized Student Directory | Searchable roster, filters (Year, Semester, Status), Add Student modal |
| `/faculty/students/:id` | `ROLE_FACULTY` | Student Longitudinal Profile | Detailed 4-year diagnostic trajectory of a specific student |
| `/faculty/diagnostics` | `ROLE_FACULTY` | Diagnostic Oversight | Class-wide question bank management and failure cluster analysis |
| `/faculty/interventions` | `ROLE_FACULTY` | Academic Interventions | Assign remedial tasks, review at-risk mentor notes |
| `/admin/dashboard` | `ROLE_ADMIN` | Institutional Overview | System metrics (total students/faculty, health), recent audit events |
| `/admin/users/students` | `ROLE_ADMIN` | Student Account Management | Full roster, status toggle, Add Student form, soft deactivation |
| `/admin/users/faculty` | `ROLE_ADMIN` | Faculty Account Management | Faculty roster, department assignment, Add Faculty form, deactivation |
| `/admin/academic` | `ROLE_ADMIN` | Academic Taxonomy | Configure Academic Years (FE–BE), Semesters, Subjects, Topics |
| `/admin/audit-logs` | `ROLE_ADMIN` | System Audit Trails | Security, login events, deactivation records, data modification logs |

---

## 3. Student Dashboard Specification

### Layout Grid Structure (Desktop 1280px+)
- **Row 1:** Full-width Welcome Header + Current Term Badge (`TE (2025 - 26)`).
- **Row 2:** 4-Column Metric Cards Grid.
- **Row 3:** 2-Column Split (50% Academic Skill Profile Radar | 50% Improvement Areas & Diagnostic Root Causes).
- **Row 4:** 2-Column Split (50% Upcoming Micro-Tasks Checklist | 50% Curated Learning Opportunities).
- **Modals:** Detailed Root Cause Analysis Modal; Learning Opportunity Enrollment Drawer.

```
+----------------------------------------------------------------------------------------------------+
|  Top Navbar: JIT Logo | Global Search | Notifications (3) | Ananya Sharma (TE Comp)               |
+----------------------------------------------------------------------------------------------------+
| Sidebar       | Welcome back, Ananya! Today is Tuesday, 12 Nov 2025               [TE (2025-26)]  |
| - Dashboard   +--------------------+-------------------+--------------------+-------------------+
| - Diagnostics | Subjects Enrolled  | Topics Mastered   | Pending Tasks      | Overall Progress  |
| - My Tasks    | 6 Current Courses  | 24 / 36 (67%)     | 4 Due This Week    | 68% Longitudinal  |
| - Progress    +--------------------+-------------------+--------------------+-------------------+
| - Reassess    | Academic Skill Profile (Radar Chart)    | Improvement Areas & Root Causes           |
| - Opportunities| DSA (78), DBMS (62), OS (71),           | 1. DBMS: Normalization (35%) - 3NF Proofs |
| - Career Guide| Networks (55), Math (66), Logic (82)    | 2. Networks: OSI Model (42%) - L2/L4     |
| - 4-Yr History+-----------------------------------------+-------------------------------------------+
|               | Upcoming Daily Micro-Tasks              | Curated Learning Opportunities            |
| Academic Stage| [X] OS Memory Allocation Drill (+15pts) | NPTEL: Database Systems (IIT Kharagpur)   |
| [TE 2025-26 v]| [ ] DBMS Quiz - Unit 3 (Diagnostic)     | Microsoft: Cloud & AI Fundamentals       |
| Quote Widget  | [ ] OS Practice Set (Assigned)          | Google: Prompt Engineering Bootcamp       |
+---------------+-----------------------------------------+-------------------------------------------+
```

### Detailed Student Widget Specifications
1. **Welcome Header (`WelcomeHeader.tsx`):**
   - Displays student first name ("Ananya"), greeting, current calendar date, and active cohort pill.
2. **Metric Summary Cards (`MetricCards.tsx`):**
   - *Subjects Enrolled:* Count of active semester courses with book icon.
   - *Topics Mastered:* Number of syllabus units cleared with green progress bar (`#88BD2F`).
   - *Pending Micro-Tasks:* Active tasks requiring action before due date.
   - *Overall Progress:* Four-year weighted progress metric showing longitudinal completion.
3. **Academic Skill Profile (`AcademicSkillProfile.tsx`):**
   - Interactive radar / spider chart using Recharts comparing student score against departmental cohort average across 6 core competency domains (DSA, DBMS, OS, Networks, Math, Problem Solving).
4. **Improvement Areas Card (`ImprovementAreasCard.tsx`):**
   - High-contrast visual list of diagnosed weak topics with mastery percentage bars (<50% highlighted in subtle red `#A51E17`). Includes clickable "Detailed Root Cause Analysis" button opening diagnostic modal.
5. **Upcoming Tasks Card (`UpcomingTasksCard.tsx`):**
   - Interactive checkbox list supporting instant toggle between Pending and Completed. Displays task category badges (`Diagnostic`, `Assigned`, `Self Study`, `Re-assessment`).
6. **Learning Opportunities Card (`LearningOpportunitiesCard.tsx`):**
   - Verified partner cards (NPTEL, Microsoft, Google, Coursera) displaying duration, institution, and "Explore Opportunity" action button.

---

## 4. Faculty Dashboard Specification

### Target Persona: Prof. Rajiv Mehta (Department of Computer Engineering / Class Advisor)
The faculty dashboard shifts orientation from personal learning to **cohort oversight, early intervention, and class-level analytics**.

### Layout Grid Structure (Desktop 1280px+)
- **Row 1:** Faculty Header with Department Scope & Batch Selector (`SE Comp - Div A`, `TE Comp - Div B`).
- **Row 2:** 4-Column Cohort Metric Cards (Total Mentees: 64, At-Risk Flagged: 7, Class Avg Attendance: 84.2%, Diagnostic Completion: 91%).
- **Row 3:** 2-Column Split (60% "Students Requiring Academic Attention" / 40% "Class-Wide Weak Topic Clusters").
- **Row 4:** Full-width Authorized Student Directory Table with live search, attendance filter, status pill, and action menu ("Inspect 4-Year Trajectory", "Assign Remedial Task").
- **Action Modal:** "Add New Student to Cohort" modal form; "Longitudinal Student Drawer".

```
+----------------------------------------------------------------------------------------------------+
|  Top Navbar: JIT Logo | Search Mentees | Notifications (5) | Prof. Rajiv Mehta (Faculty Advisor)   |
+----------------------------------------------------------------------------------------------------+
| Sidebar       | Faculty Academic Hub: Department of Computer Engineering    [Batch: TE Comp - Div B]|
| - Overview    +--------------------+-------------------+--------------------+-------------------+
| - My Students | Total Mentees      | At-Risk Students  | Class Attendance   | Diagnostic Taken  |
| - Diagnostics | 64 Enrolled        | 7 Flagged Alert   | 84.2% Average      | 58 / 64 (91%)     |
| - Interventions+-------------------+-------------------+--------------------+-------------------+
| - Grade Sheet | Students Requiring Attention (At-Risk)  | Class-Wide Weak Topics (Lecture Needs)    |
| - Reports     | 1. Rohan Deshmukh (Attn: 68%, 3 gaps)   | 1. Normalization & BCNF Decomposition (58%)|
|               | 2. Sneha Patil (OS Pointers gap, low pts| 2. Pointers & Virtual Memory Pages (49%)  |
| Cohort Scope  | 3. Amit Verma (Diagnostic incomplete)   | 3. Transport Layer Handshake Protocol(44%)|
| [TE Div B   v]+-----------------------------------------+-------------------------------------------+
| Remedial Note | Authorized Student Directory                      [+ Add Student] [Export CSV]     |
| "Remedial OS  | Roll No | Student Name   | Attendance | Weak Topics | Points | Status   | Action |
| clinic Fri 4p"| 2023-42 | Ananya Sharma  | 88.5%      | 2 Detected  | 340    | Good     | [View] |
+---------------+ 2023-18 | Rohan Deshmukh | 68.0%      | 4 Detected  | 110    | At-Risk  | [View] |
```

### Detailed Faculty Widget Specifications
1. **At-Risk Early Warning Center (`AtRiskAlertsCard.tsx`):**
   - Automatically highlights students with attendance below 75%, failing marks in 2+ subjects, or persistent multi-year gaps. Includes direct "Intervene / Send Micro-Task" button.
2. **Class-Wide Weak Topic Aggregation (`TopicClustersCard.tsx`):**
   - Aggregates diagnostic results across all enrolled students to inform faculty which syllabus topics require in-class review or supplementary laboratory sessions.
3. **Authorized Student Directory (`StudentDirectoryTable.tsx`):**
   - High-density table with sticky header, sorting, search by name/roll number, badge indicators (`Good Standing`, `Attention Needed`, `Critical At-Risk`), and longitudinal drawer trigger.
4. **"Add Student" Modal (`AddStudentModal.tsx`):**
   - Form allowing faculty to register a new student directly into their assigned course/division, entering Roll Number, Full Name, Institutional Email, and Starting Academic Year.

---

## 5. Admin Dashboard Specification

### Target Persona: Institutional Administrator (Office of Academic Affairs)
The admin dashboard provides **institutional governance, user lifecycle management, syllabus oversight, and compliance auditing**.

### Layout Grid Structure (Desktop 1280px+)
- **Row 1:** Institutional Overview Header + Academic Session Selector (`AY 2025–2026`).
- **Row 2:** 4-Column Governance Metric Cards (Total Students: 1,420, Faculty Accounts: 78, System Health: 99.8%, Deactivated Accounts: 12).
- **Row 3:** Tabbed Management Center (Tab 1: Student Management | Tab 2: Faculty Management | Tab 3: Department Taxonomy).
- **Row 4:** Administrative Action Bar: `[+ Add Faculty Member]`, `[+ Register Student]`, `[Bulk CSV Import]`, `[Audit Logs]`.
- **Row 5:** High-Capacity User Management Table with search, role filters, status toggles, and safe **Deactivate / Soft-Delete Action Modal** requiring confirmation and reason documentation.

```
+----------------------------------------------------------------------------------------------------+
|  Top Navbar: JIT Logo | System Search | Notifications (2) | Admin Console (Super Administrator)    |
+----------------------------------------------------------------------------------------------------+
| Sidebar       | Institutional Administration Console                        [AY: 2025-2026 Active] |
| - Overview    +--------------------+-------------------+--------------------+-------------------+
| - Students    | Total Students     | Active Faculty    | Diagnostic Health  | Inactive/Archived |
| - Faculty     | 1,420 Total        | 78 Accounts       | 94.6% System Rate  | 12 Deactivated    |
| - Departments +--------------------+-------------------+--------------------+-------------------+
| - Subjects    | User Management Portal                 [+ Add Faculty] [+ Add Student] [Bulk CSV] |
| - Audit Trail | [ All Users (1,498) ] [ Students (1,420) ] [ Faculty (78) ] [ Deactivated (12) ]  |
|               +-------------------------------------------------------------------------------------+
| System Status | User Account Master Registry                       [Search by Email / Roll...]     |
| All Services  | ID   | Name               | Role    | Department   | Status   | Created    | Actions|
| Operational   | 1042 | Ananya Sharma      | Student | Computer Eng | Active   | 12-08-2023 | Edit/De|
| DB: 12ms ping | 0812 | Prof. Rajiv Mehta  | Faculty | Computer Eng | Active   | 15-06-2021 | Edit/De|
| Gemini: Ready | 0954 | K. Deshmukh (Arch) | Student | Mechanical   | Inactive | 10-08-2022 | Restore|
+---------------+-------------------------------------------------------------------------------------+
```

### Detailed Admin Widget Specifications
1. **Institutional Vitality Metrics (`AdminMetricCards.tsx`):**
   - High-level census figures: active enrollment across FE–BE, certified faculty count, platform engagement index.
2. **User Creation Modals (`AddUserModal.tsx`):**
   - Distinct, strictly validated modal forms for registering Faculty (assigning Department, Employee ID, Title) and Students (assigning Roll No, Branch, Admission Year).
3. **Safe Deactivation / Soft-Delete Modal (`DeactivateAccountModal.tsx`):**
   - Safeguards student longitudinal history. Prompts administrator with confirmation: "Deactivating this account will revoke login access while preserving all 4-year academic records and audit trails. Please enter reason code (e.g., Transfer, Disciplinary, Withdrawal)."
4. **Audit Trail Drawer (`AuditTrailDrawer.tsx`):**
   - Real-time stream of security-relevant events (`USER_LOGIN`, `STUDENT_REGISTERED`, `ACCOUNT_DEACTIVATED`, `GRADE_ENTERED`).

---

## 6. Shared Component Inventory

| Component Name | File Location | Used By Roles | Description |
| :--- | :--- | :---: | :--- |
| `Navbar` | `components/layout/Navbar.tsx` | All | Top branding, universal search, alert drawer, user pill |
| `Sidebar` | `components/layout/Sidebar.tsx` | All | Role-based tab list, academic year selector, footer quote |
| `MetricCard` | `components/common/MetricCard.tsx` | All | Elevated metric card with title, value, icon, trend indicator |
| `StatusBadge` | `components/common/StatusBadge.tsx` | All | Color-coded status badge (`Active`, `At-Risk`, `Pending`, `Inactive`) |
| `DataTable` | `components/common/DataTable.tsx` | Faculty, Admin | Sortable, paginated table with search and action buttons |
| `ConfirmationModal` | `components/common/ConfirmationModal.tsx` | Faculty, Admin | Destructive action confirmation (soft-delete, batch submit) |
| `RadarSkillChart` | `components/dashboard/AcademicSkillProfile.tsx` | Student, Faculty | Recharts radar visualization of competency dimensions |
| `TaskChecklist` | `components/dashboard/UpcomingTasksCard.tsx` | Student | Interactive micro-task checkbox list with category badges |
| `OpportunityCard` | `components/dashboard/LearningOpportunitiesCard.tsx` | Student | Partner opportunity card with modal detail preview |
| `StudentDetailDrawer` | `components/faculty/StudentDetailDrawer.tsx` | Faculty, Admin | Slide-out longitudinal drawer for individual student inspection |

---

## 7. Responsive Breakpoint Plan

| Breakpoint | Target Screen Width | Layout Adaptation |
| :--- | :--- | :--- |
| **Mobile (`< 640px`)** | 375px – 639px | Hamburger menu activates full-screen slide-over sidebar; 1-column card stack; horizontal scrolling on data tables; hidden global search bar replaced with search icon popup. |
| **Tablet (`640px – 1023px`)** | 640px – 1023px | 2-column metric cards; condensed sidebar with icon tooltips; 1-column chart and task layout; modals render with 90% viewport width. |
| **Desktop (`1024px – 1439px`)** | 1024px – 1439px | Persistent 256px sidebar; 4-column metric cards; 2-column 50/50 split for charts and lists; standard modal centered with backdrop blur. |
| **Wide Desktop (`1440px+`)** | 1440px and above | Max container constrained to `1400px` to maintain optimal reading line length; elevated card padding; expansive table views. |

---

## 8. Dashboard Acceptance Checklist (Milestone 1 Gate)

- [ ] All three roles (Student, Faculty, Admin) are fully accessible via seamless role switcher or test accounts.
- [ ] Option B color palette (`#A51E17` subtle red, `#F7F7F4` background, `#88BD2F` green indicators) strictly observed across all 3 dashboards.
- [ ] Student Dashboard renders all 6 major sections: welcome header, metrics, skill radar, weak topics, task checklist, learning opportunities.
- [ ] Faculty Dashboard renders mentee summary, at-risk alerts, class weak-topic clusters, and authorized student table with Add Student action.
- [ ] Admin Dashboard renders institutional stats, student/faculty master tables, Add Faculty/Student modals, and deactivation modal.
- [ ] Task checkbox toggling interactively updates metrics in real-time in the UI.
- [ ] Search input filters tables, tasks, and opportunities without errors.
- [ ] Zero console errors, TypeScript compilation warnings, or broken layout overflows across mobile, tablet, and desktop viewports.
