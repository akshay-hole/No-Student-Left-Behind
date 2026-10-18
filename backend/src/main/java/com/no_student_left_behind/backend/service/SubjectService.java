package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.CreateSubjectRequest;
import com.no_student_left_behind.backend.dto.SubjectResponseDto;
import com.no_student_left_behind.backend.dto.SyllabusTopicDto;

import java.util.List;

public interface SubjectService {
    List<SubjectResponseDto> getAllSubjects();
    List<SubjectResponseDto> getSubjectsBySemester(Integer semesterNumber);
    List<SubjectResponseDto> getSubjectsByDepartment(String department);
    SubjectResponseDto createSubject(CreateSubjectRequest request);
    List<SyllabusTopicDto> getSubjectTopics(Long subjectId);
}
