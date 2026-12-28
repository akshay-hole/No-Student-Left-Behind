package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.*;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Map;

/**
 * Teaching allocations, official marks and grade sheets. Every method that touches a subject's
 * class records takes the caller and checks it with {@link TeachingScopeService}.
 */
public interface TeachingAllocationService {
    List<FacultySubjectAssignmentDto> departmentMarkSubjects(UserDetails caller);
    List<FacultySubjectAssignmentDto> getMyAssignedSubjects(String username);
    List<FacultyCohortStudentDto> getStudentsBySubject(Long subjectId, UserDetails caller);
    FacultySubjectAssignmentDto assignSubject(AssignSubjectRequest request, UserDetails caller);
    Map<String, Object> recordExamMarks(RecordMarksRequest request, UserDetails caller);
    CourseGradeSheetDto getCourseGradeSheet(Long subjectId, UserDetails caller);
    StudentTranscriptDto getCareerTranscript(String username, Long studentProfileId);
    List<StudentMarkEntryDto> getExistingMarks(Long subjectId, String examType, Long topicId, UserDetails caller);
}
