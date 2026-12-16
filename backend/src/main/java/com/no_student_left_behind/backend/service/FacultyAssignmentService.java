package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.*;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Map;

public interface FacultyAssignmentService {

    FacultyAssignmentDto uploadAssignment(FacultyAssignmentUploadRequest request, UserDetails caller);

    List<FacultyAssignmentDto> getAssignments(Long subjectId, String assignmentType, UserDetails caller);

    List<ExamTrackerRowDto> getExamTracker(Long subjectId, String examType, String statusFilter, UserDetails caller);

    Map<String, Object> verifyPhysicalAssignment(Long taskId, String remarks, UserDetails caller);

    Map<String, Object> verifyPhysicalAssignment(Long taskId, Long studentProfileId, Long subjectId, String examType, String remarks, UserDetails caller);

    List<StudentExamAssessmentDto> getStudentExamAssessments(String studentUsername, Long studentProfileId);

    Map<String, Object> markAssignmentSubmittedByStudent(Long taskId, String notes, String studentUsername);
}
