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
    private final com.no_student_left_behind.backend.repository.FacultyProfileRepository facultyProfileRepository;
    private final com.no_student_left_behind.backend.service.DepartmentScopeService departmentScopeService;

    @GetMapping
    public ResponseEntity<List<java.util.Map<String, Object>>> getAllFaculty(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        List<com.no_student_left_behind.backend.entity.FacultyProfile> profiles = facultyProfileRepository.findAll();

        if (username != null) {
            boolean isSuperAdmin = userDetails.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            if (!isSuperAdmin) {
                List<String> authDepts = departmentScopeService.getUserAuthorizedDepartmentNames(username);
                profiles = profiles.stream()
                        .filter(f -> authDepts.stream().anyMatch(d -> 
                                d.equalsIgnoreCase(f.getDepartment()) || 
                                f.getDepartment().toLowerCase().contains(d.toLowerCase()) || 
                                d.toLowerCase().contains(f.getDepartment().toLowerCase())))
                        .collect(java.util.stream.Collectors.toList());
            }
        }

        return ResponseEntity.ok(profiles.stream()
                .map(f -> {
                    java.util.Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", f.getId());
                    map.put("userId", f.getUser() != null ? f.getUser().getId() : null);
                    String fullName = f.getUser() != null ? (f.getUser().getFirstName() + " " + f.getUser().getLastName()).trim() : "Faculty " + f.getEmployeeCode();
                    map.put("name", fullName);
                    map.put("employeeCode", f.getEmployeeCode());
                    map.put("department", f.getDepartment());
                    map.put("designation", f.getDesignation());
                    return map;
                })
                .collect(java.util.stream.Collectors.toList()));
    }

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
