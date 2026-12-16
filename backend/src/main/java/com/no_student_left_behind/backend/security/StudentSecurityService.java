package com.no_student_left_behind.backend.security;

import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentSecurityService {

    private final StudentProfileRepository studentProfileRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;
    private final DepartmentScopeService departmentScopeService;

    /**
     * Resolves and authorizes access to a student profile.
     * <ul>
     *   <li>ROLE_STUDENT: only their own profile.</li>
     *   <li>ROLE_ADMIN: any profile.</li>
     *   <li>ROLE_DEPT_ADMIN: students of the departments they administer.</li>
     *   <li>ROLE_FACULTY: students of their own department, or students enrolled in a subject they teach.</li>
     * </ul>
     */
    public StudentProfile resolveStudentProfile(UserDetails userDetails, Long requestedStudentProfileId) {
        if (userDetails == null) {
            throw new AccessDeniedException("Authentication required to access student resources.");
        }

        Set<String> roles = roles(userDetails);
        boolean isStaffOrAdmin = roles.contains("ROLE_FACULTY") || roles.contains("ROLE_ADMIN") || roles.contains("ROLE_DEPT_ADMIN");

        if (roles.contains("ROLE_STUDENT") && !isStaffOrAdmin) {
            StudentProfile ownProfile = studentProfileRepository.findByUserUsername(userDetails.getUsername())
                    .orElseThrow(() -> new AccessDeniedException("No student profile linked to user: " + userDetails.getUsername()));

            if (requestedStudentProfileId != null && !requestedStudentProfileId.equals(ownProfile.getId())) {
                log.warn("BOLA/IDOR attempt blocked: Student {} (profileId: {}) attempted to access profileId: {}",
                        userDetails.getUsername(), ownProfile.getId(), requestedStudentProfileId);
                throw new AccessDeniedException("Access denied: Students can only access their own records.");
            }
            return ownProfile;
        }

        if (isStaffOrAdmin) {
            if (requestedStudentProfileId != null) {
                StudentProfile student = studentProfileRepository.findById(requestedStudentProfileId)
                        .orElseThrow(() -> new IllegalArgumentException("Student profile not found with ID: " + requestedStudentProfileId));
                requireStaffScope(userDetails, student);
                return student;
            }
            // Check if staff caller has their own student profile (e.g. teaching assistant)
            return studentProfileRepository.findByUserUsername(userDetails.getUsername()).orElse(null);
        }

        throw new AccessDeniedException("Access denied: User does not have student or staff privileges.");
    }

    /** Throws {@link AccessDeniedException} unless the staff caller may see this student's records. */
    public void requireStaffScope(UserDetails userDetails, StudentProfile student) {
        if (userDetails == null || student == null) {
            throw new AccessDeniedException("Authentication required.");
        }
        Set<String> roles = roles(userDetails);
        String username = userDetails.getUsername();

        if (roles.contains("ROLE_ADMIN")) {
            return;
        }
        if (roles.contains("ROLE_DEPT_ADMIN")
                && student.getBranch() != null
                && departmentScopeService.isUserAuthorizedForDepartmentName(username, student.getBranch())) {
            return;
        }
        if (roles.contains("ROLE_FACULTY")) {
            String facultyDept = facultyProfileRepository.findByUserUsername(username)
                    .map(f -> f.getDepartment())
                    .orElse(null);
            if (facultyCohortMatches(facultyDept, student.getBranch())
                    || facultySubjectAssignmentRepository.teachesStudent(username, student.getId())) {
                return;
            }
        }
        log.warn("Cross-department access blocked: {} {} attempted to access student profile {}",
                roles, username, student.getId());
        throw new AccessDeniedException("Access denied: this student is outside your department or classes.");
    }

    /**
     * Same department rule as the faculty cohort list (FacultyServiceImpl#getCohortStudents), so a
     * student shown in a faculty member's cohort can always be opened by that faculty member.
     * Exact department name, ignoring case and surrounding spaces. Fails closed: a faculty member
     * without a department, or a student without a branch, does not match.
     */
    public static boolean facultyCohortMatches(String facultyDept, String studentBranch) {
        if (facultyDept == null || facultyDept.isBlank() || studentBranch == null || studentBranch.isBlank()) {
            return false;
        }
        return facultyDept.trim().toLowerCase(Locale.ROOT).equals(studentBranch.trim().toLowerCase(Locale.ROOT));
    }

    private static Set<String> roles(UserDetails userDetails) {
        return userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }
}
