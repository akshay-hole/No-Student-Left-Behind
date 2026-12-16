package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.StudentImportResult;
import com.no_student_left_behind.backend.service.StudentImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Bulk student import. Body: {csv, dryRun}; dryRun defaults to true so nothing is saved by accident. */
@RestController
@RequestMapping("/api/v1/admin/students")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
public class StudentImportController {

    private final StudentImportService studentImportService;

    @PostMapping("/import")
    public ResponseEntity<StudentImportResult> importStudents(@RequestBody Map<String, Object> body,
                                                              @AuthenticationPrincipal UserDetails userDetails) {
        Object csv = body.get("csv");
        boolean dryRun = !Boolean.FALSE.equals(body.get("dryRun"));
        return ResponseEntity.ok(studentImportService.importCsv(userDetails, csv instanceof String s ? s : null, dryRun));
    }
}
