import re

path = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

# 1. Add imports if not present
imports_to_add = """import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.entity.enums.*;
"""
if 'com.no_student_left_behind.backend.config.InstitutionalPolicyProperties' not in content:
    content = content.replace("import com.no_student_left_behind.backend.service.FacultyAssignmentService;", 
                              "import com.no_student_left_behind.backend.service.FacultyAssignmentService;\n" + imports_to_add)

# 2. Add private final InstitutionalPolicyProperties policyProperties;
field_to_add = "    private final InstitutionalPolicyProperties policyProperties;\n"
if 'policyProperties' not in content:
    content = content.replace("private final AssessmentComponentRepository assessmentComponentRepository;",
                              "private final AssessmentComponentRepository assessmentComponentRepository;\n" + field_to_add)

# 3. uploadAssignment faculty fallback: eliminate findAll().stream().findFirst()
old_faculty_fallback = """        if (faculty == null) {
            faculty = facultyProfileRepository.findAll().stream().findFirst().orElse(null);
        }"""
new_faculty_fallback = """        if (faculty == null) {
            throw new IllegalArgumentException("Authenticated faculty profile not found for username: " + facultyUsername);
        }"""
content = content.replace(old_faculty_fallback, new_faculty_fallback)

# 4. uploadAssignment questions fallback: use fetchPersistedQuestionsForSubject
old_q_fallback = """        // Ensure 10 questions exist
        List<String> questions = request.getQuestions();
        if (questions == null || questions.isEmpty()) {
            questions = generateDefaultQuestionsForSubject(subject, examType);
        }"""
new_q_fallback = """        // Ensure questions exist by querying database records
        List<String> questions = request.getQuestions();
        if (questions == null || questions.isEmpty()) {
            questions = fetchPersistedQuestionsForSubject(subject, examType);
        }"""
content = content.replace(old_q_fallback, new_q_fallback)

# 5. uploadAssignment points & due date: use policyProperties
old_due_points = """        LocalDate dueDate = request.getDueDate() != null ? request.getDueDate() : LocalDate.now().plusDays(5);
        int points = request.getPointsReward() != null && request.getPointsReward() > 0 ? request.getPointsReward() : 100;"""
new_due_points = """        LocalDate dueDate = request.getDueDate() != null ? request.getDueDate() : LocalDate.now().plusDays(policyProperties.getDefaultRemedialDueDays());
        int points = request.getPointsReward() != null && request.getPointsReward() > 0 ? request.getPointsReward() : policyProperties.getRemedialPhysicalVerificationPoints();"""
content = content.replace(old_due_points, new_due_points)

# 6. syncRemedialAssignmentsForExam threshold: use policyProperties
old_thresh = "if (score.getPercentage() != null && score.getPercentage() < 70.0 && !Boolean.TRUE.equals(score.getIsExempt()))"
new_thresh = "if (score.getPercentage() != null && score.getPercentage() < policyProperties.getGapRemediationThresholdPercentage() && !Boolean.TRUE.equals(score.getIsExempt()))"
content = content.replace(old_thresh, new_thresh)

# 7. getAssignments: do not return all assignments if subjectId is null
old_get_assign = """        } else {
            list = facultyAssignmentRepository.findAll();
        }"""
new_get_assign = """        } else {
            list = Collections.emptyList();
        }"""
content = content.replace(old_get_assign, new_get_assign)

# 8. getExamTracker: eliminate studentProfileRepository.findAll() / branch fallback
old_tracker_students = """        if (allStudents.isEmpty() && subject.getDepartment() != null) {
            Integer semNum = subject.getSemester() != null ? subject.getSemester().getSemesterNumber() : null;
            if (semNum != null) {
                allStudents = studentProfileRepository.findByBranchAndCurrentSemester(subject.getDepartment(), semNum);
            } else {
                allStudents = studentProfileRepository.findByBranch(subject.getDepartment());
            }
        }"""
new_tracker_students = """        // No arbitrary branch fallback; scope strictly to enrolled students"""
content = content.replace(old_tracker_students, new_tracker_students)

