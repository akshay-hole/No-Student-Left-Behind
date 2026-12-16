package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.dto.AuthRequest;
import com.no_student_left_behind.backend.dto.AuthResponse;
import com.no_student_left_behind.backend.dto.RegisterAdminRequest;
import com.no_student_left_behind.backend.dto.RegisterRequest;
import com.no_student_left_behind.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest loginRequest) {
        return ResponseEntity.ok(authService.authenticateUser(loginRequest));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.ok(authService.registerStudent(registerRequest));
    }

    @PostMapping("/register-admin")
    public ResponseEntity<AuthResponse> registerAdmin(@Valid @RequestBody RegisterAdminRequest registerAdminRequest,
                                                      @AuthenticationPrincipal UserDetails userDetails) {
        boolean callerIsAdmin = userDetails != null && userDetails.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return ResponseEntity.ok(authService.registerAdmin(registerAdminRequest, callerIsAdmin));
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.ok(Map.of(
                    "authenticated", false
            ));
        }
        return ResponseEntity.ok(Map.of(
                "authenticated", true,
                "username", userDetails.getUsername(),
                "authorities", userDetails.getAuthorities()
        ));
    }
}
