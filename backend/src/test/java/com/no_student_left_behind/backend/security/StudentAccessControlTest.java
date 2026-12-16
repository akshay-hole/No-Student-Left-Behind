package com.no_student_left_behind.backend.security;

import com.no_student_left_behind.backend.entity.FacultyProfile;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * BOLA / cross-department access rules for student records.
 * Pure unit test: repositories are mocked, nothing touches a database.
 */
class StudentAccessControlTest {

    private StudentProfileRepository students;
    private FacultyProfileRepository faculty;
    private FacultySubjectAssignmentRepository assignments;
    private DepartmentScopeService deptScope;
    private StudentSecurityService service;

    private final StudentProfile alice = StudentProfile.builder().id(1L).branch("Computer Engineering").build();
    private final StudentProfile bob = StudentProfile.builder().id(2L).branch("Mechanical Engineering").build();

    @BeforeEach
    void setUp() {
        students = mock(StudentProfileRepository.class);
        faculty = mock(FacultyProfileRepository.class);
        assignments = mock(FacultySubjectAssignmentRepository.class);
        deptScope = mock(DepartmentScopeService.class);
        service = new StudentSecurityService(students, faculty, assignments, deptScope);

        when(students.findById(1L)).thenReturn(Optional.of(alice));
        when(students.findById(2L)).thenReturn(Optional.of(bob));
        when(students.findByUserUsername("alice")).thenReturn(Optional.of(alice));
        when(students.findByUserUsername("bob")).thenReturn(Optional.of(bob));
    }

    private static UserDetails user(String name, String... roles) {
        return User.withUsername(name).password("x").roles(roles).build();
    }

    private static FacultyProfile facultyIn(String dept) {
        FacultyProfile f = new FacultyProfile();
        f.setDepartment(dept);
        return f;
    }

    // ------------------------------------------------------------------ students

    @Test
    void studentGetsOwnProfileWhenNoIdGiven() {
        assertSame(alice, service.resolveStudentProfile(user("alice", "STUDENT"), null));
    }

    @Test
    void studentMayRequestOwnIdExplicitly() {
        assertSame(alice, service.resolveStudentProfile(user("alice", "STUDENT"), 1L));
    }

    @Test
    void studentCannotReadAnotherStudent() {
        assertThrows(AccessDeniedException.class,
                () -> service.resolveStudentProfile(user("alice", "STUDENT"), 2L));
    }

    @Test
    void studentAccountWithoutProfileIsDenied() {
        when(students.findByUserUsername("ghost")).thenReturn(Optional.empty());
        assertThrows(AccessDeniedException.class,
                () -> service.resolveStudentProfile(user("ghost", "STUDENT"), null));
    }

    @Test
    void unauthenticatedAndRolelessCallersAreDenied() {
        assertThrows(AccessDeniedException.class, () -> service.resolveStudentProfile(null, 1L));
        assertThrows(AccessDeniedException.class, () -> service.resolveStudentProfile(user("nobody"), 1L));
    }

    // ------------------------------------------------------------------ admins

    @Test
    void superAdminCanReadAnyStudent() {
        assertSame(bob, service.resolveStudentProfile(user("root", "ADMIN"), 2L));
        verifyNoInteractions(deptScope);
    }

    @Test
    void deptAdminLimitedToOwnDepartments() {
        when(deptScope.isUserAuthorizedForDepartmentName("cs-hod", "Computer Engineering")).thenReturn(true);
        when(deptScope.isUserAuthorizedForDepartmentName("cs-hod", "Mechanical Engineering")).thenReturn(false);
        UserDetails hod = user("cs-hod", "DEPT_ADMIN");

        assertSame(alice, service.resolveStudentProfile(hod, 1L));
        assertThrows(AccessDeniedException.class, () -> service.resolveStudentProfile(hod, 2L));
    }

    @Test
    void deptAdminCannotReadStudentWithoutBranch() {
        StudentProfile noBranch = StudentProfile.builder().id(3L).build();
        when(students.findById(3L)).thenReturn(Optional.of(noBranch));
        assertThrows(AccessDeniedException.class,
                () -> service.resolveStudentProfile(user("cs-hod", "DEPT_ADMIN"), 3L));
    }

    // ------------------------------------------------------------------ faculty

    @Test
    void facultyCanReadOwnDepartmentOnly() {
        when(faculty.findByUserUsername("prof")).thenReturn(Optional.of(facultyIn("Computer Engineering")));
        when(assignments.teachesStudent(anyString(), anyLong())).thenReturn(false);
        UserDetails prof = user("prof", "FACULTY");

        assertSame(alice, service.resolveStudentProfile(prof, 1L));
        assertThrows(AccessDeniedException.class, () -> service.resolveStudentProfile(prof, 2L));
    }

    @Test
    void facultyCanReadStudentEnrolledInASubjectTheyTeach() {
        when(faculty.findByUserUsername("maths")).thenReturn(Optional.of(facultyIn("Applied Sciences")));
        when(assignments.teachesStudent("maths", 2L)).thenReturn(true);

        assertSame(bob, service.resolveStudentProfile(user("maths", "FACULTY"), 2L));
    }

    @Test
    void unknownStudentIdIsBadRequestNotLeak() {
        when(students.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.resolveStudentProfile(user("root", "ADMIN"), 99L));
    }

    @Test
    void cohortRuleMatchesFacultyCohortList() {
        assertTrue(StudentSecurityService.facultyCohortMatches("Computer Engineering", "computer engineering"));
        assertTrue(StudentSecurityService.facultyCohortMatches(" Computer Engineering ", "Computer Engineering"));
        assertFalse(StudentSecurityService.facultyCohortMatches("Computer Engineering", "Mechanical Engineering"));
        // Exact department names only: a partial name is a different department.
        assertFalse(StudentSecurityService.facultyCohortMatches("Computer Engineering", "Computer"));
        assertFalse(StudentSecurityService.facultyCohortMatches("Engineering", "Computer Engineering"));
        // Fails closed: a missing department on either side matches nobody.
        assertFalse(StudentSecurityService.facultyCohortMatches(null, "Mechanical Engineering"));
        assertFalse(StudentSecurityService.facultyCohortMatches("Computer Engineering", null));
        assertFalse(StudentSecurityService.facultyCohortMatches("  ", "  "));
    }
}
