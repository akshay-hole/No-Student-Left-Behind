package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.AuthRequest;
import com.no_student_left_behind.backend.dto.AuthResponse;
import com.no_student_left_behind.backend.dto.RegisterRequest;
import com.no_student_left_behind.backend.entity.Role;
import com.no_student_left_behind.backend.entity.RoleName;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.entity.User;
import com.no_student_left_behind.backend.repository.RoleRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.security.JwtTokenProvider;
import com.no_student_left_behind.backend.security.UserPrincipal;
import com.no_student_left_behind.backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final com.no_student_left_behind.backend.repository.SubjectEnrollmentRepository enrollments;

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final com.no_student_left_behind.backend.repository.FacultyProfileRepository facultyProfileRepository;
    private final com.no_student_left_behind.backend.repository.DepartmentAdminAssignmentRepository departmentAdminAssignmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    @Override
    public AuthResponse authenticateUser(AuthRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getUsername(),
                        loginRequest.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = tokenProvider.generateToken(authentication);

        UserPrincipal userDetails = (UserPrincipal) authentication.getPrincipal();
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        Optional<StudentProfile> studentOpt = studentProfileRepository.findByUserId(userDetails.getId());

        var faculty = facultyProfileRepository.findByUserId(userDetails.getId());
        String department = studentOpt.map(StudentProfile::getBranch).orElse(null);
        if (roles.contains("ROLE_DEPT_ADMIN")) {
            // A department admin's scope is their ACTIVE admin assignment, which is exactly what the
            // backend uses to filter users. Prefer it over any faculty-profile department.
            String assigned = departmentAdminAssignmentRepository.findByUserIdAndStatus(userDetails.getId(), "ACTIVE")
                    .stream()
                    .filter(a -> a.getDepartment() != null)
                    .findFirst()
                    .map(a -> a.getDepartment().getName())
                    .orElse(null);
            if (assigned != null) {
                department = assigned;
            }
        }
        if (department == null) {
            department = faculty
                    .map(com.no_student_left_behind.backend.entity.FacultyProfile::getDepartment)
                    .orElse(null);
        }
        if (department == null) {
            department = departmentAdminAssignmentRepository.findByUserIdAndStatus(userDetails.getId(), "ACTIVE")
                    .stream()
                    .findFirst()
                    .map(a -> a.getDepartment().getName())
                    .orElse(null);
        }

        return AuthResponse.builder()
                .token(jwt)
                .type("Bearer")
                .userId(userDetails.getId())
                .username(userDetails.getUsername())
                .email(userDetails.getEmail())
                .fullName(userDetails.getFullName())
                .roles(roles)
                .studentProfileId(studentOpt.map(StudentProfile::getId).orElse(null))
                .rollNumber(studentOpt.map(StudentProfile::getRollNumber).orElse(null))
                .department(department)
                .facultyDepartment(faculty.map(f -> f.getDepartment()).orElse(null))
                .employeeCode(faculty.map(f -> f.getEmployeeCode()).orElse(null))
                .designation(faculty.map(f -> f.getDesignation()).orElse(null))
                .currentYearCode(studentOpt.map(StudentProfile::getCurrentYearCode).orElse(null))
                .currentSemester(studentOpt.map(StudentProfile::getCurrentSemester).orElse(null))
                .division(studentOpt.map(StudentProfile::getDivision).orElse(null))
                .admissionYear(studentOpt.map(StudentProfile::getAdmissionYear).orElse(null))
                .academicYear(com.no_student_left_behind.backend.config.AcademicCalendar.academicYearLabel(java.time.LocalDate.now()))
                .passwordChangeRequired(userRepository.findById(userDetails.getId())
                        .map(u -> Boolean.TRUE.equals(u.getPasswordChangeRequired())).orElse(false))
                .build();
    }

    @Override
    @Transactional
    public AuthResponse registerStudent(RegisterRequest registerRequest) {
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new IllegalArgumentException("Username is already taken!");
        }

        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new IllegalArgumentException("Email is already in use!");
        }

        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_STUDENT).build()));

        Set<Role> roles = new HashSet<>();
        roles.add(studentRole);

        User user = User.builder()
                .username(registerRequest.getUsername())
                .email(registerRequest.getEmail())
                .passwordHash(passwordEncoder.encode(registerRequest.getPassword()))
                .firstName(registerRequest.getFirstName())
                .lastName(registerRequest.getLastName())
                .isActive(true)
                .roles(roles)
                .build();

        user = userRepository.save(user);

        StudentProfile profile = StudentProfile.builder()
                .user(user)
                .rollNumber(registerRequest.getRollNumber() != null ? registerRequest.getRollNumber() : "23CS" + (1000 + user.getId()))
                .branch(registerRequest.getBranch() != null ? registerRequest.getBranch() : "Computer Engineering")
                .currentYearCode(registerRequest.getCurrentYearCode() != null ? registerRequest.getCurrentYearCode() : (registerRequest.getCurrentSemester() != null ? (registerRequest.getCurrentSemester() <= 2 ? "FE" : (registerRequest.getCurrentSemester() <= 4 ? "SE" : (registerRequest.getCurrentSemester() <= 6 ? "TE" : "BE"))) : "FE"))
                .currentSemester(registerRequest.getCurrentSemester() != null ? registerRequest.getCurrentSemester() : 1)
                .admissionYear(admissionYearFor(registerRequest.getCurrentYearCode(), registerRequest.getCurrentSemester()))
                .graduationYearExpected(admissionYearFor(registerRequest.getCurrentYearCode(), registerRequest.getCurrentSemester()) + 4)
                .totalAdvisoryPoints(0)
                .currentCgpa(null)
                .build();

        profile = studentProfileRepository.save(profile);
        enrollments.enrollRequired(profile.getBranch(), profile.getCurrentSemester());

        String jwt = tokenProvider.generateTokenFromUsername(user.getUsername());

        return AuthResponse.builder()
                .token(jwt)
                .type("Bearer")
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFirstName() + " " + user.getLastName())
                .roles(List.of(RoleName.ROLE_STUDENT.name()))
                .studentProfileId(profile.getId())
                .rollNumber(profile.getRollNumber())
                .department(profile.getBranch())
                .currentYearCode(profile.getCurrentYearCode())
                .currentSemester(profile.getCurrentSemester())
                .division(profile.getDivision())
                .admissionYear(profile.getAdmissionYear())
                .academicYear(com.no_student_left_behind.backend.config.AcademicCalendar.academicYearLabel(java.time.LocalDate.now()))
                .build();
    }

    @Override
    @Transactional
    public AuthResponse registerAdmin(com.no_student_left_behind.backend.dto.RegisterAdminRequest request, boolean callerIsAdmin) {
        if (!callerIsAdmin && userRepository.countByRolesName(RoleName.ROLE_ADMIN) > 0) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "An administrator already exists. New administrators must be created by an existing administrator.");
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username is already taken!");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already in use!");
        }

        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_ADMIN).build()));

        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .isActive(true)
                .roles(roles)
                .build();

        user = userRepository.save(user);

        String jwt = tokenProvider.generateTokenFromUsername(user.getUsername());

        return AuthResponse.builder()
                .token(jwt)
                .type("Bearer")
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFirstName() + " " + user.getLastName())
                .roles(List.of(RoleName.ROLE_ADMIN.name()))
                .department(request.getDepartment() != null ? request.getDepartment() : "Office of Academic Affairs")
                .rollNumber("ADM-" + String.format("%04d", user.getId()))
                .build();
    }

    /** Admission year implied by the current year of study (FE = admitted this academic year). */
    static int admissionYearFor(String yearCode, Integer semester) {
        int idx;
        if (yearCode != null) {
            idx = switch (yearCode.trim().toUpperCase()) { case "SE" -> 1; case "TE" -> 2; case "BE" -> 3; default -> 0; };
        } else if (semester != null) {
            idx = Math.max(0, Math.min(3, (semester - 1) / 2));
        } else {
            idx = 0;
        }
        return com.no_student_left_behind.backend.config.AcademicCalendar.academicYearStart(java.time.LocalDate.now()) - idx;
    }
}
