# Academic Data Model & Relational Architecture Specification
## Project: No Student Left Behind
**Engine:** PostgreSQL 16+ / Hibernate JPA (ddl-auto: update forward compatible)  
**Scope:** Collegiate Multi-Department Academic Hierarchy & Dynamic Assessment Taxonomy

---

## 1. Relational Entity Relationship (ER) Diagram

```mermaid
erDiagram
    INSTITUTIONS ||--o{ DEPARTMENTS : contains
    DEPARTMENTS ||--o{ HOD_APPOINTMENTS : appoints
    FACULTY_PROFILES ||--o{ HOD_APPOINTMENTS : assigned_to
    
    USERS ||--o{ DEPARTMENT_ADMIN_ASSIGNMENTS : assigned_as_admin
    DEPARTMENTS ||--o{ DEPARTMENT_ADMIN_ASSIGNMENTS : scoped_to
    
    DEPARTMENTS ||--o{ SUBJECTS : offers
    SEMESTERS ||--o{ SUBJECTS : organizes
    
    SUBJECTS ||--o{ SYLLABUS_VERSIONS : versioned_as
    SYLLABUS_VERSIONS ||--|{ SYLLABUS_TOPICS : contains_units
    
    SUBJECTS ||--o{ ASSESSMENT_SCHEMES : governs
    ASSESSMENT_SCHEMES ||--|{ ASSESSMENT_COMPONENTS : configures
    
    ASSESSMENT_COMPONENTS ||--o{ EXAM_ASSESSMENT_SCORES : graded_under
    STUDENT_PROFILES ||--o{ EXAM_ASSESSMENT_SCORES : receives
    SYLLABUS_TOPICS ||--o{ EXAM_ASSESSMENT_SCORES : tested_on
    FACULTY_PROFILES ||--o{ EXAM_ASSESSMENT_SCORES : evaluates
```

---

## 2. Table Specifications & Constraints

### 2.1 Department & Governance Management

#### Table: `departments`
Stores academic departments (e.g., Computer Engineering, Information Technology, AI & Data Science).
```sql
CREATE TABLE departments (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,                -- e.g. 'COMP', 'IT', 'AIDS'
    name VARCHAR(150) NOT NULL UNIQUE,               -- e.g. 'Computer Engineering'
    description VARCHAR(255),
    hod_name VARCHAR(100),                           -- Cached current HOD display name
    intake_capacity INT NOT NULL DEFAULT 120,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,         -- Soft-archive toggle
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_dept_code ON departments(code);
```

#### Table: `hod_appointments`
Maintains official Head of Department appointment tenures with audit and replacement history.
```sql
CREATE TABLE hod_appointments (
    id BIGSERIAL PRIMARY KEY,
    department_id BIGINT NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    faculty_id BIGINT NOT NULL REFERENCES faculty_profiles(id) ON DELETE RESTRICT,
    appointed_by_user_id BIGINT NOT NULL REFERENCES users(id),
    start_date DATE NOT NULL,
    end_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',    -- 'ACTIVE', 'RELIEVED', 'SUPERSEDED'
    remarks VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_hod_dept_status ON hod_appointments(department_id, status);
```

#### Table: `department_admin_assignments`
Enables `ROLE_DEPT_ADMIN` users with access strictly scoped to designated department(s).
```sql
CREATE TABLE department_admin_assignments (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    department_id BIGINT NOT NULL REFERENCES departments(id) ON DELETE RESTRICT,
    granted_by_user_id BIGINT NOT NULL REFERENCES users(id),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',    -- 'ACTIVE', 'REVOKED'
    assigned_at TIMESTAMP NOT NULL DEFAULT NOW(),
    revoked_at TIMESTAMP,
    UNIQUE (user_id, department_id, status)
);
CREATE INDEX idx_dept_admin_lookup ON department_admin_assignments(user_id, status);
```

---

### 2.2 Academic Offerings & Versioned Syllabus

#### Table: `subjects`
```sql
CREATE TABLE subjects (
    id BIGSERIAL PRIMARY KEY,
    department_id BIGINT REFERENCES departments(id),
    department VARCHAR(100) NOT NULL,
    semester_id INT NOT NULL REFERENCES semesters(id) ON DELETE RESTRICT,
    code VARCHAR(50) NOT NULL UNIQUE,                -- e.g. 'CS501'
    name VARCHAR(150) NOT NULL,                      -- e.g. 'Operating Systems'
    credits INT NOT NULL DEFAULT 4 CHECK (credits >= 1 AND credits <= 12),
    category VARCHAR(30) NOT NULL DEFAULT 'THEORY',  -- 'THEORY', 'PRACTICAL', 'INTEGRATED', 'PROJECT'
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED', -- 'DRAFT', 'PUBLISHED', 'ARCHIVED'
    curriculum_pattern VARCHAR(50) DEFAULT 'Autonomous 2024',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_subject_dept_sem ON subjects(department, semester_id);
```

