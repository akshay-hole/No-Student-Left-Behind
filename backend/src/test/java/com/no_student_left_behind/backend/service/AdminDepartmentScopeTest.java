package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AdminDashboardDto;
import com.no_student_left_behind.backend.dto.AdminUserResponse;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.impl.AdminServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Department admins see only their own department's people, matched exactly by department name
 * or code. Plain Mockito; no database.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminDepartmentScopeTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private FacultyProfileRepository facultyProfileRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private DepartmentAdminAssignmentRepository departmentAdminAssignmentRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private DepartmentScopeService departmentScopeService;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private AdminServiceImpl adminService;

    private final Role studentRole = Role.builder().id(1L).name(RoleName.ROLE_STUDENT).build();
    private final Role deptAdminRole = Role.builder().id(2L).name(RoleName.ROLE_DEPT_ADMIN).build();

    @BeforeEach
    void data() {
        when(departmentRepository.findAll()).thenReturn(List.of(
                Department.builder().id(1L).name("Computer Engineering").code("COMP").build(),
                Department.builder().id(2L).name("Information Technology").code("IT").build()));

        User hod = user(100L, "comp-hod", deptAdminRole);
        when(userRepository.findByUsernameWithRoles("comp-hod")).thenReturn(Optional.of(hod));
        when(departmentScopeService.getUserAuthorizedDepartmentNames("comp-hod")).thenReturn(List.of("Computer Engineering"));

        User idle = user(101L, "idle-hod", deptAdminRole);
        when(userRepository.findByUsernameWithRoles("idle-hod")).thenReturn(Optional.of(idle));
        when(departmentScopeService.getUserAuthorizedDepartmentNames("idle-hod")).thenReturn(List.of());

        List<StudentProfile> students = List.of(
                student(1L, "comp-name", "Computer Engineering"),
                student(2L, "comp-code", "COMP"),
                student(3L, "it-student", "Information Technology"),
                student(4L, "vague", "Engineering"),
                student(5L, "comp-spaced", "  computer   engineering "));
        when(studentProfileRepository.findAllWithUser()).thenReturn(students);
        when(userRepository.findAllWithRoles()).thenReturn(students.stream().map(StudentProfile::getUser).toList());
        when(facultyProfileRepository.findAllWithUser()).thenReturn(List.of());
        when(departmentAdminAssignmentRepository.findAll()).thenReturn(List.of());
    }

    @Test
    void compDeptAdminListsOnlyComputerEngineeringPeople() {
        List<String> usernames = adminService.getAllUsers("comp-hod").stream()
                .map(AdminUserResponse::getUsername).toList();

        // "Engineering" used to slip through a substring match; IT never belongs here.
        assertThat(usernames).containsExactlyInAnyOrder("comp-name", "comp-code", "comp-spaced");
    }

    @Test
    void dashboardCountsOnlyTheirDepartment() {
        when(userRepository.countByIdInAndIsActiveFalse(anyCollection())).thenReturn(0L);

        AdminDashboardDto stats = adminService.getDashboardStats("comp-hod");

        assertThat(stats.getTotalStudents()).isEqualTo(3);
    }

    @Test
    void deptAdminWithoutAnAssignmentGetsZeroNotInstitutionTotals() {
        when(userRepository.count()).thenReturn(500L);
        when(studentProfileRepository.count()).thenReturn(450L);

        AdminDashboardDto stats = adminService.getDashboardStats("idle-hod");

        assertThat(stats.getTotalStudents()).isZero();
        assertThat(stats.getTotalUsers()).isZero();
        verify(userRepository, never()).count();
        assertThat(adminService.getAllUsers("idle-hod")).isEmpty();
    }

    private User user(Long id, String username, Role role) {
        return User.builder().id(id).username(username).firstName(username).roles(Set.of(role)).build();
    }

    private StudentProfile student(Long id, String username, String branch) {
        return StudentProfile.builder().id(id).user(user(id + 10, username, studentRole))
                .rollNumber("R" + id).branch(branch).build();
    }
}
