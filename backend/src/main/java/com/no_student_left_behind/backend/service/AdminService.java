package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AdminDashboardDto;
import com.no_student_left_behind.backend.dto.AdminUserResponse;
import com.no_student_left_behind.backend.dto.CreateFacultyRequest;
import com.no_student_left_behind.backend.dto.RegisterRequest;

import java.util.List;

public interface AdminService {
    AdminDashboardDto getDashboardStats();
    List<AdminUserResponse> getAllUsers();
    AdminUserResponse createFacultyEmployee(CreateFacultyRequest request);
    AdminUserResponse createStudentUser(RegisterRequest request);
    void updateUserStatus(Long userId, boolean isActive, String reason);
}
