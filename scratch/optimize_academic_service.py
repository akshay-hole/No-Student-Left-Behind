import os

path = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/StudentAcademicServiceImpl.java'
with open(path, 'r', encoding='utf-8') as f:
    code = f.read()

# Add EvaluationContext helper class definition before SemesterEvaluationResult
ctx_class = """    private static class EvaluationContext {
        final Map<Long, List<ExamAssessmentScore>> scoresBySubjectId;
        final Map<Long, AssessmentScheme> schemeBySubjectId;
        final Map<Long, List<AssessmentComponent>> componentsBySchemeId;
        final Map<Long, FacultySubjectAssignment> assignmentBySubjectId;

        EvaluationContext(
                List<ExamAssessmentScore> allScores,
                List<AssessmentScheme> allSchemes,
                List<AssessmentComponent> allComponents,
                List<FacultySubjectAssignment> allAssignments
        ) {
            this.scoresBySubjectId = allScores.stream()
                    .filter(s -> s.getSubject() != null)
                    .collect(Collectors.groupingBy(s -> s.getSubject().getId()));

            this.schemeBySubjectId = allSchemes.stream()
                    .filter(s -> s.getSubject() != null && "PUBLISHED".equalsIgnoreCase(s.getStatus()))
                    .collect(Collectors.toMap(s -> s.getSubject().getId(), s -> s, (a, b) -> a));

            this.componentsBySchemeId = allComponents.stream()
                    .filter(c -> c.getScheme() != null)
                    .collect(Collectors.groupingBy(c -> c.getScheme().getId()));

            this.assignmentBySubjectId = allAssignments.stream()
                    .filter(a -> a.getSubject() != null)
                    .collect(Collectors.toMap(a -> a.getSubject().getId(), a -> a, (a, b) -> a));
        }
    }

    private EvaluationContext createEvaluationContext(StudentProfile student) {
        return new EvaluationContext(
                examAssessmentScoreRepository.findByStudentProfileId(student.getId()),
                assessmentSchemeRepository.findAll(),
                assessmentComponentRepository.findAll(),
                facultySubjectAssignmentRepository.findAll()
        );
    }
"""

target_before_value_objects = "    // Value Objects for Evaluation Pipeline"
if target_before_value_objects in code:
    code = code.replace(target_before_value_objects, ctx_class + "\n" + target_before_value_objects)
else:
    print("Could not find target_before_value_objects")

# Update getLongitudinalHistory to initialize EvaluationContext and pass it
old_loop = """            // Process enrolled courses and evaluate grades for this semester
            SemesterEvaluationResult evalResult = evaluateSemester(student, sem);"""

new_loop = """            // Process enrolled courses and evaluate grades for this semester
            SemesterEvaluationResult evalResult = evaluateSemester(student, sem, ctx);"""

code = code.replace(
    "        int admissionYear = student.getAdmissionYear() != null ? student.getAdmissionYear() : 2023;\n\n        for (Semester sem : allSemesters) {",
    "        int admissionYear = student.getAdmissionYear() != null ? student.getAdmissionYear() : 2023;\n        EvaluationContext ctx = createEvaluationContext(student);\n\n        for (Semester sem : allSemesters) {"
)
code = code.replace(old_loop, new_loop)

# Update getTranscript to use createEvaluationContext
old_transcript_eval = """        if (sem != null) {
            SemesterEvaluationResult eval = evaluateSemester(student, sem);
            courses = eval.getCourses();
        }"""

new_transcript_eval = """        if (sem != null) {
            EvaluationContext ctx = createEvaluationContext(student);
            SemesterEvaluationResult eval = evaluateSemester(student, sem, ctx);
            courses = eval.getCourses();
        }"""

code = code.replace(old_transcript_eval, new_transcript_eval)

# Update evaluateSemester signature and lookups
old_eval_sem_head = "    private SemesterEvaluationResult evaluateSemester(StudentProfile student, Semester sem) {"
new_eval_sem_head = "    private SemesterEvaluationResult evaluateSemester(StudentProfile student, Semester sem, EvaluationContext ctx) {"

code = code.replace(old_eval_sem_head, new_eval_sem_head)

old_lookup_block = """            // Instructor lookup
            String instructor = "Course Faculty Advisor";
            Optional<FacultySubjectAssignment> assignment = facultySubjectAssignmentRepository
                    .findBySubjectId(subject.getId()).stream().findFirst();
            if (assignment.isPresent() && assignment.get().getFacultyProfile() != null && assignment.get().getFacultyProfile().getUser() != null) {
                instructor = assignment.get().getFacultyProfile().getUser().getFirstName() + " " + assignment.get().getFacultyProfile().getUser().getLastName();
            }

            // Real exam assessment scores query
            List<ExamAssessmentScore> scores = examAssessmentScoreRepository
                    .findByStudentProfileIdAndSubjectId(student.getId(), subject.getId());

            // Check dynamic assessment scheme
            AssessmentScheme scheme = assessmentSchemeRepository
                    .findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED").orElse(null);

            CourseEvaluation courseEval = evaluateCourse(subject, scores, scheme, subjectAttendance, instructor, credits, semNum);"""

