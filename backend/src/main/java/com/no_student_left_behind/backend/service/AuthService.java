package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AuthRequest;
import com.no_student_left_behind.backend.dto.AuthResponse;
import com.no_student_left_behind.backend.dto.RegisterAdminRequest;
import com.no_student_left_behind.backend.dto.RegisterRequest;

public interface AuthService {
    AuthResponse authenticateUser(AuthRequest loginRequest);
    AuthResponse registerStudent(RegisterRequest registerRequest);
    AuthResponse registerAdmin(RegisterAdminRequest registerAdminRequest);
}
