# RESTful API Contracts Specification

## Project: No Student Left Behind
**A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System**  
**Document Version:** 1.0.0  
**Base URL:** `/api/v1`  
**Security Scheme:** HTTP Bearer JSON Web Token (JWT)  
**Error Standard:** RFC 7807 (Problem Details for HTTP APIs)  

---

## 1. Authentication & Session Endpoints

### 1.1 Authenticate User (Login)
* **Method & Route:** `POST /api/v1/auth/login`
* **Access Control:** Public
* **Request Payload:**
  ```json
  {
    "username": "2023-AIDS-042",
    "password": "Password123!"
  }
  ```
* **Success Response (200 OK):**
  ```json
  {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "d748fbb2-7f9e-4a66-9b87-19a9d20c5d2e",
    "tokenType": "Bearer",
    "expiresIn": 900,
    "user": {
      "id": 1042,
      "username": "2023-AIDS-042",
      "email": "ananya.sharma@jit.edu.in",
      "firstName": "Ananya",
      "lastName": "Sharma",
      "role": "ROLE_STUDENT",
      "studentProfile": {
        "rollNumber": "2023-AIDS-042",
        "branch": "Computer Engineering",
        "currentYear": "TE",
        "currentSemester": 5
      }
    }
  }
  ```
* **Error Response (401 Unauthorized):**
  ```json
  {
    "type": "https://jit.edu.in/errors/invalid-credentials",
    "title": "Authentication Failed",
    "status": 401,
    "detail": "Invalid username or password provided."
  }
  ```

### 1.2 Get Authenticated Profile (`/me`)
* **Method & Route:** `GET /api/v1/auth/me`
* **Access Control:** Authenticated (`ROLE_STUDENT`, `ROLE_FACULTY`, `ROLE_ADMIN`)
* **Success Response (200 OK):** Current user object with role-specific profile attached.

### 1.3 Refresh Access Token
* **Method & Route:** `POST /api/v1/auth/refresh`
* **Access Control:** Public (Valid Refresh Token Header/Body)
* **Request Payload:** `{ "refreshToken": "d748fbb2-7f9e-4a66-9b87-19a9d20c5d2e" }`
* **Success Response (200 OK):** New `accessToken` and expiration metadata.

---

## 2. Student Dashboard & Academic Endpoints

### 2.1 Fetch Student Dashboard Overview
* **Method & Route:** `GET /api/v1/students/dashboard`
* **Access Control:** `ROLE_STUDENT` (Auto-scoped to authenticated student)
* **Success Response (200 OK):**
  ```json
  {
    "student": {
      "name": "Ananya Sharma",
      "initials": "AS",
      "branch": "BE Computer Engineering",
      "year": "TE (2025 - 26)",
      "dateStr": "TUE, 12 NOV 2025"
    },
    "metrics": {
      "subjectsCount": 6,
      "topicsMastered": 24,
      "totalTopics": 36,
      "pendingTasksCount": 4,
      "overallProgressPercent": 68
    },
    "skillProfile": [
      { "skill": "DSA", "studentScore": 78, "deptAverage": 65, "fullMark": 100 },
      { "skill": "DBMS", "studentScore": 62, "deptAverage": 70, "fullMark": 100 },
      { "skill": "Operating Systems", "studentScore": 71, "deptAverage": 68, "fullMark": 100 },
      { "skill": "Computer Networks", "studentScore": 55, "deptAverage": 62, "fullMark": 100 },
      { "skill": "Mathematics", "studentScore": 66, "deptAverage": 60, "fullMark": 100 },
      { "skill": "Problem Solving", "studentScore": 82, "deptAverage": 74, "fullMark": 100 }
    ],
    "improvementAreas": [
      { "id": 1, "name": "DBMS – Normalization", "percentage": 35, "rootCause": "3NF & BCNF Decomposition proofs" },
      { "id": 2, "name": "Computer Networks – OSI Model", "percentage": 42, "rootCause": "Data Link & Transport layer protocols" },
      { "id": 3, "name": "Operating Systems – Scheduling", "percentage": 48, "rootCause": "Multi-level feedback queues & preemption" },
      { "id": 4, "name": "Mathematics – Probability", "percentage": 52, "rootCause": "Bayes Theorem & Joint Distributions" }
    ],
    "upcomingTasks": [
      { "id": "t1", "date": "12 Nov", "task": "DBMS Quiz - Unit 3", "type": "Diagnostic", "status": "Pending" },
      { "id": "t2", "date": "13 Nov", "task": "OS Practice Set", "type": "Assigned", "status": "Pending" }
    ],
    "learningOpportunities": [
      { "id": "opp1", "provider": "NPTEL", "title": "Database Management Systems", "details": "8 week course · IIT Kharagpur", "url": "https://nptel.ac.in" }
    ]
  }
  ```

### 2.2 Toggle Micro-Task Status
* **Method & Route:** `PATCH /api/v1/students/tasks/{taskId}/status`
* **Access Control:** `ROLE_STUDENT` (Owner verified)
* **Request Payload:** `{ "status": "COMPLETED" }`
* **Success Response (200 OK):**
  ```json
  {
    "taskId": "t2",
    "status": "COMPLETED",
    "completedAt": "2026-10-12T14:32:00Z",
    "pointsAwarded": 15,
    "updatedTotalAdvisoryPoints": 355
  }
  ```