new_lookup_block = """            // Fast in-memory Instructor lookup from EvaluationContext
            String instructor = "Course Faculty Advisor";
            FacultySubjectAssignment assignment = ctx != null ? ctx.assignmentBySubjectId.get(subject.getId()) : null;
            if (assignment != null && assignment.getFacultyProfile() != null && assignment.getFacultyProfile().getUser() != null) {
                instructor = assignment.getFacultyProfile().getUser().getFirstName() + " " + assignment.getFacultyProfile().getUser().getLastName();
            }

            // Real exam assessment scores query from EvaluationContext
            List<ExamAssessmentScore> scores = ctx != null 
                    ? ctx.scoresBySubjectId.getOrDefault(subject.getId(), Collections.emptyList())
                    : examAssessmentScoreRepository.findByStudentProfileIdAndSubjectId(student.getId(), subject.getId());

            // Check dynamic assessment scheme from EvaluationContext
            AssessmentScheme scheme = ctx != null
                    ? ctx.schemeBySubjectId.get(subject.getId())
                    : assessmentSchemeRepository.findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED").orElse(null);

            CourseEvaluation courseEval = evaluateCourse(subject, scores, scheme, subjectAttendance, instructor, credits, semNum, ctx);"""

code = code.replace(old_lookup_block, new_lookup_block)

# Update evaluateCourse signature and component lookup
old_eval_course_sig = """    private CourseEvaluation evaluateCourse(
            Subject subject,
            List<ExamAssessmentScore> scores,
            AssessmentScheme scheme,
            Double attendance,
            String instructor,
            int credits,
            int semesterNumber
    ) {"""

new_eval_course_sig = """    private CourseEvaluation evaluateCourse(
            Subject subject,
            List<ExamAssessmentScore> scores,
            AssessmentScheme scheme,
            Double attendance,
            String instructor,
            int credits,
            int semesterNumber,
            EvaluationContext ctx
    ) {"""

code = code.replace(old_eval_course_sig, new_eval_course_sig)

old_comp_lookup = """        if (scheme != null && scheme.getComponents() != null && !scheme.getComponents().isEmpty()) {
            List<AssessmentComponent> components = assessmentComponentRepository
                    .findBySchemeIdOrderBySequenceOrderAsc(scheme.getId());"""

new_comp_lookup = """        if (scheme != null && scheme.getComponents() != null && !scheme.getComponents().isEmpty()) {
            List<AssessmentComponent> components = (ctx != null && ctx.componentsBySchemeId.containsKey(scheme.getId()))
                    ? ctx.componentsBySchemeId.get(scheme.getId()).stream()
                            .sorted(Comparator.comparing(c -> c.getSequenceOrder() != null ? c.getSequenceOrder() : 0))
                            .toList()
                    : assessmentComponentRepository.findBySchemeIdOrderBySequenceOrderAsc(scheme.getId());"""

code = code.replace(old_comp_lookup, new_comp_lookup)

# Conditional save on se in evaluateSemester
old_se_save = """            // Sync evaluation to SubjectEnrollment
            if (courseEval.getTotalScore() != null) {
                se.setTotalScore(courseEval.getTotalScore());
            }
            if (courseEval.getGrade() != null && !"PENDING".equalsIgnoreCase(courseEval.getGrade())) {
                se.setOfficialGrade(courseEval.getGrade());
            } else {
                se.setOfficialGrade(null);
            }
            subjectEnrollmentRepository.save(se);"""

new_se_save = """            // Sync evaluation to SubjectEnrollment only if values changed
            boolean seChanged = false;
            if (courseEval.getTotalScore() != null && !Objects.equals(se.getTotalScore(), courseEval.getTotalScore())) {
                se.setTotalScore(courseEval.getTotalScore());
                seChanged = true;
            }
            String targetGrade = (courseEval.getGrade() != null && !"PENDING".equalsIgnoreCase(courseEval.getGrade()))
                    ? courseEval.getGrade()
                    : null;
            if (!Objects.equals(se.getOfficialGrade(), targetGrade)) {
                se.setOfficialGrade(targetGrade);
                seChanged = true;
            }
            if (seChanged) {
                subjectEnrollmentRepository.save(se);
            }"""

code = code.replace(old_se_save, new_se_save)

# Conditional save on saveOrPreserveAcademicRecord
old_rec_save = """        if (eval.getSgpa() != null) {
            record.setTermSgpa(eval.getSgpa());
        }
        if (currentCgpa != null) {
            record.setCumulativeCgpa(currentCgpa.doubleValue());
        }
        if (eval.getAverageAttendance() != null) {
            record.setAttendancePercentage(eval.getAverageAttendance());
        }
        record.setStatus(eval.getStatus());
        record.setRemarks(eval.getRemarks());

        academicRecordRepository.save(record);"""

new_rec_save = """        boolean changed = record.getId() == null;
        if (eval.getSgpa() != null && !Objects.equals(record.getTermSgpa(), eval.getSgpa())) {
            record.setTermSgpa(eval.getSgpa());
            changed = true;
        }
        if (currentCgpa != null && !Objects.equals(record.getCumulativeCgpa(), currentCgpa.doubleValue())) {
            record.setCumulativeCgpa(currentCgpa.doubleValue());
            changed = true;
        }
        if (eval.getAverageAttendance() != null && !Objects.equals(record.getAttendancePercentage(), eval.getAverageAttendance())) {
            record.setAttendancePercentage(eval.getAverageAttendance());
            changed = true;
        }
        if (!Objects.equals(record.getStatus(), eval.getStatus())) {
            record.setStatus(eval.getStatus());
            changed = true;
        }
        if (!Objects.equals(record.getRemarks(), eval.getRemarks())) {
            record.setRemarks(eval.getRemarks());
            changed = true;
        }

        if (changed) {
            academicRecordRepository.save(record);
        }"""

code = code.replace(old_rec_save, new_rec_save)

with open(path, 'w', encoding='utf-8') as f:
    f.write(code)

print("Optimized StudentAcademicServiceImpl.java successfully!")

