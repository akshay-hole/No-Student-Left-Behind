package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.SystemAuditLogResponse;
import com.no_student_left_behind.backend.entity.RoleName;
import com.no_student_left_behind.backend.entity.SystemAuditLog;
import com.no_student_left_behind.backend.entity.User;
import com.no_student_left_behind.backend.repository.SystemAuditLogRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogServiceImpl implements AuditLogService {

    private final SystemAuditLogRepository systemAuditLogRepository;
    private final UserRepository userRepository;
    private final DepartmentScopeService departmentScopeService;

    private static final DateTimeFormatter TS_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    @Override
    @Transactional
    public void record(String action, String targetResource, String departmentName, String details, String severity, String actingUsername) {
        String resolvedUsername = actingUsername;
        if (resolvedUsername == null || resolvedUsername.isBlank()) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                resolvedUsername = auth.getName();
            }
        }

        String performedBy = "system";
        if (resolvedUsername != null && !resolvedUsername.isBlank()) {
            Optional<User> userOpt = userRepository.findByUsername(resolvedUsername);
            if (userOpt.isPresent()) {
                User u = userOpt.get();
                String fullName = (u.getFirstName() + (u.getLastName() != null ? " " + u.getLastName() : "")).trim();
                performedBy = fullName.isBlank() ? resolvedUsername : fullName + " (" + resolvedUsername + ")";
            } else {
                performedBy = resolvedUsername;
            }
        }

        SystemAuditLog entry = SystemAuditLog.builder()
                .action(action)
                .performedBy(performedBy)
                .targetResource(targetResource)
                .departmentName(departmentName)
                .ipAddress(resolveClientIp())
                .details(details)
                .severity(severity != null && !severity.isBlank() ? severity : "Info")
                .build();

        systemAuditLogRepository.save(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SystemAuditLogResponse> getAuditLogs(String actingUsername) {
        boolean isSuperAdmin = true;
        List<String> authorizedDepts = List.of();

        if (actingUsername != null && !actingUsername.isBlank()) {
            Optional<User> actingUser = userRepository.findByUsernameWithRoles(actingUsername);
            isSuperAdmin = actingUser.map(u -> u.getRoles().stream()
                    .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)).orElse(true);
            if (!isSuperAdmin) {
                authorizedDepts = departmentScopeService.getUserAuthorizedDepartmentNames(actingUsername);
            }
        }

        final boolean superAdminView = isSuperAdmin;
        final List<String> allowedDepts = authorizedDepts;

        return systemAuditLogRepository.findTop200ByOrderByCreatedAtDesc().stream()
                .filter(entry -> {
                    if (superAdminView) return true;
                    if (entry.getDepartmentName() == null || allowedDepts.isEmpty()) return false;
                    return allowedDepts.stream().anyMatch(d ->
                            d.equalsIgnoreCase(entry.getDepartmentName()) ||
                            entry.getDepartmentName().toLowerCase().contains(d.toLowerCase()) ||
                            d.toLowerCase().contains(entry.getDepartmentName().toLowerCase()));
                })
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private SystemAuditLogResponse mapToResponse(SystemAuditLog entry) {
        return SystemAuditLogResponse.builder()
                .id("aud_" + entry.getId())
                .timestamp(entry.getCreatedAt() != null ? entry.getCreatedAt().format(TS_FORMATTER) : "Just now")
                .action(entry.getAction())
                .performedBy(entry.getPerformedBy())
                .targetResource(entry.getTargetResource())
                .departmentName(entry.getDepartmentName())
                .ipAddress(entry.getIpAddress() != null ? entry.getIpAddress() : "127.0.0.1")
                .details(entry.getDetails())
                .severity(entry.getSeverity())
                .build();
    }

    private String resolveClientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest req = attrs.getRequest();
                String forwarded = req.getHeader("X-Forwarded-For");
                String ip = (forwarded != null && !forwarded.isBlank()) ? forwarded.split(",")[0].trim() : req.getRemoteAddr();
                if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
                    return "127.0.0.1";
                }
                return ip != null ? ip : "127.0.0.1";
            }
        } catch (Exception ignored) {
        }
        return "127.0.0.1";
    }
}
