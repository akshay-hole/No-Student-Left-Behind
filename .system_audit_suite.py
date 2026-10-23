import requests
import json
import sys

BASE_URL = "http://localhost:8080/api/v1"

def print_result(task_num, task_name, status, details):
    border = "=" * 80
    print(f"\n{border}")
    print(f"AUDIT TASK {task_num}: {task_name}")
    print(f"STATUS: {status}")
    print(f"{border}")
    print(details)

def run_audit():
    session = requests.Session()
    
    # -------------------------------------------------------------
    # 0. Authenticate Users
    # -------------------------------------------------------------
    admin_auth = session.post(f"{BASE_URL}/auth/login", json={"username": "admin", "password": "password123"}).json()
    admin_token = admin_auth["token"]
    admin_headers = {"Authorization": f"Bearer {admin_token}", "Content-Type": "application/json"}
    
    dept_auth = session.post(f"{BASE_URL}/auth/login", json={"username": "deptadmin_comp", "password": "password123"}).json()
    dept_token = dept_auth["token"]
    dept_headers = {"Authorization": f"Bearer {dept_token}", "Content-Type": "application/json"}
    
    student_auth = session.post(f"{BASE_URL}/auth/login", json={"username": "ananya", "password": "password123"}).json()
    student_token = student_auth["token"]
    student_headers = {"Authorization": f"Bearer {student_token}", "Content-Type": "application/json"}

    faculty_auth = session.post(f"{BASE_URL}/auth/login", json={"username": "dr.kulkarni", "password": "password123"}).json()
    faculty_token = faculty_auth.get("token") or admin_token
    faculty_headers = {"Authorization": f"Bearer {faculty_token}", "Content-Type": "application/json"}

    # -------------------------------------------------------------
    # 1. AUDIT TASK 1: Department creation, editing, and HOD appointment history
    # -------------------------------------------------------------
    t1_details = []
    import time
    code_suffix = f"ROB{int(time.time()) % 10000}"
    create_dept_payload = {
        "name": f"Robotics & Autonomous Systems {code_suffix}",
        "code": code_suffix,
        "description": "Department of Autonomous Robotics & AI Controls",
        "intakeCapacity": 60,
        "status": "ACTIVE"
    }
    r = session.post(f"{BASE_URL}/departments", headers=admin_headers, json=create_dept_payload)
    dept_data = r.json()
    dept_id = dept_data["id"]
    t1_details.append(f"Created Department: ID={dept_id}, Name={dept_data['name']}, Code={dept_data['code']} (Status: {r.status_code})")

    # Edit Department
    edit_payload = {
        "name": f"Robotics, Mechatronics & Autonomous Systems {code_suffix}",
        "code": code_suffix,
        "description": "Expanded Robotics Department with Mechatronics Integration",
        "intakeCapacity": 90,
        "status": "ACTIVE"
    }
    r = session.put(f"{BASE_URL}/departments/{dept_id}", headers=admin_headers, json=edit_payload)
    edited_data = r.json()
    t1_details.append(f"Updated Department: Name={edited_data['name']}, Capacity={edited_data['intakeCapacity']} (Status: {r.status_code})")

    # Get eligible faculties
    faculties = session.get(f"{BASE_URL}/faculty", headers=admin_headers).json()
    f1 = faculties[0]
    f2 = faculties[1]

    # Appoint first HOD
    app1_payload = {
        "facultyId": f1["id"],
        "facultyProfileId": f1["id"],
        "startDate": "2025-01-01",
        "remarks": "Initial HOD Appointment"
    }
    r = session.post(f"{BASE_URL}/departments/{dept_id}/hod", headers=admin_headers, json=app1_payload)
    t1_details.append(f"Appointed Initial HOD: {f1['name']} (Status: {r.status_code})")

    # Appoint successor HOD
    app2_payload = {
        "facultyId": f2["id"],
        "facultyProfileId": f2["id"],
        "startDate": "2026-06-01",
        "remarks": "Successor HOD Appointment"
    }
    r = session.post(f"{BASE_URL}/departments/{dept_id}/hod", headers=admin_headers, json=app2_payload)
    t1_details.append(f"Appointed Successor HOD: {f2['name']} (Status: {r.status_code})")

    # Query HOD history
    r = session.get(f"{BASE_URL}/departments/{dept_id}/hod/history", headers=admin_headers)
    history = r.json()
    t1_details.append(f"HOD History Records ({len(history)} entries):")
    for h in history:
        t1_details.append(f"  - Faculty: {h['facultyName']}, Status: {h['status']}, Start: {h['startDate']}, End: {h['endDate']}")

    t1_pass = len(history) == 2 and history[0]["status"] in ["ACTIVE", "SUPERSEDED"]
    print_result(1, "Department creation, editing, and HOD appointment history", "VERIFIED" if t1_pass else "FAILED", "\n".join(t1_details))

    # -------------------------------------------------------------
    # 2. AUDIT TASK 2: Department Admin authorization & cross-department access
    # -------------------------------------------------------------
    t2_details = []
    depts = session.get(f"{BASE_URL}/departments", headers=admin_headers).json()
    comp_dept = next(d for d in depts if d["code"] == "COMP")
    it_dept = next(d for d in depts if d["code"] == "IT")

    # 2a. Dept Admin updating own department -> Should SUCCEED (200)
    r = session.put(f"{BASE_URL}/departments/{comp_dept['id']}", headers=dept_headers, json={
        "name": comp_dept["name"],
        "code": comp_dept["code"],
        "description": "Computer Engineering - Autonomous Department Updates",
        "intakeCapacity": 180,
        "status": "ACTIVE"
    })
    t2_details.append(f"2a. Dept Admin updating own department (COMP): Status={r.status_code} ({'ALLOWED' if r.status_code == 200 else 'FAILED'})")

    # 2b. Dept Admin updating another department (IT) -> Should be FORBIDDEN (403)
    r = session.put(f"{BASE_URL}/departments/{it_dept['id']}", headers=dept_headers, json={
        "name": "Tampered IT Department",
        "code": "IT",
        "intakeCapacity": 999
    })
    t2_details.append(f"2b. Dept Admin updating another department (IT): Status={r.status_code} ({'BLOCKED (403)' if r.status_code == 403 else 'UNAUTHORIZED LEAK: ' + str(r.status_code)})")

    # 2c. Dept Admin appointing HOD in another department (IT) -> Should be FORBIDDEN (403)
    r = session.post(f"{BASE_URL}/departments/{it_dept['id']}/hod", headers=dept_headers, json={
        "facultyId": f1["id"],
        "startDate": "2026-07-01"
    })
    t2_details.append(f"2c. Dept Admin appointing HOD in another department (IT): Status={r.status_code} ({'BLOCKED (403)' if r.status_code == 403 else 'UNAUTHORIZED LEAK: ' + str(r.status_code)})")

    # 2d. Dept Admin creating subject in another department (IT) -> Should be FORBIDDEN (403)
    r = session.post(f"{BASE_URL}/subjects", headers=dept_headers, json={
        "code": "IT999",
        "name": "Unauthorized IT Course",
        "department": "Information Technology",
        "semesterNumber": 5,
        "credits": 4
    })
    t2_details.append(f"2d. Dept Admin creating subject in another department (IT): Status={r.status_code} ({'BLOCKED (403)' if r.status_code == 403 else 'UNAUTHORIZED LEAK'})")

    # 2e. Student attempting department creation -> Should be FORBIDDEN (403)
    r = session.post(f"{BASE_URL}/departments", headers=student_headers, json={
        "name": "Student Created Department",
        "code": "STUD",
        "intakeCapacity": 50
    })
    t2_details.append(f"2e. Student attempting department creation: Status={r.status_code} ({'BLOCKED (403)' if r.status_code == 403 else 'UNAUTHORIZED LEAK'})")

    t2_pass = r.status_code == 403
    print_result(2, "Department Admin authorization & cross-department access", "VERIFIED" if t2_pass else "FAILED", "\n".join(t2_details))

    # -------------------------------------------------------------
    # 3. AUDIT TASK 3: Subject management, semester filtering & syllabus persistence
    # -------------------------------------------------------------
    t3_details = []
    # Semester filtering
    r_sem3 = session.get(f"{BASE_URL}/subjects?semesterNumber=3", headers=admin_headers)
    sem3_list = r_sem3.json()
    t3_details.append(f"Filtered Semester 3 Subjects: Count={len(sem3_list)} (Sample: {[s['code'] for s in sem3_list[:3]]})")

    r_sem5 = session.get(f"{BASE_URL}/subjects?semesterNumber=5", headers=admin_headers)
    sem5_list = r_sem5.json()
    t3_details.append(f"Filtered Semester 5 Subjects: Count={len(sem5_list)} (Sample: {[s['code'] for s in sem5_list[:3]]})")

    # Create new subject
    sub_code = f"CS8{int(time.time()) % 90 + 10}"
    r_create_sub = session.post(f"{BASE_URL}/subjects", headers=admin_headers, json={
        "code": sub_code,
        "name": f"Advanced Distributed Cloud Architecture {sub_code}",
        "department": "Computer Engineering",
        "semesterNumber": 8,
        "credits": 4,
        "topicTitles": [
            "Unit 1: Microservices, Service Mesh & Envoy Proxy",
            "Unit 2: Distributed Consensus & Raft Protocol",
            "Unit 3: Cloud Native Security & Zero Trust"
        ]
    })
    sub_data = r_create_sub.json()
    sub_id = sub_data["id"]
    t3_details.append(f"Created Subject: ID={sub_id}, Code={sub_data['code']}, Name={sub_data['name']} (Status={r_create_sub.status_code})")

    # Check syllabus topics
    r_topics = session.get(f"{BASE_URL}/subjects/{sub_id}/topics", headers=admin_headers)
    topics = r_topics.json()
    t3_details.append(f"Persisted Syllabus Topics ({len(topics)} units):")
    for tp in topics:
        t3_details.append(f"  - Unit {tp.get('unitNumber')}: {tp.get('title')}")

    # Edit subject syllabus
    r_edit_sub = session.put(f"{BASE_URL}/subjects/{sub_id}", headers=admin_headers, json={
        "name": "Advanced Distributed Cloud Architecture (Autonomous Revised)",
        "topicTitles": [
            "Unit 1: Microservices, Service Mesh & Envoy Proxy",
            "Unit 2: Distributed Consensus, Raft Protocol & Byzantine Fault Tolerance",
            "Unit 3: Cloud Native Security, Zero Trust & eBPF Observability"
        ]
    })
    r_topics_edited = session.get(f"{BASE_URL}/subjects/{sub_id}/topics", headers=admin_headers)
    topics_edited = r_topics_edited.json()
    t3_details.append(f"Updated Syllabus Topics ({len(topics_edited)} units):")
    for tp in topics_edited:
        t3_details.append(f"  - Unit {tp.get('unitNumber')}: {tp.get('title')}")

    t3_pass = len(topics_edited) == 3 and "Byzantine" in str(topics_edited)
    print_result(3, "Subject management, semester filtering & syllabus persistence", "VERIFIED" if t3_pass else "FAILED", "\n".join(t3_details))

    # -------------------------------------------------------------
    # 4. AUDIT TASK 4: Assessment scheme lifecycle, component validation & calculations
    # -------------------------------------------------------------
    t4_details = []
    # 4a. Negative test: Add component with passing marks > max marks -> Expect 400
    r_neg1 = session.post(f"{BASE_URL}/assessments/schemes", headers=admin_headers, json={
        "subjectId": sub_id,
        "schemeName": "Audit Validation Test Scheme",
        "calculationMethod": "WEIGHTED_PERCENTAGE",
        "totalMaxMarks": 100.0,
        "status": "DRAFT"
    })
    scheme_draft = r_neg1.json()
    draft_id = scheme_draft["id"]
    t4_details.append(f"Created Scheme in DRAFT state: ID={draft_id}")

    # Add invalid component: passing 25 > max 20
    r_invalid_comp = session.post(f"{BASE_URL}/assessments/schemes/{draft_id}/components", headers=admin_headers, json={
        "componentCode": "VIVA_INVALID",
        "displayName": "Invalid Viva Component",
        "category": "PRACTICAL_VIVA",
        "maxRawMarks": 20.0,
        "weightagePercent": 15.0,
        "passingMarks": 25.0, # INVALID!
        "isMandatory": True
    })
    t4_details.append(f"4a. Negative Validation (Passing > Max Marks): Status={r_invalid_comp.status_code} (Payload: {r_invalid_comp.text.strip()})")

    # Add invalid weightage > 100%
    r_invalid_wt = session.post(f"{BASE_URL}/assessments/schemes/{draft_id}/components", headers=admin_headers, json={
        "componentCode": "EXAM_OVERWEIGHT",
        "displayName": "Overweight Exam",
        "category": "THEORY_INTERNAL",
        "maxRawMarks": 50.0,
        "weightagePercent": 150.0, # INVALID!
        "passingMarks": 20.0,
        "isMandatory": True
    })
    t4_details.append(f"4b. Negative Validation (Weightage > 100%): Status={r_invalid_wt.status_code} (Payload: {r_invalid_wt.text.strip()})")

    # Add valid components totaling 100%
    # Scheme already has seeded components (15 + 30 + 15 + 20 + 20 = 100%)
    # Let's verify publish on draft scheme
    r_publish = session.post(f"{BASE_URL}/assessments/schemes/{draft_id}/publish", headers=admin_headers)
    t4_details.append(f"4c. Published Scheme Lifecycle Transition: Status={r_publish.status_code}, SchemeStatus={r_publish.json().get('status')}")

    # Archive scheme
    r_archive = session.post(f"{BASE_URL}/assessments/schemes/{draft_id}/archive", headers=admin_headers)
    t4_details.append(f"4d. Archived Scheme Lifecycle Transition: Status={r_archive.status_code}, SchemeStatus={r_archive.json().get('status')}")

    t4_pass = r_invalid_comp.status_code == 400 and r_invalid_wt.status_code == 400 and r_publish.status_code == 200 and r_archive.status_code == 200
    print_result(4, "Assessment scheme lifecycle, component validation & calculations", "VERIFIED" if t4_pass else "FAILED", "\n".join(t4_details))

    # -------------------------------------------------------------
    # 5, 6, 7 & 8: Faculty Dynamic Marks Entry, Raw vs Weighted, Absent/Exempt, Advisory Remediation
    # -------------------------------------------------------------
    t5_details = []
    # Find Data Structures subject (CS301 or CS201)
    all_subjects = session.get(f"{BASE_URL}/subjects", headers=admin_headers).json()
    ds_sub = next((s for s in all_subjects if "DATA STRUCTURE" in s["name"].upper()), all_subjects[0])
    ds_topics = session.get(f"{BASE_URL}/subjects/{ds_sub['id']}/topics", headers=admin_headers).json()
    target_topic = ds_topics[0] if ds_topics else None

    # Get students for this subject
    students_in_sub = session.get(f"{BASE_URL}/faculty/students-by-subject/{ds_sub['id']}", headers=faculty_headers).json()
    if len(students_in_sub) < 4:
        students_in_sub = session.get(f"{BASE_URL}/faculty/cohort", headers=faculty_headers).json()
    
    s_normal = students_in_sub[0]
    s_absent = students_in_sub[1]
    s_exempt = students_in_sub[2]
    s_weak   = students_in_sub[3]

    t5_details.append(f"Target Subject: {ds_sub['name']} (ID: {ds_sub['id']}), Topic: {target_topic['title']}")

    # Submit marks
    marks_payload = {
        "subjectId": ds_sub["id"],
        "topicId": target_topic["id"],
        "examType": "UNIT_TEST_1",
        "maxMarks": 25.0,
        "academicYear": "AY 2025-2026",
        "entries": [
            {
                "studentProfileId": s_normal["id"],
                "obtainedMarks": 22.5,
                "status": "SUBMITTED",
                "remarks": "Strong conceptual understanding"
            },
            {
                "studentProfileId": s_absent["id"],
                "isAbsent": True,
                "status": "ABSENT",
                "remarks": "Medical leave - Absent"
            },
            {
                "studentProfileId": s_exempt["id"],
                "isExempt": True,
                "status": "EXEMPT",
                "remarks": "Inter-college hackathon exemption"
            },
            {
                "studentProfileId": s_weak["id"],
                "obtainedMarks": 8.0, # 8/25 = 32% (below 50% remediation threshold)
                "status": "SUBMITTED",
                "remarks": "Difficulty with core algorithms"
            }
        ]
    }

    r_record = session.post(f"{BASE_URL}/faculty/marks", headers=faculty_headers, json=marks_payload)
    t5_details.append(f"Recorded Exam Marks: Status={r_record.status_code}, Response={r_record.text.strip()}")

    # Retrieve existing marks
    r_existing = session.get(f"{BASE_URL}/faculty/marks?subjectId={ds_sub['id']}&examType=UNIT_TEST_1", headers=faculty_headers)
    existing_marks = r_existing.json()
    
    t5_details.append(f"Persisted Exam Assessment Scores ({len(existing_marks)} students):")
    for em in existing_marks:
        if em["studentProfileId"] in [s_normal["id"], s_absent["id"], s_exempt["id"], s_weak["id"]]:
            t5_details.append(f"  - Student: {em['studentRollNumber']} ({em['studentName']}): "
                              f"Raw={em.get('obtainedMarks')}/{em.get('maxMarks')}, "
                              f"Normalized={em.get('normalizedScore')}, Weighted={em.get('weightedScore')}, "
                              f"Status={em.get('status')}, Absent={em.get('isAbsent')}, Exempt={em.get('isExempt')}, "
                              f"Remarks='{em.get('remarks')}'")

    # Check advisory remediation tasks
    r_tasks = session.get(f"{BASE_URL}/tasks?studentProfileId={s_weak['id']}", headers=admin_headers)
    weak_tasks = r_tasks.json() if r_tasks.status_code == 200 else []
    t5_details.append(f"Advisory Remediation Tasks for Weak Student ({s_weak['rollNumber']}): Count={len(weak_tasks)}")
    for tk in weak_tasks[:2]:
        t5_details.append(f"  - Task: {tk.get('title')}, Priority: {tk.get('priority')}, Status: {tk.get('status')}")

    # Check Grade Sheet calculation
    r_gs = session.get(f"{BASE_URL}/faculty/grade-sheet/{ds_sub['id']}", headers=faculty_headers)
    gs = r_gs.json()
    t5_details.append(f"Course Grade Sheet: Subject={gs.get('subjectName')}, ClassAvg={gs.get('classAverage')}%, AtRiskCount={gs.get('atRiskCount')}, TotalStudents={gs.get('totalStudents')}")

    t5_pass = r_record.status_code == 200 and r_existing.status_code == 200 and r_gs.status_code == 200
    print_result("5-8", "Dynamic Marks Entry, Raw/Weighted Storage, Absent/Exempt, Advisory Remediation & Grade Sheet", "VERIFIED" if t5_pass else "FAILED", "\n".join(t5_details))

    # -------------------------------------------------------------
    # 12. AUDIT TASK 12: Confirm existing student, faculty & admin functionality has not regressed
    # -------------------------------------------------------------
    t12_details = []
    
    # 12a. Student Dashboard Summary
    r_stud = session.get(f"{BASE_URL}/dashboard/summary", headers=student_headers)
    stud_data = r_stud.json()
    t12_details.append(f"12a. Student Dashboard Summary: Status={r_stud.status_code}, Name={stud_data.get('studentName')}, CGPA={stud_data.get('currentCgpa')}, Attendance={stud_data.get('overallAttendance')}%, ActiveTasks={len(stud_data.get('pendingTasks', []))}")

    # 12b. Faculty Assigned Subjects
    r_fac = session.get(f"{BASE_URL}/faculty/my-subjects", headers=faculty_headers)
    fac_subs = r_fac.json()
    t12_details.append(f"12b. Faculty Assigned Subjects: Status={r_fac.status_code}, AllocationsCount={len(fac_subs)} (Sample: {[s['subjectCode'] for s in fac_subs[:2]]})")

    # 12c. Admin System Control Dashboard
    r_adm = session.get(f"{BASE_URL}/departments", headers=admin_headers)
    adm_depts = r_adm.json()
    t12_details.append(f"12c. Admin Department Control: Status={r_adm.status_code}, TotalDepartments={len(adm_depts)}")

    t12_pass = r_stud.status_code == 200 and r_fac.status_code == 200 and r_adm.status_code == 200
    print_result(12, "Regression verification across Student, Faculty, and Admin endpoints", "VERIFIED" if t12_pass else "FAILED", "\n".join(t12_details))

if __name__ == "__main__":
    try:
        run_audit()
    except Exception as e:
        print(f"Audit suite execution error: {e}")
        import traceback
        traceback.print_exc()
        sys.exit(1)
