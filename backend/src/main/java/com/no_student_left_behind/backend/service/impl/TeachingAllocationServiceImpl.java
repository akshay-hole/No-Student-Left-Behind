package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.StaffScopeService;
import com.no_student_left_behind.backend.service.TeachingAllocationService;
import com.no_student_left_behind.backend.service.TeachingScopeService;
import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TeachingAllocationServiceImpl implements TeachingAllocationService {

    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final SubjectRepository subjectRepository;
    private final SyllabusTopicRepository syllabusTopicRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ExamAssessmentScoreRepository examAssessmentScoreRepository;
    private final StudentWeakTopicRepository studentWeakTopicRepository;
    private final AssignedMicroTaskRepository assignedMicroTaskRepository;
    private final AssessmentSchemeRepository assessmentSchemeRepository;
    private final AssessmentComponentRepository assessmentComponentRepository;
    private final SubjectEnrollmentRepository subjectEnrollmentRepository;
    private final com.no_student_left_behind.backend.service.StudentAcademicService studentAcademicService;
    private final InstitutionalPolicyProperties policyProperties;
    private final TeachingScopeService teachingScopeService;
    private final StaffScopeService staffScopeService;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<FacultySubjectAssignmentDto> getMyAssignedSubjects(String username) {
        if (username == null || username.isBlank()) {
            return Collections.emptyList();
        }

        // Only real, active allocations. There is deliberately no department fallback: the class
        // records behind each subject are open only to the allocated faculty (TeachingScopeService).
        List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyProfileUserUsername(username).stream()
                .filter(a -> !Boolean.FALSE.equals(a.getIsActive()) && a.getSubject() != null)
                .toList();

        return assignments.stream()
                .map(a -> mapSubjectToAssignmentDto(a, a.getFacultyProfile(), a.getSubject()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacultyCohortStudentDto> getStudentsBySubject(Long subjectId, UserDetails caller) {
        TeachingScopeService.Scope scope = teachingScopeService.requireSubject(caller, subjectId);
        List<StudentProfile> students = teachingScopeService.roster(scope);

        return students.stream()
                .map(s -> {
                    long weakCount = studentWeakTopicRepository.countByStudentProfileIdAndIsResolvedFalse(s.getId());
                    String risk = weakCount >= 2 ? "High" : (weakCount == 1 ? "Moderate" : "Low");

                    return FacultyCohortStudentDto.builder()
                            .id(s.getId())
                            .name(s.getUser().getFirstName() + " " + s.getUser().getLastName())
                            .rollNumber(s.getRollNumber())
                            .email(s.getUser().getEmail())
                            .department(s.getBranch())
                            .currentYearCode(s.getCurrentYearCode() != null ? s.getCurrentYearCode() : (s.getCurrentSemester() != null ? getYearCodeForSemester(s.getCurrentSemester()) : null))
                            .currentSemester(s.getCurrentSemester())
                            .division(s.getDivision())
                            .currentCgpa(s.getCurrentCgpa())
                            .advisoryPoints(s.getTotalAdvisoryPoints() != null ? s.getTotalAdvisoryPoints() : 0)
                            .riskLevel(risk)
                            .status("Active")
                            .username(s.getUser().getUsername())
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public FacultySubjectAssignmentDto assignSubject(AssignSubjectRequest request, UserDetails caller) {
        StaffScopeService.Actor actor = staffScopeService.actor(caller, "Only administrators can allocate subjects.");
        if (!actor.staffAdmin()) {
            throw new AccessDeniedException("Only administrators can allocate subjects to faculty.");
        }

        FacultyProfile faculty = facultyProfileRepository.findByUserUsername(request.getFacultyUsername())
                .orElseThrow(() -> new IllegalArgumentException("Faculty not found for username: " + request.getFacultyUsername()));

        Subject subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + request.getSubjectId()));

        if (!actor.admin() && !staffScopeService.canManageDepartment(actor, subject.getDepartment())) {
            throw new AccessDeniedException("You can only allocate subjects of the departments you administer.");
        }

        Optional<FacultySubjectAssignment> existing = assignmentRepository
                .findByFacultyProfileIdAndSubjectIdAndAcademicYearAndDivision(
                        faculty.getId(), subject.getId(), request.getAcademicYear(), request.getDivision());

        if (existing.isPresent()) {
            return mapSubjectToAssignmentDto(existing.get(), faculty, subject);
        }

        FacultySubjectAssignment assignment = FacultySubjectAssignment.builder()
                .facultyProfile(faculty)
                .subject(subject)
                .academicYear(request.getAcademicYear())
                .division(request.getDivision())
                .isPrimaryInstructor(true)
                .isActive(true)
                .build();

        FacultySubjectAssignment saved = assignmentRepository.save(assignment);
        log.info("Assigned subject {} ({}) to faculty {}", subject.getName(), subject.getCode(), faculty.getUser().getUsername());
        auditLogService.record("SUBJECT_ALLOCATED", "Subject " + subject.getCode() + " -> " + faculty.getUser().getUsername(),
                subject.getDepartment(), "Allocated " + subject.getCode() + " (" + request.getDivision() + ", "
                        + request.getAcademicYear() + ") to " + faculty.getUser().getUsername() + ".",
                "Info", actor.username());

        return mapSubjectToAssignmentDto(saved, faculty, subject);
    }

    @Override
    @Transactional
    public Map<String, Object> recordExamMarks(RecordMarksRequest request, UserDetails caller) {
        // Official marks: only the faculty member allocated to this subject (FR-FAC-08).
        TeachingScopeService.Scope scope = teachingScopeService.requireAllocated(caller, request.getSubjectId());
        Subject subject = scope.subject();

        SyllabusTopic topic = syllabusTopicRepository.findById(request.getTopicId())
                .orElseThrow(() -> new IllegalArgumentException("Topic not found with ID: " + request.getTopicId()));
        if (topic.getSubject() == null || !topic.getSubject().getId().equals(subject.getId())) {
            throw new IllegalArgumentException("That topic does not belong to " + subject.getCode() + ".");
        }

        // All-or-nothing: refuse the whole sheet if any student is outside the caller's class.
        Set<Long> roster = teachingScopeService.rosterIds(scope);
        List<Long> outside = request.getEntries().stream()
                .map(StudentMarkEntryDto::getStudentProfileId)
                .filter(id -> id == null || !roster.contains(id))
                .distinct()
                .toList();
        if (!outside.isEmpty()) {
            throw new AccessDeniedException(outside.size() + " student(s) in this mark sheet are not in your class for "
                    + subject.getCode() + ". No marks were saved.");
        }

        FacultyProfile evaluator = scope.actor().faculty();

        // Dynamically resolve applicable published assessment scheme and component
        AssessmentScheme scheme = assessmentSchemeRepository.findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED").orElse(null);
        AssessmentComponent comp = null;
        if (scheme != null) {
            comp = assessmentComponentRepository.findBySchemeIdOrderBySequenceOrderAsc(scheme.getId()).stream()
                    .filter(c -> c.getComponentCode().equalsIgnoreCase(request.getExamType()))
                    .findFirst()
                    .orElse(null);
        }

        double remThreshold = (scheme != null && scheme.getRemediationThresholdPercentage() != null)
                ? scheme.getRemediationThresholdPercentage().doubleValue()
                : policyProperties.getGapRemediationThresholdPercentage();
        double weightage = (comp != null && comp.getWeightagePercent() != null)
                ? comp.getWeightagePercent().doubleValue()
                : 20.0;

        int recordedCount = 0;
        int weakCount = 0;
        double totalPercentage = 0.0;
        int validPercentageCount = 0;

        for (StudentMarkEntryDto entry : request.getEntries()) {
            StudentProfile student = studentProfileRepository.findById(entry.getStudentProfileId())
                    .orElse(null);
            if (student == null) continue;

            double max;
            if (request.getMaxMarks() > 0) {
                max = request.getMaxMarks();
            } else if (comp != null && comp.getMaxRawMarks() != null) {
                max = comp.getMaxRawMarks().doubleValue();
            } else {
                throw new IllegalArgumentException("Maximum marks not configured for assessment component: " + request.getExamType());
            }

            if (max <= 0.0) {
                throw new IllegalArgumentException("Maximum marks must be strictly positive.");
            }

            boolean isAbsent = Boolean.TRUE.equals(entry.getIsAbsent()) || "ABSENT".equalsIgnoreCase(entry.getStatus());
            boolean isExempt = Boolean.TRUE.equals(entry.getIsExempt()) || "EXEMPT".equalsIgnoreCase(entry.getStatus());
            boolean isPending = "PENDING".equalsIgnoreCase(entry.getStatus());

            if (!isAbsent && !isExempt && !isPending && entry.getObtainedMarks() != null) {
                if (entry.getObtainedMarks() < 0.0 || entry.getObtainedMarks() > max) {
                    throw new IllegalArgumentException(String.format(
                            "Obtained marks (%.2f) must be between 0.00 and maximum marks (%.2f) for student %s.",
                            entry.getObtainedMarks(), max, student.getRollNumber()));
                }
            }

            double obtained = 0.0;
            double percentage = 0.0;
            String status = "SUBMITTED";
            String remarks = entry.getRemarks();

            if (isAbsent) {
                obtained = 0.0;
                percentage = 0.0;
                status = "ABSENT";
                if (remarks == null || remarks.isBlank()) remarks = "Student Marked Absent";
            } else if (isExempt) {
                obtained = 0.0;
                percentage = 0.0;
                status = "EXEMPT";
                if (remarks == null || remarks.isBlank()) remarks = "Student Exempted";
            } else if (isPending) {
                obtained = entry.getObtainedMarks() != null ? entry.getObtainedMarks() : 0.0;
                percentage = 0.0;
                status = "PENDING";
                if (remarks == null || remarks.isBlank()) remarks = "Marks Verification Pending";
            } else {
                obtained = Math.min(Math.max(0.0, entry.getObtainedMarks() != null ? entry.getObtainedMarks() : 0.0), max);
                percentage = Math.round(((obtained / max) * 100.0) * 10.0) / 10.0;
                status = "SUBMITTED";
            }

            double normalizedScore = Math.round(((obtained / max) * 100.0) * 10.0) / 10.0;
            double weightedScore = Math.round(((obtained / max) * weightage) * 10.0) / 10.0;

            List<ExamAssessmentScore> existingScores = examAssessmentScoreRepository
                    .findByStudentProfileIdAndSubjectIdAndExamType(student.getId(), subject.getId(), request.getExamType());

            ExamAssessmentScore score;
            if (existingScores.isEmpty()) {
                score = ExamAssessmentScore.builder()
                        .studentProfile(student)
                        .subject(subject)
                        .examType(request.getExamType())
                        .build();
            } else {
                score = existingScores.get(0);
                // Clean up any duplicate records from past runs
                for (int i = 1; i < existingScores.size(); i++) {
                    examAssessmentScoreRepository.delete(existingScores.get(i));
                }
            }

            score.setTopic(topic);
            score.setEvaluator(evaluator);
            score.setMaxMarks(max);
            score.setObtainedMarks(obtained);
            score.setPercentage(percentage);
            score.setNormalizedScore(normalizedScore);
            score.setWeightedScore(weightedScore);
            score.setIsAbsent(isAbsent);
            score.setIsExempt(isExempt);
            score.setStatus(status);
            score.setExamDate(LocalDate.now());
            score.setAcademicYear(request.getAcademicYear());
            score.setRemarks(remarks);

            examAssessmentScoreRepository.save(score);
            recordedCount++;
            if (!isAbsent && !isExempt && !isPending) {
                totalPercentage += percentage;
                validPercentageCount++;
            }

            // Advisory Remediation Detection Engine (Uses Configured Remediation Threshold)
            if (!isExempt && !isPending && (isAbsent || percentage < remThreshold)) {
                weakCount++;
                String severity = (isAbsent || percentage < 40.0) ? "HIGH" : "MEDIUM";
                String rootCause = isAbsent
                        ? String.format("Absent in %s on unit '%s'", request.getExamType(), topic.getTitle())
                        : String.format("Scored %.1f%% (%s) in %s on unit '%s' (below threshold %.0f%%)",
                                percentage, obtained + "/" + max, request.getExamType(), topic.getTitle(), remThreshold);

                List<StudentWeakTopic> existingWeak = studentWeakTopicRepository
                        .findByStudentProfileIdAndTopicId(student.getId(), topic.getId());

                StudentWeakTopic weakTopic;
                if (existingWeak.isEmpty()) {
                    weakTopic = StudentWeakTopic.builder()
                            .studentProfile(student)
                            .subject(subject)
                            .topic(topic)
                            .build();
                } else {
                    weakTopic = existingWeak.get(0);
                    for (int i = 1; i < existingWeak.size(); i++) {
                        studentWeakTopicRepository.delete(existingWeak.get(i));
                    }
                }

                weakTopic.setMasteryScore(percentage);
                weakTopic.setSeverity(severity);
                weakTopic.setIsResolved(false);
                weakTopic.setRootCauseSummary(rootCause);
                weakTopic.setIdentifiedDate(LocalDate.now());
                studentWeakTopicRepository.save(weakTopic);

                // Auto-generate an advisory remedial micro-drill task without modifying official marks
                AssignedMicroTask task = AssignedMicroTask.builder()
                        .studentProfile(student)
                        .subject(subject)
                        .topic(topic)
                        .title("Advisory Remedial Drill: " + topic.getTitle())
                        .description("Automated advisory drill assigned based on " + request.getExamType() + " performance. Review key concepts and complete practice questions.")
                        .category("QUIZ")
                        .priority(severity)
                        .dueDate(LocalDate.now().plusDays(3))
                        .dueTimeStr("Within 3 days")
                        .pointsReward(50)
                        .status("PENDING")
                        .build();

                assignedMicroTaskRepository.save(task);
                log.info("Advisory remediation triggered for student {} on topic {} ({}% vs threshold {}%). Advisory task created.",
                        student.getRollNumber(), topic.getTitle(), percentage, remThreshold);
            } else if (percentage >= 60.0) {
                // If previously weak on this topic and now scored >= 60%, mark resolved
                List<StudentWeakTopic> existingWeak = studentWeakTopicRepository
                        .findByStudentProfileIdAndTopicId(student.getId(), topic.getId());
                for (StudentWeakTopic wt : existingWeak) {
                    wt.setIsResolved(true);
                    wt.setMasteryScore(percentage);
                    studentWeakTopicRepository.save(wt);
                }
            }
        }

        double avgPercentage = validPercentageCount > 0 ? Math.round((totalPercentage / validPercentageCount) * 10.0) / 10.0 : 0.0;

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("subjectName", subject.getName());
        result.put("topicTitle", topic.getTitle());
        result.put("examType", request.getExamType());
        result.put("recordedCount", recordedCount);
        result.put("flaggedWeakCount", weakCount);
        result.put("averageScorePercent", avgPercentage);
        result.put("message", String.format("Successfully recorded %d marks entries. %d students flagged for targeted remedial drills.", recordedCount, weakCount));

        return result;
    }

    private FacultySubjectAssignmentDto mapSubjectToAssignmentDto(FacultySubjectAssignment a, FacultyProfile f, Subject s) {
        List<SyllabusTopicDto> topics = syllabusTopicRepository.findBySubjectId(s.getId()).stream()
                .map(t -> SyllabusTopicDto.builder()
                        .id(t.getId())
                        .unitNumber(t.getUnitNumber())
                        .title(t.getTitle())
                        .difficultyLevel(t.getDifficultyLevel())
                        .build())
                .collect(Collectors.toList());

        Integer semNum = s.getSemester() != null ? s.getSemester().getSemesterNumber() : 3;
        String yearCode = "SE";
        if (s.getSemester() != null && s.getSemester().getAcademicYear() != null) {
            yearCode = s.getSemester().getAcademicYear().getCode();
        } else {
            if (semNum <= 2) yearCode = "FE";
            else if (semNum <= 4) yearCode = "SE";
            else if (semNum <= 6) yearCode = "TE";
            else yearCode = "BE";
        }

        return FacultySubjectAssignmentDto.builder()
                .assignmentId(a != null ? a.getId() : s.getId())
                .facultyId(f != null ? f.getId() : null)
                .facultyName(f != null && f.getUser() != null ? f.getUser().getFirstName() + " " + f.getUser().getLastName() : "Faculty")
                .subjectId(s.getId())
                .subjectCode(s.getCode())
                .subjectName(s.getName())
                .department(s.getDepartment())
                .semesterNumber(semNum)
                .yearCode(yearCode)
                .division(a != null ? a.getDivision() : null)
                .academicYear(a != null ? a.getAcademicYear() : null)
                .isPrimaryInstructor(a != null ? a.getIsPrimaryInstructor() : true)
                .topics(topics)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CourseGradeSheetDto getCourseGradeSheet(Long subjectId, UserDetails caller) {
        TeachingScopeService.Scope scope = teachingScopeService.requireSubject(caller, subjectId);
        Subject subject = scope.subject();

        Integer semNum = subject.getSemester() != null ? subject.getSemester().getSemesterNumber() : 3;
        String yearCode = "SE";
        if (subject.getSemester() != null && subject.getSemester().getAcademicYear() != null) {
            yearCode = subject.getSemester().getAcademicYear().getCode();
        } else {
            if (semNum <= 2) yearCode = "FE";
            else if (semNum <= 4) yearCode = "SE";
            else if (semNum <= 6) yearCode = "TE";
            else yearCode = "BE";
        }

        // Students taking this course, limited to the caller's divisions
        List<StudentProfile> students = teachingScopeService.roster(scope);

        // Retrieve dynamic assessment component max marks from subject's published AssessmentScheme
        Optional<AssessmentScheme> publishedScheme = assessmentSchemeRepository
                .findFirstBySubjectIdAndStatus(subject.getId(), "PUBLISHED");
        Map<String, Double> compMaxMap = new HashMap<>();
        if (publishedScheme.isPresent() && publishedScheme.get().getComponents() != null) {
            for (AssessmentComponent c : publishedScheme.get().getComponents()) {
                if (c.getMaxRawMarks() != null) {
                    compMaxMap.put(c.getComponentCode().toUpperCase(), c.getMaxRawMarks().doubleValue());
                }
            }
        }

        List<StudentGradeRowDto> rows = new ArrayList<>();
        double totalClassPercent = 0.0;
        int atRiskCount = 0;

        for (StudentProfile student : students) {
            List<ExamAssessmentScore> scores = examAssessmentScoreRepository.findByStudentProfileIdAndSubjectId(student.getId(), subject.getId());
            
            Double ut1 = null, ut1Max = compMaxMap.get("UNIT_TEST_1");
            Double inSem = null, inSemMax = compMaxMap.get("IN_SEM");
            Double ut2 = null, ut2Max = compMaxMap.get("UNIT_TEST_2");
            Double tw = null, twMax = compMaxMap.get("TERM_WORK");
            Double prelim = null, prelimMax = compMaxMap.get("PRELIM");

            for (ExamAssessmentScore s : scores) {
                if ("UNIT_TEST_1".equalsIgnoreCase(s.getExamType())) {
                    ut1 = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) ut1Max = s.getMaxMarks();
                } else if ("IN_SEM".equalsIgnoreCase(s.getExamType())) {
                    inSem = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) inSemMax = s.getMaxMarks();
                } else if ("UNIT_TEST_2".equalsIgnoreCase(s.getExamType())) {
                    ut2 = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) ut2Max = s.getMaxMarks();
                } else if ("TERM_WORK".equalsIgnoreCase(s.getExamType())) {
                    tw = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) twMax = s.getMaxMarks();
                } else if ("PRELIM".equalsIgnoreCase(s.getExamType())) {
                    prelim = s.getObtainedMarks();
                    if (s.getMaxMarks() != null) prelimMax = s.getMaxMarks();
                }
            }

            double recordedObtained = 0.0;
            double recordedMax = 0.0;
            boolean hasAnyScore = false;

            if (ut1 != null) { recordedObtained += ut1; if (ut1Max != null) recordedMax += ut1Max; hasAnyScore = true; }
            if (inSem != null) { recordedObtained += inSem; if (inSemMax != null) recordedMax += inSemMax; hasAnyScore = true; }
            if (ut2 != null) { recordedObtained += ut2; if (ut2Max != null) recordedMax += ut2Max; hasAnyScore = true; }
            if (tw != null) { recordedObtained += tw; if (twMax != null) recordedMax += twMax; hasAnyScore = true; }
            if (prelim != null) { recordedObtained += prelim; if (prelimMax != null) recordedMax += prelimMax; hasAnyScore = true; }

            Double totalScore = hasAnyScore ? Math.round(recordedObtained * 10.0) / 10.0 : null;
            Double maxTotal = hasAnyScore ? recordedMax : null;
            Double percentage = (hasAnyScore && recordedMax > 0) ? Math.round(((recordedObtained / recordedMax) * 100.0) * 10.0) / 10.0 : null;

            String grade = "PENDING";
            boolean isAtRisk = false;
            if (percentage != null) {
                if (percentage >= 85.0) grade = "O";
                else if (percentage >= 75.0) grade = "A+";
                else if (percentage >= 65.0) grade = "A";
                else if (percentage >= 55.0) grade = "B";
                else if (percentage >= 50.0) grade = "C";
                else grade = "F";

                isAtRisk = percentage < 55.0 || (ut1 != null && ut1 < 15.0) || (inSem != null && inSem < 15.0);
                if (isAtRisk) atRiskCount++;
                totalClassPercent += percentage;
            }

            String weakAlert = null;
            if (ut1 != null && ut1 < 15.0) weakAlert = "UT-1 Deficit: Unit 1 foundational gap flagged";
            else if (inSem != null && inSem < 15.0) weakAlert = "In-Sem Deficit: Mid-semester concepts below 50%";

            rows.add(StudentGradeRowDto.builder()
                    .studentProfileId(student.getId())
                    .rollNumber(student.getRollNumber())
                    .name(student.getUser() != null ? student.getUser().getFirstName() + " " + student.getUser().getLastName() : student.getRollNumber())
                    .division(student.getDivision())
                    .unitTest1(ut1)
                    .unitTest1Max(ut1 != null ? ut1Max : null)
                    .inSem(inSem)
                    .inSemMax(inSem != null ? inSemMax : null)
                    .unitTest2(ut2)
                    .unitTest2Max(ut2 != null ? ut2Max : null)
                    .termWork(tw)
                    .termWorkMax(tw != null ? twMax : null)
                    .prelim(prelim)
                    .prelimMax(prelim != null ? prelimMax : null)
                    .totalScore(totalScore)
                    .maxTotal(maxTotal)
                    .percentage(percentage)
                    .grade(grade)
                    .isAtRisk(isAtRisk)
                    .weakTopicAlert(weakAlert)
                    .build());
        }

        double classAvg = rows.isEmpty() ? 0.0 : Math.round((totalClassPercent / rows.size()) * 10.0) / 10.0;

        return CourseGradeSheetDto.builder()
                .subjectId(subject.getId())
                .subjectCode(subject.getCode())
                .subjectName(subject.getName())
                .semesterNumber(semNum)
                .yearCode(yearCode)
                .division(null)
                .classAverage(classAvg)
                .totalStudents(rows.size())
                .atRiskCount(atRiskCount)
                .rows(rows)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public StudentTranscriptDto getStudentTranscript(String username, Long studentProfileId) {
        return studentAcademicService.getTranscript(username, studentProfileId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentMarkEntryDto> getExistingMarks(Long subjectId, String examType, Long topicId, UserDetails caller) {
        if (subjectId == null || examType == null || examType.isBlank()) {
            return Collections.emptyList();
        }
        TeachingScopeService.Scope scope = teachingScopeService.requireSubject(caller, subjectId);
        Set<Long> roster = teachingScopeService.rosterIds(scope);

        List<ExamAssessmentScore> scores;
        if (topicId != null) {
            scores = examAssessmentScoreRepository.findBySubjectIdAndTopicIdAndExamType(subjectId, topicId, examType);
            if (scores.isEmpty()) {
                scores = examAssessmentScoreRepository.findBySubjectIdAndExamType(subjectId, examType);
            }
        } else {
            scores = examAssessmentScoreRepository.findBySubjectIdAndExamType(subjectId, examType);
        }

        return scores.stream()
                .filter(s -> s.getStudentProfile() != null && roster.contains(s.getStudentProfile().getId()))
                .map(s -> StudentMarkEntryDto.builder()
                        .studentProfileId(s.getStudentProfile().getId())
                        .studentRollNumber(s.getStudentProfile().getRollNumber())
                        .studentName(s.getStudentProfile().getUser() != null
                                ? s.getStudentProfile().getUser().getFirstName() + " " + s.getStudentProfile().getUser().getLastName()
                                : s.getStudentProfile().getRollNumber())
                        .obtainedMarks(s.getObtainedMarks())
                        .maxMarks(s.getMaxMarks())
                        .remarks(s.getRemarks())
                        .topicId(s.getTopic() != null ? s.getTopic().getId() : null)
                        .isAbsent(s.getIsAbsent())
                        .isExempt(s.getIsExempt())
                        .status(s.getStatus())
                        .normalizedScore(s.getNormalizedScore())
                        .weightedScore(s.getWeightedScore())
                        .build())
                .collect(Collectors.toList());
    }

    private String getYearCodeForSemester(int sem) {
        if (sem <= 2) return "FE";
        if (sem <= 4) return "SE";
        if (sem <= 6) return "TE";
        return "BE";
    }
}