# 9. getExamTracker threshold: use policyProperties
old_tracker_thresh = "boolean scoredBelow70 = percentage != null && percentage < 70.0;"
new_tracker_thresh = "boolean scoredBelow70 = percentage != null && percentage < policyProperties.getGapRemediationThresholdPercentage();"
content = content.replace(old_tracker_thresh, new_tracker_thresh)

# 10. getExamTracker remedial questions & due date in preview
old_tracker_prev = """                    } else {
                        assignmentTitle = "Remedial Assignment: " + subject.getName() + " (" + examType + ")";
                        dueDate = LocalDate.now().plusDays(5);
                        questions = generateDefaultQuestionsForSubject(subject, examType);
                    }"""
new_tracker_prev = """                    } else {
                        assignmentTitle = "Remedial Assignment: " + subject.getName() + " (" + examType + ")";
                        dueDate = LocalDate.now().plusDays(policyProperties.getDefaultRemedialDueDays());
                        questions = fetchPersistedQuestionsForSubject(subject, examType);
                    }"""
content = content.replace(old_tracker_prev, new_tracker_prev)

# Also in task.getFacultyAssignment() == null branch of getExamTracker:
old_tracker_task_q = """                        assignmentTitle = task.getTitle();
                        questions = generateDefaultQuestionsForSubject(subject, examType);"""
new_tracker_task_q = """                        assignmentTitle = task.getTitle();
                        questions = fetchPersistedQuestionsForSubject(subject, examType);"""
content = content.replace(old_tracker_task_q, new_tracker_task_q)

# 11. verifyPhysicalAssignment points and due date
old_verify_points = """                        .pointsReward(100)
                        .dueDate(LocalDate.now().plusDays(5))"""
new_verify_points = """                        .pointsReward(policyProperties.getRemedialPhysicalVerificationPoints())
                        .dueDate(LocalDate.now().plusDays(policyProperties.getDefaultRemedialDueDays()))"""
content = content.replace(old_verify_points, new_verify_points)

# 12. verifyPhysicalAssignment faculty verifier name fallback
old_verifier = """        String facultyName = faculty != null && faculty.getUser() != null
                ? faculty.getUser().getFirstName() + " " + faculty.getUser().getLastName()
                : (facultyUsername != null ? facultyUsername : "Prof. Kulkarni (Course Faculty)");"""
new_verifier = """        if (faculty == null && facultyUsername == null) {
            throw new IllegalArgumentException("Authenticated faculty profile required to verify physical assignment");
        }
        String facultyName = (faculty != null && faculty.getUser() != null)
                ? faculty.getUser().getFirstName() + " " + faculty.getUser().getLastName()
                : facultyUsername;"""
content = content.replace(old_verifier, new_verifier)

# points earned in verifyPhysicalAssignment
old_pts_earned = "int pointsEarned = task.getPointsReward() != null ? task.getPointsReward() : 100;"
new_pts_earned = "int pointsEarned = task.getPointsReward() != null ? task.getPointsReward() : policyProperties.getRemedialPhysicalVerificationPoints();"
content = content.replace(old_pts_earned, new_pts_earned)

# 13. getStudentExamAssessments: do not fall back to querying department if student has no enrollments
old_student_enrolled = """        } else if (student.getBranch() != null) {
            // If no explicit enrollments exist, query department subjects, but NEVER fallback to findAll().limit(16)
            enrolledSubjects = subjectRepository.findByDepartment(student.getBranch()).stream()
                    .sorted(Comparator.comparing(s -> s.getSemester() != null ? s.getSemester().getSemesterNumber() : 1))
                    .collect(Collectors.toList());
        } else {
            enrolledSubjects = Collections.emptyList();
        }"""
new_student_enrolled = """        } else {
            enrolledSubjects = Collections.emptyList();
        }"""
content = content.replace(old_student_enrolled, new_student_enrolled)