### 2.3 Submit Diagnostic Quiz
* **Method & Route:** `POST /api/v1/diagnostics/submit`
* **Access Control:** `ROLE_STUDENT`
* **Request Payload:**
  ```json
  {
    "quizId": 302,
    "answers": [
      { "questionId": 1201, "selectedOption": "B" },
      { "questionId": 1202, "selectedOption": "A" }
    ]
  }
  ```
* **Success Response (200 OK):**
  ```json
  {
    "quizId": 302,
    "scorePercentage": 58,
    "identifiedWeakTopics": [
      {
        "topicId": 45,
        "topicTitle": "Transport Layer Flow Control",
        "masteryScore": 40,
        "assignedMicroTaskId": "t98",
        "taskTitle": "Sliding Window Protocol Drill"
      }
    ]
  }
  ```

---

## 3. Faculty Dashboard & Cohort Endpoints

### 3.1 Fetch Faculty Dashboard Overview
* **Method & Route:** `GET /api/v1/faculty/dashboard`
* **Access Control:** `ROLE_FACULTY`
* **Query Parameters:** `?batch=TE_COMP_DIV_B&semester=5`
* **Success Response (200 OK):**
  ```json
  {
    "cohortSummary": {
      "totalMentees": 64,
      "atRiskCount": 7,
      "classAverageAttendance": 84.2,
      "diagnosticCompletionRate": 90.6
    },
    "atRiskAlerts": [
      {
        "studentId": 1018,
        "rollNumber": "2023-AIDS-018",
        "name": "Rohan Deshmukh",
        "attendance": 68.0,
        "failingTopicsCount": 4,
        "riskFactors": ["Low Attendance (<75%)", "Persistent Pointers Deficit"]
      }
    ],
    "weakTopicClusters": [
      { "topic": "Normalization & BCNF Decomposition", "failingPercentage": 58 },
      { "topic": "Pointers & Virtual Memory Pages", "failingPercentage": 49 }
    ]
  }
  ```

### 3.2 List Authorized Students Roster
* **Method & Route:** `GET /api/v1/faculty/students`
* **Access Control:** `ROLE_FACULTY`
* **Query Parameters:** `?page=0&size=20&search=sharma&year=TE&status=ALL`
* **Success Response (200 OK):** Paginated array of students with attendance, weak topics count, points, and academic status.

### 3.3 Register New Student (Faculty Action)
* **Method & Route:** `POST /api/v1/faculty/students`
* **Access Control:** `ROLE_FACULTY`
* **Request Payload:**
  ```json
  {
    "rollNumber": "2023-AIDS-065",
    "firstName": "Pooja",
    "lastName": "Kulkarni",
    "email": "pooja.kulkarni@jit.edu.in",
    "branch": "Computer Engineering",
    "year": "TE",
    "semester": 5,
    "division": "B"
  }
  ```
* **Success Response (201 Created):**
  ```json
  {
    "studentId": 1065,
    "userId": 2088,
    "rollNumber": "2023-AIDS-065",
    "message": "Student successfully registered and assigned to your mentee cohort."
  }
  ```

---

## 4. Admin Governance & User Management Endpoints

### 4.1 Fetch Institutional Admin Overview
* **Method & Route:** `GET /api/v1/admin/dashboard`
* **Access Control:** `ROLE_ADMIN`
* **Success Response (200 OK):**
  ```json
  {
    "stats": {
      "totalStudents": 1420,
      "activeFaculty": 78,
      "systemHealthPercent": 99.8,
      "deactivatedAccounts": 12
    },
    "recentAuditEvents": [
      {
        "id": 501,
        "timestamp": "2026-10-12T10:15:00Z",
        "action": "STUDENT_REGISTERED",
        "performedBy": "Prof. Rajiv Mehta (Emp: EMP0812)",
        "targetResource": "Student 2023-AIDS-065"
      }
    ]
  }
  ```

### 4.2 Register Faculty Member (Admin Only)
* **Method & Route:** `POST /api/v1/admin/users/faculty`
* **Access Control:** `ROLE_ADMIN`
* **Request Payload:**
  ```json
  {
    "employeeCode": "EMP0920",
    "firstName": "Dr. Sunita",
    "lastName": "Rao",
    "email": "sunita.rao@jit.edu.in",
    "department": "Computer Engineering",
    "designation": "Professor & Head of Department",
    "password": "InitialSecurePassword123!"
  }
  ```
* **Success Response (201 Created):** `{ "facultyId": 82, "status": "ACTIVE" }`

### 4.3 Safe Deactivate Account (Soft-Delete)
* **Method & Route:** `PATCH /api/v1/admin/users/{userId}/status`
* **Access Control:** `ROLE_ADMIN`
* **Request Payload:**
  ```json
  {
    "isActive": false,
    "reasonCode": "STUDENT_TRANSFER",
    "administrativeNotes": "Student transferred to external university. Academic history preserved for transcript generation."
  }
  ```
* **Success Response (200 OK):**
  ```json
  {
    "userId": 1042,
    "isActive": false,
    "deactivatedAt": "2026-10-12T15:00:00Z",
    "message": "User account deactivated. Academic records preserved."
  }
  ```

---

## 5. Uniform Error Handling (RFC 7807 Problem Details)

All exceptions return standard JSON representations:

```json
{
  "type": "https://jit.edu.in/errors/forbidden-resource",
  "title": "Access Denied",
  "status": 403,
  "detail": "User lacks required role or cohort authorization to inspect this student record.",
  "instance": "/api/v1/students/1018/detailed-profile",
  "timestamp": "2026-10-12T15:04:12Z"
}
```
