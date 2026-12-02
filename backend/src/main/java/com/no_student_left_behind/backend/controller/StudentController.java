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
@CrossOrigin(origins = "*")
public class StudentController {

    private final TeachingAllocationService teachingAllocationService;
    private final FacultyAssignmentService facultyAssignmentService;
    private final StudentSecurityService studentSecurityService;
    private final StudentAcademicService studentAcademicService;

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

    @PostMapping("/attendance")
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

        Long subjectId = Long.valueOf(request.get("subjectId").toString());
        Double attendancePercentage = Double.valueOf(request.get("attendancePercentage").toString());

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
