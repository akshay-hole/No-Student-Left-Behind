package com.no_student_left_behind.backend.controller;

import com.no_student_left_behind.backend.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** The signed-in user's own account. */
@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class AccountController {

    private final AccountService accountService;

    @PostMapping("/password")
    public ResponseEntity<Map<String, Object>> changePassword(@RequestBody Map<String, String> body,
                                                              @AuthenticationPrincipal UserDetails userDetails) {
        accountService.changePassword(userDetails == null ? null : userDetails.getUsername(),
                body.get("currentPassword"), body.get("newPassword"));
        return ResponseEntity.ok(Map.of("success", true));
    }
}
