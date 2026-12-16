package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.entity.User;
import com.no_student_left_behind.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Self-service account actions for any signed-in user. */
@Service
@RequiredArgsConstructor
public class AccountService {

    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_LENGTH = 100;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    /** Problems with a proposed new password; empty when acceptable. */
    public static List<String> passwordProblems(String newPassword, String username) {
        List<String> errors = new ArrayList<>();
        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            errors.add("Use at least " + MIN_PASSWORD_LENGTH + " characters.");
        } else if (newPassword.length() > MAX_PASSWORD_LENGTH) {
            errors.add("Use at most " + MAX_PASSWORD_LENGTH + " characters.");
        }
        if (newPassword != null) {
            if (newPassword.chars().noneMatch(Character::isLetter) || newPassword.chars().noneMatch(Character::isDigit)) {
                errors.add("Include at least one letter and one number.");
            }
            if (username != null && newPassword.toLowerCase(Locale.ROOT).contains(username.toLowerCase(Locale.ROOT))) {
                errors.add("Do not include your username.");
            }
        }
        return errors;
    }

    @Transactional
    public void changePassword(String username, String currentPassword, String newPassword) {
        if (username == null) throw new AccessDeniedException("Authentication required.");
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Account not found."));
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Your current password is not correct.");
        }
        List<String> problems = passwordProblems(newPassword, username);
        if (!problems.isEmpty()) throw new IllegalArgumentException(String.join(" ", problems));
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Choose a password different from your current one.");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordChangeRequired(false);
        userRepository.save(user);
        auditLogService.record("PASSWORD_CHANGED", "User: " + username, null,
                "User changed their own password.", "Info", username);
    }
}
