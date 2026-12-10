package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.AttendanceSaveRequest;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.security.StudentSecurityService;
import com.no_student_left_behind.backend.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final StudentSecurityService studentSecurityService;

    /** Classes (subject + division) the caller may take attendance for. */
    @GetMapping("/classes")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getClasses(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(attendanceService.getClasses(attendanceService.actor(userDetails)));
    }

    /** Class register, with the saved statuses when attendance for that date + lecture already exists. */
    @GetMapping("/register")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> getRegister(
            @RequestParam Long subjectId,
            @RequestParam(required = false) String division,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer slot,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(attendanceService.getRegister(attendanceService.actor(userDetails), subjectId, division, date, slot));
    }

    /** Create or correct attendance for one lecture. */
    @PostMapping("/sessions")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> saveSession(
            @Valid @RequestBody AttendanceSaveRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(attendanceService.saveSession(attendanceService.actor(userDetails), request));
    }

    @GetMapping("/sessions")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getSessions(
            @RequestParam Long subjectId,
            @RequestParam(required = false) String division,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(attendanceService.getSessions(attendanceService.actor(userDetails), subjectId, division));
    }

    @DeleteMapping("/sessions/{id}")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteSession(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal UserDetails userDetails) {
        attendanceService.deleteSession(attendanceService.actor(userDetails), id, reason);
        return ResponseEntity.ok(Map.of("success", true, "id", id));
    }

    /** Early-warning list: students below the requirement, at the limit or absent repeatedly, per subject. */
    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> getAlerts(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(attendanceService.getAlerts(attendanceService.actor(userDetails)));
    }

    /** Students' pending correction requests for the caller's classes. */
    @GetMapping("/corrections")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getPendingCorrections(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(attendanceService.getPendingCorrections(attendanceService.actor(userDetails)));
    }

    @PostMapping("/corrections/{id}/approve")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> approveCorrection(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(attendanceService.approveCorrection(attendanceService.actor(userDetails), id,
                body == null ? null : body.get("note")));
    }

    @PostMapping("/corrections/{id}/reject")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> rejectCorrection(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(attendanceService.rejectCorrection(attendanceService.actor(userDetails), id,
                body == null ? null : body.get("reason")));
    }

    /** A student asks to correct one of their own absences. Body: {recordId, reason}. */
    @PostMapping("/me/corrections")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Map<String, Object>> requestCorrection(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile own = studentSecurityService.resolveStudentProfile(userDetails, null);
        Object recordId = body.get("recordId");
        if (!(recordId instanceof Number n)) throw new IllegalArgumentException("recordId is required.");
        Object reason = body.get("reason");
        return ResponseEntity.ok(attendanceService.requestCorrection(own, n.longValue(), reason instanceof String s ? s : null));
    }

    /** Per-student attendance for a class with defaulters (below threshold) flagged. */
    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> getSummary(
            @RequestParam Long subjectId,
            @RequestParam(required = false) String division,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(attendanceService.getClassSummary(attendanceService.actor(userDetails), subjectId, division));
    }

    /** A student's own lecture-level attendance (staff may pass studentProfileId). Read-only. */
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> getMyAttendance(
            @RequestParam(required = false) Long studentProfileId,
            @AuthenticationPrincipal UserDetails userDetails) {
        StudentProfile profile = studentSecurityService.resolveStudentProfile(userDetails, studentProfileId);
        if (profile == null) {
            throw new IllegalArgumentException("Student profile required.");
        }
        return ResponseEntity.ok(attendanceService.getStudentAttendance(profile));
    }
}
