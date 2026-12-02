import re

# 1. Update StudentAcademicServiceImpl.java
path_academic = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/StudentAcademicServiceImpl.java'
with open(path_academic, 'r', encoding='utf-8') as f:
    code = f.read()

# Replace @Transactional with @Transactional(readOnly = true) on query methods
code = re.sub(r'@Override\s+@Transactional\s+public StudentLongitudinalHistoryDto getLongitudinalHistory',
              '@Override\n    @Transactional(readOnly = true)\n    public StudentLongitudinalHistoryDto getLongitudinalHistory', code)

code = re.sub(r'@Override\s+@Transactional\s+public StudentTranscriptDto getTranscript',
              '@Override\n    @Transactional(readOnly = true)\n    public StudentTranscriptDto getTranscript', code)

code = re.sub(r'@Override\s+@Transactional\s+public SemesterAcademicRecordDto getSemesterRecord',
              '@Override\n    @Transactional(readOnly = true)\n    public SemesterAcademicRecordDto getSemesterRecord', code)

# Remove saveOrPreserveAcademicRecord call from getLongitudinalHistory
code = re.sub(r'\s+// Preserve or update official AcademicRecord in database\s+saveOrPreserveAcademicRecord\(student, sem, evalResult, currentCgpa\);', '', code)

# Remove studentProfileRepository.save(student) from getLongitudinalHistory
pattern_profile_save = r'\s+// Update student profile with verified CGPA\s+if \(finalCgpa != null && !finalCgpa\.equals\(student\.getCurrentCgpa\(\)\)\) \{\s+student\.setCurrentCgpa\(finalCgpa\);\s+studentProfileRepository\.save\(student\);\s+\}'
code = re.sub(pattern_profile_save, '', code)

# Remove database writes and fabricated attendance in evaluateSemester
old_enrollment_fallback = r'            enrollments = new ArrayList<>\(\);\s+for \(Subject s : deptSubjects\) \{\s+// Determine baseline attendance for historical records\s+Double defaultAtt = semNum < currentSem \? 85\.0 : 88\.0;\s+SubjectEnrollment se = SubjectEnrollment\.builder\(\)\s+\.studentProfile\(student\)\s+\.subject\(s\)\s+\.attendancePercentage\(defaultAtt\)\s+\.build\(\);\s+enrollments\.add\(subjectEnrollmentRepository\.save\(se\)\);\s+\}'
new_enrollment_fallback = """            enrollments = new ArrayList<>();
            for (Subject s : deptSubjects) {
                // In-memory evaluation placeholder: no synthetic database insertion, no fabricated attendance
                SubjectEnrollment se = SubjectEnrollment.builder()
                        .studentProfile(student)
                        .subject(s)
                        .attendancePercentage(null)
                        .build();
                enrollments.add(se);
            }"""
code = re.sub(old_enrollment_fallback, new_enrollment_fallback, code)

# Remove subjectEnrollmentRepository.save(se) from evaluateSemester loop
pattern_se_save = r'\s+// Sync evaluation to SubjectEnrollment only if values changed[\s\S]*?if \(seChanged\) \{\s+subjectEnrollmentRepository\.save\(se\);\s+\}'
code = re.sub(pattern_se_save, '', code)

with open(path_academic, 'w', encoding='utf-8') as f:
    f.write(code)

print("Updated StudentAcademicServiceImpl.java!")

# 2. Update TeachingAllocationServiceImpl.java
path_teaching = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java'
with open(path_teaching, 'r', encoding='utf-8') as f:
    code2 = f.read()

# Add getYearCodeForSemester helper if not present
if "private String getYearCodeForSemester" not in code2:
    helper = """    private String getYearCodeForSemester(int sem) {
        if (sem <= 2) return "FE";
        if (sem <= 4) return "SE";
        if (sem <= 6) return "TE";
        return "BE";
    }
"""
    code2 = code2.replace("    // ==========================================", helper + "\n    // ==========================================")

# Fix students resolution in getStudentsBySubject
old_students_res = r'        List<StudentProfile> students;\s+// Search students by department and semester\s+students = studentProfileRepository\.findByBranchAndCurrentSemester\(dept, semNum\);[\s\S]*?if \(students\.isEmpty\(\)\) \{\s+students = studentProfileRepository\.findAll\(\);\s+\}'
new_students_res = """        List<StudentProfile> students = assignmentRepository.findBySubjectId(subject.getId()).isEmpty()
                ? Collections.emptyList()
                : Collections.emptyList();

        // Enrolled students or department cohort
        students = studentProfileRepository.findByBranchAndCurrentSemester(dept, semNum);
        if (students.isEmpty() && dept != null) {
            students = studentProfileRepository.findByBranch(dept);
        }"""
