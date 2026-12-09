package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AuthRequest;
import com.no_student_left_behind.backend.dto.AuthResponse;
import com.no_student_left_behind.backend.dto.RegisterAdminRequest;
import com.no_student_left_behind.backend.dto.RegisterRequest;

public interface AuthService {
    AuthResponse authenticateUser(AuthRequest loginRequest);
    AuthResponse registerStudent(RegisterRequest registerRequest);
    /**
     * Registers an administrator. Open only for first-time bootstrap (no admin exists yet);
     * afterwards the caller must already hold ROLE_ADMIN.
     */
    AuthResponse registerAdmin(RegisterAdminRequest registerAdminRequest, boolean callerIsAdmin);
}
