package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.AdminUserResponse;
import com.no_student_left_behind.backend.dto.FacultyCohortStudentDto;
import com.no_student_left_behind.backend.dto.RegisterRequest;
import com.no_student_left_behind.backend.entity.FacultyProfile;
import com.no_student_left_behind.backend.entity.Role;
import com.no_student_left_behind.backend.entity.RoleName;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.entity.User;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.RoleRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.service.FacultyService;
import com.no_student_left_behind.backend.security.StudentSecurityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FacultyServiceImpl implements FacultyService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy");

    @Override
    @Transactional(readOnly = true)
    public List<FacultyCohortStudentDto> getCohortStudents(String facultyUsername) {
        // Fail closed: no faculty profile means no cohort. Previously a missing profile or department
        // returned every student in the institution.
        if (facultyUsername == null) return List.of();
        Optional<FacultyProfile> profile = facultyProfileRepository.findByUserUsername(facultyUsername);
        if (profile.isEmpty()) return List.of();

        String facultyDept = profile.get().getDepartment();
        Set<Long> taught = new HashSet<>(facultySubjectAssignmentRepository.findTaughtStudentIds(facultyUsername));

        return studentProfileRepository.findAll().stream()
                .filter(sp -> StudentSecurityService.facultyCohortMatches(facultyDept, sp.getBranch())
                        || taught.contains(sp.getId()))
                .map(this::toCohortDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacultyCohortStudentDto> getAllCohortStudents() {
        return studentProfileRepository.findAll().stream()
                .map(this::toCohortDto)
                .collect(Collectors.toList());
    }

    private FacultyCohortStudentDto toCohortDto(StudentProfile sp) {
        User u = sp.getUser();
        String name = u != null ? (u.getFirstName() + " " + u.getLastName()) : "Student";
        String email = u != null ? u.getEmail() : "";
        String username = u != null ? u.getUsername() : "";
        boolean isActive = u != null && Boolean.TRUE.equals(u.getIsActive());

        Double cgpa = sp.getCurrentCgpa();
        String riskLevel = cgpa != null ? (cgpa < 6.5 ? "High" : (cgpa < 8.0 ? "Moderate" : "Low")) : "Unassessed";

        return FacultyCohortStudentDto.builder()
                .id(sp.getId())
                .name(name)
                .rollNumber(sp.getRollNumber())
                .email(email)
                .department(sp.getBranch())
                .currentYearCode(sp.getCurrentYearCode())
                .currentSemester(sp.getCurrentSemester())
                .division(sp.getDivision())
                .currentCgpa(cgpa)
                .advisoryPoints(sp.getTotalAdvisoryPoints() != null ? sp.getTotalAdvisoryPoints() : 0)
                .riskLevel(riskLevel)
                .status(isActive ? "Active" : "Inactive")
                .username(username)
                .build();
    }

    @Override
    @Transactional
    public AdminUserResponse enrollStudent(RegisterRequest request, String facultyUsername) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username '" + request.getUsername() + "' is already taken!");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email '" + request.getEmail() + "' is already in use!");
        }

        String department = request.getBranch();
        if ((department == null || department.isBlank()) && facultyUsername != null) {
            Optional<User> facUser = userRepository.findByUsername(facultyUsername);
            if (facUser.isPresent()) {
                Optional<FacultyProfile> profile = facultyProfileRepository.findByUserId(facUser.get().getId());
                if (profile.isPresent()) {
                    department = profile.get().getDepartment();
                }
            }
        }
        if (department == null || department.isBlank()) {
            department = "Computer Engineering";
        }

        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_STUDENT).build()));

        Set<Role> roles = new HashSet<>();
        roles.add(studentRole);

        User user = User.builder()
                .username(request.getUsername().trim().toLowerCase())
                .email(request.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword() != null && !request.getPassword().isBlank() ? request.getPassword() : "password123"))
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName() != null ? request.getLastName().trim() : "")
                .isActive(true)
                .passwordChangeRequired(true) // chosen by staff, not the student
                .roles(roles)
                .build();

        user = userRepository.save(user);

        StudentProfile profile = StudentProfile.builder()
                .user(user)
                .rollNumber(request.getRollNumber() != null && !request.getRollNumber().isBlank() ? request.getRollNumber().trim().toUpperCase() : "24CS" + (2000 + user.getId()))
                .branch(department)
                .currentYearCode(request.getCurrentYearCode() != null ? request.getCurrentYearCode() : "FE")
                .currentSemester(request.getCurrentSemester() != null ? request.getCurrentSemester() : 1)
                .division(request.getDivision())
                .admissionYear(java.time.LocalDate.now().getYear())
                .graduationYearExpected(java.time.LocalDate.now().getYear() + 4)
                .totalAdvisoryPoints(0)
                .currentCgpa(null)
                .build();

        profile = studentProfileRepository.save(profile);
        log.info("Faculty '{}' successfully enrolled student: {} ({}) in department {}", facultyUsername, user.getUsername(), profile.getRollNumber(), department);

        String regDate = profile.getCreatedAt() != null ? profile.getCreatedAt().format(DATE_FORMATTER) : "Today";

        return AdminUserResponse.builder()
                .id(user.getId())
                .name(user.getFirstName() + " " + user.getLastName())
                .email(user.getEmail())
                .role("Student")
                .department(profile.getBranch())
                .identifier(profile.getRollNumber())
                .status("Active")
                .registeredDate(regDate)
                .username(user.getUsername())
                .build();
    }
}
