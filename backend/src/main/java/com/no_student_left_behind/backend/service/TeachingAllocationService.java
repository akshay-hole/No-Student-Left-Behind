package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AssignSubjectRequest;
import com.no_student_left_behind.backend.dto.FacultyCohortStudentDto;
import com.no_student_left_behind.backend.dto.FacultySubjectAssignmentDto;
import com.no_student_left_behind.backend.dto.RecordMarksRequest;

import java.util.List;
import java.util.Map;

public interface TeachingAllocationService {
    List<FacultySubjectAssignmentDto> getMyAssignedSubjects(String username);
    List<FacultyCohortStudentDto> getStudentsBySubject(Long subjectId, String username);
    FacultySubjectAssignmentDto assignSubject(AssignSubjectRequest request);
    Map<String, Object> recordExamMarks(RecordMarksRequest request, String evaluatorUsername);
}
