package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.*;

import java.util.List;

public interface DepartmentService {
    List<DepartmentResponse> getAllDepartments();
    DepartmentResponse createDepartment(CreateDepartmentRequest request);
    DepartmentResponse getDepartmentById(Long id);
    DepartmentResponse updateDepartment(Long id, UpdateDepartmentRequest request);
    DepartmentResponse archiveDepartment(Long id);
    HodAppointmentResponse appointHod(Long departmentId, AppointHodRequest request, String appointedByUsername);
    List<HodAppointmentResponse> getHodHistory(Long departmentId);
    DepartmentAdminAssignmentResponse assignDepartmentAdmin(DepartmentAdminAssignmentRequest request, String grantedByUsername);
    List<DepartmentAdminAssignmentResponse> getDepartmentAdmins(Long departmentId);
    List<DepartmentAdminAssignmentResponse> getAllDepartmentAdmins();
    void grantFacultyRole(Long userId, FacultyRoleRequest request, String actor);
    void seedInitialDepartmentsIfEmpty();
}
