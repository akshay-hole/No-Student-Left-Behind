package com.no_student_left_behind.backend.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.FacultyAssignmentService;
import com.no_student_left_behind.backend.service.TeachingScopeService;
import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.entity.enums.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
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
    private final com.no_student_left_behind.backend.service.TaskWorkflow workflow;
    private final DiagnosticQuestionRepository diagnosticQuestionRepository;
    private final SubjectEnrollmentRepository subjectEnrollmentRepository;
    private final FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;
    private final AssessmentSchemeRepository assessmentSchemeRepository;
    private final InstitutionalPolicyProperties policyProperties;
    private final TeachingScopeService teachingScopeService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional
    public FacultyAssignmentDto uploadAssignment(FacultyAssignmentUploadRequest request, UserDetails caller) {
        TeachingScopeService.Scope scope = teachingScopeService.requireSubject(caller, request.getSubjectId());
        Subject subject = scope.subject();
        String facultyUsername = scope.actor().username();

        FacultyProfile faculty = scope.actor().faculty();
        if (faculty == null) {
            throw new AccessDeniedException("Only faculty can upload assignments.");
        }

        String assignType = request.getAssignmentType() != null && !request.getAssignmentType().isBlank()
                ? request.getAssignmentType().toUpperCase()
                : "TEST_LINKED";

        String examType = "TEST_LINKED".equalsIgnoreCase(assignType)
                ? assessmentSchemeRepository.requirePublished(subject.getId())
                        .requireActiveComponent(request.getExamType()).getComponentCode() : null;

        // Ensure questions exist by querying database records
        List<String> questions = request.getQuestions();
        if (questions == null || questions.isEmpty()) {
            questions = fetchPersistedQuestionsForSubject(subject, examType);
        }

        String questionsJson = "[]";
        try {
            questionsJson = objectMapper.writeValueAsString(questions);
        } catch (Exception e) {
            log.warn("Could not serialize questions to JSON: {}", e.getMessage());
            questionsJson = String.join("\n", questions);
        }

        LocalDate dueDate = request.getDueDate() != null ? request.getDueDate() : LocalDate.now().plusDays(policyProperties.getDefaultRemedialDueDays());
        int points = request.getPointsReward() != null && request.getPointsReward() > 0 ? request.getPointsReward() : policyProperties.getRemedialPhysicalVerificationPoints();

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
            syncRemedialAssignmentsForExam(subject, examType, assignment, teachingScopeService.rosterIds(scope));
        }

        return mapToDto(assignment, questions);
    }

    /** Creates remedial tasks for low scorers - only for students on the uploader's roster. */
    private void syncRemedialAssignmentsForExam(Subject subject, String examType, FacultyAssignment assignment, Set<Long> roster) {
        double limit = CourseGrading.threshold(assessmentSchemeRepository.requirePublished(subject.getId()), policyProperties);
        List<ExamAssessmentScore> scores = examAssessmentScoreRepository.findBySubjectIdAndExamType(subject.getId(), examType);
        for (ExamAssessmentScore score : scores) {
            if (score.getStudentProfile() == null || !roster.contains(score.getStudentProfile().getId())) continue;
            if (score.getPercentage() != null && score.getPercentage() < limit && isEvaluated(score)) {
                StudentProfile student = score.getStudentProfile();
                if (student == null) continue;

                Optional<AssignedMicroTask> existingTaskOpt = assignedMicroTaskRepository
                        .findFirstByStudentProfileIdAndSubjectIdAndExamType(student.getId(), subject.getId(), examType);

                AssignedMicroTask task;
                if (existingTaskOpt.isPresent()) {
                    task = existingTaskOpt.get();
                if (!"PENDING".equals(task.getStatus())) continue;
                task.setAssignedBy(assignment.getFacultyProfile());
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
                        .assignedBy(assignment.getFacultyProfile())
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
    public List<FacultyAssignmentDto> getAssignments(Long subjectId, String assignmentType, UserDetails caller) {
        if (subjectId != null) {
            teachingScopeService.requireSubject(caller, subjectId);
        }
        List<FacultyAssignment> list;
        if (subjectId != null && assignmentType != null && !assignmentType.isBlank()) {
            list = facultyAssignmentRepository.findBySubjectIdAndAssignmentType(subjectId, assignmentType.toUpperCase());
        } else if (subjectId != null) {
            list = facultyAssignmentRepository.findBySubjectId(subjectId);
        } else {
            list = Collections.emptyList();
        }

        return list.stream().map(a -> {
            List<String> questions = parseQuestionsJson(a.getQuestionsJson());
            return mapToDto(a, questions);
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExamTrackerRowDto> getExamTracker(Long subjectId, String examType, String statusFilter, UserDetails caller) {
        TeachingScopeService.Scope scope = teachingScopeService.requireSubject(caller, subjectId);
        Subject subject = scope.subject();

        // Get all students enrolled in this subject
        List<SubjectEnrollment> enrollments = subjectEnrollmentRepository.findBySubjectId(subject.getId());
        Map<Long, SubjectEnrollment> enrollmentMap = enrollments.stream()
                .filter(e -> e.getStudentProfile() != null)
                .collect(Collectors.toMap(e -> e.getStudentProfile().getId(), e -> e, (a, b) -> a));

        List<StudentProfile> allStudents = teachingScopeService.roster(scope);

        var publishedScheme = assessmentSchemeRepository.requirePublished(subjectId);
        var component = publishedScheme.requireActiveComponent(examType);
        examType = component.getComponentCode();
        String compDisplayName = component.getDisplayName();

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

            var assessment = CourseGrading.component(component, score);
            Double maxMarks = assessment.getMaxMarks().doubleValue();
            Double obtMarks = assessment.getObtainedMarks() == null ? null : assessment.getObtainedMarks().doubleValue();
            Double percentage = assessment.getPercentage() == null ? null : assessment.getPercentage().doubleValue();

            boolean scoredBelow70 = percentage != null && percentage < CourseGrading.threshold(publishedScheme, policyProperties);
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
                if (task != null) {
                    taskId = task.getId();
                    if (task.getFacultyAssignment() != null) {
                        assignmentId = task.getFacultyAssignment().getId();
                        assignmentTitle = task.getFacultyAssignment().getTitle();
                        questions = parseQuestionsJson(task.getFacultyAssignment().getQuestionsJson());
                    } else {
                        assignmentTitle = task.getTitle();
                        questions = fetchPersistedQuestionsForSubject(subject, examType);
                    }
                    dueDate = task.getDueDate();
                    isVerified = Boolean.TRUE.equals(task.getIsPhysicallyVerified());
                    verifiedByName = task.getVerifiedByFacultyName();
                    remarks = task.getVerificationRemarks();

                    if (isVerified) {
                        assignmentStatus = "COMPLETED_VERIFIED";
                    } else if ("SUBMITTED_FOR_REVIEW".equalsIgnoreCase(task.getStatus())) {
                        assignmentStatus = "SUBMITTED_FOR_REVIEW";
                    } else {
                        assignmentStatus = "PENDING";
                    }
                } else {
                    // Read operation does NOT mutate database; construct preview details
                    if (testAssignmentOpt.isPresent()) {
                        FacultyAssignment fa = testAssignmentOpt.get();
                        assignmentId = fa.getId();
                        assignmentTitle = fa.getTitle();
                        dueDate = fa.getDueDate();
                        questions = parseQuestionsJson(fa.getQuestionsJson());
                    } else {
                        assignmentTitle = "Remedial Assignment: " + subject.getName() + " (" + examType + ")";
                        dueDate = LocalDate.now().plusDays(policyProperties.getDefaultRemedialDueDays());
                        questions = fetchPersistedQuestionsForSubject(subject, examType);
                    }
                    assignmentStatus = "PENDING";
                    isVerified = false;
                    taskId = null;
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

            String yearCode = student.getCurrentYearCode() != null
                    ? student.getCurrentYearCode()
                    : (student.getCurrentSemester() != null ? getYearCodeForSemester(student.getCurrentSemester()) : null);
            Integer sem = student.getCurrentSemester() != null
                    ? student.getCurrentSemester()
                    : (subject.getSemester() != null ? subject.getSemester().getSemesterNumber() : null);

            SubjectEnrollment enrollment = enrollmentMap.get(student.getId());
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
    public Map<String, Object> verifyPhysicalAssignment(Long taskId, String remarks, UserDetails caller) {
        return verifyPhysicalAssignment(taskId, null, null, null, remarks, caller);
    }

    @Override
    @Transactional
    public Map<String, Object> verifyPhysicalAssignment(Long taskId, Long studentProfileId, Long subjectId, String examType, String remarks, UserDetails caller) {
        if (taskId == null) {
            var scope = teachingScopeService.requireAllocated(caller, subjectId);
            teachingScopeService.requireStudent(scope, studentProfileId);
            var code = assessmentSchemeRepository.requirePublished(subjectId)
                    .requireActiveComponent(examType).getComponentCode();
            taskId = assignedMicroTaskRepository.findFirstByStudentProfileIdAndSubjectIdAndExamType(studentProfileId, subjectId, code)
                    .map(AssignedMicroTask::getId)
                    .orElseThrow(() -> new IllegalStateException("Wait for a student submission before verifying."));
        }
        return workflow.verifyPhysical(taskId, remarks, caller);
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
            return Collections.emptyList();
        }

        // 1. Load subjects from student's actual enrollments
        List<SubjectEnrollment> enrollments = subjectEnrollmentRepository.findByStudentProfileId(student.getId());
        List<Subject> enrolledSubjects;
        if (!enrollments.isEmpty()) {
            enrolledSubjects = enrollments.stream()
                    .map(SubjectEnrollment::getSubject)
                    .filter(Objects::nonNull)
                    .distinct()
                    .sorted(Comparator.comparing(s -> s.getSemester() != null ? s.getSemester().getSemesterNumber() : 1))
                    .collect(Collectors.toList());
        } else {
            enrolledSubjects = Collections.emptyList();
        }

        // BATCH LOAD: Fetch all scores, tasks, assignments in 3 fast indexed queries
        Map<String, ExamAssessmentScore> scoreMap = examAssessmentScoreRepository.findByStudentProfileId(student.getId()).stream()
                .filter(s -> s.getSubject() != null && s.getExamType() != null)
                .collect(Collectors.toMap(s -> s.getSubject().getId() + "_" + s.getExamType().toUpperCase(), s -> s, (a, b) -> a));

        Map<String, AssignedMicroTask> taskMap = assignedMicroTaskRepository.findByStudentProfileId(student.getId()).stream()
                .filter(t -> t.getSubject() != null && t.getExamType() != null)
                .collect(Collectors.toMap(
                        t -> t.getSubject().getId() + "_" + t.getExamType().toUpperCase(),
                        t -> t,
                        (a, b) -> a
                ));

        var subjectIds = enrolledSubjects.stream().map(Subject::getId).toList();
        Map<String, FacultyAssignment> assignMap = facultyAssignmentRepository.findBySubjectIdIn(subjectIds).stream()
                .filter(fa -> fa.getSubject() != null && fa.getExamType() != null && "TEST_LINKED".equalsIgnoreCase(fa.getAssignmentType()))
                .collect(Collectors.toMap(fa -> fa.getSubject().getId() + "_" + fa.getExamType().toUpperCase(), fa -> fa, (a, b) -> a));

        // Load published schemes for subjects
        Map<Long, AssessmentScheme> publishedSchemeMap = assessmentSchemeRepository.findPublishedForSubjects(subjectIds).stream()
                .filter(s -> s.getSubject() != null && "PUBLISHED".equalsIgnoreCase(s.getStatus()))
                .collect(Collectors.toMap(s -> s.getSubject().getId(), s -> s, (a, b) -> a));

        List<StudentExamAssessmentDto> list = new ArrayList<>();

        for (Subject subject : enrolledSubjects) {
            String instructor = "Faculty Advisor";
            Optional<FacultySubjectAssignment> assignment = facultySubjectAssignmentRepository
                    .findBySubjectId(subject.getId()).stream().findFirst();
            if (assignment.isPresent() && assignment.get().getFacultyProfile() != null && assignment.get().getFacultyProfile().getUser() != null) {
                instructor = assignment.get().getFacultyProfile().getUser().getFirstName() + " " + assignment.get().getFacultyProfile().getUser().getLastName();
            }

            // Determine dynamic components for this subject from published AssessmentScheme
            AssessmentScheme scheme = publishedSchemeMap.get(subject.getId());
            if (scheme == null) continue;
            for (AssessmentComponent compDef : scheme.activeComponents()) {
                String examType = compDef.getComponentCode();
                String key = subject.getId() + "_" + examType.toUpperCase();
                ExamAssessmentScore score = scoreMap.get(key);

                var assessment = CourseGrading.component(compDef, score);
                Double maxMarks = assessment.getMaxMarks().doubleValue();
                Double obtMarks = assessment.getObtainedMarks() == null ? null : assessment.getObtainedMarks().doubleValue();
                Double percentage = assessment.getPercentage() == null ? null : assessment.getPercentage().doubleValue();

                boolean scoredBelow70 = percentage != null && percentage < CourseGrading.threshold(scheme, policyProperties);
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
                            questions = fetchPersistedQuestionsForSubject(subject, examType);
                        }
                    } else if (fa != null) {
                        assignmentId = fa.getId();
                        title = fa.getTitle();
                        description = fa.getDescription();
                        points = fa.getPointsReward();
                        status = "PENDING";
                        isPhysicallyVerified = false;
                        dueDate = fa.getDueDate();
                        questions = parseQuestionsJson(fa.getQuestionsJson());
                    } else {
                        title = "10-Question Remedial Assignment: " + subject.getName() + " (" + examType + ")";
                        description = "Mandatory physical handwritten assignment. Solve all 10 problem statements in notebook and submit to course faculty.";
                        points = policyProperties.getRemedialPhysicalVerificationPoints();
                        status = "PENDING";
                        isPhysicallyVerified = false;
                        dueDate = LocalDate.now().plusDays(policyProperties.getDefaultRemedialDueDays());
                        questions = fetchPersistedQuestionsForSubject(subject, examType);
                    }
                }

                list.add(StudentExamAssessmentDto.builder()
                        .studentProfileId(student.getId())
                        .subjectId(subject.getId())
                        .subjectCode(subject.getCode())
                        .subjectName(subject.getName())
                        .instructorName(instructor)
                        .examType(examType)
                        .examDisplayName(compDef.getDisplayName())
                        .maxMarks(maxMarks)
                        .obtainedMarks(obtMarks)
                        .percentage(percentage)
                        .scoredBelow70(scoredBelow70)
                        .remedialRequired(scoredBelow70)
                        .taskId(taskId)
                        .assignmentId(assignmentId)
                        .assignmentTitle(title)
                        .assignmentDescription(description)
                        .questions(questions)
                        .pointsReward(points)
                        .status(status)
                        .evaluationState(score != null ? (score.getStatus() != null ? score.getStatus() : (Boolean.TRUE.equals(score.getIsAbsent()) ? "ABSENT" : (Boolean.TRUE.equals(score.getIsExempt()) ? "EXEMPT" : "RECORDED"))) : "PENDING")
                        .isPhysicallyVerified(isPhysicallyVerified)
                        .verifiedByFacultyName(verifiedBy)
                        .verificationRemarks(remarks)
                        .dueDate(dueDate)
                        .build());
            }
        }

        return list;
    }

    private static String getYearCodeForSemester(int sem) {
        if (sem <= 2) return "FE";
        if (sem <= 4) return "SE";
        if (sem <= 6) return "TE";
        return "BE";
    }

    @Override
    @Transactional
    public Map<String, Object> markAssignmentSubmittedByStudent(Long taskId, String notes, String studentUsername) {
        workflow.submit(taskId, studentUsername, notes, null, null);
        return Map.of("success", true, "taskId", taskId, "status", "SUBMITTED_FOR_REVIEW",
                "message", "Assignment handed in for faculty review.");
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

private List<String> fetchPersistedQuestionsForSubject(Subject subject, String examType) {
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
    private static boolean isEvaluated(ExamAssessmentScore score) {
        return score != null && !Boolean.TRUE.equals(score.getIsExempt())
                && !"EXEMPT".equalsIgnoreCase(score.getStatus()) && !"PENDING".equalsIgnoreCase(score.getStatus());
    }
}
