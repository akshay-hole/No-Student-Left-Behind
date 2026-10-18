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
import com.no_student_left_behind.backend.service.SubjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubjectServiceImpl implements SubjectService {

    private final SubjectRepository subjectRepository;
    private final SemesterRepository semesterRepository;
    private final AcademicYearRepository academicYearRepository;
    private final SyllabusTopicRepository syllabusTopicRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SubjectResponseDto> getAllSubjects() {
        return subjectRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubjectResponseDto> getSubjectsBySemester(Integer semesterNumber) {
        if (semesterNumber == null) return getAllSubjects();
        return subjectRepository.findAll().stream()
                .filter(s -> s.getSemester() != null && s.getSemester().getSemesterNumber().equals(semesterNumber))
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubjectResponseDto> getSubjectsByDepartment(String department) {
        if (department == null || department.isBlank()) return getAllSubjects();
        return subjectRepository.findByDepartment(department).stream()
                .map(this::mapToDto)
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

        return mapToDto(savedSubject);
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
        List<SyllabusTopicDto> topics = syllabusTopicRepository.findBySubjectId(s.getId()).stream()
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
