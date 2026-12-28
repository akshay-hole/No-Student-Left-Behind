package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.service.FacultyAssignmentService;
import com.no_student_left_behind.backend.service.FacultyService;
import com.no_student_left_behind.backend.service.TeachingAllocationService;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/faculty")
@RequiredArgsConstructor
public class FacultyController {

    private final FacultyService facultyService;
    private final com.no_student_left_behind.backend.service.FacultyInsightsService facultyInsightsService;
    private final TeachingAllocationService teachingAllocationService;
    private final FacultyAssignmentService facultyAssignmentService;
    private final FacultyProfileRepository facultyProfileRepository;
    private final DepartmentScopeService departmentScopeService;
    private final com.no_student_left_behind.backend.repository.MentorshipNoteRepository mentorshipNoteRepository;
    private final com.no_student_left_behind.backend.repository.StudentProfileRepository studentProfileRepository;
    private final com.no_student_left_behind.backend.repository.UserRepository userRepository;
    private final com.no_student_left_behind.backend.security.StudentSecurityService studentSecurityService;

    private static final int MAX_NOTE_LENGTH = 2000;

    /** Confidential mentorship notes on a student's longitudinal record (newest first). */
    @GetMapping("/students/{studentProfileId}/notes")
    public ResponseEntity<List<Map<String, Object>>> getMentorshipNotes(
            @PathVariable Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails) {
        com.no_student_left_behind.backend.entity.StudentProfile student = requireStudentInScope(studentProfileId, userDetails);
        return ResponseEntity.ok(mentorshipNoteRepository.findByStudentProfileIdOrderByCreatedAtDesc(student.getId())
                .stream().map(this::toNoteDto).toList());
    }

