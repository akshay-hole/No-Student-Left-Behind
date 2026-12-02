import re

# 1. FacultyDashboardPage.tsx
p_fdp = r"frontend/src/pages/FacultyDashboardPage.tsx"
with open(p_fdp, "r", encoding="utf-8") as f:
    c_fdp = f.read().replace("\r\n", "\n")

target_fdp = """        const mappedStudents: FacultyStudentItem[] = cohortList.map((s) => ({
          id: String(s.id),
          rollNumber: s.rollNumber || `2025-STU-${s.id}`,
          name: s.name,
          email: s.email,
          branch: s.department || user?.department || 'Engineering',
          year: s.currentYearCode || 'FE',
          semester: s.currentSemester || 1,
          division: s.division || 'Div A',
          attendance: 88.5,
          weakTopicsCount: s.riskLevel === 'High' ? 3 : s.riskLevel === 'Moderate' ? 1 : 0,
          advisoryPoints: s.advisoryPoints || 140,
          cgpa: s.currentCgpa || 8.0,
          status: s.riskLevel === 'High' ? 'Critical At-Risk' : s.riskLevel === 'Moderate' ? 'Attention Needed' : 'Good Standing',
          diagnosticCompleted: true,
          tasksPending: 1,
          longitudinalNotes: `Longitudinally tracked student in ${s.department || user?.department || 'Engineering'}.`,
          fourYearGaps: []
        }));"""

replacement_fdp = """        const mappedStudents: FacultyStudentItem[] = cohortList.map((s) => ({
          id: String(s.id),
          rollNumber: s.rollNumber || `STU-${s.id}`,
          name: s.name,
          email: s.email,
          branch: s.department || user?.department || 'Engineering',
          year: s.currentYearCode || '—',
          semester: s.currentSemester || 1,
          division: s.division || '—',
          attendance: null,
          weakTopicsCount: s.riskLevel === 'High' ? 3 : s.riskLevel === 'Moderate' ? 1 : 0,
          advisoryPoints: s.advisoryPoints != null ? s.advisoryPoints : 0,
          cgpa: s.currentCgpa != null ? s.currentCgpa : 0.0,
          status: s.riskLevel === 'High' ? 'Critical At-Risk' : s.riskLevel === 'Moderate' ? 'Attention Needed' : 'Good Standing',
          diagnosticCompleted: true,
          tasksPending: 0,
          longitudinalNotes: `Longitudinally tracked student in ${s.department || user?.department || 'Engineering'}.`,
          fourYearGaps: []
        }));"""

if target_fdp in c_fdp:
    c_fdp = c_fdp.replace(target_fdp, replacement_fdp)
    print("FacultyDashboardPage patched!")
else:
    print("FacultyDashboardPage target NOT FOUND!")
with open(p_fdp, "w", encoding="utf-8") as f:
    f.write(c_fdp)

# 2. FacultyExamTrackerView.tsx
p_fet = r"frontend/src/components/faculty/FacultyExamTrackerView.tsx"
with open(p_fet, "r", encoding="utf-8") as f:
    c_fet = f.read().replace("\r\n", "\n")

c_fet = c_fet.replace("{s.subjectCode} - {s.subjectName} ({s.division || 'Div A'})", "{s.subjectCode} - {s.subjectName}{s.division ? ` (${s.division})` : ''}")
target_modal = """                  <span className="font-semibold text-purple-800">
                    Class: {verifyingRow.currentYearCode || 'TE'} (Sem {verifyingRow.semester || 5}) · {verifyingRow.division?.startsWith('Div') ? verifyingRow.division : `Div ${verifyingRow.division || 'A'}`} ({verifyingRow.branch || 'Robotics'})
                  </span>"""
replacement_modal = """                  <span className="font-semibold text-purple-800">
                    Class: {verifyingRow.currentYearCode ? `${verifyingRow.currentYearCode} (Sem ${verifyingRow.semester})` : 'Unassigned'} · {verifyingRow.division ? (verifyingRow.division.startsWith('Div') ? verifyingRow.division : `Div ${verifyingRow.division}`) : '—'}{verifyingRow.branch ? ` (${verifyingRow.branch})` : ''}
                  </span>"""

if target_modal in c_fet:
    c_fet = c_fet.replace(target_modal, replacement_modal)
    print("FacultyExamTrackerView modal patched!")
else:
    print("FacultyExamTrackerView modal target NOT FOUND!")
with open(p_fet, "w", encoding="utf-8") as f:
    f.write(c_fet)

# 3. FacultyGradesView.tsx
p_fgv = r"frontend/src/components/faculty/FacultyGradesView.tsx"
with open(p_fgv, "r", encoding="utf-8") as f:
    c_fgv = f.read().replace("\r\n", "\n")

c_fgv = c_fgv.replace("division: r.division || 'Div A',", "division: r.division || '—',")
target_fgv_sub = """  const currentSubject = subjects.find(s => s.subjectId === selectedSubjectId) || {
    subjectId: 1,
    subjectCode: 'CS502',
    subjectName: 'Data Structures & Algorithms',
    semesterCode: 'SEM_5',
    semesterNumber: 5,
    yearCode: 'TE',
    division: 'Div A',
    syllabusUnitsCount: 6
  };"""
replacement_fgv_sub = """  const currentSubject = subjects.find(s => s.subjectId === selectedSubjectId) || subjects[0] || {
    subjectId: 0,
    subjectCode: '—',
    subjectName: 'No subject selected',
    semesterCode: '',
    semesterNumber: 0,
    yearCode: '',
    division: '',
    syllabusUnitsCount: 0
  };"""
if target_fgv_sub in c_fgv:
    c_fgv = c_fgv.replace(target_fgv_sub, replacement_fgv_sub)
    print("FacultyGradesView subject fallback patched!")
else:
    print("FacultyGradesView subject fallback NOT FOUND!")
with open(p_fgv, "w", encoding="utf-8") as f:
    f.write(c_fgv)

# 4. StudentDetailDrawer.tsx
p_sdd = r"frontend/src/components/faculty/StudentDetailDrawer.tsx"
with open(p_sdd, "r", encoding="utf-8") as f:
    c_sdd = f.read().replace("\r\n", "\n")

c_sdd = c_sdd.replace(
    "{student.branch} · {student.year} Division {student.division || 'A'}",
    "{student.branch} · {student.year}{student.division ? ` Division ${student.division}` : ''}"
)
with open(p_sdd, "w", encoding="utf-8") as f:
    f.write(c_sdd)
print("StudentDetailDrawer patched!")

# 5. UploadAssignmentModal.tsx
p_uam = r"frontend/src/components/faculty/UploadAssignmentModal.tsx"
with open(p_uam, "r", encoding="utf-8") as f:
    c_uam = f.read().replace("\r\n", "\n")

c_uam = c_uam.replace("{s.subjectCode} - {s.subjectName} ({s.division || 'Div A'})", "{s.subjectCode} - {s.subjectName}{s.division ? ` (${s.division})` : ''}")
with open(p_uam, "w", encoding="utf-8") as f:
    f.write(c_uam)
print("UploadAssignmentModal patched!")

