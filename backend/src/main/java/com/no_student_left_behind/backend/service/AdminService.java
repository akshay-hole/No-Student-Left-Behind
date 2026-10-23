package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AdminDashboardDto;
import com.no_student_left_behind.backend.dto.AdminUserResponse;
import com.no_student_left_behind.backend.dto.CreateFacultyRequest;
import com.no_student_left_behind.backend.dto.RegisterRequest;
import com.no_student_left_behind.backend.dto.UpdateUserRequest;

import java.util.List;

public interface AdminService {
    AdminDashboardDto getDashboardStats();
    AdminDashboardDto getDashboardStats(String username);
    List<AdminUserResponse> getAllUsers();
    List<AdminUserResponse> getAllUsers(String username);
    AdminUserResponse getUserById(Long userId, String actingUsername);
    AdminUserResponse createFacultyEmployee(CreateFacultyRequest request);
    AdminUserResponse createFacultyEmployee(CreateFacultyRequest request, String actingUsername);
    AdminUserResponse createStudentUser(RegisterRequest request);
    AdminUserResponse createStudentUser(RegisterRequest request, String actingUsername);
    void updateUserStatus(Long userId, boolean isActive, String reason);
    void updateUserStatus(Long userId, boolean isActive, String reason, String actingUsername);
    AdminUserResponse updateUser(Long userId, UpdateUserRequest request, String actingUsername);
}
