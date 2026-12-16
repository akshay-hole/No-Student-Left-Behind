package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.SemesterAcademicRecordDto;
import com.no_student_left_behind.backend.dto.StudentExamAssessmentDto;
import com.no_student_left_behind.backend.dto.StudentLongitudinalHistoryDto;
import com.no_student_left_behind.backend.dto.StudentTranscriptDto;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.security.StudentSecurityService;
import com.no_student_left_behind.backend.service.FacultyAssignmentService;
import com.no_student_left_behind.backend.service.StudentAcademicService;
import com.no_student_left_behind.backend.service.TeachingAllocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
public class StudentController {

    private final TeachingAllocationService teachingAllocationService;
    private final FacultyAssignmentService facultyAssignmentService;
    private final StudentSecurityService studentSecurityService;
    private final StudentAcademicService studentAcademicService;
    private final com.no_student_left_behind.backend.service.DepartmentScopeService departmentScopeService;
    private final com.no_student_left_behind.backend.repository.AttendanceRecordRepository attendanceRecordRepository;
    private final com.no_student_left_behind.backend.service.ProgressReportService progressReportService;
    private final com.no_student_left_behind.backend.repository.AdvisoryPointsLedgerRepository pointsLedgerRepository;

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile(@AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, null);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile not found.");
        }
        Map<String, Object> res = new HashMap<>();
        res.put("id", profile.getId());
        res.put("userId", profile.getUser() != null ? profile.getUser().getId() : null);
        res.put("username", profile.getUser() != null ? profile.getUser().getUsername() : null);
        res.put("fullName", profile.getUser() != null ? (profile.getUser().getFirstName() + " " + profile.getUser().getLastName()) : "");
        res.put("email", profile.getUser() != null ? profile.getUser().getEmail() : "");
        res.put("rollNumber", profile.getRollNumber());
        res.put("branch", profile.getBranch());
        res.put("currentYearCode", profile.getCurrentYearCode());
        res.put("currentSemester", profile.getCurrentSemester());
        res.put("division", profile.getDivision());
        res.put("admissionYear", profile.getAdmissionYear());
        res.put("graduationYearExpected", profile.getGraduationYearExpected());
        res.put("totalAdvisoryPoints", profile.getTotalAdvisoryPoints());
        res.put("currentCgpa", profile.getCurrentCgpa());
        return ResponseEntity.ok(res);
    }

    /**
     * Paginated advisory points ledger (newest first). Every credit and debit to a student's
     * advisory points is listed, so the balance is fully auditable. Points never affect grades.
     */
    @GetMapping("/points-ledger")
    public ResponseEntity<Map<String, Object>> getPointsLedger(
            @RequestParam(required = false) Long studentProfileId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        int safeSize = Math.min(Math.max(size, 1), 100);
        org.springframework.data.domain.Page<com.no_student_left_behind.backend.entity.AdvisoryPointsLedger> result =
                pointsLedgerRepository.findByStudentProfileIdOrderByRecordedAtDescIdDesc(
                        profile.getId(), org.springframework.data.domain.PageRequest.of(Math.max(page, 0), safeSize));

        List<Map<String, Object>> entries = result.getContent().stream().map(e -> {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("pointsDelta", e.getPointsDelta());
            m.put("runningBalance", e.getRunningBalance());
            m.put("activityType", e.getActivityType());
            m.put("referenceId", e.getReferenceId());
            m.put("description", e.getDescription());
            m.put("recordedAt", e.getRecordedAt());
            return m;
        }).toList();

        Map<String, Object> res = new java.util.LinkedHashMap<>();
        res.put("currentBalance", profile.getTotalAdvisoryPoints() != null ? profile.getTotalAdvisoryPoints() : 0);
        res.put("entries", entries);
        res.put("page", result.getNumber());
        res.put("size", result.getSize());
        res.put("totalElements", result.getTotalElements());
        res.put("totalPages", result.getTotalPages());
        return ResponseEntity.ok(res);
    }

    /**
     * Consolidated progress report built only from recorded data, with a SHA-256 checksum
     * over its canonical JSON body. Students get their own report; staff may pass studentProfileId.
     */
    @GetMapping("/progress-report")
    public ResponseEntity<Map<String, Object>> getProgressReport(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        return ResponseEntity.ok(progressReportService.buildReport(profile));
    }

    @GetMapping("/transcript")
    public ResponseEntity<StudentTranscriptDto> getTranscript(
            @RequestParam(required = false) Long studentProfileId,
            @RequestParam(required = false) Integer semesterNumber,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        String studentUsername = profile.getUser() != null ? profile.getUser().getUsername() : null;
        return ResponseEntity.ok(studentAcademicService.getTranscript(studentUsername, profile.getId(), semesterNumber));
    }

    @GetMapping("/academic-history")
    public ResponseEntity<StudentLongitudinalHistoryDto> getAcademicHistory(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        String studentUsername = profile.getUser() != null ? profile.getUser().getUsername() : null;
        return ResponseEntity.ok(studentAcademicService.getLongitudinalHistory(studentUsername, profile.getId()));
    }

    @GetMapping("/semesters/{semesterNumber}")
    public ResponseEntity<SemesterAcademicRecordDto> getSemesterRecord(
            @PathVariable Integer semesterNumber,
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        String studentUsername = profile.getUser() != null ? profile.getUser().getUsername() : null;
        return ResponseEntity.ok(studentAcademicService.getSemesterRecord(studentUsername, profile.getId(), semesterNumber));
    }

    /**
     * Manual subject attendance override for legacy data without lecture-level records.
     * Administrators only: students must never be able to set their own attendance, and
     * subjects with lecture-level attendance are always derived from those records.
     */
    @PostMapping("/attendance")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> updateAttendance(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (userDetails == null) {
            throw new AccessDeniedException("Authentication required.");
        }
        Long studentProfileId = request.get("studentProfileId") != null ? Long.valueOf(request.get("studentProfileId").toString()) : null;
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }

        boolean isSuperAdmin = userDetails.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!isSuperAdmin) {
            departmentScopeService.validateAccess(userDetails.getUsername(), profile.getBranch());
        }
        Long subjectId = Long.valueOf(request.get("subjectId").toString());
        Double attendancePercentage = Double.valueOf(request.get("attendancePercentage").toString());
        if (attendanceRecordRepository.countByStudentProfileIdAndSessionSubjectId(profile.getId(), subjectId) > 0) {
            throw new IllegalStateException("This subject has lecture-level attendance; correct the individual lectures instead.");
        }

        studentAcademicService.updateSubjectAttendance(profile.getId(), subjectId, attendancePercentage);

        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("message", "Subject attendance updated successfully.");
        return ResponseEntity.ok(res);
    }

    @GetMapping("/exam-assessments")
    public ResponseEntity<List<StudentExamAssessmentDto>> getExamAssessments(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        String studentUsername = profile.getUser() != null ? profile.getUser().getUsername() : null;
        return ResponseEntity.ok(facultyAssignmentService.getStudentExamAssessments(studentUsername, profile.getId()));
    }

    @PostMapping("/assignments/{taskId}/submit-physical")
    public ResponseEntity<Map<String, Object>> submitPhysicalAssignment(
            @PathVariable Long taskId,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        if (userDetails == null) {
            throw new AccessDeniedException("Authentication required.");
        }
        String notes = body != null ? body.get("notes") : "Physically submitted to course faculty";
        return ResponseEntity.ok(facultyAssignmentService.markAssignmentSubmittedByStudent(taskId, notes, userDetails.getUsername()));
    }
}
