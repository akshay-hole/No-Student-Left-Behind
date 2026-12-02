with open('backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java', 'r', encoding='utf-8') as f:
    content = f.read()

old_injection = '    private final com.no_student_left_behind.backend.service.StudentAcademicService studentAcademicService;'
new_injection = """    private final SubjectEnrollmentRepository subjectEnrollmentRepository;
    private final com.no_student_left_behind.backend.service.StudentAcademicService studentAcademicService;"""

content = content.replace(old_injection, new_injection)

# Fix lines 65-73 in getStudentsBySubject
old_res = """        List<StudentProfile> students = assignmentRepository.findBySubjectId(subject.getId()).isEmpty()
                ? Collections.emptyList()
                : Collections.emptyList();

        // Enrolled students or department cohort
        students = studentProfileRepository.findByBranchAndCurrentSemester(dept, semNum);
        if (students.isEmpty() && dept != null) {
            students = studentProfileRepository.findByBranch(dept);
        }"""

new_res = """        List<StudentProfile> students = subjectEnrollmentRepository.findBySubjectId(subject.getId()).stream()
                .map(SubjectEnrollment::getStudentProfile)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (students.isEmpty() && dept != null) {
            students = studentProfileRepository.findByBranchAndCurrentSemester(dept, semNum);
            if (students.isEmpty()) {
                students = studentProfileRepository.findByBranch(dept);
            }
        }"""

content = content.replace(old_res, new_res)

with open('backend/src/main/java/com/no_student_left_behind/backend/service/impl/TeachingAllocationServiceImpl.java', 'w', encoding='utf-8') as f:
    f.write(content)

print("Injected subjectEnrollmentRepository into TeachingAllocationServiceImpl!")

