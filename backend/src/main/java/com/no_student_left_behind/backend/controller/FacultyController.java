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
}
