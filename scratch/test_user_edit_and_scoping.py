import requests
import json
import sys

BASE_URL = "http://localhost:8080"

def login(username, password):
    res = requests.post(f"{BASE_URL}/api/v1/auth/login", json={"username": username, "password": password})
    if res.status_code != 200:
        raise Exception(f"Login failed for {username}: {res.status_code} {res.text}")
    return res.json()["token"]

def run_tests():
    print("=== STARTING USER EDIT & DEPARTMENT SCOPING VERIFICATION ===")
    
    # 1. Login as Admin and Dept Admin
    admin_token = login("admin", "password123")
    print("[PASS] Logged in as Institutional Admin (admin)")
    
    dept_token = login("deptadmin_comp", "password123")
    print("[PASS] Logged in as Department Admin (deptadmin_comp - Computer Engineering)")

    # 2. Test GET /api/v1/admin/users
    admin_headers = {"Authorization": f"Bearer {admin_token}"}
    dept_headers = {"Authorization": f"Bearer {dept_token}"}

    all_users_admin = requests.get(f"{BASE_URL}/api/v1/admin/users", headers=admin_headers).json()
    print(f"[INFO] Admin sees {len(all_users_admin)} total users across all departments.")
    assert len(all_users_admin) >= 90, f"Expected at least 90 users, got {len(all_users_admin)}"

    dept_users = requests.get(f"{BASE_URL}/api/v1/admin/users", headers=dept_headers).json()
    print(f"[INFO] Dept Admin sees {len(dept_users)} users.")
    
    # Verify no admins and no other departments are visible to dept admin
    comp_count = 0
    for u in dept_users:
        role = u.get("role")
        dept = u.get("department", "")
        if role == "Admin":
            raise AssertionError(f"Dept Admin can see Admin account: {u}")
        if "computer" not in dept.lower():
            raise AssertionError(f"Dept Admin can see non-Computer user: {u}")
        comp_count += 1
    
    print(f"[PASS] All {comp_count} users seen by Dept Admin are strictly Computer Engineering students/faculty!")

    # Find a Computer Engineering student and an IT student
    comp_student = next((u for u in all_users_admin if u.get("role") == "Student" and "computer" in u.get("department", "").lower()), None)
    it_student = next((u for u in all_users_admin if u.get("role") == "Student" and "information" in u.get("department", "").lower()), None)
    admin_user = next((u for u in all_users_admin if u.get("role") == "Admin"), None)

    assert comp_student is not None, "Could not find a Computer Engineering student"
    assert it_student is not None, "Could not find an IT student"
    assert admin_user is not None, "Could not find an Admin user"

    print(f"[INFO] Comp Student: ID={comp_student['id']} ({comp_student['name']})")
    print(f"[INFO] IT Student: ID={it_student['id']} ({it_student['name']})")
    print(f"[INFO] Admin User: ID={admin_user['id']} ({admin_user['name']})")

    # 3. Test Editing Own Department Student as Dept Admin
    edit_payload = {
        "firstName": "Aarav-Updated",
        "lastName": comp_student["name"].split()[-1] if len(comp_student["name"].split()) > 1 else "Student",
        "email": comp_student["email"],
        "phoneNumber": "+91 9888877777",
        "rollNumber": comp_student["identifier"],
        "branch": "Computer Engineering",
        "currentSemester": 3,
        "currentYearCode": "SE"
    }

    res_edit_own = requests.put(f"{BASE_URL}/api/v1/admin/users/{comp_student['id']}", headers=dept_headers, json=edit_payload)
    print(f"[INFO] Dept Admin edit own student: Status={res_edit_own.status_code}")
    assert res_edit_own.status_code == 200, f"Failed to edit own department student: {res_edit_own.text}"
    updated_comp = res_edit_own.json()
    assert "Aarav-Updated" in updated_comp["name"], "Name not updated in response"
    print("[PASS] Dept Admin successfully edited student in their own department!")

    # 4. Test Dept Admin trying to edit IT Student -> MUST BE 403
    res_edit_other = requests.put(f"{BASE_URL}/api/v1/admin/users/{it_student['id']}", headers=dept_headers, json=edit_payload)
    print(f"[INFO] Dept Admin edit other department student: Status={res_edit_other.status_code}")
    assert res_edit_other.status_code == 403, f"Expected 403 when Dept Admin edits other department, got {res_edit_other.status_code}"
    print("[PASS] Dept Admin editing outside department correctly rejected with 403 Forbidden!")

    # 5. Test Dept Admin trying to edit Admin Account -> MUST BE 403
    res_edit_admin = requests.put(f"{BASE_URL}/api/v1/admin/users/{admin_user['id']}", headers=dept_headers, json=edit_payload)
    print(f"[INFO] Dept Admin edit admin account: Status={res_edit_admin.status_code}")
    assert res_edit_admin.status_code == 403, f"Expected 403 when Dept Admin edits admin user, got {res_edit_admin.status_code}"
    print("[PASS] Dept Admin editing Admin account correctly rejected with 403 Forbidden!")

    # 6. Test Dept Admin trying to move student to IT department -> MUST BE 403
    illegal_move_payload = dict(edit_payload)
    illegal_move_payload["branch"] = "Information Technology"
    res_illegal_move = requests.put(f"{BASE_URL}/api/v1/admin/users/{comp_student['id']}", headers=dept_headers, json=illegal_move_payload)
    print(f"[INFO] Dept Admin reassigning branch to IT: Status={res_illegal_move.status_code}")
    assert res_illegal_move.status_code == 403, f"Expected 403 when Dept Admin moves student to unauthorized dept, got {res_illegal_move.status_code}"
    print("[PASS] Dept Admin branch re-assignment out-of-scope correctly rejected with 403 Forbidden!")

    # 7. Test Admin Editing IT Student -> 200 OK
    admin_it_edit = {
        "firstName": "IT-Student-Updated",
        "lastName": it_student["name"].split()[-1] if len(it_student["name"].split()) > 1 else "Student",
        "email": it_student["email"],
        "phoneNumber": "+91 9777766666",
        "rollNumber": it_student["identifier"],
        "branch": "Information Technology",
        "currentSemester": 5,
        "currentYearCode": "TE"
    }
    res_admin_edit_it = requests.put(f"{BASE_URL}/api/v1/admin/users/{it_student['id']}", headers=admin_headers, json=admin_it_edit)
    print(f"[INFO] Admin edit IT student: Status={res_admin_edit_it.status_code}")
    assert res_admin_edit_it.status_code == 200, f"Expected 200 for Admin editing IT student, got {res_admin_edit_it.status_code}"
    print("[PASS] Institutional Admin successfully edited IT student!")

    # 8. Test Status Soft-Deactivation & Scoping
    # Comp student deactivation by Dept Admin -> 200
    res_deact = requests.patch(f"{BASE_URL}/api/v1/admin/users/{comp_student['id']}/status", headers=dept_headers, json={"isActive": False, "reason": "Test deactivation"})
    assert res_deact.status_code == 200, f"Expected 200 for Dept Admin deactivating own student, got {res_deact.status_code}"
    # Restore
    res_restore = requests.patch(f"{BASE_URL}/api/v1/admin/users/{comp_student['id']}/status", headers=dept_headers, json={"isActive": True, "reason": "Test restore"})
    assert res_restore.status_code == 200, f"Expected 200 for Dept Admin restoring own student, got {res_restore.status_code}"
    print("[PASS] Dept Admin soft-deactivation and restoration of own department student succeeded!")

    # Dept Admin trying to deactivate IT student -> 403
    res_deact_it = requests.patch(f"{BASE_URL}/api/v1/admin/users/{it_student['id']}/status", headers=dept_headers, json={"isActive": False, "reason": "Unauthorized deactivation"})
    assert res_deact_it.status_code == 403, f"Expected 403 for Dept Admin deactivating other department student, got {res_deact_it.status_code}"
    print("[PASS] Dept Admin unauthorized deactivation attempt correctly rejected with 403 Forbidden!")

    # 9. Test Editing Faculty Member
    comp_faculty = next((u for u in all_users_admin if u.get("role") == "Faculty" and "computer" in u.get("department", "").lower()), None)
    assert comp_faculty is not None, "Could not find Computer Engineering faculty"
    
    fac_edit_payload = {
        "firstName": "Dr. Ramesh-Updated",
        "lastName": "Kulkarni",
        "email": comp_faculty["email"],
        "phoneNumber": "+91 9123456789",
        "employeeCode": comp_faculty["identifier"],
        "designation": "Professor & Senior Research Advisor",
        "department": "Computer Engineering"
    }

    res_fac_edit = requests.put(f"{BASE_URL}/api/v1/admin/users/{comp_faculty['id']}", headers=dept_headers, json=fac_edit_payload)
    print(f"[INFO] Dept Admin edit own faculty: Status={res_fac_edit.status_code}")
    assert res_fac_edit.status_code == 200, f"Failed to edit faculty: {res_fac_edit.text}"
    updated_fac = res_fac_edit.json()
    assert "Professor & Senior Research Advisor" in updated_fac.get("designation", ""), "Designation not updated"
    print("[PASS] Dept Admin successfully edited faculty member in their own department!")

    # Admin editing faculty
    fac_edit_payload["designation"] = "Professor & Head of Academic Research"
    res_admin_fac_edit = requests.put(f"{BASE_URL}/api/v1/admin/users/{comp_faculty['id']}", headers=admin_headers, json=fac_edit_payload)
    assert res_admin_fac_edit.status_code == 200, "Admin failed to edit faculty"
    print("[PASS] Institutional Admin successfully edited faculty member!")

    print("\nALL 9 USER EDIT & SCOPING TESTS (STUDENT + FACULTY) PASSED PERFECTLY!")

if __name__ == "__main__":
    run_tests()
