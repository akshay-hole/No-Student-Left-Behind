package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.CreateSubjectRequest;
import com.no_student_left_behind.backend.dto.SubjectResponseDto;
import com.no_student_left_behind.backend.dto.SyllabusTopicDto;
import com.no_student_left_behind.backend.entity.AcademicYear;
import com.no_student_left_behind.backend.entity.Semester;
import com.no_student_left_behind.backend.entity.Subject;
import com.no_student_left_behind.backend.entity.SyllabusTopic;
import com.no_student_left_behind.backend.repository.AcademicYearRepository;
import com.no_student_left_behind.backend.repository.SemesterRepository;
import com.no_student_left_behind.backend.repository.SubjectRepository;
import com.no_student_left_behind.backend.repository.SyllabusTopicRepository;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.SubjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubjectServiceImpl implements SubjectService {
    private final com.no_student_left_behind.backend.repository.SubjectEnrollmentRepository enrollments;

    private final SubjectRepository subjectRepository;
    private final SemesterRepository semesterRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SyllabusTopicRepository syllabusTopicRepository;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public List<SubjectResponseDto> getAllSubjects() {
        Map<Long, List<SyllabusTopic>> topicsBySubjectId = syllabusTopicRepository.findAllWithSubject().stream()
                .filter(t -> t.getSubject() != null)
                .collect(Collectors.groupingBy(t -> t.getSubject().getId()));
        return subjectRepository.findAllWithSemesterAndYear().stream()
                .map(s -> mapToDto(s, topicsBySubjectId.getOrDefault(s.getId(), Collections.emptyList())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubjectResponseDto> getSubjectsBySemester(Integer semesterNumber) {
        if (semesterNumber == null) return getAllSubjects();
        Map<Long, List<SyllabusTopic>> topicsBySubjectId = syllabusTopicRepository.findAllWithSubject().stream()
                .filter(t -> t.getSubject() != null)
                .collect(Collectors.groupingBy(t -> t.getSubject().getId()));
        return subjectRepository.findBySemesterNumberWithSemesterAndYear(semesterNumber).stream()
                .map(s -> mapToDto(s, topicsBySubjectId.getOrDefault(s.getId(), Collections.emptyList())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubjectResponseDto> getSubjectsByDepartment(String department) {
        if (department == null || department.isBlank()) return getAllSubjects();
        Map<Long, List<SyllabusTopic>> topicsBySubjectId = syllabusTopicRepository.findAllWithSubject().stream()
                .filter(t -> t.getSubject() != null)
                .collect(Collectors.groupingBy(t -> t.getSubject().getId()));
        return subjectRepository.findByDepartmentWithSemesterAndYear(department).stream()
                .map(s -> mapToDto(s, topicsBySubjectId.getOrDefault(s.getId(), Collections.emptyList())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SubjectResponseDto createSubject(CreateSubjectRequest request) {
        if (subjectRepository.findByCode(request.getCode().trim().toUpperCase()).isPresent()) {
            throw new IllegalArgumentException("Subject with code " + request.getCode() + " already exists.");
        }

        Semester semester = semesterRepository.findBySemesterNumber(request.getSemesterNumber())
                .orElseGet(() -> {
                    String yearCode = getYearCodeForSem(request.getSemesterNumber());
                    AcademicYear year = academicYearRepository.findByCode(yearCode)
                            .orElseGet(() -> academicYearRepository.save(AcademicYear.builder()
                                    .code(yearCode)
                                    .name(getYearNameForCode(yearCode))
                                    .build()));

                    return semesterRepository.save(Semester.builder()
                            .semesterNumber(request.getSemesterNumber())
                            .academicYear(year)
                            .termType(request.getSemesterNumber() % 2 != 0 ? "ODD" : "EVEN")
                            .build());
                });

        Subject subject = Subject.builder()
                .code(request.getCode().trim().toUpperCase())
                .name(request.getName().trim())
                .department(request.getDepartment().trim())
                .semester(semester)
                .credits(request.getCredits() != null ? request.getCredits() : 4)
                .isActive(true)
                .build();

        Subject savedSubject = subjectRepository.save(subject);
        enrollments.enrollRequired(subject.getDepartment(), subject.getSemester().getSemesterNumber());

        if (request.getTopicTitles() != null && !request.getTopicTitles().isEmpty()) {
            int unit = 1;
            for (String title : request.getTopicTitles()) {
                if (title != null && !title.isBlank()) {
                    syllabusTopicRepository.save(SyllabusTopic.builder()
                            .subject(savedSubject)
                            .title(title.trim())
                            .unitNumber(unit++)
                            .difficultyLevel("MEDIUM")
                            .build());
                }
            }
        }

        auditLogService.record(
                "SUBJECT_CREATED",
                "Course: " + savedSubject.getCode() + " — " + savedSubject.getName(),
                savedSubject.getDepartment(),
                "Added Semester " + request.getSemesterNumber() + " course (" + savedSubject.getCredits() + " credits) in " + savedSubject.getDepartment() + ".",
                "Info",
                null
        );

        return mapToDto(savedSubject);
    }

    @Override
    @Transactional(readOnly = true)
    public SubjectResponseDto getSubjectById(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + id));
        return mapToDto(subject);
    }

    @Override
    @Transactional
    public SubjectResponseDto updateSubject(Long id, com.no_student_left_behind.backend.dto.UpdateSubjectRequest request) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + id));

        if (request.getName() != null && !request.getName().isBlank()) {
            subject.setName(request.getName().trim());
        }

        if (request.getCode() != null && !request.getCode().isBlank()) {
            String newCode = request.getCode().trim().toUpperCase();
            if (!newCode.equalsIgnoreCase(subject.getCode())) {
                if (subjectRepository.findByCode(newCode).isPresent()) {
                    throw new IllegalArgumentException("Subject code " + newCode + " already exists.");
                }
                subject.setCode(newCode);
            }
        }

        if (request.getCredits() != null) {
            subject.setCredits(request.getCredits());
        }

        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            subject.setCategory(request.getCategory().trim().toUpperCase());
        }

        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            subject.setStatus(request.getStatus().trim().toUpperCase());
        }

        if (request.getCurriculumPattern() != null && !request.getCurriculumPattern().isBlank()) {
            subject.setCurriculumPattern(request.getCurriculumPattern().trim());
        }

        // If topicTitles are passed, update or add them
        if (request.getTopicTitles() != null && !request.getTopicTitles().isEmpty()) {
            List<SyllabusTopic> existingTopics = syllabusTopicRepository.findBySubjectId(subject.getId());
            int unit = 1;
            for (String title : request.getTopicTitles()) {
                if (title != null && !title.isBlank()) {
                    final int unitNum = unit;
                    SyllabusTopic topic = existingTopics.stream()
                            .filter(t -> t.getUnitNumber() != null && t.getUnitNumber().equals(unitNum))
                            .findFirst()
                            .orElse(null);
                    if (topic != null) {
                        topic.setTitle(title.trim());
                        syllabusTopicRepository.save(topic);
                    } else {
                        syllabusTopicRepository.save(SyllabusTopic.builder()
                                .subject(subject)
                                .title(title.trim())
                                .unitNumber(unitNum)
                                .difficultyLevel("MEDIUM")
                                .build());
                    }
                    unit++;
                }
            }
        }

        Subject updated = subjectRepository.save(subject);
        enrollments.enrollRequired(subject.getDepartment(), subject.getSemester().getSemesterNumber());
        auditLogService.record(
                "SUBJECT_UPDATED",
                "Course: " + updated.getCode() + " — " + updated.getName(),
                updated.getDepartment(),
                "Updated course metadata and syllabus units for " + updated.getCode() + ".",
                "Info",
                null
        );
        return mapToDto(updated);
    }

    @Override
    @Transactional
    public void archiveSubject(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + id));
        subject.setIsActive(false);
        subject.setStatus("ARCHIVED");
        subjectRepository.save(subject);
        auditLogService.record(
                "SUBJECT_ARCHIVED",
                "Course: " + subject.getCode() + " — " + subject.getName(),
                subject.getDepartment(),
                "Archived course " + subject.getCode() + " in " + subject.getDepartment() + ".",
                "Warning",
                null
        );
    }

    @Override
    @Transactional
    public SubjectResponseDto restoreSubject(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + id));
        boolean archived = Boolean.FALSE.equals(subject.getIsActive()) || "ARCHIVED".equalsIgnoreCase(subject.getStatus());
        if (!archived) {
            throw new IllegalStateException("Course " + subject.getCode() + " is not archived.");
        }
        subject.setIsActive(true);
        subject.setStatus("PUBLISHED");
        Subject restored = subjectRepository.save(subject);
        enrollments.enrollRequired(subject.getDepartment(), subject.getSemester().getSemesterNumber());
        auditLogService.record(
                "SUBJECT_RESTORED",
                "Course: " + subject.getCode() + " — " + subject.getName(),
                subject.getDepartment(),
                "Restored archived course " + subject.getCode() + " in " + subject.getDepartment() + ".",
                "Info",
                null
        );
        return mapToDto(restored);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SyllabusTopicDto> getSubjectTopics(Long subjectId) {
        return syllabusTopicRepository.findBySubjectId(subjectId).stream()
                .map(t -> SyllabusTopicDto.builder()
                        .id(t.getId())
                        .unitNumber(t.getUnitNumber())
                        .title(t.getTitle())
                        .difficultyLevel(t.getDifficultyLevel())
                        .build())
                .collect(Collectors.toList());
    }

    private SubjectResponseDto mapToDto(Subject s) {
        return mapToDto(s, syllabusTopicRepository.findBySubjectId(s.getId()));
    }

    private SubjectResponseDto mapToDto(Subject s, List<SyllabusTopic> topicEntities) {
        List<SyllabusTopicDto> topics = topicEntities.stream()
                .map(t -> SyllabusTopicDto.builder()
                        .id(t.getId())
                        .unitNumber(t.getUnitNumber())
                        .title(t.getTitle())
                        .difficultyLevel(t.getDifficultyLevel())
                        .build())
                .collect(Collectors.toList());

        String yearCode = "SE";
        Integer semNum = 3;
        if (s.getSemester() != null) {
            semNum = s.getSemester().getSemesterNumber();
            if (s.getSemester().getAcademicYear() != null) {
                yearCode = s.getSemester().getAcademicYear().getCode();
            } else {
                yearCode = getYearCodeForSem(semNum);
            }
        }

        return SubjectResponseDto.builder()
                .id(s.getId())
                .code(s.getCode())
                .name(s.getName())
                .department(s.getDepartment())
                .semesterNumber(semNum)
                .yearCode(yearCode)
                .credits(s.getCredits())
                .category(s.getCategory() != null ? s.getCategory() : "THEORY")
                .status(s.getStatus() != null ? s.getStatus() : "PUBLISHED")
                .curriculumPattern(s.getCurriculumPattern() != null ? s.getCurriculumPattern() : "Autonomous 2024")
                .isActive(s.getIsActive() != null ? s.getIsActive() : true)
                .topics(topics)
                .build();
    }

    private String getYearCodeForSem(int sem) {
        if (sem <= 2) return "FE";
        if (sem <= 4) return "SE";
        if (sem <= 6) return "TE";
        return "BE";
    }

    private String getYearNameForCode(String code) {
        switch (code) {
            case "FE": return "First Year B.Tech";
            case "SE": return "Second Year B.Tech";
            case "TE": return "Third Year B.Tech";
            case "BE": return "Final Year B.Tech";
            default: return "Academic Year";
        }
    }
}
