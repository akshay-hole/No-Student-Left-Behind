// Comprehensive Test Script for 100-User Database & All Existing Functionalities
const http = require('http');

function request(options, data = null) {
  return new Promise((resolve, reject) => {
    const req = http.request(options, (res) => {
      let body = '';
      res.on('data', (chunk) => (body += chunk));
      res.on('end', () => {
        try {
          const parsed = body ? JSON.parse(body) : {};
          resolve({ status: res.statusCode, headers: res.headers, data: parsed });
        } catch (e) {
          resolve({ status: res.statusCode, headers: res.headers, raw: body });
        }
      });
    });
    req.on('error', reject);
    if (data) {
      req.write(typeof data === 'string' ? data : JSON.stringify(data));
    }
    req.end();
  });
}

async function login(username, password = 'password123') {
  const res = await request(
    {
      hostname: 'localhost',
      port: 8080,
      path: '/api/v1/auth/login',
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
    },
    { username, password }
  );
  return res.data;
}

async function runTests() {
  console.log('================================================================');
  console.log('       TESTING ALL EXISTING FUNCTIONALITIES WITH 100 USERS      ');
  console.log('================================================================\n');

  let passed = 0;
  let failed = 0;

  function assert(condition, name, details = '') {
    if (condition) {
      console.log(`[PASS] ${name} ${details ? '-> ' + details : ''}`);
      passed++;
    } else {
      console.error(`[FAIL] ${name} ${details ? '-> ' + details : ''}`);
      failed++;
    }
  }

  // --- 1. TEST AUTHENTICATION FOR ALL 3 ROLES ---
  console.log('--- 1. Testing Logins Across Roles ---');
  
  // Admin Login
  const adminAuth = await login('admin');
  assert(adminAuth.token && adminAuth.roles?.includes('ROLE_ADMIN'), 'Admin Login (admin)', `Token acquired, Roles: ${adminAuth.roles}`);

  // Faculty Logins
  const kulkarniAuth = await login('prof.kulkarni');
  assert(kulkarniAuth.token && kulkarniAuth.roles?.includes('ROLE_FACULTY'), 'Faculty Login (prof.kulkarni)', `Name: Dr. Ramesh Kulkarni`);

  const mehtaAuth = await login('prof.mehta');
  assert(mehtaAuth.token && mehtaAuth.roles?.includes('ROLE_FACULTY'), 'Faculty Login (prof.mehta)', `Name: Dr. Pooja Mehta`);

  const joshiAuth = await login('prof.joshi');
  assert(joshiAuth.token && joshiAuth.roles?.includes('ROLE_FACULTY'), 'Faculty Login (prof.joshi - Robotics)', `Name: Dr. Vivek Joshi`);

  // Student Logins
  const ananyaAuth = await login('ananya');
  assert(ananyaAuth.token && ananyaAuth.roles?.includes('ROLE_STUDENT'), 'Student Login (ananya - TE Comp)', `Roll: ${ananyaAuth.rollNumber}`);

  const rohitAuth = await login('rohit_v');
  assert(rohitAuth.token && rohitAuth.roles?.includes('ROLE_STUDENT'), 'Student Login (rohit_v - SE Comp)', `Roll: ${rohitAuth.rollNumber}`);

  const akshayAuth = await login('akshay_h');
  assert(akshayAuth.token && akshayAuth.roles?.includes('ROLE_STUDENT'), 'Student Login (akshay_h - TE Robo)', `Roll: ${akshayAuth.rollNumber}`);

  // --- 2. TEST ADMIN DASHBOARD & USER MANAGEMENT ---
  console.log('\n--- 2. Testing Admin Endpoints ---');
  const adminDash = await request({
    hostname: 'localhost',
    port: 8080,
    path: '/api/v1/admin/dashboard',
    method: 'GET',
    headers: { Authorization: `Bearer ${adminAuth.token}` },
  });
  assert(adminDash.data.totalUsers === 100, 'Admin Dashboard Total Users', `Total: ${adminDash.data.totalUsers}`);
  assert(adminDash.data.activeFaculty === 10, 'Admin Dashboard Active Faculty', `Faculty: ${adminDash.data.activeFaculty}`);
  assert(adminDash.data.totalStudents === 89, 'Admin Dashboard Total Students', `Students: ${adminDash.data.totalStudents}`);

  const deptsRes = await request({
    hostname: 'localhost',
    port: 8080,
    path: '/api/v1/admin/departments',
    method: 'GET',
    headers: { Authorization: `Bearer ${adminAuth.token}` },
  });
  assert(Array.isArray(deptsRes.data) && deptsRes.data.length === 5, 'Admin Departments Count', `5 Departments: ${deptsRes.data.map(d => d.code).join(', ')}`);

  const usersRes = await request({
    hostname: 'localhost',
    port: 8080,
    path: '/api/v1/admin/users',
    method: 'GET',
    headers: { Authorization: `Bearer ${adminAuth.token}` },
  });
  assert(Array.isArray(usersRes.data) && usersRes.data.length === 100, 'Admin All Users List', `Found ${usersRes.data.length} users registered in DB`);

  // --- 3. TEST FACULTY TEACHING ALLOCATIONS & COHORTS ---
  console.log('\n--- 3. Testing Faculty Allocations & Cohorts ---');
  const kulkarniSubjects = await request({
    hostname: 'localhost',
    port: 8080,
    path: '/api/v1/faculty/my-subjects',
    method: 'GET',
    headers: { Authorization: `Bearer ${kulkarniAuth.token}` },
  });
  assert(Array.isArray(kulkarniSubjects.data) && kulkarniSubjects.data.length >= 3, 'Prof Kulkarni Assigned Subjects', `${kulkarniSubjects.data.map(s => s.subjectCode).join(', ')}`);

  const osSubject = kulkarniSubjects.data.find(s => s.subjectCode === 'CS501');
  assert(!!osSubject, 'Find CS501 Operating Systems subject', `ID: ${osSubject?.subjectId}`);

  // Get Cohort students for CS501
  const cohortRes = await request({
    hostname: 'localhost',
    port: 8080,
    path: `/api/v1/faculty/students-by-subject/${osSubject.subjectId}`,
    method: 'GET',
    headers: { Authorization: `Bearer ${kulkarniAuth.token}` },
  });
  assert(Array.isArray(cohortRes.data) && cohortRes.data.length > 0, 'Cohort Students for CS501', `Found ${cohortRes.data.length} students enrolled`);

  // Check Grade Sheet for CS501
  const gradeSheetRes = await request({
    hostname: 'localhost',
    port: 8080,
    path: `/api/v1/faculty/grade-sheet/${osSubject.subjectId}`,
    method: 'GET',
    headers: { Authorization: `Bearer ${kulkarniAuth.token}` },
  });
  assert(gradeSheetRes.status === 200 && gradeSheetRes.data.subjectCode === 'CS501', 'Faculty Grade Sheet for CS501', `Enrolled Students: ${gradeSheetRes.data.students?.length}`);

  // Check Topics for CS501
  const topicsRes = await request({
    hostname: 'localhost',
    port: 8080,
    path: `/api/v1/subjects/${osSubject.subjectId}/topics`,
    method: 'GET',
    headers: { Authorization: `Bearer ${kulkarniAuth.token}` },
  });
  assert(Array.isArray(topicsRes.data) && topicsRes.data.length === 5, 'Syllabus Topics for CS501', `5 Units: ${topicsRes.data.map(t => t.unitNumber).join(', ')}`);

  // --- 4. TEST MARKS RECORDING & REMEDIATION PIPELINE ---
  console.log('\n--- 4. Testing Marks Recording & AI Remediation Pipeline ---');
  const ananyaStudent = cohortRes.data.find(s => s.username === 'ananya') || cohortRes.data[0];
  const testTopic = topicsRes.data[1]; // Unit 2

  const marksPayload = {
    subjectId: osSubject.subjectId,
    topicId: testTopic.id,
    examType: 'IN_SEM',
    maxMarks: 25.0,
    academicYear: 'AY 2025-2026',
    entries: [
      {
        studentProfileId: ananyaStudent.id,
        obtainedMarks: 9.0, // 36% -> Triggers remediation!
        remarks: 'Struggling with Banker Algorithm and Deadlock state calculation',
      },
    ],
  };

  const marksRes = await request(
    {
      hostname: 'localhost',
      port: 8080,
      path: '/api/v1/faculty/marks',
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${kulkarniAuth.token}`,
      },
    },
    marksPayload
  );
  assert(marksRes.status === 200 && marksRes.data.success, 'Record In-Sem Marks for Student', `Processed: ${marksRes.data.processedCount}, RemediationTriggered: ${marksRes.data.remediationTriggeredCount}`);

  // Test repeat marks submission (Upsert test - should not produce duplicate key error)
  const repeatMarksPayload = {
    subjectId: osSubject.subjectId,
    topicId: testTopic.id,
    examType: 'IN_SEM',
    maxMarks: 25.0,
    academicYear: 'AY 2025-2026',
    entries: [
      {
        studentProfileId: ananyaStudent.id,
        obtainedMarks: 22.0, // 88% -> Improvement!
        remarks: 'Substantial improvement after remedial drill',
      },
    ],
  };

  const repeatMarksRes = await request(
    {
      hostname: 'localhost',
      port: 8080,
      path: '/api/v1/faculty/marks',
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${kulkarniAuth.token}`,
      },
    },
    repeatMarksPayload
  );
  assert(repeatMarksRes.status === 200 && repeatMarksRes.data.success, 'Marks Upsert/Update (No 500 error)', `Updated to 22/25 (88%)`);

  // --- 5. TEST STUDENT DASHBOARD & TRANSCRIPT ---
  console.log('\n--- 5. Testing Student Dashboard & Transcript ---');
  
  // Student Dashboard Summary
  const dashSummaryRes = await request({
    hostname: 'localhost',
    port: 8080,
    path: `/api/v1/dashboard/summary?studentProfileId=${ananyaStudent.id}`,
    method: 'GET',
    headers: { Authorization: `Bearer ${ananyaAuth.token}` },
  });
  assert(dashSummaryRes.status === 200 && dashSummaryRes.data.studentName, 'Student Dashboard Summary', `Name: ${dashSummaryRes.data.studentName}, CGPA: ${dashSummaryRes.data.cgpa}`);

  // Student Transcript
  const transcriptRes = await request({
    hostname: 'localhost',
    port: 8080,
    path: `/api/v1/students/transcript?studentProfileId=${ananyaStudent.id}`,
    method: 'GET',
    headers: { Authorization: `Bearer ${ananyaAuth.token}` },
  });
  assert(transcriptRes.status === 200 && transcriptRes.data.studentName, 'Student Transcript Loaded', `Student: ${transcriptRes.data.studentName}, Assessments: ${transcriptRes.data.assessments?.length || 0}`);

  // Student Remedial Tasks
  const tasksRes = await request({
    hostname: 'localhost',
    port: 8080,
    path: `/api/v1/tasks?studentProfileId=${ananyaStudent.id}`,
    method: 'GET',
    headers: { Authorization: `Bearer ${ananyaAuth.token}` },
  });
  assert(Array.isArray(tasksRes.data) && tasksRes.data.length > 0, 'Student Pending Tasks', `Tasks Count: ${tasksRes.data.length}`);

  // Test Task Status Update (Completion)
  if (tasksRes.data.length > 0) {
    const taskId = tasksRes.data[0].id;
    const taskUpdateRes = await request(
      {
        hostname: 'localhost',
        port: 8080,
        path: `/api/v1/tasks/${taskId}/status`,
        method: 'PATCH',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${ananyaAuth.token}`,
        },
      },
      { status: 'COMPLETED' }
    );
    assert(taskUpdateRes.status === 200 && taskUpdateRes.data.status === 'COMPLETED', 'Task Marked COMPLETED', `Task #${taskId}: ${taskUpdateRes.data.title}`);
  }

  // Remedial Diagnostic Questions
  const remedialQRes = await request({
    hostname: 'localhost',
    port: 8080,
    path: `/api/v1/assessments/remedial-questions?topicId=${testTopic.id}`,
    method: 'GET',
    headers: { Authorization: `Bearer ${ananyaAuth.token}` },
  });
  assert(Array.isArray(remedialQRes.data) && remedialQRes.data.length > 0, 'AI Remedial Questions Generated', `Questions Count: ${remedialQRes.data.length}`);

  console.log('\n================================================================');
  console.log(`SUMMARY: ${passed} PASSED, ${failed} FAILED`);
  console.log('================================================================\n');
}

runTests().catch(console.error);
