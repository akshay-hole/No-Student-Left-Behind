package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.*;

import java.util.List;
import java.util.Map;

public interface FacultyAssignmentService {

    FacultyAssignmentDto uploadAssignment(FacultyAssignmentUploadRequest request, String facultyUsername);

    List<FacultyAssignmentDto> getAssignments(Long subjectId, String assignmentType);

    List<ExamTrackerRowDto> getExamTracker(Long subjectId, String examType, String statusFilter);

    Map<String, Object> verifyPhysicalAssignment(Long taskId, String remarks, String facultyUsername);

    Map<String, Object> verifyPhysicalAssignment(Long taskId, Long studentProfileId, Long subjectId, String examType, String remarks, String facultyUsername);

    List<StudentExamAssessmentDto> getStudentExamAssessments(String studentUsername, Long studentProfileId);

    Map<String, Object> markAssignmentSubmittedByStudent(Long taskId, String notes, String studentUsername);
}