code2 = re.sub(old_students_res, new_students_res, code2)

# Fix fabricated defaults in getStudentsBySubject DTO
code2 = code2.replace('.currentYearCode(s.getCurrentYearCode() != null ? s.getCurrentYearCode() : "TE")',
                      '.currentYearCode(s.getCurrentYearCode() != null ? s.getCurrentYearCode() : (s.getCurrentSemester() != null ? getYearCodeForSemester(s.getCurrentSemester()) : null))')
code2 = code2.replace('.currentSemester(s.getCurrentSemester() != null ? s.getCurrentSemester() : semNum)',
                      '.currentSemester(s.getCurrentSemester())')
code2 = code2.replace('.division(s.getDivision() != null ? s.getDivision() : "A")',
                      '.division(s.getDivision())')
code2 = code2.replace('.currentCgpa(s.getCurrentCgpa() != null ? s.getCurrentCgpa() : 7.5)',
                      '.currentCgpa(s.getCurrentCgpa())')
code2 = code2.replace('.advisoryPoints(s.getTotalAdvisoryPoints() != null ? s.getTotalAdvisoryPoints() : 100)',
                      '.advisoryPoints(s.getTotalAdvisoryPoints() != null ? s.getTotalAdvisoryPoints() : 0)')

# Fix students resolution in getCourseGradeSheet
old_gradesheet_students = r'        List<StudentProfile> students = studentProfileRepository\.findByBranchAndCurrentSemester\(subject\.getDepartment\(\), semNum\);[\s\S]*?if \(students\.isEmpty\(\)\) \{\s+students = studentProfileRepository\.findAll\(\);\s+\}'
new_gradesheet_students = """        List<StudentProfile> students = studentProfileRepository.findByBranchAndCurrentSemester(subject.getDepartment(), semNum);
        if (students.isEmpty() && subject.getDepartment() != null) {
            students = studentProfileRepository.findByBranch(subject.getDepartment());
        }"""
code2 = re.sub(old_gradesheet_students, new_gradesheet_students, code2)

# Fix fabricated division in getCourseGradeSheet
code2 = code2.replace('.division(student.getDivision() != null ? student.getDivision() : "Div A")',
                      '.division(student.getDivision())')
code2 = code2.replace('.division("Div A")',
                      '.division(null)')

with open(path_teaching, 'w', encoding='utf-8') as f:
    f.write(code2)

print("Updated TeachingAllocationServiceImpl.java!")

# 3. Update AuthServiceImpl.java to remove fabricated defaults on new student registration
path_auth = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/AuthServiceImpl.java'
with open(path_auth, 'r', encoding='utf-8') as f:
    code3 = f.read()

code3 = code3.replace('.currentYearCode(registerRequest.getCurrentYearCode() != null ? registerRequest.getCurrentYearCode() : "TE")',
                      '.currentYearCode(registerRequest.getCurrentYearCode() != null ? registerRequest.getCurrentYearCode() : (registerRequest.getCurrentSemester() != null ? (registerRequest.getCurrentSemester() <= 2 ? "FE" : (registerRequest.getCurrentSemester() <= 4 ? "SE" : (registerRequest.getCurrentSemester() <= 6 ? "TE" : "BE"))) : "FE"))')
code3 = code3.replace('.currentSemester(registerRequest.getCurrentSemester() != null ? registerRequest.getCurrentSemester() : 5)',
                      '.currentSemester(registerRequest.getCurrentSemester() != null ? registerRequest.getCurrentSemester() : 1)')
code3 = code3.replace('.division(registerRequest.getDivision() != null ? registerRequest.getDivision() : "Div A")',
                      '.division(registerRequest.getDivision())')
code3 = code3.replace('.totalAdvisoryPoints(680)',
                      '.totalAdvisoryPoints(0)')
code3 = code3.replace('.currentCgpa(8.42)',
                      '.currentCgpa(null)')

with open(path_auth, 'w', encoding='utf-8') as f:
    f.write(code3)

print("Updated AuthServiceImpl.java!")

