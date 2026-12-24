package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.service.CatalogScopeService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import com.no_student_left_behind.backend.service.DepartmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;
    private final DepartmentScopeService departmentScopeService;
    private final CatalogScopeService catalogScopeService;

    /** A department admin gets only their own departments; everyone else gets the full directory. */
    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> getAllDepartments(@AuthenticationPrincipal UserDetails caller) {
        return ResponseEntity.ok(catalogScopeService.filterDepartments(
                catalogScopeService.viewFor(caller), departmentService.getAllDepartments(), DepartmentResponse::getId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        return ResponseEntity.ok(departmentService.createDepartment(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponse> getDepartmentById(@PathVariable Long id) {
        return ResponseEntity.ok(departmentService.getDepartmentById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> updateDepartment(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDepartmentRequest request,
            Principal principal
    ) {
        if (principal != null) {
            departmentScopeService.validateDepartmentAccess(principal.getName(), id);
        }
        return ResponseEntity.ok(departmentService.updateDepartment(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentResponse> archiveDepartment(@PathVariable Long id) {
        return ResponseEntity.ok(departmentService.archiveDepartment(id));
    }

    @PostMapping("/{id}/hod")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<HodAppointmentResponse> appointHod(
            @PathVariable Long id,
            @Valid @RequestBody AppointHodRequest request,
            Principal principal
    ) {
        String username = principal != null ? principal.getName() : "admin";
        departmentScopeService.validateDepartmentAccess(username, id);
        return ResponseEntity.ok(departmentService.appointHod(id, request, username));
    }

    @GetMapping("/{id}/hod/history")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN', 'FACULTY')")
    public ResponseEntity<List<HodAppointmentResponse>> getHodHistory(@PathVariable Long id) {
        return ResponseEntity.ok(departmentService.getHodHistory(id));
    }

    @PostMapping("/{id}/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DepartmentAdminAssignmentResponse> assignDepartmentAdmin(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            Principal principal
    ) {
        Long userId = Long.valueOf(String.valueOf(body.get("userId")));
        String username = principal != null ? principal.getName() : "admin";
        DepartmentAdminAssignmentRequest req = DepartmentAdminAssignmentRequest.builder()
                .departmentId(id)
                .userId(userId)
                .build();
        return ResponseEntity.ok(departmentService.assignDepartmentAdmin(req, username));
    }

    @GetMapping("/{id}/admins")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEPT_ADMIN')")
    public ResponseEntity<List<DepartmentAdminAssignmentResponse>> getDepartmentAdmins(
            @PathVariable Long id,
            Principal principal
    ) {
        if (principal != null) {
            departmentScopeService.validateDepartmentAccess(principal.getName(), id);
        }
        return ResponseEntity.ok(departmentService.getDepartmentAdmins(id));
    }
}
