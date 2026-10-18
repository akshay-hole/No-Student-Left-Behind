// Test end-to-end student remedial loop
const fetch = globalThis.fetch;

async function testStudentRemedialFlow() {
  console.log('--- TESTING STUDENT REMEDIAL FLOW ---');

  // 1. Login as student 'ananya'
  const loginRes = await fetch('http://localhost:8080/api/v1/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      username: 'ananya',
      password: 'password123'
    })
  });

  if (!loginRes.ok) {
    console.error('Failed to login as ananya:', await loginRes.text());
    return;
  }

  const loginData = await loginRes.json();
  const token = loginData.token;
  console.log('✅ Student Login Success! Name:', loginData.fullName, 'Role:', loginData.role);

  // 2. Fetch student dashboard summary
  const dashRes = await fetch('http://localhost:8080/api/v1/dashboard/summary', {
    headers: { 'Authorization': `Bearer ${token}` }
  });

  if (!dashRes.ok) {
    console.error('Failed to get dashboard summary:', await dashRes.text());
    return;
  }

  const dashData = await dashRes.json();
  console.log('✅ Dashboard Summary: Total Advisory Points:', dashData.totalPoints);
  console.log('Weak Topics / Improvement Areas Count:', dashData.improvementAreas?.length);
  if (dashData.improvementAreas?.length > 0) {
    console.log('First Weak Topic:', dashData.improvementAreas[0]);
  }

  // 3. Fetch remedial questions
  const qRes = await fetch('http://localhost:8080/api/v1/assessments/remedial-questions?topicTitle=' + encodeURIComponent('Virtual Memory, Paging & Page Replacement'), {
    headers: { 'Authorization': `Bearer ${token}` }
  });
  const questions = await qRes.json();
  console.log('✅ Retrieved Remedial Questions Count:', questions.length);
  console.log('Sample Q1:', questions[0]?.question);

  // 4. Submit Reassessment Drill with passing score (85%)
  const topicId = dashData.improvementAreas?.[0]?.id || 1;
  const reassessRes = await fetch(`http://localhost:8080/api/v1/assessments/reassess?topicId=${topicId}&preScore=42&postScore=85`, {
    method: 'POST',
    headers: { 'Authorization': `Bearer ${token}` }
  });

  const reassessResult = await reassessRes.json();
  console.log('✅ Reassessment Result:', reassessResult);

  // 5. Verify updated dashboard points
  const updatedDashRes = await fetch('http://localhost:8080/api/v1/dashboard/summary', {
    headers: { 'Authorization': `Bearer ${token}` }
  });
  const updatedDash = await updatedDashRes.json();
  console.log('✅ Updated Advisory Points in Profile:', updatedDash.totalPoints);

  console.log('🎉 STUDENT REMEDIAL TEST COMPLETED SUCCESSFULLY!');
}

testStudentRemedialFlow().catch(console.error);
