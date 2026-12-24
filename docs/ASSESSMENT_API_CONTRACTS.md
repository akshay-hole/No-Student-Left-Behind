# REST API Specifications: Administrator Total System Control & Assessment Engine
## Project: No Student Left Behind
**Base Path:** `/api/v1`  
**Authentication:** HTTP Authorization Header `Bearer <JWT_TOKEN>`  
**Roles:** `ROLE_ADMIN`, `ROLE_DEPT_ADMIN`, `ROLE_FACULTY`, `ROLE_STUDENT`

---

## 1. Department & HOD Governance Endpoints

### 1.1 List All Departments
- **Endpoint:** `GET /api/v1/departments`
- **Access:** Public / All Authenticated
- **Response:** `200 OK`
```json
[
  {
    "id": 1,
    "name": "Computer Engineering",
    "code": "COMP",
    "description": "Department of Computer Engineering",
    "hodName": "Dr. Ramesh Kulkarni",
    "intakeCapacity": 120,
    "isActive": true
  }
]
```

### 1.2 Create Department
- **Endpoint:** `POST /api/v1/departments`
- **Access:** `ROLE_ADMIN`
- **Request Body:**
```json
{
  "name": "Artificial Intelligence & Machine Learning",
  "code": "AIML",
  "description": "Department of AI and Machine Learning",
  "intakeCapacity": 60,
  "hodName": "To be appointed"
}
```

### 1.3 Update Department
- **Endpoint:** `PUT /api/v1/departments/{id}`
- **Access:** `ROLE_ADMIN` or `ROLE_DEPT_ADMIN` (assigned to this department)
- **Request Body:**
```json
{
  "name": "Computer Engineering & Systems",
  "code": "COMP",
  "description": "Updated Department Profile",
  "intakeCapacity": 180
}
```

### 1.4 Soft-Archive / Deactivate Department
- **Endpoint:** `DELETE /api/v1/departments/{id}`
- **Access:** `ROLE_ADMIN`
- **Behavior:** Verifies that no active student profiles or enrolled subjects are blocked. Soft-deactivates `isActive = false`.

### 1.5 Appoint Head of Department (H.O.D.)
- **Endpoint:** `POST /api/v1/departments/{id}/hod`
- **Access:** `ROLE_ADMIN`
- **Request Body:**
```json
{
  "facultyId": 12,
  "startDate": "2026-06-01",
  "remarks": "Appointed for AY 2026-27 academic tenure"
}
```

### 1.6 View H.O.D. Appointment History
- **Endpoint:** `GET /api/v1/departments/{id}/hod/history`
- **Access:** `ROLE_ADMIN`, `ROLE_DEPT_ADMIN`, `ROLE_FACULTY`
- **Response:** List of historical HOD appointments with start/end dates and status (`ACTIVE`, `SUPERSEDED`).

---

## 2. Department Admin Scope Management

### 2.1 Assign Department Administrator
- **Endpoint:** `POST /api/v1/admin/department-admins`
- **Access:** `ROLE_ADMIN`
- **Request Body:**
```json
{
  "userId": 25,
  "departmentId": 1
}
```

### 2.2 List Department Admins
- **Endpoint:** `GET /api/v1/admin/department-admins`
- **Access:** `ROLE_ADMIN`

---

## 3. Subject & Versioned Syllabus Endpoints

### 3.1 List Subjects
- **Endpoint:** `GET /api/v1/subjects`
- **Query Params:** `?department=Computer Engineering&semesterNumber=5`
- **Access:** All Authenticated

### 3.2 Create Subject with Syllabus Units
- **Endpoint:** `POST /api/v1/subjects`
- **Access:** `ROLE_ADMIN`, `ROLE_DEPT_ADMIN` (assigned department only)
- **Request Body:**
```json
{
  "code": "CS505",
  "name": "Cloud Computing & DevOps",
  "department": "Computer Engineering",
  "semesterNumber": 5,
  "credits": 4,
  "category": "THEORY",
  "topicTitles": [
    "Unit 1: Cloud Architecture & Service Models",
    "Unit 2: Virtualization & Hypervisors",
    "Unit 3: Containerization & Docker",
    "Unit 4: Kubernetes Cluster Orchestration",
    "Unit 5: CI/CD Pipelines & Infrastructure as Code",
    "Unit 6: Cloud Security & Serverless"
  ]
}
```

### 3.3 Update Subject Details & Syllabus Units
- **Endpoint:** `PUT /api/v1/subjects/{id}`
- **Access:** `ROLE_ADMIN`, `ROLE_DEPT_ADMIN` (assigned department only)

### 3.4 Soft-Deactivate Subject
- **Endpoint:** `DELETE /api/v1/subjects/{id}`
- **Access:** `ROLE_ADMIN`, `ROLE_DEPT_ADMIN` (assigned department only)

---

## 4. Assessment schemes and components

Administrators and department administrators can configure subjects within their authorized scope. The published scheme is available to authorized readers. Paths below are relative to `/api/v1`.

| Operation | Path | Behavior |
| --- | --- | --- |
| GET | `/assessments/schemes/published?subjectId={id}` | Returns the published scheme with ordered component definitions. Use active entries only for grading and entry. |
| POST | `/assessments/schemes` | Creates an empty scheme for a subject. |
| POST | `/assessments/schemes/{schemeId}/components` | Adds a component. |
| PUT | `/assessments/components/{id}` | Changes the name, category, marks, weight, mandatory flag or active state. The code stays fixed. |
| DELETE | `/assessments/components/{id}` | Deactivates the component. Stored marks remain in the database. |

### Scheme input

Supply `subjectId`, `schemeName`, `academicYear`, `calculationMethod`, `overallPassingPercentage` and `remediationThresholdPercentage`. The two percentages must be between 0 and 100. The supported calculation methods are `RAW_SUM` and `WEIGHTED_PERCENTAGE`. The total comes from active components. A new scheme defaults to published.

### Component input

Supply `componentCode`, `displayName`, `category`, `maxRawMarks`, `weightagePercent`, `passingMarks` and `isMandatory`. Component codes are normalized to uppercase and limited to 50 characters. The maximum must be positive and passing marks must be between zero and the maximum.

### Faculty and student clients

Send the selected component code as `examType` for marks, exam tracker and test-linked assignments. Mark entry derives the maximum from the published component. An optional `maxMarks` that differs from the stored maximum causes the request to fail. Reload the scheme before retrying.

Read the `components` array on each grade-sheet row or transcript course. Fixed exam fields have been removed. See [grading rules and existing data](ASSESSMENT_RULES_AND_GRADE_CALCULATION.md).
