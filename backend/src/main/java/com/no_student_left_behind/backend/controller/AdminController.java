package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.service.AdminService;
import com.no_student_left_behind.backend.service.DepartmentService;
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
    private final DepartmentService departmentService;
    private final com.no_student_left_behind.backend.service.DataInitializerService dataInitializerService;

    @PostMapping("/reset-and-seed")
    public ResponseEntity<Map<String, Object>> resetAndSeedAllData() {
        dataInitializerService.resetAndSeedAllData();
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Database successfully wiped and reseeded with 100 users (1 Admin, 10 Faculties, 89 Students) across 5 departments."
        ));
    }

    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentResponse>> getDepartments() {
        return ResponseEntity.ok(departmentService.getAllDepartments());
    }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        return ResponseEntity.ok(departmentService.createDepartment(request));
    }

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
