package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.AdminUserResponse;
import com.no_student_left_behind.backend.dto.FacultyCohortStudentDto;
import com.no_student_left_behind.backend.dto.RegisterRequest;
import com.no_student_left_behind.backend.service.FacultyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/faculty")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class FacultyController {

    private final FacultyService facultyService;
    private final com.no_student_left_behind.backend.service.TeachingAllocationService teachingAllocationService;

    @GetMapping("/cohort")
    public ResponseEntity<List<FacultyCohortStudentDto>> getCohortStudents(@AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        return ResponseEntity.ok(facultyService.getCohortStudents(username));
    }

    @PostMapping("/students")
    public ResponseEntity<AdminUserResponse> enrollStudent(
            @Valid @RequestBody RegisterRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "prof.kulkarni";
        return ResponseEntity.ok(facultyService.enrollStudent(request, username));
    }

    @GetMapping("/my-subjects")
    public ResponseEntity<List<com.no_student_left_behind.backend.dto.FacultySubjectAssignmentDto>> getMyAssignedSubjects(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "prof.kulkarni";
        return ResponseEntity.ok(teachingAllocationService.getMyAssignedSubjects(username));
    }

    @GetMapping("/students-by-subject/{subjectId}")
    public ResponseEntity<List<FacultyCohortStudentDto>> getStudentsBySubject(
            @PathVariable Long subjectId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "prof.kulkarni";
        return ResponseEntity.ok(teachingAllocationService.getStudentsBySubject(subjectId, username));
    }

    @PostMapping("/assign-subject")
    public ResponseEntity<com.no_student_left_behind.backend.dto.FacultySubjectAssignmentDto> assignSubject(
            @Valid @RequestBody com.no_student_left_behind.backend.dto.AssignSubjectRequest request
    ) {
        return ResponseEntity.ok(teachingAllocationService.assignSubject(request));
    }

    @PostMapping("/marks")
    public ResponseEntity<java.util.Map<String, Object>> recordExamMarks(
            @Valid @RequestBody com.no_student_left_behind.backend.dto.RecordMarksRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "prof.kulkarni";
        return ResponseEntity.ok(teachingAllocationService.recordExamMarks(request, username));
    }

    @GetMapping("/marks")
    public ResponseEntity<List<com.no_student_left_behind.backend.dto.StudentMarkEntryDto>> getExistingMarks(
            @RequestParam Long subjectId,
            @RequestParam String examType,
            @RequestParam(required = false) Long topicId
    ) {
        return ResponseEntity.ok(teachingAllocationService.getExistingMarks(subjectId, examType, topicId));
    }

    @GetMapping("/grade-sheet/{subjectId}")
    public ResponseEntity<com.no_student_left_behind.backend.dto.CourseGradeSheetDto> getGradeSheet(
            @PathVariable Long subjectId
    ) {
        return ResponseEntity.ok(teachingAllocationService.getCourseGradeSheet(subjectId));
    }
}
