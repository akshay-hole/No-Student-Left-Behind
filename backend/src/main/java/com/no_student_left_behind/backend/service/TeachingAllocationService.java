package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.*;

import java.util.List;
import java.util.Map;

public interface TeachingAllocationService {
    List<FacultySubjectAssignmentDto> getMyAssignedSubjects(String username);
    List<FacultyCohortStudentDto> getStudentsBySubject(Long subjectId, String username);
    FacultySubjectAssignmentDto assignSubject(AssignSubjectRequest request);
    Map<String, Object> recordExamMarks(RecordMarksRequest request, String evaluatorUsername);
    CourseGradeSheetDto getCourseGradeSheet(Long subjectId);
    StudentTranscriptDto getStudentTranscript(String username, Long studentProfileId);
    List<StudentMarkEntryDto> getExistingMarks(Long subjectId, String examType, Long topicId);
}