# 14. getStudentExamAssessments: remove fabricated standard CIE assessment components
old_cie_fallback = """            // If neither published scheme nor existing scores exist, provide standard CIE assessment components
            if (componentDefs.isEmpty()) {
                componentDefs.add(new ExamComponentDef("UNIT_TEST_1", "Unit Test 1 (UT1)", 30.0));
                componentDefs.add(new ExamComponentDef("IN_SEM", "In-Semester Examination", 30.0));
                componentDefs.add(new ExamComponentDef("UNIT_TEST_2", "Unit Test 2 (UT2)", 30.0));
                componentDefs.add(new ExamComponentDef("TERM_WORK", "Term Work & Continuous Evaluation", 25.0));
                componentDefs.add(new ExamComponentDef("PRELIM", "Preliminary University Exam", 70.0));
            }"""
new_cie_fallback = """            // If neither published scheme nor existing scores exist, componentDefs remains empty (NOT_CONFIGURED)"""
content = content.replace(old_cie_fallback, new_cie_fallback)

# 15. getStudentExamAssessments: remedial questions & points
content = content.replace("questions = generateDefaultQuestionsForSubject(subject, examType);",
                          "questions = fetchPersistedQuestionsForSubject(subject, examType);")
content = content.replace("points = 100;\n                        status = \"PENDING\";\n                        isPhysicallyVerified = false;\n                        dueDate = LocalDate.now().plusDays(5);",
                          "points = policyProperties.getRemedialPhysicalVerificationPoints();\n                        status = \"PENDING\";\n                        isPhysicallyVerified = false;\n                        dueDate = LocalDate.now().plusDays(policyProperties.getDefaultRemedialDueDays());")

# 16. Evaluation state in StudentExamAssessmentDto builder
old_dto_build = """.pointsReward(points)
                        .status(status)
                        .isPhysicallyVerified(isPhysicallyVerified)"""
new_dto_build = """.pointsReward(points)
                        .status(status)
                        .evaluationState(score != null ? (score.getStatus() != null ? score.getStatus() : (Boolean.TRUE.equals(score.getIsAbsent()) ? "ABSENT" : (Boolean.TRUE.equals(score.getIsExempt()) ? "EXEMPT" : "RECORDED"))) : "PENDING")
                        .isPhysicallyVerified(isPhysicallyVerified)"""
content = content.replace(old_dto_build, new_dto_build)

# 17. Replace generateDefaultQuestionsForSubject with fetchPersistedQuestionsForSubject
fetch_method = """    private List<String> fetchPersistedQuestionsForSubject(Subject subject, String examType) {
        if (subject == null) return Collections.emptyList();

        // 1. Try to find persisted questions from DiagnosticQuestionRepository
        List<DiagnosticQuestion> questions = diagnosticQuestionRepository.findQuestionsBySubjectId(subject.getId());
        if (questions != null && !questions.isEmpty()) {
            return questions.stream()
                    .map(DiagnosticQuestion::getQuestionText)
                    .filter(q -> q != null && !q.isBlank())
                    .limit(policyProperties.getRemedialQuestionsCount())
                    .collect(Collectors.toList());
        }

        // 2. Try to find questions from an existing published faculty assignment for this subject
        if (examType != null) {
            Optional<FacultyAssignment> faOpt = facultyAssignmentRepository
                    .findFirstBySubjectIdAndExamTypeAndAssignmentType(subject.getId(), examType, "TEST_LINKED");
            if (faOpt.isPresent()) {
                List<String> parsed = parseQuestionsJson(faOpt.get().getQuestionsJson());
                if (!parsed.isEmpty()) return parsed;
            }
        }

        return Collections.emptyList();
    }
"""

# Replace the 48-line generateDefaultQuestionsForSubject
content = re.sub(r'    private List<String> generateDefaultQuestionsForSubject\(Subject subject, String examType\) \{.*?\n    \}', 
                 fetch_method.strip(), 
                 content, 
                 flags=re.DOTALL)

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)

print("Successfully refactored FacultyAssignmentServiceImpl.java!")

