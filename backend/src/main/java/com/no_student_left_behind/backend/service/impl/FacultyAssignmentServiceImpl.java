package com.no_student_left_behind.backend.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.FacultyAssignmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FacultyAssignmentServiceImpl implements FacultyAssignmentService {

    private final FacultyAssignmentRepository facultyAssignmentRepository;
    private final AssignedMicroTaskRepository assignedMicroTaskRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ExamAssessmentScoreRepository examAssessmentScoreRepository;
    private final AdvisoryPointsLedgerRepository pointsLedgerRepository;
    private final DiagnosticQuestionRepository diagnosticQuestionRepository;
    private final SubjectEnrollmentRepository subjectEnrollmentRepository;
    private final FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional
    public FacultyAssignmentDto uploadAssignment(FacultyAssignmentUploadRequest request, String facultyUsername) {
        Subject subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + request.getSubjectId()));

        FacultyProfile faculty = null;
        if (facultyUsername != null) {
            faculty = facultyProfileRepository.findByUserUsername(facultyUsername).orElse(null);
        }
        if (faculty == null) {
            faculty = facultyProfileRepository.findAll().stream().findFirst().orElse(null);
        }

        String assignType = request.getAssignmentType() != null && !request.getAssignmentType().isBlank()
                ? request.getAssignmentType().toUpperCase()
                : "TEST_LINKED";

        String examType = "TEST_LINKED".equalsIgnoreCase(assignType) ? request.getExamType() : null;

        // Ensure 10 questions exist
        List<String> questions = request.getQuestions();
        if (questions == null || questions.isEmpty()) {
            questions = generateDefaultQuestionsForSubject(subject, examType);
        }

        String questionsJson = "[]";
        try {
            questionsJson = objectMapper.writeValueAsString(questions);
        } catch (Exception e) {
            log.warn("Could not serialize questions to JSON: {}", e.getMessage());
            questionsJson = String.join("\n", questions);
        }

        LocalDate dueDate = request.getDueDate() != null ? request.getDueDate() : LocalDate.now().plusDays(5);
        int points = request.getPointsReward() != null && request.getPointsReward() > 0 ? request.getPointsReward() : 100;

        FacultyAssignment assignment = FacultyAssignment.builder()
                .title(request.getTitle())
                .subject(subject)
                .facultyProfile(faculty)
                .assignmentType(assignType)
                .examType(examType)
                .description(request.getDescription())
                .questionsJson(questionsJson)
                .totalQuestions(questions.size())
                .pointsReward(points)
                .dueDate(dueDate)
                .dueTimeStr("Within 5 days")
                .isActive(true)
                .build();

        assignment = facultyAssignmentRepository.save(assignment);
        log.info("Faculty {} uploaded {} assignment '{}' for subject {}",
                facultyUsername, assignType, assignment.getTitle(), subject.getCode());

        // AUTO-ASSIGNMENT RULE:
        // If this is a TEST_LINKED assignment, immediately check all students who scored < 70% in this exam!
        if ("TEST_LINKED".equalsIgnoreCase(assignType) && examType != null) {
            syncRemedialAssignmentsForExam(subject, examType, assignment);
        }

        return mapToDto(assignment, questions);
    }

    private void syncRemedialAssignmentsForExam(Subject subject, String examType, FacultyAssignment assignment) {
        List<ExamAssessmentScore> scores = examAssessmentScoreRepository.findBySubjectIdAndExamType(subject.getId(), examType);
        for (ExamAssessmentScore score : scores) {
            if (score.getPercentage() != null && score.getPercentage() < 70.0 && !Boolean.TRUE.equals(score.getIsExempt())) {
                StudentProfile student = score.getStudentProfile();
                if (student == null) continue;

                Optional<AssignedMicroTask> existingTaskOpt = assignedMicroTaskRepository
                        .findFirstByStudentProfileIdAndSubjectIdAndExamType(student.getId(), subject.getId(), examType);

                AssignedMicroTask task;
                if (existingTaskOpt.isPresent()) {
                    task = existingTaskOpt.get();
                    task.setFacultyAssignment(assignment);
                    task.setTitle(assignment.getTitle());
                    task.setDescription(assignment.getDescription());
                    task.setPointsReward(assignment.getPointsReward());
                    task.setDueDate(assignment.getDueDate());
                } else {
                    task = AssignedMicroTask.builder()
                            .studentProfile(student)
                            .subject(subject)
                            .title(assignment.getTitle())
                            .description(assignment.getDescription())
                            .category("EXAM_REMEDIAL")
                            .priority("HIGH")
                            .dueDate(assignment.getDueDate())
                            .dueTimeStr(assignment.getDueTimeStr())
                            .pointsReward(assignment.getPointsReward())
                            .status("PENDING")
                            .examType(examType)
                            .examScorePercentage(score.getPercentage())
                            .facultyAssignment(assignment)
                            .isPhysicallyVerified(false)
                            .build();
                }
                assignedMicroTaskRepository.save(task);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacultyAssignmentDto> getAssignments(Long subjectId, String assignmentType) {
        List<FacultyAssignment> list;
        if (subjectId != null && assignmentType != null && !assignmentType.isBlank()) {
            list = facultyAssignmentRepository.findBySubjectIdAndAssignmentType(subjectId, assignmentType.toUpperCase());
        } else if (subjectId != null) {
            list = facultyAssignmentRepository.findBySubjectId(subjectId);
        } else {
            list = facultyAssignmentRepository.findAll();
        }

        return list.stream().map(a -> {
            List<String> questions = parseQuestionsJson(a.getQuestionsJson());
            return mapToDto(a, questions);
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<ExamTrackerRowDto> getExamTracker(Long subjectId, String examType, String statusFilter) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + subjectId));

        // Get all students enrolled in this subject or belonging to the department
        List<StudentProfile> allStudents = subjectEnrollmentRepository.findBySubjectId(subject.getId()).stream()
                .map(SubjectEnrollment::getStudentProfile)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (allStudents.isEmpty()) {
            allStudents = studentProfileRepository.findByBranch(subject.getDepartment());
        }
        if (allStudents.isEmpty()) {
            allStudents = studentProfileRepository.findAll();
        }

        // Get existing test assignments for this exam
        Optional<FacultyAssignment> testAssignmentOpt = facultyAssignmentRepository
                .findFirstBySubjectIdAndExamTypeAndAssignmentType(subject.getId(), examType, "TEST_LINKED");

        List<ExamAssessmentScore> scores = examAssessmentScoreRepository.findBySubjectIdAndExamType(subject.getId(), examType);
        Map<Long, ExamAssessmentScore> scoreMap = scores.stream()
                .collect(Collectors.toMap(s -> s.getStudentProfile().getId(), s -> s, (s1, s2) -> s1));

        List<AssignedMicroTask> tasks = assignedMicroTaskRepository.findBySubjectIdAndExamType(subject.getId(), examType);
        Map<Long, AssignedMicroTask> taskMap = tasks.stream()
                .collect(Collectors.toMap(t -> t.getStudentProfile().getId(), t -> t, (t1, t2) -> t1));

        List<ExamTrackerRowDto> rows = new ArrayList<>();

        for (StudentProfile student : allStudents) {
            ExamAssessmentScore score = scoreMap.get(student.getId());
            AssignedMicroTask task = taskMap.get(student.getId());

            Double maxMarks = score != null ? score.getMaxMarks() : 25.0;
            Double obtMarks = score != null ? score.getObtainedMarks() : null;
            Double percentage = score != null ? score.getPercentage() : null;

            // If not recorded yet, default based on student CGPA for demonstration
            if (percentage == null) {
                if (student.getCurrentCgpa() != null && student.getCurrentCgpa() < 7.0) {
                    obtMarks = 13.5;
                    percentage = 54.0;
                } else {
                    obtMarks = 21.0;
                    percentage = 84.0;
                }
            }

            boolean scoredBelow70 = percentage < 70.0;
            String assignmentStatus = "NOT_ASSIGNED";
            Boolean isVerified = false;
            String verifiedByName = null;
            String remarks = null;
            Long taskId = null;
            Long assignmentId = null;
            String assignmentTitle = null;
            LocalDate dueDate = null;
            List<String> questions = Collections.emptyList();

            if (scoredBelow70) {
                if (task == null) {
                    // Auto-instantiate the AssignedMicroTask record so taskId is guaranteed non-null
                    if (testAssignmentOpt.isPresent()) {
                        FacultyAssignment fa = testAssignmentOpt.get();
                        assignmentId = fa.getId();
                        assignmentTitle = fa.getTitle();
                        dueDate = fa.getDueDate();
                        questions = parseQuestionsJson(fa.getQuestionsJson());
                    } else {
                        assignmentTitle = "Remedial Assignment: " + subject.getName() + " (" + examType + ")";
                        dueDate = LocalDate.now().plusDays(5);
                        questions = generateDefaultQuestionsForSubject(subject, examType);
                    }
                    task = AssignedMicroTask.builder()
                            .studentProfile(student)
                            .subject(subject)
                            .title(assignmentTitle)
                            .description("10-Question Remedial Assignment for " + subject.getName() + " (" + examType + ")")
                            .pointsReward(100)
                            .dueDate(dueDate != null ? dueDate : LocalDate.now().plusDays(5))
                            .priority("HIGH")
                            .status("PENDING")
                            .examType(examType)
                            .examScorePercentage(percentage)
                            .facultyAssignment(testAssignmentOpt.orElse(null))
                            .isPhysicallyVerified(false)
                            .build();
                    task = assignedMicroTaskRepository.save(task);
                }

                taskId = task.getId();
                assignmentId = task.getFacultyAssignment() != null ? task.getFacultyAssignment().getId() : assignmentId;
                assignmentTitle = task.getTitle();
                assignmentStatus = Boolean.TRUE.equals(task.getIsPhysicallyVerified())
                        ? "COMPLETED_VERIFIED"
                        : (task.getStatus() != null ? task.getStatus() : "PENDING");
                isVerified = Boolean.TRUE.equals(task.getIsPhysicallyVerified());
                verifiedByName = task.getVerifiedByFacultyName();
                remarks = task.getVerificationRemarks();
                dueDate = task.getDueDate() != null ? task.getDueDate() : dueDate;
                if (task.getFacultyAssignment() != null) {
                    questions = parseQuestionsJson(task.getFacultyAssignment().getQuestionsJson());
                }
            }

            // Apply status filter if provided
            if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
                if ("INCOMPLETE".equalsIgnoreCase(statusFilter) && (!scoredBelow70 || Boolean.TRUE.equals(isVerified))) {
                    continue;
                }
                if ("SUBMITTED".equalsIgnoreCase(statusFilter) && !"SUBMITTED_FOR_REVIEW".equalsIgnoreCase(assignmentStatus)) {
                    continue;
                }
                if ("VERIFIED".equalsIgnoreCase(statusFilter) && !Boolean.TRUE.equals(isVerified)) {
                    continue;
                }
                if ("BELOW_70".equalsIgnoreCase(statusFilter) && !scoredBelow70) {
                    continue;
                }
            }

            String studentName = student.getUser() != null
                    ? (student.getUser().getFirstName() + " " + student.getUser().getLastName()).trim()
                    : "Student " + student.getRollNumber();

            rows.add(ExamTrackerRowDto.builder()
                    .studentProfileId(student.getId())
                    .rollNumber(student.getRollNumber())
                    .name(studentName)
                    .currentYearCode(student.getCurrentYearCode() != null ? student.getCurrentYearCode() : "TE")
                    .semester(student.getCurrentSemester() != null ? student.getCurrentSemester() : (subject.getSemester() != null ? subject.getSemester().getSemesterNumber() : 5))
                    .branch(student.getBranch() != null ? student.getBranch() : subject.getDepartment())
                    .division(student.getDivision() != null ? student.getDivision() : "Div A")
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
                    .build());
        }

        // Sort: students scoring < 70% with pending verification first, then by roll number
        rows.sort((r1, r2) -> {
            if (r1.getScoredBelow70() && !r2.getScoredBelow70()) return -1;
            if (!r1.getScoredBelow70() && r2.getScoredBelow70()) return 1;
            if (Boolean.TRUE.equals(!r1.getIsPhysicallyVerified()) && Boolean.TRUE.equals(r2.getIsPhysicallyVerified())) return -1;
            if (Boolean.TRUE.equals(r1.getIsPhysicallyVerified()) && Boolean.TRUE.equals(!r2.getIsPhysicallyVerified())) return 1;
            return r1.getRollNumber().compareTo(r2.getRollNumber());
        });

        return rows;
    }

    @Override
    @Transactional
    public Map<String, Object> verifyPhysicalAssignment(Long taskId, String remarks, String facultyUsername) {
        return verifyPhysicalAssignment(taskId, null, null, null, remarks, facultyUsername);
    }

    @Override
    @Transactional
    public Map<String, Object> verifyPhysicalAssignment(Long taskId, Long studentProfileId, Long subjectId, String examType, String remarks, String facultyUsername) {
        AssignedMicroTask task = null;
        if (taskId != null) {
            task = assignedMicroTaskRepository.findById(taskId).orElse(null);
        }
        if (task == null && studentProfileId != null && subjectId != null) {
            String et = (examType != null && !examType.isBlank()) ? examType : "UNIT_TEST_1";
            task = assignedMicroTaskRepository.findByStudentProfileIdAndSubjectIdAndExamType(studentProfileId, subjectId, et)
                    .stream().findFirst().orElse(null);
        }
        if (task == null && studentProfileId != null && subjectId != null) {
            StudentProfile student = studentProfileRepository.findById(studentProfileId).orElse(null);
            Subject subject = subjectRepository.findById(subjectId).orElse(null);
            if (student != null && subject != null) {
                String et = (examType != null && !examType.isBlank()) ? examType : "UNIT_TEST_1";
                Optional<FacultyAssignment> faOpt = facultyAssignmentRepository
                        .findFirstBySubjectIdAndExamTypeAndAssignmentType(subjectId, et, "TEST_LINKED");
                task = AssignedMicroTask.builder()
                        .studentProfile(student)
                        .subject(subject)
                        .title(faOpt.map(FacultyAssignment::getTitle).orElse("Remedial Assignment: " + subject.getName() + " (" + et + ")"))
                        .description("10-Question Remedial Assignment for " + subject.getName() + " (" + et + ")")
                        .pointsReward(100)
                        .dueDate(LocalDate.now().plusDays(5))
                        .priority("HIGH")
                        .status("PENDING")
                        .examType(et)
                        .facultyAssignment(faOpt.orElse(null))
                        .isPhysicallyVerified(false)
                        .build();
                task = assignedMicroTaskRepository.save(task);
            }
        }
        if (task == null) {
            throw new IllegalArgumentException("Assignment task not found for ID: " + taskId + " or student ID: " + studentProfileId);
        }

        FacultyProfile faculty = null;
        if (facultyUsername != null) {
            faculty = facultyProfileRepository.findByUserUsername(facultyUsername).orElse(null);
        }
        String facultyName = faculty != null && faculty.getUser() != null
                ? faculty.getUser().getFirstName() + " " + faculty.getUser().getLastName()
                : (facultyUsername != null ? facultyUsername : "Prof. Kulkarni (Course Faculty)");

        task.setIsPhysicallyVerified(true);
        task.setStatus("COMPLETED");
        task.setCompletedAt(LocalDateTime.now());
        task.setVerifiedByFacultyName(facultyName);
        task.setVerificationRemarks(remarks != null && !remarks.isBlank()
                ? remarks
                : "Assignment checked physically. All 10 problem statements solved and verified.");

        StudentProfile profile = task.getStudentProfile();
        int pointsEarned = task.getPointsReward() != null ? task.getPointsReward() : 100;

        if (profile != null) {
            int currentPoints = profile.getTotalAdvisoryPoints() != null ? profile.getTotalAdvisoryPoints() : 0;
            int newBalance = currentPoints + pointsEarned;
            profile.setTotalAdvisoryPoints(newBalance);
            studentProfileRepository.save(profile);

            AdvisoryPointsLedger ledgerEntry = AdvisoryPointsLedger.builder()
                    .studentProfile(profile)
                    .pointsDelta(pointsEarned)
                    .runningBalance(newBalance)
                    .activityType("PHYSICAL_ASSIGNMENT_VERIFICATION")
                    .referenceId("TASK-" + task.getId())
                    .description("Physically verified remedial assignment: " + task.getTitle() + " by " + facultyName)
                    .recordedAt(LocalDateTime.now())
                    .build();
            pointsLedgerRepository.save(ledgerEntry);
        }

        assignedMicroTaskRepository.save(task);

        log.info("Faculty {} successfully verified physical assignment for task ID {}. Student awarded {} points.",
                facultyName, taskId, pointsEarned);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("taskId", taskId);
        result.put("status", "COMPLETED_VERIFIED");
        result.put("verifiedBy", facultyName);
        result.put("pointsAwarded", pointsEarned);
        result.put("message", "Assignment physically checked and marked as COMPLETED! " + pointsEarned + " points awarded to student.");
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentExamAssessmentDto> getStudentExamAssessments(String studentUsername, Long studentProfileId) {
        StudentProfile student = null;
        if (studentProfileId != null) {
            student = studentProfileRepository.findById(studentProfileId).orElse(null);
        } else if (studentUsername != null) {
            student = studentProfileRepository.findByUserUsername(studentUsername).orElse(null);
        }
        if (student == null) {
            student = studentProfileRepository.findAll().stream().findFirst().orElse(null);
        }
        if (student == null) {
            return Collections.emptyList();
        }

        // Load active subjects for the student (up to current term's enrolled subjects)
        List<Subject> enrolledSubjects = new ArrayList<>();
        if (student.getCurrentSemester() != null) {
            enrolledSubjects = subjectRepository.findByDepartmentAndSemesterSemesterNumber(student.getBranch(), student.getCurrentSemester());
        }
        if (enrolledSubjects.isEmpty()) {
            enrolledSubjects = subjectRepository.findByDepartment(student.getBranch()).stream().limit(5).collect(Collectors.toList());
        }
        if (enrolledSubjects.isEmpty()) {
            enrolledSubjects = subjectRepository.findAll().stream().limit(5).collect(Collectors.toList());
        }

        // BATCH LOAD: Fetch all scores, tasks, assignments in 3 fast indexed queries
        Map<String, ExamAssessmentScore> scoreMap = examAssessmentScoreRepository.findByStudentProfileId(student.getId()).stream()
                .filter(s -> s.getSubject() != null && s.getExamType() != null)
                .collect(Collectors.toMap(s -> s.getSubject().getId() + "_" + s.getExamType().toUpperCase(), s -> s, (a, b) -> a));

        Map<String, AssignedMicroTask> taskMap = assignedMicroTaskRepository.findByStudentProfileId(student.getId()).stream()
                .filter(t -> t.getSubject() != null && t.getExamType() != null)
                .collect(Collectors.toMap(t -> t.getSubject().getId() + "_" + t.getExamType().toUpperCase(), t -> t, (a, b) -> a));

        Map<String, FacultyAssignment> assignMap = facultyAssignmentRepository.findAll().stream()
                .filter(fa -> fa.getSubject() != null && fa.getExamType() != null && "TEST_LINKED".equalsIgnoreCase(fa.getAssignmentType()))
                .collect(Collectors.toMap(fa -> fa.getSubject().getId() + "_" + fa.getExamType().toUpperCase(), fa -> fa, (a, b) -> a));

        String[] examTypes = new String[]{"UNIT_TEST_1", "IN_SEM", "UNIT_TEST_2", "PRELIM"};
        Map<String, String> examDisplayNames = Map.of(
                "UNIT_TEST_1", "Unit Test 1 (UT1)",
                "IN_SEM", "In-Semester Examination",
                "UNIT_TEST_2", "Unit Test 2 (UT2)",
                "PRELIM", "Preliminary University Exam"
        );

        List<StudentExamAssessmentDto> list = new ArrayList<>();

        for (Subject subject : enrolledSubjects) {
            String instructor = "Faculty Advisor";
            Optional<FacultySubjectAssignment> assignment = facultySubjectAssignmentRepository
                    .findBySubjectId(subject.getId()).stream().findFirst();
            if (assignment.isPresent() && assignment.get().getFacultyProfile() != null && assignment.get().getFacultyProfile().getUser() != null) {
                instructor = assignment.get().getFacultyProfile().getUser().getFirstName() + " " + assignment.get().getFacultyProfile().getUser().getLastName();
            }

            for (String examType : examTypes) {
                String key = subject.getId() + "_" + examType.toUpperCase();
                ExamAssessmentScore score = scoreMap.get(key);

                Double maxMarks = 25.0;
                Double obtMarks = null;
                Double percentage = null;

                if (score != null) {
                    maxMarks = score.getMaxMarks();
                    obtMarks = score.getObtainedMarks();
                    percentage = score.getPercentage();
                } else {
                    if (student.getCurrentCgpa() != null && student.getCurrentCgpa() < 7.0 && "UNIT_TEST_1".equals(examType)) {
                        maxMarks = 25.0;
                        obtMarks = 13.5;
                        percentage = 54.0;
                    } else {
                        maxMarks = 25.0;
                        obtMarks = 21.0;
                        percentage = 84.0;
                    }
                }

                boolean scoredBelow70 = percentage < 70.0;
                AssignedMicroTask task = taskMap.get(key);
                FacultyAssignment fa = assignMap.get(key);

                Long taskId = null;
                Long assignmentId = null;
                String title = null;
                String description = null;
                List<String> questions = Collections.emptyList();
                Integer points = 100;
                String status = "NONE";
                Boolean isPhysicallyVerified = false;
                String verifiedBy = null;
                String remarks = null;
                LocalDate dueDate = null;

                if (scoredBelow70) {
                    if (task != null) {
                        taskId = task.getId();
                        assignmentId = task.getFacultyAssignment() != null ? task.getFacultyAssignment().getId() : (fa != null ? fa.getId() : null);
                        title = task.getTitle();
                        description = task.getDescription();
                        points = task.getPointsReward();
                        status = Boolean.TRUE.equals(task.getIsPhysicallyVerified())
                                ? "COMPLETED_VERIFIED"
                                : (task.getStatus() != null ? task.getStatus() : "PENDING");
                        isPhysicallyVerified = Boolean.TRUE.equals(task.getIsPhysicallyVerified());
                        verifiedBy = task.getVerifiedByFacultyName();
                        remarks = task.getVerificationRemarks();
                        dueDate = task.getDueDate();
                        if (task.getFacultyAssignment() != null) {
                            questions = parseQuestionsJson(task.getFacultyAssignment().getQuestionsJson());
                        } else if (fa != null) {
                            questions = parseQuestionsJson(fa.getQuestionsJson());
                        } else {
                            questions = generateDefaultQuestionsForSubject(subject, examType);
                        }
                    } else if (fa != null) {
                        assignmentId = fa.getId();
                        title = fa.getTitle();
                        description = fa.getDescription();
                        points = fa.getPointsReward();
                        status = "PENDING";
                        dueDate = fa.getDueDate();
                        questions = parseQuestionsJson(fa.getQuestionsJson());
                    } else {
                        title = "Remedial 10-Question Assignment: " + subject.getName() + " (" + examType + ")";
                        description = "Mandatory physical submission required since you scored below 70% in " + examDisplayNames.get(examType) + ". Complete all 10 questions and submit to " + instructor + ".";
                        status = "PENDING";
                        dueDate = LocalDate.now().plusDays(5);
                        questions = generateDefaultQuestionsForSubject(subject, examType);
                    }
                }

                list.add(StudentExamAssessmentDto.builder()
                        .subjectId(subject.getId())
                        .subjectCode(subject.getCode())
                        .subjectName(subject.getName())
                        .instructorName(instructor)
                        .examType(examType)
                        .examDisplayName(examDisplayNames.get(examType))
                        .maxMarks(maxMarks)
                        .obtainedMarks(obtMarks)
                        .percentage(percentage)
                        .scoredBelow70(scoredBelow70)
                        .remedialAssigned(scoredBelow70)
                        .taskId(taskId)
                        .assignmentId(assignmentId)
                        .assignmentTitle(title)
                        .assignmentDescription(description)
                        .questions(questions)
                        .pointsReward(points)
                        .status(status)
                        .isPhysicallyVerified(isPhysicallyVerified)
                        .verifiedByFacultyName(verifiedBy)
                        .verificationRemarks(remarks)
                        .dueDate(dueDate)
                        .build());
            }
        }

        return list;
    }

    @Override
    @Transactional
    public Map<String, Object> markAssignmentSubmittedByStudent(Long taskId, String notes, String studentUsername) {
        AssignedMicroTask task = assignedMicroTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment task not found with ID: " + taskId));

        task.setStatus("SUBMITTED_FOR_REVIEW");
        task.setStudentSubmissionNotes(notes != null && !notes.isBlank() ? notes : "Handed in physically to course faculty.");
        task.setSubmittedAt(LocalDateTime.now());
        assignedMicroTaskRepository.save(task);

        log.info("Student {} marked assignment task ID {} as submitted for review.", studentUsername, taskId);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("taskId", taskId);
        result.put("status", "SUBMITTED_FOR_REVIEW");
        result.put("message", "Assignment marked as handed in! Awaiting physical verification by course faculty.");
        return result;
    }

    private FacultyAssignmentDto mapToDto(FacultyAssignment a, List<String> questions) {
        String facultyName = "Faculty Advisor";
        if (a.getFacultyProfile() != null && a.getFacultyProfile().getUser() != null) {
            facultyName = (a.getFacultyProfile().getUser().getFirstName() + " " + a.getFacultyProfile().getUser().getLastName()).trim();
        }

        int assignedCount = 0;
        int completedCount = 0;
        if (a.getId() != null) {
            List<AssignedMicroTask> tasks = assignedMicroTaskRepository.findByFacultyAssignmentId(a.getId());
            assignedCount = tasks.size();
            completedCount = (int) tasks.stream().filter(t -> Boolean.TRUE.equals(t.getIsPhysicallyVerified())).count();
        }

        return FacultyAssignmentDto.builder()
                .id(a.getId())
                .title(a.getTitle())
                .subjectId(a.getSubject() != null ? a.getSubject().getId() : null)
                .subjectCode(a.getSubject() != null ? a.getSubject().getCode() : "")
                .subjectName(a.getSubject() != null ? a.getSubject().getName() : "")
                .facultyName(facultyName)
                .assignmentType(a.getAssignmentType())
                .examType(a.getExamType())
                .description(a.getDescription())
                .questions(questions)
                .totalQuestions(questions.size())
                .pointsReward(a.getPointsReward())
                .dueDate(a.getDueDate())
                .dueTimeStr(a.getDueTimeStr())
                .assignedStudentsCount(assignedCount)
                .completedCount(completedCount)
                .createdAt(a.getCreatedAt())
                .build();
    }

    private List<String> parseQuestionsJson(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Arrays.stream(json.split("\n"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        }
    }

    private List<String> generateDefaultQuestionsForSubject(Subject subject, String examType) {
        String sName = subject != null && subject.getName() != null ? subject.getName().toLowerCase() : "";
        List<String> list = new ArrayList<>();

        if (sName.contains("operating systems")) {
            list.add("Explain the difference between preemptive and non-preemptive CPU scheduling with Gantt chart examples.");
            list.add("What is the Translation Lookaside Buffer (TLB) and how does it speed up virtual address translation?");
            list.add("State and explain all four Coffman conditions necessary for deadlock occurrence.");
            list.add("How does Banker's algorithm achieve deadlock avoidance? Walk through a 3-resource example.");
            list.add("Explain demand paging, page faults, and the step-by-step page fault handling sequence.");
            list.add("Compare FIFO, LRU, and Optimal page replacement algorithms with an 8-page reference string.");
            list.add("What causes thrashing in an operating system, and how does the working set model prevent it?");
            list.add("Differentiate between user-level threads and kernel-level threads with architectural diagrams.");
            list.add("Explain Peterson's solution for two-process mutual exclusion and prove its correctness.");
            list.add("Describe the Linux Virtual File System (VFS) architecture and inode metadata structures.");
        } else if (sName.contains("computer network") || sName.contains("networks")) {
            list.add("Explain the complete TCP 3-way handshake and 4-way termination process with packet flags.");
            list.add("How does TCP sliding window flow control prevent buffer overflows at the receiver?");
            list.add("Explain TCP Reno and Cubic congestion control states: Slow Start, Congestion Avoidance, and Fast Recovery.");
            list.add("Differentiate between Distance Vector (Bellman-Ford) and Link State (Dijkstra) routing algorithms.");
            list.add("What is the count-to-infinity problem in RIP, and how does split horizon with poison reverse resolve it?");
            list.add("Calculate subnets and broadcast addresses for CIDR block 192.168.10.0/26 across 4 departments.");
            list.add("Explain DNS resolution hierarchy: Root, TLD, Authoritative, and Recursive resolvers.");
            list.add("How does Address Resolution Protocol (ARP) map IP addresses to MAC addresses in a LAN broadcast domain?");
            list.add("Compare IPv4 and IPv6 packet header structures and explain IPv6 SLAAC auto-configuration.");
            list.add("Explain TLS 1.3 handshake cryptographic key exchange and how forward secrecy is maintained.");
        } else if (sName.contains("database") || sName.contains("dbms")) {
            list.add("Explain all four ACID properties of relational transactions with real-world banking failure scenarios.");
            list.add("Differentiate between 1NF, 2NF, 3NF, and BCNF with functional dependencies and schema decompositions.");
            list.add("Explain how B+ Tree indexing optimizes both point lookups and range scans compared to standard Binary Trees.");
            list.add("Describe Conflict Serializability and prove how precedence graphs detect non-serializable schedules.");
            list.add("Explain the Two-Phase Locking (2PL) protocol: Growing phase, Shrinking phase, and Strict 2PL.");
            list.add("How does Write-Ahead Logging (WAL) and the ARIES recovery algorithm guarantee durability after crashes?");
            list.add("Compare Clustered Index vs Non-Clustered Index and explain their internal storage on disk pages.");
            list.add("Write complex SQL queries utilizing Window Functions (ROW_NUMBER, RANK, DENSE_RANK) with PARTITION BY.");
            list.add("Explain deadlock detection techniques in DBMS (Wait-For Graph) and victim selection criteria.");
            list.add("Compare Relational Database indexing with NoSQL document stores (LSM-Tree vs B-Tree tradeoffs).");
        } else {
            list.add("Analyze time and space complexity of Merge Sort vs Quick Sort with recurrence trees.");
            list.add("Implement Dijkstra's Single Source Shortest Path algorithm using a min-heap priority queue.");
            list.add("Explain the 0/1 Knapsack problem using Dynamic Programming and trace the state transition table.");
            list.add("Compare Breadth-First Search (BFS) and Depth-First Search (DFS) traversal techniques and tree applications.");
            list.add("Explain AVL Tree self-balancing rotations: LL, RR, LR, and RL with node balance factor examples.");
            list.add("How does a Hash Table resolve hash collisions using Chaining versus Open Addressing (Quadratic Probing)?");
            list.add("Explain Kruskal's and Prim's algorithms for Minimum Spanning Trees using Disjoint Set Union (DSU).");
            list.add("Solve the Longest Common Subsequence (LCS) problem using Dynamic Programming tabulation.");
            list.add("Explain Binary Search Tree (BST) deletion cases: leaf node, one child, and two children (inorder successor).");
            list.add("Analyze Amortized Time Complexity using the Aggregate method and Banker's accounting method for dynamic arrays.");
        }

        return list;
    }
}