    @PostMapping("/students/{studentProfileId}/notes")
    public ResponseEntity<Map<String, Object>> addMentorshipNote(
            @PathVariable Long studentProfileId,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        com.no_student_left_behind.backend.entity.StudentProfile student = requireStudentInScope(studentProfileId, userDetails);
        String text = body != null && body.get("note") != null ? body.get("note").trim() : "";
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Note text is required.");
        }
        if (text.length() > MAX_NOTE_LENGTH) {
            throw new IllegalArgumentException("Note must be at most " + MAX_NOTE_LENGTH + " characters.");
        }
        com.no_student_left_behind.backend.entity.User author = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Author account not found."));
        com.no_student_left_behind.backend.entity.MentorshipNote saved = mentorshipNoteRepository.save(
                com.no_student_left_behind.backend.entity.MentorshipNote.builder()
                        .studentProfile(student)
                        .author(author)
                        .noteText(text)
                        .build());
        return ResponseEntity.ok(toNoteDto(saved));
    }

    private Map<String, Object> toNoteDto(com.no_student_left_behind.backend.entity.MentorshipNote n) {
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("note", n.getNoteText());
        m.put("authorName", n.getAuthor() != null
                ? (n.getAuthor().getFirstName() + " " + n.getAuthor().getLastName()).trim() : "Faculty");
        m.put("createdAt", n.getCreatedAt());
        return m;
    }

    /**
     * ADMIN: any student. DEPT_ADMIN: students in their authorised departments.
     * FACULTY: students in their own department or in subjects they teach (see StudentSecurityService).
     */
    private com.no_student_left_behind.backend.entity.StudentProfile requireStudentInScope(Long studentProfileId, UserDetails userDetails) {
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authentication required.");
        }
        com.no_student_left_behind.backend.entity.StudentProfile student = studentProfileRepository.findById(studentProfileId)
                .orElseThrow(() -> new IllegalArgumentException("Student profile not found with ID: " + studentProfileId));
        studentSecurityService.requireStaffScope(userDetails, student);
        return student;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllFaculty(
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
                        .filter(f -> f.getDepartment() != null && authDepts.stream()
                                .anyMatch(d -> d != null && d.trim().equalsIgnoreCase(f.getDepartment().trim())))
                        .collect(java.util.stream.Collectors.toList());
            }
        }

        return ResponseEntity.ok(profiles.stream()
                .map(f -> {
                    Map<String, Object> map = new java.util.HashMap<>();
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
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authentication required.");
        }
        return ResponseEntity.ok(facultyInsightsService.scopeForCaller(userDetails));
    }

    /**
     * Early-warning insights for the caller's cohort, computed from recorded attendance,
     * weak topics, CGPA, diagnostics and remedial tasks (no estimated values).
     */
    @GetMapping("/insights")
    public ResponseEntity<Map<String, Object>> getInsights(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authentication required.");
        }
        return ResponseEntity.ok(facultyInsightsService.getInsights(userDetails));
    }

    @PostMapping("/students")
    public ResponseEntity<AdminUserResponse> enrollStudent(
            @Valid @RequestBody RegisterRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authenticated faculty principal required.");
        }
        String username = userDetails.getUsername();
        return ResponseEntity.ok(facultyService.enrollStudent(request, username));
    }

    @GetMapping("/my-subjects")
    public ResponseEntity<List<FacultySubjectAssignmentDto>> getMyAssignedSubjects(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authenticated faculty principal required.");
        }
        String username = userDetails.getUsername();
        return ResponseEntity.ok(teachingAllocationService.getMyAssignedSubjects(username));
    }

    @GetMapping("/students-by-subject/{subjectId}")
    public ResponseEntity<List<FacultyCohortStudentDto>> getStudentsBySubject(
            @PathVariable Long subjectId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authenticated faculty principal required.");
        }
        return ResponseEntity.ok(teachingAllocationService.getStudentsBySubject(subjectId, userDetails));
    }

    /** Allocating subjects is an administrative act: faculty cannot allocate subjects, not even to themselves. */
    @PostMapping("/assign-subject")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<FacultySubjectAssignmentDto> assignSubject(
            @Valid @RequestBody AssignSubjectRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(teachingAllocationService.assignSubject(request, userDetails));
    }

    @GetMapping("/department-mark-subjects")
    @PreAuthorize("hasRole('DEPT_ADMIN')")
    public List<FacultySubjectAssignmentDto> departmentMarkSubjects(@AuthenticationPrincipal UserDetails userDetails) {
        return teachingAllocationService.departmentMarkSubjects(userDetails);
    }

    @PostMapping("/marks")
    @PreAuthorize("hasAnyRole('FACULTY', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> recordExamMarks(
            @Valid @RequestBody RecordMarksRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authenticated faculty principal required.");
        }
        return ResponseEntity.ok(teachingAllocationService.recordExamMarks(request, userDetails));
    }

    @GetMapping("/marks")
    public ResponseEntity<List<StudentMarkEntryDto>> getExistingMarks(
            @RequestParam Long subjectId,
            @RequestParam String examType,
            @RequestParam(required = false) Long topicId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(teachingAllocationService.getExistingMarks(subjectId, examType, topicId, userDetails));
    }

    @GetMapping("/grade-sheet/{subjectId}")
    public ResponseEntity<CourseGradeSheetDto> getGradeSheet(
            @PathVariable Long subjectId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(teachingAllocationService.getCourseGradeSheet(subjectId, userDetails));
    }

    // --- NEW ASSIGNMENT & EXAM-WISE TRACKING ENDPOINTS ---

    @PostMapping("/assignments")
    @PreAuthorize("hasRole('FACULTY')")
    public ResponseEntity<FacultyAssignmentDto> uploadAssignment(
            @Valid @RequestBody FacultyAssignmentUploadRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authenticated faculty principal required.");
        }
        return ResponseEntity.ok(facultyAssignmentService.uploadAssignment(request, userDetails));
    }

    @GetMapping("/assignments")
    public ResponseEntity<List<FacultyAssignmentDto>> getAssignments(
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String assignmentType,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(facultyAssignmentService.getAssignments(subjectId, assignmentType, userDetails));
    }

    @GetMapping("/exam-tracker")
    public ResponseEntity<List<ExamTrackerRowDto>> getExamTracker(
            @RequestParam Long subjectId,
            @RequestParam String examType,
            @RequestParam(required = false, defaultValue = "ALL") String statusFilter,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(facultyAssignmentService.getExamTracker(subjectId, examType, statusFilter, userDetails));
    }

    @PostMapping("/assignments/{taskId}/verify-physical")
    public ResponseEntity<Map<String, Object>> verifyPhysicalAssignment(
            @PathVariable Long taskId,
            @RequestBody(required = false) VerifyPhysicalAssignmentRequest request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authenticated faculty principal required.");
        }
        String remarks = request != null ? request.getRemarks() : null;
        return ResponseEntity.ok(facultyAssignmentService.verifyPhysicalAssignment(taskId, remarks, userDetails));
    }

    @PostMapping("/assignments/verify-physical")
    public ResponseEntity<Map<String, Object>> verifyPhysicalAssignmentDirect(
            @RequestBody(required = false) Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (userDetails == null) {
            throw new org.springframework.security.access.AccessDeniedException("Authenticated faculty principal required.");
        }
        String username = userDetails.getUsername();
        Long taskId = body != null && body.get("taskId") != null ? Long.valueOf(body.get("taskId").toString()) : null;
        Long studentProfileId = body != null && body.get("studentProfileId") != null ? Long.valueOf(body.get("studentProfileId").toString()) : null;
        Long subjectId = body != null && body.get("subjectId") != null ? Long.valueOf(body.get("subjectId").toString()) : null;
        String examType = body != null && body.get("examType") != null ? body.get("examType").toString() : null;
        String remarks = body != null && body.get("remarks") != null ? body.get("remarks").toString() : null;
        return ResponseEntity.ok(facultyAssignmentService.verifyPhysicalAssignment(taskId, studentProfileId, subjectId, examType, remarks, userDetails));
    }
}
