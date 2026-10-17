package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.AdminDashboardDto;
import com.no_student_left_behind.backend.dto.AdminUserResponse;
import com.no_student_left_behind.backend.dto.CreateFacultyRequest;
import com.no_student_left_behind.backend.dto.RegisterRequest;
import com.no_student_left_behind.backend.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardDto> getAdminDashboard() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserResponse>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @PostMapping("/users/faculty")
    public ResponseEntity<AdminUserResponse> createFacultyEmployee(@Valid @RequestBody CreateFacultyRequest request) {
        return ResponseEntity.ok(adminService.createFacultyEmployee(request));
    }

    @PostMapping("/users/student")
    public ResponseEntity<AdminUserResponse> createStudentUser(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(adminService.createStudentUser(request));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<Map<String, Object>> updateUserStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body
    ) {
        boolean isActive = Boolean.parseBoolean(String.valueOf(body.getOrDefault("isActive", false)));
        String reason = String.valueOf(body.getOrDefault("reason", "Administrative action"));
        adminService.updateUserStatus(id, isActive, reason);
        return ResponseEntity.ok(Map.of("success", true, "userId", id, "isActive", isActive));
    }
}
