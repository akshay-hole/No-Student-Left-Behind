package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.StudentExamAssessmentDto;
import com.no_student_left_behind.backend.dto.StudentTranscriptDto;
import com.no_student_left_behind.backend.service.FacultyAssignmentService;
import com.no_student_left_behind.backend.service.TeachingAllocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class StudentController {

    private final TeachingAllocationService teachingAllocationService;
    private final FacultyAssignmentService facultyAssignmentService;

    @GetMapping("/transcript")
    public ResponseEntity<StudentTranscriptDto> getTranscript(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        return ResponseEntity.ok(teachingAllocationService.getStudentTranscript(username, studentProfileId));
    }

    @GetMapping("/exam-assessments")
    public ResponseEntity<List<StudentExamAssessmentDto>> getExamAssessments(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        return ResponseEntity.ok(facultyAssignmentService.getStudentExamAssessments(username, studentProfileId));
    }

    @PostMapping("/assignments/{taskId}/submit-physical")
    public ResponseEntity<Map<String, Object>> submitPhysicalAssignment(
            @PathVariable Long taskId,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        String notes = body != null ? body.get("notes") : "Physically submitted to course faculty";
        return ResponseEntity.ok(facultyAssignmentService.markAssignmentSubmittedByStudent(taskId, notes, username));
    }
}
