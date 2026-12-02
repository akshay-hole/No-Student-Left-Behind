import re

path = r"backend/src/main/java/com/no_student_left_behind/backend/service/impl/FacultyAssignmentServiceImpl.java"
with open(path, "r", encoding="utf-8") as f:
    content = f.read()

# 1. Update enrollment and compDisplayName retrieval
target1 = """        // Get all students enrolled in this subject
        List<StudentProfile> allStudents = subjectEnrollmentRepository.findBySubjectId(subject.getId()).stream()
                .map(SubjectEnrollment::getStudentProfile)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        // No arbitrary branch fallback; scope strictly to enrolled students

        // Retrieve dynamic assessment component max marks from subject's published AssessmentScheme if present
        Double compMax = null;
        Optional<AssessmentScheme> publishedScheme = assessmentSchemeRepository
                .findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED");
        if (publishedScheme.isPresent() && publishedScheme.get().getComponents() != null) {
            for (AssessmentComponent c : publishedScheme.get().getComponents()) {
                if (c.getComponentCode().equalsIgnoreCase(examType) && c.getMaxRawMarks() != null) {
                    compMax = c.getMaxRawMarks().doubleValue();
                    break;
                }
            }
        }"""

replacement1 = """        // Get all students enrolled in this subject
        List<SubjectEnrollment> enrollments = subjectEnrollmentRepository.findBySubjectId(subject.getId());
        Map<Long, SubjectEnrollment> enrollmentMap = enrollments.stream()
                .filter(e -> e.getStudentProfile() != null)
                .collect(Collectors.toMap(e -> e.getStudentProfile().getId(), e -> e, (a, b) -> a));

        List<StudentProfile> allStudents = enrollments.stream()
                .map(SubjectEnrollment::getStudentProfile)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        // No arbitrary branch fallback; scope strictly to enrolled students

        // Retrieve dynamic assessment component max marks from subject's published AssessmentScheme if present
        Double compMax = null;
        String compDisplayName = null;
        Optional<AssessmentScheme> publishedScheme = assessmentSchemeRepository
                .findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED");
        if (publishedScheme.isPresent() && publishedScheme.get().getComponents() != null) {
            for (AssessmentComponent c : publishedScheme.get().getComponents()) {
                if (c.getComponentCode().equalsIgnoreCase(examType)) {
                    if (c.getMaxRawMarks() != null) {
                        compMax = c.getMaxRawMarks().doubleValue();
                    }
                    compDisplayName = c.getDisplayName();
                    break;
                }
            }
        }
        if (compDisplayName == null) {
            compDisplayName = formatDisplayName(examType);
        }"""

# Normalize newlines
content = content.replace("\r\n", "\n")
target1 = target1.replace("\r\n", "\n")
replacement1 = replacement1.replace("\r\n", "\n")

if target1 in content:
    content = content.replace(target1, replacement1)
    print("Replaced target1 successfully!")
else:
    print("target1 NOT FOUND!")

target2 = """            rows.add(ExamTrackerRowDto.builder()
                    .studentProfileId(student.getId())
                    .rollNumber(student.getRollNumber())
                    .name(studentName)
                    .currentYearCode(yearCode)
                    .semester(sem)
                    .branch(student.getBranch() != null ? student.getBranch() : subject.getDepartment())
                    .division(student.getDivision())
                    .subjectId(subject.getId())
                    .subjectCode(subject.getCode())
                    .subjectName(subject.getName())
                    .examType(examType)
                    .maxMarks(maxMarks)
                    .obtainedMarks(obtMarks)
                    .percentage(percentage)
                    .scoredBelow70(scoredBelow70)
                    .taskId(taskId)
                    .assignmentId(assignmentId)
                    .assignmentTitle(assignmentTitle)
                    .assignmentStatus(assignmentStatus)
                    .isPhysicallyVerified(isVerified)
                    .verifiedByFacultyName(verifiedByName)
                    .verificationRemarks(remarks)
                    .dueDate(dueDate)
                    .questions(questions)
                    .build());"""

replacement2 = """            SubjectEnrollment enrollment = enrollmentMap.get(student.getId());
            Double attendance = enrollment != null ? enrollment.getAttendancePercentage() : null;
            boolean isEnrolled = enrollment != null;
            String evalState;
            if (!isEnrolled) {
                evalState = "NOT_ENROLLED";
            } else if (score != null && Boolean.TRUE.equals(score.getIsAbsent())) {
                evalState = "ABSENT";
            } else if (score != null && Boolean.TRUE.equals(score.getIsExempt())) {
                evalState = "EXEMPT";
            } else if (obtMarks != null) {
                evalState = "RECORDED";
            } else {
                evalState = "NOT_RECORDED";
            }

            rows.add(ExamTrackerRowDto.builder()
                    .studentProfileId(student.getId())
                    .rollNumber(student.getRollNumber())
                    .name(studentName)
                    .currentYearCode(yearCode)
                    .semester(sem)
                    .branch(student.getBranch() != null ? student.getBranch() : subject.getDepartment())
                    .division(student.getDivision())
                    .subjectId(subject.getId())
                    .subjectCode(subject.getCode())
                    .subjectName(subject.getName())
                    .examType(examType)
                    .assessmentComponentName(compDisplayName)
                    .maxMarks(maxMarks)
                    .obtainedMarks(obtMarks)
                    .percentage(percentage)
                    .attendance(attendance)
                    .evaluationState(evalState)
                    .isEnrolled(isEnrolled)
                    .scoredBelow70(scoredBelow70)
                    .remedialEligible(scoredBelow70)
                    .taskId(taskId)
                    .assignmentId(assignmentId)
                    .assignmentTitle(assignmentTitle)
                    .assignmentStatus(assignmentStatus)
                    .isPhysicallyVerified(isVerified)
                    .verifiedByFacultyName(verifiedByName)
                    .verificationRemarks(remarks)
                    .dueDate(dueDate)
                    .questions(questions)
                    .build());"""

target2 = target2.replace("\r\n", "\n")
replacement2 = replacement2.replace("\r\n", "\n")

if target2 in content:
    content = content.replace(target2, replacement2)
    print("Replaced target2 successfully!")
else:
    print("target2 NOT FOUND!")

with open(path, "w", encoding="utf-8") as f:
    f.write(content)
print("File updated!")

