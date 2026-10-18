package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.TeachingAllocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    @Override
    @Transactional(readOnly = true)
    public List<FacultySubjectAssignmentDto> getMyAssignedSubjects(String username) {
        if (username == null || username.isBlank()) {
            return Collections.emptyList();
        }

        List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyProfileUserUsername(username);

        // Fallback: If no direct assignments yet, assign by faculty's department
        if (assignments.isEmpty()) {
            Optional<FacultyProfile> facultyOpt = facultyProfileRepository.findByUserUsername(username);
            if (facultyOpt.isPresent()) {
                List<Subject> deptSubjects = subjectRepository.findByDepartment(facultyOpt.get().getDepartment());
                return deptSubjects.stream().map(s -> mapSubjectToAssignmentDto(null, facultyOpt.get(), s)).collect(Collectors.toList());
            }
        }

        return assignments.stream()
                .map(a -> mapSubjectToAssignmentDto(a, a.getFacultyProfile(), a.getSubject()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacultyCohortStudentDto> getStudentsBySubject(Long subjectId, String username) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + subjectId));

        Integer semNum = subject.getSemester() != null ? subject.getSemester().getSemesterNumber() : 3;
        String dept = subject.getDepartment();

        List<StudentProfile> students;
        // Search students by department and semester
        students = studentProfileRepository.findByBranchAndCurrentSemester(dept, semNum);

        // If exact match is empty, search by semester or all students in dept
        if (students.isEmpty()) {
            students = studentProfileRepository.findByCurrentSemester(semNum);
        }
        if (students.isEmpty()) {
            students = studentProfileRepository.findByBranch(dept);
        }
        if (students.isEmpty()) {
            students = studentProfileRepository.findAll();
        }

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
                            .currentYearCode(s.getCurrentYearCode() != null ? s.getCurrentYearCode() : "TE")
                            .currentSemester(s.getCurrentSemester() != null ? s.getCurrentSemester() : semNum)
                            .division(s.getDivision() != null ? s.getDivision() : "A")
                            .currentCgpa(s.getCurrentCgpa() != null ? s.getCurrentCgpa() : 7.5)
                            .advisoryPoints(s.getTotalAdvisoryPoints() != null ? s.getTotalAdvisoryPoints() : 100)
                            .riskLevel(risk)
                            .status("Active")
                            .username(s.getUser().getUsername())
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public FacultySubjectAssignmentDto assignSubject(AssignSubjectRequest request) {
        FacultyProfile faculty = facultyProfileRepository.findByUserUsername(request.getFacultyUsername())
                .orElseThrow(() -> new IllegalArgumentException("Faculty not found for username: " + request.getFacultyUsername()));

        Subject subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + request.getSubjectId()));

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

        return mapSubjectToAssignmentDto(saved, faculty, subject);
    }

    @Override
    @Transactional
    public Map<String, Object> recordExamMarks(RecordMarksRequest request, String evaluatorUsername) {
        Subject subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + request.getSubjectId()));

        SyllabusTopic topic = syllabusTopicRepository.findById(request.getTopicId())
                .orElseThrow(() -> new IllegalArgumentException("Topic not found with ID: " + request.getTopicId()));

        FacultyProfile evaluator = null;
        if (evaluatorUsername != null) {
            evaluator = facultyProfileRepository.findByUserUsername(evaluatorUsername).orElse(null);
        }

        int recordedCount = 0;
        int weakCount = 0;
        double totalPercentage = 0.0;

        for (StudentMarkEntryDto entry : request.getEntries()) {
            StudentProfile student = studentProfileRepository.findById(entry.getStudentProfileId())
                    .orElse(null);
            if (student == null) continue;

            double max = request.getMaxMarks() > 0 ? request.getMaxMarks() : 25.0;
            double obtained = Math.min(Math.max(0.0, entry.getObtainedMarks()), max);
            double percentage = Math.round(((obtained / max) * 100.0) * 10.0) / 10.0;

            ExamAssessmentScore score = ExamAssessmentScore.builder()
                    .studentProfile(student)
                    .subject(subject)
                    .topic(topic)
                    .evaluator(evaluator)
                    .examType(request.getExamType())
                    .maxMarks(max)
                    .obtainedMarks(obtained)
                    .percentage(percentage)
                    .examDate(LocalDate.now())
                    .academicYear(request.getAcademicYear())
                    .remarks(entry.getRemarks())
                    .build();

            examAssessmentScoreRepository.save(score);
            recordedCount++;
            totalPercentage += percentage;

            // Weak Area Detection Engine (Threshold: < 50%)
            if (percentage < 50.0) {
                weakCount++;
                String severity = percentage < 40.0 ? "HIGH" : "MEDIUM";
                String rootCause = String.format("Scored %.1f%% (%s) in %s on unit '%s'",
                        percentage, obtained + "/" + max, request.getExamType(), topic.getTitle());

                StudentWeakTopic weakTopic = studentWeakTopicRepository
                        .findByStudentProfileIdAndTopicId(student.getId(), topic.getId())
                        .orElse(StudentWeakTopic.builder()
                                .studentProfile(student)
                                .subject(subject)
                                .topic(topic)
                                .build());

                weakTopic.setMasteryScore(percentage);
                weakTopic.setSeverity(severity);
                weakTopic.setIsResolved(false);
                weakTopic.setRootCauseSummary(rootCause);
                weakTopic.setIdentifiedDate(LocalDate.now());
                studentWeakTopicRepository.save(weakTopic);

                // Auto-generate a targeted remedial micro-drill task for the student
                AssignedMicroTask task = AssignedMicroTask.builder()
                        .studentProfile(student)
                        .subject(subject)
                        .topic(topic)
                        .title("Targeted Remedial Drill: " + topic.getTitle())
                        .description("Automated drill assigned based on " + request.getExamType() + " performance. Review key concepts and complete practice questions.")
                        .category("QUIZ")
                        .priority(severity)
                        .dueDate(LocalDate.now().plusDays(3))
                        .dueTimeStr("Within 3 days")
                        .pointsReward(50)
                        .status("PENDING")
                        .build();

                assignedMicroTaskRepository.save(task);
                log.info("Detected weak area for student {} on topic {} ({}%). Assigned remedial task.",
                        student.getRollNumber(), topic.getTitle(), percentage);
            } else if (percentage >= 60.0) {
                // If previously weak on this topic and now scored >= 60%, mark resolved!
                studentWeakTopicRepository.findByStudentProfileIdAndTopicId(student.getId(), topic.getId())
                        .ifPresent(wt -> {
                            wt.setIsResolved(true);
                            wt.setMasteryScore(percentage);
                            studentWeakTopicRepository.save(wt);
                        });
            }
        }

        double avgPercentage = recordedCount > 0 ? Math.round((totalPercentage / recordedCount) * 10.0) / 10.0 : 0.0;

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
                .division(a != null ? a.getDivision() : "Div A")
                .academicYear(a != null ? a.getAcademicYear() : "AY 2025-2026")
                .isPrimaryInstructor(a != null ? a.getIsPrimaryInstructor() : true)
                .topics(topics)
                .build();
    }
}
