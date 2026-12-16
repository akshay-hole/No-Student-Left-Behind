package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.entity.Department;
import com.no_student_left_behind.backend.entity.RoleName;
import com.no_student_left_behind.backend.entity.User;
import com.no_student_left_behind.backend.repository.DepartmentAdminAssignmentRepository;
import com.no_student_left_behind.backend.repository.DepartmentRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class DepartmentScopeServiceImpl implements DepartmentScopeService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final DepartmentAdminAssignmentRepository departmentAdminAssignmentRepository;

    @Override
    public boolean isUserAuthorizedForDepartment(String username, Long departmentId) {
        if (username == null) return false;
        Optional<User> userOpt = userRepository.findByUsernameWithRoles(username);
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();

        // 1. Super Admin has institution-wide access
        boolean isSuperAdmin = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);
        if (isSuperAdmin) return true;

        if (departmentId == null) return false;

        // 2. Department Admin must have an active assignment to this department
        boolean isDeptAdmin = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.ROLE_DEPT_ADMIN);
        if (isDeptAdmin) {
            return departmentAdminAssignmentRepository.existsByUserIdAndDepartmentIdAndStatus(user.getId(), departmentId, "ACTIVE");
        }

        return false;
    }

    @Override
    public boolean isUserAuthorizedForDepartmentName(String username, String departmentName) {
        if (username == null) return false;
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();

        // 1. Super Admin has institution-wide access
        boolean isSuperAdmin = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);
        if (isSuperAdmin) return true;

        if (departmentName == null) return false;

        Optional<Department> deptOpt = departmentRepository.findByName(departmentName);
        if (deptOpt.isEmpty()) {
            deptOpt = departmentRepository.findByCode(departmentName);
        }
        if (deptOpt.isEmpty()) {
            // Case-insensitive exact name or code only. Substring matching ("Computer" ~ "Computer
            // Engineering") could authorise a department admin for the wrong department.
            String wanted = departmentName.trim();
            deptOpt = departmentRepository.findAll().stream()
                    .filter(d -> (d.getName() != null && d.getName().trim().equalsIgnoreCase(wanted))
                            || (d.getCode() != null && d.getCode().trim().equalsIgnoreCase(wanted)))
                    .findFirst();
        }
        if (deptOpt.isEmpty()) return false;
        return isUserAuthorizedForDepartment(username, deptOpt.get().getId());
    }

    @Override
    public void validateDepartmentAccess(String username, Long departmentId) {
        if (!isUserAuthorizedForDepartment(username, departmentId)) {
            log.warn("Security Alert: User '{}' attempted unauthorized access to Department ID {}", username, departmentId);
            throw new AccessDeniedException("Access Denied: You do not possess administrative authority for Department ID " + departmentId);
        }
    }

    @Override
    public void validateDepartmentNameAccess(String username, String departmentName) {
        if (!isUserAuthorizedForDepartmentName(username, departmentName)) {
            log.warn("Security Alert: User '{}' attempted unauthorized access to Department '{}'", username, departmentName);
            throw new AccessDeniedException("Access Denied: You do not possess administrative authority for Department '" + departmentName + "'");
        }
    }

    @Override
    public void validateAccess(String username, String departmentName) {
        validateDepartmentNameAccess(username, departmentName);
    }

    @Override
    public List<Long> getUserAuthorizedDepartmentIds(String username) {
        if (username == null) return List.of();
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) return List.of();
        User user = userOpt.get();

        boolean isSuperAdmin = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);
        if (isSuperAdmin) {
            return departmentRepository.findAll().stream()
                    .map(Department::getId)
                    .collect(Collectors.toList());
        }

        return departmentAdminAssignmentRepository.findByUserIdAndStatus(user.getId(), "ACTIVE").stream()
                .map(assignment -> assignment.getDepartment().getId())
                .collect(Collectors.toList());
    }

    @Override
    public List<String> getUserAuthorizedDepartmentNames(String username) {
        if (username == null) return List.of();
        Optional<User> userOpt = userRepository.findByUsernameWithRoles(username);
        if (userOpt.isEmpty()) return List.of();
        User user = userOpt.get();

        boolean isSuperAdmin = user.getRoles().stream()
                .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);
        if (isSuperAdmin) {
            return departmentRepository.findAll().stream()
                    .map(Department::getName)
                    .collect(Collectors.toList());
        }

        return departmentAdminAssignmentRepository.findByUserIdAndStatus(user.getId(), "ACTIVE").stream()
                .map(assignment -> assignment.getDepartment().getName())
                .collect(Collectors.toList());
    }
}
