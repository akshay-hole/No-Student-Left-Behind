package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.CreateSubjectRequest;
import com.no_student_left_behind.backend.dto.SubjectResponseDto;
import com.no_student_left_behind.backend.dto.SyllabusTopicDto;

import java.util.List;

public interface SubjectService {
    List<SubjectResponseDto> getAllSubjects();
    SubjectResponseDto getSubjectById(Long id);
    List<SubjectResponseDto> getSubjectsBySemester(Integer semesterNumber);
    List<SubjectResponseDto> getSubjectsByDepartment(String department);
    SubjectResponseDto createSubject(CreateSubjectRequest request);
    SubjectResponseDto updateSubject(Long id, com.no_student_left_behind.backend.dto.UpdateSubjectRequest request);
    void archiveSubject(Long id);

    /** Reverses {@link #archiveSubject}: re-activates the course and sets it back to PUBLISHED. */
    SubjectResponseDto restoreSubject(Long id);
    List<SyllabusTopicDto> getSubjectTopics(Long subjectId);
}
