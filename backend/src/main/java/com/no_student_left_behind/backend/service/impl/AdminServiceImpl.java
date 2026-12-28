package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.AdminDashboardDto;
import com.no_student_left_behind.backend.dto.AdminUserResponse;
import com.no_student_left_behind.backend.dto.CreateFacultyRequest;
import com.no_student_left_behind.backend.dto.RegisterRequest;
import com.no_student_left_behind.backend.dto.UpdateUserRequest;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.DepartmentAdminAssignmentRepository;
import com.no_student_left_behind.backend.repository.DepartmentRepository;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.RoleRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.service.AdminService;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.CatalogScopeService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminServiceImpl implements AdminService {
    private final com.no_student_left_behind.backend.repository.SubjectEnrollmentRepository enrollments;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final DepartmentAdminAssignmentRepository departmentAdminAssignmentRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final DepartmentScopeService departmentScopeService;
    private final AuditLogService auditLogService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy");

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardDto getDashboardStats() {
        return getDashboardStats(null);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardDto getDashboardStats(String username) {
        log.info("getDashboardStats start: username={}", username);
        if (username != null) {
            Optional<User> actingUser = userRepository.findByUsernameWithRoles(username);
            log.info("actingUser fetched: present={}", actingUser.isPresent());
            boolean isSuperAdmin = actingUser.map(u -> u.getRoles().stream()
                    .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)).orElse(false);
            log.info("isSuperAdmin={}", isSuperAdmin);

            if (!isSuperAdmin) {
                Set<String> authDepts = departmentKeys(departmentScopeService.getUserAuthorizedDepartmentNames(username));
                log.info("authDepts={}", authDepts);
                if (!authDepts.isEmpty()) {
                    List<StudentProfile> deptStudents = studentProfileRepository.findAllWithUser().stream()
                            .filter(s -> isDepartmentMatch(s.getBranch(), authDepts))
                            .collect(Collectors.toList());
                    log.info("deptStudents count={}", deptStudents.size());
                    List<FacultyProfile> deptFaculty = facultyProfileRepository.findAllWithUser().stream()
                            .filter(f -> isDepartmentMatch(f.getDepartment(), authDepts))
                            .collect(Collectors.toList());
                    log.info("deptFaculty count={}", deptFaculty.size());

                    long totalStudents = deptStudents.size();
                    long activeFaculty = deptFaculty.size();

                    Set<Long> userIds = new HashSet<>();
                    deptStudents.forEach(s -> { if (s.getUser() != null) userIds.add(s.getUser().getId()); });
                    deptFaculty.forEach(f -> { if (f.getUser() != null) userIds.add(f.getUser().getId()); });

                    long deactivatedCount = userIds.isEmpty() ? 0 : userRepository.countByIdInAndIsActiveFalse(userIds);
                    log.info("deactivatedCount={}", deactivatedCount);

                    return AdminDashboardDto.builder()
                            .totalStudents(totalStudents)
                            .activeFaculty(activeFaculty)
                            .totalUsers(totalStudents + activeFaculty)
                            .deactivatedAccounts(deactivatedCount)
                            .build();
                }
                // No active department assignment: show nothing, never the institution-wide totals.
                return AdminDashboardDto.builder()
                        .totalStudents(0L)
                        .activeFaculty(0L)
                        .totalUsers(0L)
                        .deactivatedAccounts(0L)
                        .build();
            }
        }

        log.info("Fallback global counts start");
        long totalUsers = userRepository.count();
        long totalStudents = studentProfileRepository.count();
        long activeFaculty = facultyProfileRepository.count();
        long deactivatedCount = userRepository.countByIsActiveFalse();
        log.info("Fallback counts done: users={}, students={}, faculty={}, deactivated={}", totalUsers, totalStudents, activeFaculty, deactivatedCount);

        return AdminDashboardDto.builder()
                .totalStudents(totalStudents)
                .activeFaculty(activeFaculty)
                .totalUsers(totalUsers)
                .deactivatedAccounts(deactivatedCount)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminUserResponse> getAllUsers() {
        return getAllUsers(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminUserResponse> getAllUsers(String username) {
        List<User> users = userRepository.findAllWithRoles();
        List<AdminUserResponse> result = new ArrayList<>();

        Map<Long, FacultyProfile> facultyByUserId = facultyProfileRepository.findAllWithUser().stream()
                .filter(f -> f.getUser() != null)
                .collect(Collectors.toMap(f -> f.getUser().getId(), f -> f, (a, b) -> a));

        Map<Long, StudentProfile> studentByUserId = studentProfileRepository.findAllWithUser().stream()
                .filter(s -> s.getUser() != null)
                .collect(Collectors.toMap(s -> s.getUser().getId(), s -> s, (a, b) -> a));

        Map<Long, List<DepartmentAdminAssignment>> assignmentsByUserId = departmentAdminAssignmentRepository.findAll().stream()
                .filter(a -> "ACTIVE".equalsIgnoreCase(a.getStatus()) && a.getUser() != null)
                .collect(Collectors.groupingBy(a -> a.getUser().getId()));

        Set<String> authorizedDeptNames = departmentKeys(username != null
                ? departmentScopeService.getUserAuthorizedDepartmentNames(username)
                : List.of());

        boolean isSuperAdmin = true;
        if (username != null) {
            Optional<User> actingUser = userRepository.findByUsernameWithRoles(username);
            isSuperAdmin = actingUser.map(u -> u.getRoles().stream()
                    .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)).orElse(false);
        }

        for (User user : users) {
            String roleName = "Student";
            boolean isFaculty = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_FACULTY);
            boolean isDeptAdmin = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_DEPT_ADMIN);
            boolean isAdmin = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);

            String department = "Computer Science & Engineering";
            String identifier = "USR-" + user.getId();
            String designation = null;
            Integer currentSemester = null;
            String currentYearCode = null;

            if (isAdmin) {
                roleName = "Admin";
                department = "Office of Academic Affairs";
                identifier = "ADM-" + String.format("%04d", user.getId());
            } else if (isDeptAdmin) {
                roleName = "Dept Admin";
                identifier = "DA-" + String.format("%04d", user.getId());
                designation = "Department Administrator";
                List<DepartmentAdminAssignment> userAssignments = assignmentsByUserId.get(user.getId());
                if (userAssignments != null && !userAssignments.isEmpty() && userAssignments.get(0).getDepartment() != null) {
                    department = userAssignments.get(0).getDepartment().getName();
                } else if (facultyByUserId.containsKey(user.getId())) {
                    FacultyProfile fac = facultyByUserId.get(user.getId());
                    department = fac.getDepartment();
                    if (fac.getEmployeeCode() != null) {
                        identifier = fac.getEmployeeCode();
                    }
                }
            } else if (isFaculty) {
                roleName = "Faculty";
                FacultyProfile fac = facultyByUserId.get(user.getId());
                if (fac != null) {
                    department = fac.getDepartment();
                    identifier = fac.getEmployeeCode();
                    designation = fac.getDesignation();
                } else {
                    identifier = "FAC-" + user.getId();
                }
            } else {
                roleName = "Student";
                StudentProfile stu = studentByUserId.get(user.getId());
                if (stu != null) {
                    department = stu.getBranch();
                    identifier = stu.getRollNumber();
                    currentSemester = stu.getCurrentSemester();
                    currentYearCode = stu.getCurrentYearCode();
                }
            }

            if (isDeptAdmin && isFaculty && facultyByUserId.containsKey(user.getId())) {
                var profile = facultyByUserId.get(user.getId());
                identifier = profile.getEmployeeCode();
                designation = profile.getDesignation();
            }
            // Apply Department Admin Scoping:
            // Non-super-admins (Department Admins) CANNOT view admins or users outside their authorized department!
            if (!isSuperAdmin) {
                if (isAdmin) {
                    continue; // Skip admin accounts
                }
                if (!isDepartmentMatch(department, authorizedDeptNames)) {
                    continue; // Skip users from other departments
                }
            }

            String regDate = user.getCreatedAt() != null 
                    ? user.getCreatedAt().format(DATE_FORMATTER) 
                    : "Recent";

            result.add(AdminUserResponse.builder()
                    .id(user.getId())
                    .name(user.getFirstName() + (user.getLastName() != null ? " " + user.getLastName() : ""))
                    .firstName(user.getFirstName())
                    .lastName(user.getLastName())
                    .email(user.getEmail())
                    .phoneNumber(user.getPhoneNumber())
                    .role(roleName)
                    .roles(user.getRoles().stream().map(r -> r.getName().name()).toList())
                    .department(department)
                    .identifier(identifier)
                    .designation(designation)
                    .currentSemester(currentSemester)
                    .currentYearCode(currentYearCode)
                    .status(Boolean.TRUE.equals(user.getIsActive()) ? "Active" : "Inactive")
                    .registeredDate(regDate)
                    .username(user.getUsername())
                    .build());
        }

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserResponse getUserById(Long userId, String actingUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        boolean isFaculty = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_FACULTY);
        boolean isDeptAdmin = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_DEPT_ADMIN);
        boolean isAdmin = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);

        String roleName = "Student";
        String department = "Computer Science & Engineering";
        String identifier = "USR-" + user.getId();
        String designation = null;
        Integer currentSemester = null;
        String currentYearCode = null;

        if (isAdmin) {
            roleName = "Admin";
            department = "Office of Academic Affairs";
            identifier = "ADM-" + String.format("%04d", user.getId());
        } else if (isDeptAdmin) {
            roleName = "Dept Admin";
            identifier = "DA-" + String.format("%04d", user.getId());
            designation = "Department Administrator";
            List<DepartmentAdminAssignment> assignments = departmentAdminAssignmentRepository.findByUserIdAndStatus(user.getId(), "ACTIVE");
            if (!assignments.isEmpty() && assignments.get(0).getDepartment() != null) {
                department = assignments.get(0).getDepartment().getName();
            } else {
                Optional<FacultyProfile> facOpt = facultyProfileRepository.findByUserId(user.getId());
                if (facOpt.isPresent()) {
                    department = facOpt.get().getDepartment();
                    if (facOpt.get().getEmployeeCode() != null) {
                        identifier = facOpt.get().getEmployeeCode();
                    }
                }
            }
        } else if (isFaculty) {
            roleName = "Faculty";
            Optional<FacultyProfile> facOpt = facultyProfileRepository.findByUserId(user.getId());
            if (facOpt.isPresent()) {
                FacultyProfile fac = facOpt.get();
                department = fac.getDepartment();
                identifier = fac.getEmployeeCode();
                designation = fac.getDesignation();
            } else {
                identifier = "FAC-" + user.getId();
            }
        } else {
            roleName = "Student";
            Optional<StudentProfile> stuOpt = studentProfileRepository.findByUserId(user.getId());
            if (stuOpt.isPresent()) {
                StudentProfile stu = stuOpt.get();
                department = stu.getBranch();
                identifier = stu.getRollNumber();
                currentSemester = stu.getCurrentSemester();
                currentYearCode = stu.getCurrentYearCode();
            }
        }

        if (actingUsername != null) {
            Optional<User> actingUser = userRepository.findByUsername(actingUsername);
            boolean isSuperAdmin = actingUser.map(u -> u.getRoles().stream()
                    .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)).orElse(false);

            if (!isSuperAdmin) {
                if (isAdmin) {
                    throw new AccessDeniedException("Access Denied: Department Admin cannot view System Administrator accounts.");
                }
                departmentScopeService.validateDepartmentNameAccess(actingUsername, department);
            }
        }

        String regDate = user.getCreatedAt() != null ? user.getCreatedAt().format(DATE_FORMATTER) : "Recent";
        return AdminUserResponse.builder()
                .id(user.getId())
                .name(user.getFirstName() + (user.getLastName() != null ? " " + user.getLastName() : ""))
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(roleName)
                .roles(user.getRoles().stream().map(r -> r.getName().name()).toList())
                .department(department)
                .identifier(identifier)
                .designation(designation)
                .currentSemester(currentSemester)
                .currentYearCode(currentYearCode)
                .status(Boolean.TRUE.equals(user.getIsActive()) ? "Active" : "Inactive")
                .registeredDate(regDate)
                .username(user.getUsername())
                .build();
    }

    /**
     * Exact (trimmed, case-insensitive) match against the authorised departments' names and codes.
     * Substring matching could mix departments, e.g. "Engineering" inside "Computer Engineering".
     */
    private boolean isDepartmentMatch(String userDept, Set<String> authorizedDeptKeys) {
        return userDept != null && !userDept.isBlank()
                && authorizedDeptKeys.contains(CatalogScopeService.normalize(userDept));
    }

    /** Normalised names and codes of the named departments. */
    private Set<String> departmentKeys(List<String> departmentNames) {
        Set<String> names = departmentNames.stream()
                .map(CatalogScopeService::normalize)
                .filter(n -> !n.isEmpty())
                .collect(Collectors.toSet());
        Set<String> keys = new HashSet<>(names);
        if (names.isEmpty()) return keys;
        for (Department d : departmentRepository.findAll()) {
            if (names.contains(CatalogScopeService.normalize(d.getName())) && d.getCode() != null && !d.getCode().isBlank()) {
                keys.add(CatalogScopeService.normalize(d.getCode()));
            }
        }
        return keys;
    }

    @Override
    @Transactional
    public AdminUserResponse createFacultyEmployee(CreateFacultyRequest request) {
        return createFacultyEmployee(request, null);
    }

    @Override
    @Transactional
    public AdminUserResponse createFacultyEmployee(CreateFacultyRequest request, String actingUsername) {
        if (actingUsername != null) {
            Optional<User> actingUser = userRepository.findByUsername(actingUsername);
            boolean isSuperAdmin = actingUser.map(u -> u.getRoles().stream()
                    .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)).orElse(false);
            if (!isSuperAdmin) {
                departmentScopeService.validateDepartmentNameAccess(actingUsername, request.getDepartment());
            }
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username '" + request.getUsername() + "' is already taken!");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email '" + request.getEmail() + "' is already in use!");
        }

        if (facultyProfileRepository.findByEmployeeCode(request.getEmployeeCode()).isPresent()) {
            throw new IllegalArgumentException("Employee code '" + request.getEmployeeCode() + "' is already assigned!");
        }

        Role facultyRole = roleRepository.findByName(RoleName.ROLE_FACULTY)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_FACULTY).build()));

        String rawPassword = (request.getPassword() != null && !request.getPassword().isBlank()) 
                ? request.getPassword() 
                : "password123";

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(rawPassword))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phoneNumber(request.getPhoneNumber() != null ? request.getPhoneNumber() : "+91 9800000000")
                .isActive(true)
                .passwordChangeRequired(true) // an admin chose this password
                .roles(Set.of(facultyRole))
                .build();

        user = userRepository.save(user);

        FacultyProfile profile = FacultyProfile.builder()
                .user(user)
                .employeeCode(request.getEmployeeCode())
                .department(request.getDepartment() != null ? request.getDepartment() : "Computer Engineering")
                .designation(request.getDesignation() != null ? request.getDesignation() : "Associate Professor & Class Advisor")
                .build();

        profile = facultyProfileRepository.save(profile);

        log.info("Admin created new Faculty employee: {} ({})", user.getUsername(), profile.getEmployeeCode());
        String facFullName = (user.getFirstName() + (user.getLastName() != null ? " " + user.getLastName() : "")).trim();
        auditLogService.record(
                "USER_CREATED",
                "Faculty: " + facFullName + " (" + profile.getEmployeeCode() + ")",
                profile.getDepartment(),
                "Provisioned new Faculty account in " + profile.getDepartment() + ".",
                "Info",
                actingUsername
        );

        return AdminUserResponse.builder()
                .id(user.getId())
                .name(user.getFirstName() + (user.getLastName() != null ? " " + user.getLastName() : ""))
                .email(user.getEmail())
                .role("Faculty")
                .department(profile.getDepartment())
                .identifier(profile.getEmployeeCode())
                .status("Active")
                .registeredDate("Today")
                .username(user.getUsername())
                .build();
    }

    @Override
    @Transactional
    public AdminUserResponse createStudentUser(RegisterRequest request) {
        return createStudentUser(request, null);
    }

    @Override
    @Transactional
    public AdminUserResponse createStudentUser(RegisterRequest request, String actingUsername) {
        if (actingUsername != null) {
            Optional<User> actingUser = userRepository.findByUsername(actingUsername);
            boolean isSuperAdmin = actingUser.map(u -> u.getRoles().stream()
                    .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)).orElse(false);
            if (!isSuperAdmin) {
                departmentScopeService.validateDepartmentNameAccess(actingUsername, request.getBranch());
            }
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username is already taken!");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already in use!");
        }

        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_STUDENT).build()));

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword() != null ? request.getPassword() : "password123"))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .isActive(true)
                .passwordChangeRequired(true) // an admin chose this password
                .roles(Set.of(studentRole))
                .build();

        user = userRepository.save(user);

        StudentProfile profile = StudentProfile.builder()
                .user(user)
                .rollNumber(request.getRollNumber() != null ? request.getRollNumber() : "24CS" + (1000 + user.getId()))
                .branch(request.getBranch() != null ? request.getBranch() : "Computer Engineering")
                .currentYearCode(request.getCurrentYearCode() != null ? request.getCurrentYearCode() : "FE")
                .currentSemester(request.getCurrentSemester() != null ? request.getCurrentSemester() : 1)
                .admissionYear(admissionYearFor(request.getCurrentYearCode()))
                .graduationYearExpected(admissionYearFor(request.getCurrentYearCode()) + 4)
                .totalAdvisoryPoints(0) // points come only from the ledger
                .currentCgpa(null)
                .build();

        profile = studentProfileRepository.save(profile);
        enrollments.enrollRequired(profile.getBranch(), profile.getCurrentSemester());

        String stuFullName = (user.getFirstName() + (user.getLastName() != null ? " " + user.getLastName() : "")).trim();
        auditLogService.record(
                "USER_CREATED",
                "Student: " + stuFullName + " (" + profile.getRollNumber() + ")",
                profile.getBranch(),
                "Enrolled new student into " + profile.getBranch() + " (" + profile.getCurrentYearCode() + ").",
                "Info",
                actingUsername
        );

        return AdminUserResponse.builder()
                .id(user.getId())
                .name(user.getFirstName() + (user.getLastName() != null ? " " + user.getLastName() : ""))
                .email(user.getEmail())
                .role("Student")
                .department(profile.getBranch())
                .identifier(profile.getRollNumber())
                .status("Active")
                .registeredDate("Today")
                .username(user.getUsername())
                .build();
    }

    /** Academic-year start minus years already completed (FE=0 ... BE=3). */
    private static int admissionYearFor(String yearCode) {
        int start = com.no_student_left_behind.backend.config.AcademicCalendar.academicYearStart(java.time.LocalDate.now());
        int done = switch (yearCode == null ? "FE" : yearCode.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "SE" -> 1;
            case "TE" -> 2;
            case "BE" -> 3;
            default -> 0;
        };
        return start - done;
    }

    @Override
    @Transactional
    public void updateUserStatus(Long userId, boolean isActive, String reason) {
        updateUserStatus(userId, isActive, reason, null);
    }

    @Override
    @Transactional
    public void updateUserStatus(Long userId, boolean isActive, String reason, String actingUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        if (actingUsername != null) {
            Optional<User> actingUser = userRepository.findByUsername(actingUsername);
            boolean isSuperAdmin = actingUser.map(u -> u.getRoles().stream()
                    .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)).orElse(false);

            if (!isSuperAdmin) {
                boolean isAdmin = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);
                if (isAdmin) {
                    throw new AccessDeniedException("Access Denied: Department Admin cannot modify System Administrator accounts.");
                }
                Optional<StudentProfile> studentOpt = studentProfileRepository.findByUserId(user.getId());
                Optional<FacultyProfile> facultyOpt = facultyProfileRepository.findByUserId(user.getId());
                String currentDept = studentOpt.map(StudentProfile::getBranch)
                        .orElseGet(() -> facultyOpt.map(FacultyProfile::getDepartment).orElse(""));
                departmentScopeService.validateDepartmentNameAccess(actingUsername, currentDept);
            }
        }

        user.setIsActive(isActive);
        userRepository.save(user);

        String targetDept = studentProfileRepository.findByUserId(user.getId()).map(StudentProfile::getBranch)
                .orElseGet(() -> facultyProfileRepository.findByUserId(user.getId()).map(FacultyProfile::getDepartment).orElse(null));
        String fullName = (user.getFirstName() + (user.getLastName() != null ? " " + user.getLastName() : "")).trim();
        auditLogService.record(
                isActive ? "ACCOUNT_RESTORED" : "ACCOUNT_DEACTIVATED",
                fullName + " (" + user.getUsername() + ")",
                targetDept,
                (isActive ? "Restored user access. " : "Soft-deactivated account. ") + "Reason: " + (reason != null ? reason : "Administrative action"),
                isActive ? "Info" : "Warning",
                actingUsername
        );

        log.info("Admin updated user status: ID={}, Active={}, Reason={}, ActingUser={}", userId, isActive, reason, actingUsername);
    }

    @Override
    @Transactional
    public AdminUserResponse updateUser(Long userId, UpdateUserRequest request, String actingUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with ID: " + userId));

        Optional<StudentProfile> studentOpt = studentProfileRepository.findByUserId(user.getId());
        Optional<FacultyProfile> facultyOpt = facultyProfileRepository.findByUserId(user.getId());
        boolean isStudent = studentOpt.isPresent();
        boolean isFaculty = facultyOpt.isPresent();
        boolean isDeptAdmin = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_DEPT_ADMIN);
        boolean isAdmin = user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);

        // Security check for acting user
        if (actingUsername != null) {
            Optional<User> actingUser = userRepository.findByUsername(actingUsername);
            boolean isSuperAdmin = actingUser.map(u -> u.getRoles().stream()
                    .anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)).orElse(false);

            if (!isSuperAdmin) {
                // Acting user is a Department Admin
                if (isAdmin || isDeptAdmin) {
                    throw new AccessDeniedException("Access Denied: Department Admin cannot edit administrative accounts.");
                }

                String currentDept = isStudent ? studentOpt.get().getBranch() : (isFaculty ? facultyOpt.get().getDepartment() : "");
                departmentScopeService.validateDepartmentNameAccess(actingUsername, currentDept);

                // Department Admin cannot reassign a student or faculty to another department outside their scope
                if (request.getBranch() != null && !request.getBranch().isBlank() && !request.getBranch().equalsIgnoreCase(currentDept)) {
                    departmentScopeService.validateDepartmentNameAccess(actingUsername, request.getBranch());
                }
                if (request.getDepartment() != null && !request.getDepartment().isBlank() && !request.getDepartment().equalsIgnoreCase(currentDept)) {
                    departmentScopeService.validateDepartmentNameAccess(actingUsername, request.getDepartment());
                }
            }
        }

        // Update User base fields
        if (request.getFirstName() != null && !request.getFirstName().isBlank()) {
            user.setFirstName(request.getFirstName().trim());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName().trim());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String newEmail = request.getEmail().trim();
            if (!newEmail.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmail(newEmail)) {
                throw new IllegalArgumentException("Email '" + newEmail + "' is already in use by another user.");
            }
            user.setEmail(newEmail);
        }
        if (request.getPhoneNumber() != null) {
            user.setPhoneNumber(request.getPhoneNumber().trim());
        }
        user = userRepository.save(user);

        String roleName = "Student";
        String department = "Computer Science & Engineering";
        String identifier = "USR-" + user.getId();
        String designation = null;
        Integer currentSemester = null;
        String currentYearCode = null;

        if (isFaculty) {
            roleName = "Faculty";
            FacultyProfile faculty = facultyOpt.get();
            final Long currentFacId = faculty.getId();
            if (request.getEmployeeCode() != null && !request.getEmployeeCode().isBlank()) {
                String newCode = request.getEmployeeCode().trim();
                if (!newCode.equalsIgnoreCase(faculty.getEmployeeCode()) && 
                        facultyProfileRepository.findByEmployeeCode(newCode).filter(f -> !f.getId().equals(currentFacId)).isPresent()) {
                    throw new IllegalArgumentException("Employee code '" + newCode + "' is already assigned to another faculty member.");
                }
                faculty.setEmployeeCode(newCode);
            }
            if (request.getDepartment() != null && !request.getDepartment().isBlank()) {
                faculty.setDepartment(request.getDepartment().trim());
            }
            if (request.getDesignation() != null && !request.getDesignation().isBlank()) {
                faculty.setDesignation(request.getDesignation().trim());
            }
            faculty = facultyProfileRepository.save(faculty);
            department = faculty.getDepartment();
            identifier = faculty.getEmployeeCode();
            designation = faculty.getDesignation();
        } else if (isStudent) {
            roleName = "Student";
            StudentProfile student = studentOpt.get();
            final Long currentStuId = student.getId();
            if (request.getRollNumber() != null && !request.getRollNumber().isBlank()) {
                String newRoll = request.getRollNumber().trim();
                if (!newRoll.equalsIgnoreCase(student.getRollNumber()) && 
                        studentProfileRepository.findByRollNumber(newRoll).filter(s -> !s.getId().equals(currentStuId)).isPresent()) {
                    throw new IllegalArgumentException("Roll number '" + newRoll + "' is already assigned to another student.");
                }
                student.setRollNumber(newRoll);
            }
            if (request.getBranch() != null && !request.getBranch().isBlank()) {
                student.setBranch(request.getBranch().trim());
            }
            if (request.getCurrentSemester() != null) {
                student.setCurrentSemester(request.getCurrentSemester());
            }
            if (request.getCurrentYearCode() != null && !request.getCurrentYearCode().isBlank()) {
                student.setCurrentYearCode(request.getCurrentYearCode().trim());
            }
            student = studentProfileRepository.save(student);
            enrollments.enrollRequired(student.getBranch(), student.getCurrentSemester());
            department = student.getBranch();
            identifier = student.getRollNumber();
            currentSemester = student.getCurrentSemester();
            currentYearCode = student.getCurrentYearCode();
        } else if (isAdmin) {
            roleName = "Admin";
            department = "Office of Academic Affairs";
            identifier = "ADM-" + String.format("%04d", user.getId());
        } else if (isDeptAdmin) {
            roleName = "Dept Admin";
            identifier = "DA-" + String.format("%04d", user.getId());
            designation = "Department Administrator";
            List<DepartmentAdminAssignment> assignments = departmentAdminAssignmentRepository.findByUserIdAndStatus(user.getId(), "ACTIVE");
            if (!assignments.isEmpty() && assignments.get(0).getDepartment() != null) {
                department = assignments.get(0).getDepartment().getName();
            }
        }

        log.info("User ID={} updated successfully by acting user '{}'", user.getId(), actingUsername);
        String updatedName = (user.getFirstName() + (user.getLastName() != null ? " " + user.getLastName() : "")).trim();
        auditLogService.record(
                "USER_UPDATED",
                roleName + ": " + updatedName + " (" + identifier + ")",
                department,
                "Updated profile details for " + updatedName + " in " + department + ".",
                "Info",
                actingUsername
        );

        String regDate = user.getCreatedAt() != null ? user.getCreatedAt().format(DATE_FORMATTER) : "Recent";
        return AdminUserResponse.builder()
                .id(user.getId())
                .name(user.getFirstName() + (user.getLastName() != null ? " " + user.getLastName() : ""))
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(roleName)
                .roles(user.getRoles().stream().map(r -> r.getName().name()).toList())
                .department(department)
                .identifier(identifier)
                .designation(designation)
                .currentSemester(currentSemester)
                .currentYearCode(currentYearCode)
                .status(Boolean.TRUE.equals(user.getIsActive()) ? "Active" : "Inactive")
                .registeredDate(regDate)
                .username(user.getUsername())
                .build();
    }
}
