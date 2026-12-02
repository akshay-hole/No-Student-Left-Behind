package com.no_student_left_behind.backend.security;

import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentSecurityService {

    private final StudentProfileRepository studentProfileRepository;

    /**
     * Resolves and authorizes access to a student profile.
     * Enforces that ROLE_STUDENT callers can ONLY access their own profile.
     * Staff/Admin callers (ROLE_FACULTY, ROLE_ADMIN, ROLE_DEPT_ADMIN) can access
     * any specified profile ID.
     */
    public StudentProfile resolveStudentProfile(UserDetails userDetails, Long requestedStudentProfileId) {
        if (userDetails == null) {
            throw new AccessDeniedException("Authentication required to access student resources.");
        }

        boolean isStudent = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"));
        boolean isStaffOrAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_FACULTY") ||
                               a.getAuthority().equals("ROLE_ADMIN") ||
                               a.getAuthority().equals("ROLE_DEPT_ADMIN"));

        if (isStudent && !isStaffOrAdmin) {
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
                return studentProfileRepository.findById(requestedStudentProfileId)
                        .orElseThrow(() -> new IllegalArgumentException("Student profile not found with ID: " + requestedStudentProfileId));
            }
            // Check if staff caller has their own student profile (e.g. teaching assistant)
            return studentProfileRepository.findByUserUsername(userDetails.getUsername()).orElse(null);
        }

        throw new AccessDeniedException("Access denied: User does not have student or staff privileges.");
    }
}

