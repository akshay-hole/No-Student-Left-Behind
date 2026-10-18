package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.CreateDepartmentRequest;
import com.no_student_left_behind.backend.dto.DepartmentResponse;

import java.util.List;

public interface DepartmentService {
    List<DepartmentResponse> getAllDepartments();
    DepartmentResponse createDepartment(CreateDepartmentRequest request);
    DepartmentResponse getDepartmentById(Long id);
    void seedInitialDepartmentsIfEmpty();
}
