# Database Design & Migration Specification

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**RDBMS Engine:** PostgreSQL 16  
**Database Strategy:** Hibernate ddl-auto=update (Forward-compatible JPA, NO Flyway migrations)  

---

## 1. Relational Entity Relationship (ER) Diagram

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned
    USERS ||--o| STUDENT_PROFILES : profiles
    USERS ||--o| FACULTY_PROFILES : profiles
    
    ACADEMIC_YEARS ||--|{ SEMESTERS : contains
    SEMESTERS ||--|{ SUBJECTS : includes
    SUBJECTS ||--|{ SYLLABUS_TOPICS : breaks_into
    
    STUDENT_PROFILES ||--o{ ACADEMIC_RECORDS : maintains
    ACADEMIC_RECORDS ||--o{ SUBJECT_ENROLLMENTS : contains
    SUBJECTS ||--o{ SUBJECT_ENROLLMENTS : enrolled_in
    
    FACULTY_PROFILES ||--o{ FACULTY_COHORT_ASSIGNMENTS : mentors
    STUDENT_PROFILES ||--o{ FACULTY_COHORT_ASSIGNMENTS : assigned_to

    SUBJECTS ||--o{ DIAGNOSTIC_QUIZZES : defines
    DIAGNOSTIC_QUIZZES ||--|{ DIAGNOSTIC_QUESTIONS : contains
    SYLLABUS_TOPICS ||--o{ DIAGNOSTIC_QUESTIONS : tests
    
    STUDENT_PROFILES ||--o{ QUIZ_SUBMISSIONS : takes
    DIAGNOSTIC_QUIZZES ||--o{ QUIZ_SUBMISSIONS : attempted_in
    
    STUDENT_PROFILES ||--o{ STUDENT_WEAK_TOPICS : diagnosed_with
    SYLLABUS_TOPICS ||--o{ STUDENT_WEAK_TOPICS : weak_in
    
    STUDENT_PROFILES ||--o{ ASSIGNED_MICRO_TASKS : receives
    SYLLABUS_TOPICS ||--o{ ASSIGNED_MICRO_TASKS : addresses
    
    STUDENT_PROFILES ||--o{ REASSESSMENT_RECORDS : attempts
    SYLLABUS_TOPICS ||--o{ REASSESSMENT_RECORDS : retests
    
    STUDENT_PROFILES ||--o{ ADVISORY_POINTS_LEDGER : earns
    
    LEARNING_OPPORTUNITIES ||--o{ STUDENT_OPPORTUNITIES : recommends
    STUDENT_PROFILES ||--o{ STUDENT_OPPORTUNITIES : receives
    
    STUDENT_PROFILES ||--o{ CAREER_GUIDANCE_RECORDS : generates
    
    USERS ||--o{ AUDIT_LOGS : triggers
```

---

## 2. Table Schemas, Constraints & Indexes

### 2.1 Core Authentication & User Management
```sql
-- Table: users
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,       -- Roll No for students, Employee ID for faculty, Email for admin
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,     -- Soft deactivation toggle
    deactivated_at TIMESTAMP WITH TIME ZONE,
    deactivation_reason VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Table: roles
CREATE TABLE roles (
    id SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE            -- 'ROLE_STUDENT', 'ROLE_FACULTY', 'ROLE_ADMIN'
);

-- Table: user_roles
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id INT NOT NULL REFERENCES roles(id) ON DELETE RESTRICT,
    assigned_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, role_id)
);
```

### 2.2 Profiles & Cohort Assignments
```sql
-- Table: student_profiles
CREATE TABLE student_profiles (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE RESTRICT,
    roll_number VARCHAR(50) NOT NULL UNIQUE,
    branch VARCHAR(100) NOT NULL,                -- e.g. 'Computer Engineering'
    current_year_code VARCHAR(10) NOT NULL,      -- 'FE', 'SE', 'TE', 'BE'
    current_semester INT NOT NULL CHECK (current_semester BETWEEN 1 AND 8),
    division VARCHAR(10) NOT NULL DEFAULT 'A',
    admission_year INT NOT NULL,
    graduation_year_expected INT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_student_branch_year ON student_profiles(branch, current_year_code);

-- Table: faculty_profiles
CREATE TABLE faculty_profiles (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE RESTRICT,
    employee_code VARCHAR(50) NOT NULL UNIQUE,
    department VARCHAR(100) NOT NULL,
    designation VARCHAR(100) NOT NULL,          -- e.g. 'Associate Professor & Class Advisor'
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Table: faculty_cohort_assignments (Mentorship and class authorization scope)
CREATE TABLE faculty_cohort_assignments (
    id BIGSERIAL PRIMARY KEY,
    faculty_id BIGINT NOT NULL REFERENCES faculty_profiles(id) ON DELETE RESTRICT,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    academic_session VARCHAR(50) NOT NULL,      -- e.g. 'AY 2025-26'
    is_primary_advisor BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    UNIQUE (faculty_id, student_id, academic_session)
);
CREATE INDEX idx_faculty_cohort_lookup ON faculty_cohort_assignments(faculty_id);
```

### 2.3 Academic Taxonomy & Official Longitudinal Records
```sql
-- Table: academic_years (FE, SE, TE, BE taxonomy)
CREATE TABLE academic_years (
    id SERIAL PRIMARY KEY,
    code VARCHAR(10) NOT NULL UNIQUE,           -- 'FE', 'SE', 'TE', 'BE'
    name VARCHAR(50) NOT NULL                   -- 'First Year', 'Second Year', 'Third Year', 'Final Year'
);

-- Table: semesters
CREATE TABLE semesters (
    id SERIAL PRIMARY KEY,
    academic_year_id INT NOT NULL REFERENCES academic_years(id) ON DELETE RESTRICT,
    semester_number INT NOT NULL UNIQUE CHECK (semester_number BETWEEN 1 AND 8),
    term_type VARCHAR(10) NOT NULL CHECK (term_type IN ('ODD', 'EVEN'))
);

-- Table: subjects
CREATE TABLE subjects (
    id BIGSERIAL PRIMARY KEY,
    semester_id INT NOT NULL REFERENCES semesters(id) ON DELETE RESTRICT,
    code VARCHAR(50) NOT NULL UNIQUE,           -- e.g. 'CS301'
    name VARCHAR(150) NOT NULL,                 -- e.g. 'Operating Systems'
    department VARCHAR(100) NOT NULL,
    credits INT NOT NULL DEFAULT 4,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Table: syllabus_topics (Granular units for diagnosis)
CREATE TABLE syllabus_topics (
    id BIGSERIAL PRIMARY KEY,
    subject_id BIGINT NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    unit_number INT NOT NULL,
    title VARCHAR(200) NOT NULL,                -- e.g. 'Memory Management & Paging'
    prerequisite_topic_id BIGINT REFERENCES syllabus_topics(id), -- Connects SE Pointers to TE Memory!
    difficulty_level VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (difficulty_level IN ('BASIC', 'MEDIUM', 'ADVANCED'))
);
CREATE INDEX idx_topics_subject ON syllabus_topics(subject_id);

-- Table: academic_records (Term-level summary per student)
CREATE TABLE academic_records (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE RESTRICT,
    semester_id INT NOT NULL REFERENCES semesters(id) ON DELETE RESTRICT,
    sgpa NUMERIC(4, 2) CHECK (sgpa BETWEEN 0.00 AND 10.00),
    cgpa_cumulative NUMERIC(4, 2) CHECK (cgpa_cumulative BETWEEN 0.00 AND 10.00),
    term_attendance_percentage NUMERIC(5, 2) CHECK (term_attendance_percentage BETWEEN 0.00 AND 100.00),
    is_term_completed BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (student_id, semester_id)
);

-- Table: subject_enrollments (Official course grades; strictly faculty-managed)
CREATE TABLE subject_enrollments (
    id BIGSERIAL PRIMARY KEY,
    academic_record_id BIGINT NOT NULL REFERENCES academic_records(id) ON DELETE RESTRICT,
    subject_id BIGINT NOT NULL REFERENCES subjects(id) ON DELETE RESTRICT,
    official_grade VARCHAR(10),                 -- 'A+', 'A', 'B', 'C', 'F'
    marks_internal NUMERIC(5, 2),
    marks_external NUMERIC(5, 2),
    marks_total NUMERIC(5, 2),
    subject_attendance_percentage NUMERIC(5, 2) CHECK (subject_attendance_percentage BETWEEN 0.00 AND 100.00),
    is_published BOOLEAN NOT NULL DEFAULT FALSE,
    published_by_faculty_id BIGINT REFERENCES faculty_profiles(id),
    published_at TIMESTAMP WITH TIME ZONE,
    UNIQUE (academic_record_id, subject_id)
);
```

### 2.4 Diagnostic Quizzes & Weak Topic Tracking
```sql
-- Table: diagnostic_quizzes
CREATE TABLE diagnostic_quizzes (
    id BIGSERIAL PRIMARY KEY,
    subject_id BIGINT NOT NULL REFERENCES subjects(id) ON DELETE RESTRICT,
    title VARCHAR(200) NOT NULL,
    duration_minutes INT NOT NULL DEFAULT 20,
    passing_threshold_percent INT NOT NULL DEFAULT 60,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Table: diagnostic_questions
CREATE TABLE diagnostic_questions (
    id BIGSERIAL PRIMARY KEY,
    quiz_id BIGINT NOT NULL REFERENCES diagnostic_quizzes(id) ON DELETE CASCADE,
    topic_id BIGINT NOT NULL REFERENCES syllabus_topics(id) ON DELETE RESTRICT,
    question_text TEXT NOT NULL,
    option_a TEXT NOT NULL,
    option_b TEXT NOT NULL,
    option_c TEXT NOT NULL,
    option_d TEXT NOT NULL,
    correct_option CHAR(1) NOT NULL CHECK (correct_option IN ('A', 'B', 'C', 'D')),
    explanation TEXT
);
CREATE INDEX idx_questions_topic ON diagnostic_questions(topic_id);

-- Table: student_weak_topics (Continuous longitudinal gap registry)
CREATE TABLE student_weak_topics (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE RESTRICT,
    topic_id BIGINT NOT NULL REFERENCES syllabus_topics(id) ON DELETE RESTRICT,
    diagnosed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    mastery_percentage INT NOT NULL CHECK (mastery_percentage BETWEEN 0 AND 100),
    root_cause_summary TEXT,                    -- e.g. 'Struggles with 3NF & BCNF decomposition proofs'
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'IN_REMEDIATION', 'RESOLVED')),
    resolved_at TIMESTAMP WITH TIME ZONE,
    UNIQUE (student_id, topic_id)
);
CREATE INDEX idx_student_weak_topics ON student_weak_topics(student_id, status);
```

### 2.5 Micro-Tasks, Reassessment & Advisory Performance Points
```sql
-- Table: assigned_micro_tasks
CREATE TABLE assigned_micro_tasks (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE RESTRICT,
    topic_id BIGINT NOT NULL REFERENCES syllabus_topics(id) ON DELETE RESTRICT,
    title VARCHAR(255) NOT NULL,
    task_type VARCHAR(50) NOT NULL CHECK (task_type IN ('DIAGNOSTIC', 'ASSIGNED', 'SELF_STUDY', 'REASSESSMENT')),
    content_description TEXT,
    estimated_minutes INT NOT NULL DEFAULT 15,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED', 'EXPIRED')),
    assigned_date DATE NOT NULL DEFAULT CURRENT_DATE,
    completed_at TIMESTAMP WITH TIME ZONE,
    points_reward INT NOT NULL DEFAULT 15
);
CREATE INDEX idx_microtasks_student_status ON assigned_micro_tasks(student_id, status);

-- Table: reassessment_records
CREATE TABLE reassessment_records (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE RESTRICT,
    topic_id BIGINT NOT NULL REFERENCES syllabus_topics(id) ON DELETE RESTRICT,
    pre_score_percentage INT NOT NULL,
    post_score_percentage INT NOT NULL,
    delta_improvement INT GENERATED ALWAYS AS (post_score_percentage - pre_score_percentage) STORED,
    attempted_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Table: advisory_points_ledger (Transparent points audit trail; never touches grades!)
CREATE TABLE advisory_points_ledger (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE RESTRICT,
    source_type VARCHAR(50) NOT NULL CHECK (source_type IN ('MICRO_TASK', 'REASSESSMENT_GROWTH', 'LEARNING_HUB_ATTENDANCE', 'DIAGNOSTIC_COMPLETION')),
    source_reference_id BIGINT,
    points_delta INT NOT NULL,
    running_total INT NOT NULL,
    rationale VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_points_student ON advisory_points_ledger(student_id);
```

### 2.6 Learning Opportunities & Career Guidance
```sql
-- Table: learning_opportunities
CREATE TABLE learning_opportunities (
    id BIGSERIAL PRIMARY KEY,
    provider VARCHAR(50) NOT NULL CHECK (provider IN ('NPTEL', 'Microsoft', 'Google', 'Coursera', 'College Chapter')),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    opportunity_type VARCHAR(50) NOT NULL CHECK (opportunity_type IN ('BOOTCAMP', 'COURSE', 'WEBINAR', 'CERTIFICATION')),
    duration_info VARCHAR(100) NOT NULL,
    external_url VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Table: student_opportunity_recommendations
CREATE TABLE student_opportunity_recommendations (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE CASCADE,
    opportunity_id BIGINT NOT NULL REFERENCES learning_opportunities(id) ON DELETE CASCADE,
    matched_weak_topic_id BIGINT REFERENCES syllabus_topics(id) ON DELETE SET NULL,
    recommended_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    has_viewed BOOLEAN NOT NULL DEFAULT FALSE,
    has_enrolled BOOLEAN NOT NULL DEFAULT FALSE
);

-- Table: career_guidance_records (Final-Year BE 4-Year Longitudinal Synthesis)
CREATE TABLE career_guidance_records (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES student_profiles(id) ON DELETE RESTRICT,
    generated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    suggested_career_path VARCHAR(200) NOT NULL, -- e.g. 'Systems Software Engineer / Cloud Infrastructure'
    match_confidence_score NUMERIC(5, 2) NOT NULL,
    four_year_strengths_summary TEXT NOT NULL,
    persistent_gaps_summary TEXT NOT NULL,
    skill_gap_analysis_json JSONB NOT NULL,     -- JSON structure detailing required vs current competencies
    model_version VARCHAR(50) NOT NULL          -- e.g. 'LLM-SERVICE-V1' or 'DETERMINISTIC-V1'
);
```

### 2.7 Security & Compliance Audit Logging
```sql
-- Table: audit_logs
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    action_type VARCHAR(100) NOT NULL,          -- 'USER_CREATED', 'ACCOUNT_DEACTIVATED', 'GRADE_ENTERED'
    resource_type VARCHAR(100) NOT NULL,        -- 'STUDENT_PROFILE', 'SUBJECT_ENROLLMENT'
    resource_id VARCHAR(100),
    ip_address VARCHAR(45),
    details_json JSONB,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
```

---

## 3. Flyway Migration Execution Sequence

The migrations are organized into numbered, immutable scripts located in `backend/src/main/resources/db/migration/`:

1. `V1__init_auth_and_users.sql`: Creates `users`, `roles`, `user_roles`, and seeds initial default roles (`ROLE_STUDENT`, `ROLE_FACULTY`, `ROLE_ADMIN`).
2. `V2__academic_taxonomy_and_profiles.sql`: Creates `student_profiles`, `faculty_profiles`, `academic_years`, `semesters`, `subjects`, and `syllabus_topics`.
3. `V3__cohort_assignments_and_academic_records.sql`: Creates `faculty_cohort_assignments`, `academic_records`, and `subject_enrollments`.
4. `V4__diagnostic_quizzes_and_weak_topics.sql`: Creates `diagnostic_quizzes`, `diagnostic_questions`, and `student_weak_topics`.
5. `V5__microtasks_and_advisory_points.sql`: Creates `assigned_micro_tasks`, `reassessment_records`, and `advisory_points_ledger`.
6. `V6__learning_opportunities_and_career_guidance.sql`: Creates `learning_opportunities`, `student_opportunity_recommendations`, and `career_guidance_records`.
7. `V7__audit_logging_and_triggers.sql`: Creates `audit_logs` and automatic `updated_at` triggers.
8. `V8__seed_mock_option_b_cohort.sql`: Seeds realistic 4-year demo cohort data (Ananya Sharma, Prof. Rajiv Mehta, JIT admin).

---

## 4. Soft Deactivation Protocol

To guarantee compliance with higher education audit standards, hard deletes (`DELETE FROM users WHERE ...`) are strictly prohibited via application code.

When an Admin removes an account:
1. `users.is_active` is set to `FALSE`.
2. `users.deactivated_at` records the current timestamp.
3. `users.deactivation_reason` records the administrative rationale.
4. An entry is written to `audit_logs`.
5. The `CustomUserDetailsService` checks `is_active` during authentication; inactive accounts are immediately rejected with an `AccountStatusException`.
6. All historical academic records, diagnostic submissions, and advisory points remain fully intact for institutional analysis.