#### Table: `syllabus_topics`
```sql
CREATE TABLE syllabus_topics (
    id BIGSERIAL PRIMARY KEY,
    subject_id BIGINT NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    unit_number INT NOT NULL CHECK (unit_number BETWEEN 1 AND 10),
    title VARCHAR(200) NOT NULL,
    learning_outcomes TEXT,
    planned_hours INT DEFAULT 8,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (subject_id, unit_number)
);
CREATE INDEX idx_syllabus_subject ON syllabus_topics(subject_id);
```

---

### 2.3 Dynamic Assessment Schemes & Component Taxonomy

#### Table: `assessment_schemes`
Stores evaluation schemes for courses.
```sql
CREATE TABLE assessment_schemes (
    id BIGSERIAL PRIMARY KEY,
    subject_id BIGINT NOT NULL REFERENCES subjects(id) ON DELETE RESTRICT,
    scheme_name VARCHAR(150) NOT NULL,               -- e.g. 'Autonomous CIE + ESE Evaluation Pattern 2025'
    academic_year VARCHAR(20) NOT NULL DEFAULT 'AY 2025-2026',
    calculation_method VARCHAR(30) NOT NULL DEFAULT 'RAW_SUM', -- 'RAW_SUM', 'WEIGHTED_PERCENTAGE', 'BEST_OF_N'
    total_max_marks DOUBLE PRECISION NOT NULL DEFAULT 100.0,
    overall_passing_percentage DOUBLE PRECISION NOT NULL DEFAULT 40.0,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED', -- 'DRAFT', 'PUBLISHED', 'ARCHIVED'
    created_by_user_id BIGINT REFERENCES users(id),
    published_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
```

#### Table: `assessment_components`
Stores individual evaluation tests, tests, or viva requirements.
```sql
CREATE TABLE assessment_components (
    id BIGSERIAL PRIMARY KEY,
    scheme_id BIGINT NOT NULL REFERENCES assessment_schemes(id) ON DELETE CASCADE,
    component_code VARCHAR(50) NOT NULL,             -- 'UNIT_TEST_1', 'IN_SEM', 'PRACTICAL', 'ORAL_VIVA', 'TERM_WORK'
    display_name VARCHAR(150) NOT NULL,              -- e.g. 'Unit Test 1 (UT-1)'
    category VARCHAR(40) NOT NULL,                   -- 'THEORY_INTERNAL', 'PRACTICAL_VIVA', 'TERM_WORK', 'SUMMATIVE'
    max_raw_marks DOUBLE PRECISION NOT NULL CHECK (max_raw_marks > 0),
    weightage_percent DOUBLE PRECISION NOT NULL DEFAULT 0.0 CHECK (weightage_percent >= 0),
    passing_marks DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    is_mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    sequence_order INT NOT NULL DEFAULT 1,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (scheme_id, component_code)
);
CREATE INDEX idx_component_scheme ON assessment_components(scheme_id);
```

#### Table: `exam_assessment_scores` (Existing & Enhanced)
```sql
CREATE TABLE exam_assessment_scores (
    id BIGSERIAL PRIMARY KEY,
    student_profile_id BIGINT NOT NULL REFERENCES student_profiles(id),
    subject_id BIGINT NOT NULL REFERENCES subjects(id),
    syllabus_topic_id BIGINT NOT NULL REFERENCES syllabus_topics(id),
    evaluator_faculty_id BIGINT REFERENCES faculty_profiles(id),
    component_id BIGINT REFERENCES assessment_components(id), -- Link to dynamic component
    exam_type VARCHAR(50) NOT NULL,                           -- Code for backward compatibility
    max_marks DOUBLE PRECISION NOT NULL,
    obtained_marks DOUBLE PRECISION NOT NULL,
    percentage DOUBLE PRECISION NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCORED',             -- 'SCORED', 'ABSENT', 'EXEMPT', 'PENDING'
    exam_date DATE,
    academic_year VARCHAR(20) DEFAULT 'AY 2025-2026',
    remarks VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_exam_scores_lookup ON exam_assessment_scores(student_profile_id, subject_id, exam_type);
```
