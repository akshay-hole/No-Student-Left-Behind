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

## 4. Dynamic Assessment Schemes & Component Weightages

### 4.1 Get Published Scheme for Course
- **Endpoint:** `GET /api/v1/assessments/schemes/published?subjectId={id}`
- **Access:** `ROLE_ADMIN`, `ROLE_DEPT_ADMIN`, `ROLE_FACULTY`, `ROLE_STUDENT`
- **Response:**
```json
{
  "schemeId": 10,
  "subjectId": 51,
  "subjectCode": "CS501",
  "subjectName": "Operating Systems",
  "calculationMethod": "RAW_SUM",
  "totalMaxMarks": 100.0,
  "passingPercentage": 40.0,
  "components": [
    {
      "id": 1,
      "componentCode": "UNIT_TEST_1",
      "displayName": "Unit Test 1 (UT-1)",
      "category": "THEORY_INTERNAL",
      "maxRawMarks": 25.0,
      "weightagePercent": 15.0,
      "passingMarks": 12.5,
      "isMandatory": true
    },
    {
      "id": 2,
      "componentCode": "IN_SEM",
      "displayName": "In-Semester Examination (In-Sem)",
      "category": "THEORY_INTERNAL",
      "maxRawMarks": 30.0,
      "weightagePercent": 30.0,
      "passingMarks": 12.0,
      "isMandatory": true
    },
    {
      "id": 3,
      "componentCode": "UNIT_TEST_2",
      "displayName": "Unit Test 2 (UT-2)",
      "category": "THEORY_INTERNAL",
      "maxRawMarks": 25.0,
      "weightagePercent": 15.0,
      "passingMarks": 12.5,
      "isMandatory": true
    },
    {
      "id": 4,
      "componentCode": "PRACTICAL",
      "displayName": "Practical Lab Examination",
      "category": "PRACTICAL_VIVA",
      "maxRawMarks": 25.0,
      "weightagePercent": 20.0,
      "passingMarks": 12.5,
      "isMandatory": true
    },
    {
      "id": 5,
      "componentCode": "ORAL_VIVA",
      "displayName": "Oral / Viva Voce Examination",
      "category": "PRACTICAL_VIVA",
      "maxRawMarks": 25.0,
      "weightagePercent": 20.0,
      "passingMarks": 12.5,
      "isMandatory": true
    }
  ]
}
```

### 4.2 Create or Customize Assessment Component
- **Endpoint:** `POST /api/v1/assessments/schemes/{schemeId}/components`
- **Access:** `ROLE_ADMIN`, `ROLE_DEPT_ADMIN` (assigned department only)
- **Request Body:**
```json
{
  "componentCode": "ORAL_VIVA",
  "displayName": "Oral / Viva Voce Examination",
  "category": "PRACTICAL_VIVA",
  "maxRawMarks": 25.0,
  "weightagePercent": 20.0,
  "passingMarks": 12.5,
  "isMandatory": true
}
```

### 4.3 Update Assessment Component Weightage
- **Endpoint:** `PUT /api/v1/assessments/components/{id}`
- **Access:** `ROLE_ADMIN`, `ROLE_DEPT_ADMIN` (assigned department only)
- **Request Body:**
```json
{
  "displayName": "Oral / Viva Voce Examination",
  "maxRawMarks": 30.0,
  "passingMarks": 15.0
}
```
