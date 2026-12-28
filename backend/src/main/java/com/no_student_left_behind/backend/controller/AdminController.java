package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.service.AdminService;
import com.no_student_left_behind.backend.service.DepartmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final DepartmentService departmentService;
    private final com.no_student_left_behind.backend.service.AuditLogService auditLogService;
    private final com.no_student_left_behind.backend.service.DataInitializerService dataInitializerService;
    private final com.no_student_left_behind.backend.service.DemoDataSeederService demoDataSeederService;
    private final com.no_student_left_behind.backend.service.CatalogScopeService catalogScopeService;

    @GetMapping("/demo-seeder/preview")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DemoSeedResultDto> previewDemoSeed() {
        return ResponseEntity.ok(demoDataSeederService.previewDemoSeed());
    }

    @PostMapping("/demo-seeder/execute")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DemoSeedResultDto> executeDemoSeed(
            @RequestParam(defaultValue = "false") boolean dryRun
    ) {
        return ResponseEntity.ok(demoDataSeederService.executeDemoSeed(dryRun));
    }

    @GetMapping("/demo-seeder/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DemoSeedResultDto> verifyDemoSeed() {
        return ResponseEntity.ok(demoDataSeederService.verifyDemoSeedData());
    }

    @PostMapping("/seed-student-scores/{username}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> seedStudentScores(@PathVariable String username) {
        dataInitializerService.seedStudentExamScores(username);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Historical exam marks seeded across all 4 years for student: " + username
        ));
    }

    @PostMapping("/reset-and-seed")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> resetAndSeedAllData() {
        dataInitializerService.resetAndSeedAllData();
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Database successfully wiped and reseeded with 100 users (1 Admin, 10 Faculties, 89 Students) across 5 departments."
        ));
    }

    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentResponse>> getDepartments(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        return ResponseEntity.ok(catalogScopeService.filterDepartments(
                catalogScopeService.viewFor(userDetails), departmentService.getAllDepartments(), DepartmentResponse::getId));
    }

    @PostMapping("/departments")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        return ResponseEntity.ok(departmentService.createDepartment(request));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardDto> getAdminDashboard(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        return ResponseEntity.ok(adminService.getDashboardStats(username));
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserResponse>> getAllUsers(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        return ResponseEntity.ok(adminService.getAllUsers(username));
    }

    @PostMapping("/users/faculty")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AdminUserResponse> createFacultyEmployee(
            @Valid @RequestBody CreateFacultyRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(adminService.createFacultyEmployee(request, username));
    }

    @PostMapping("/users/student")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AdminUserResponse> createStudentUser(
            @Valid @RequestBody RegisterRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(adminService.createStudentUser(request, username));
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AdminUserResponse> getUserById(
            @PathVariable Long id,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(adminService.getUserById(id, username));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<AdminUserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody com.no_student_left_behind.backend.dto.UpdateUserRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(adminService.updateUser(id, request, username));
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<Map<String, Object>> updateUserStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        boolean isActive = Boolean.parseBoolean(String.valueOf(body.getOrDefault("isActive", false)));
        String reason = String.valueOf(body.getOrDefault("reason", "Administrative action"));
        String username = userDetails != null ? userDetails.getUsername() : "admin";
        adminService.updateUserStatus(id, isActive, reason, username);
        return ResponseEntity.ok(Map.of("success", true, "userId", id, "isActive", isActive));
    }

    @PostMapping("/users/{id}/faculty-role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> grantFacultyRole(@PathVariable Long id, @Valid @RequestBody FacultyRoleRequest request,
                                                java.security.Principal principal) {
        departmentService.grantFacultyRole(id, request, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/department-admins")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<DepartmentAdminAssignmentResponse>> getAllDepartmentAdmins() {
        return ResponseEntity.ok(departmentService.getAllDepartmentAdmins());
    }

    @PostMapping("/department-admins")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentAdminAssignmentResponse> assignDepartmentAdmin(
            @Valid @RequestBody DepartmentAdminAssignmentRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        String grantedBy = userDetails != null ? userDetails.getUsername() : "admin";
        return ResponseEntity.ok(departmentService.assignDepartmentAdmin(request, grantedBy));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<List<SystemAuditLogResponse>> getAuditLogs(
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails
    ) {
        String username = userDetails != null ? userDetails.getUsername() : null;
        return ResponseEntity.ok(auditLogService.getAuditLogs(username));
    }
}

