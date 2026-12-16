package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.entity.FacultyProfile;
import com.no_student_left_behind.backend.entity.FacultySubjectAssignment;
import com.no_student_left_behind.backend.entity.Subject;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Which subjects / departments a staff member may manage content for (question bank,
 * learning opportunities, ...):
 * ADMIN everything; DEPT_ADMIN their departments; FACULTY the subjects they are allocated to
 * teach (or, with no allocation yet, their department's subjects).
 */
@Service
@RequiredArgsConstructor
public class StaffScopeService {

    private final SubjectRepository subjectRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final DepartmentScopeService departmentScopeService;

    public record Actor(String username, boolean admin, boolean deptAdmin, FacultyProfile faculty) {
        public boolean staffAdmin() { return admin || deptAdmin; }
    }

    /** Resolves the caller; students and accounts without a faculty profile are refused. */
    public Actor actor(UserDetails userDetails, String deniedMessage) {
        if (userDetails == null) throw new AccessDeniedException("Authentication required.");
        Set<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        boolean admin = roles.contains("ROLE_ADMIN");
        boolean deptAdmin = roles.contains("ROLE_DEPT_ADMIN");
        FacultyProfile faculty = facultyProfileRepository.findByUserUsername(userDetails.getUsername()).orElse(null);
        if (!admin && !deptAdmin && (!roles.contains("ROLE_FACULTY") || faculty == null)) {
            throw new AccessDeniedException(deniedMessage);
        }
        return new Actor(userDetails.getUsername(), admin, deptAdmin, faculty);
    }

    /** Active, non-archived subjects the actor manages, sorted by code. */
    public List<Subject> manageableSubjects(Actor a) {
        List<Subject> subjects;
        if (a.admin()) {
            subjects = subjectRepository.findAll();
        } else if (a.deptAdmin()) {
            subjects = departmentScopeService.getUserAuthorizedDepartmentNames(a.username()).stream()
                    .flatMap(d -> subjectRepository.findByDepartment(d).stream()).toList();
        } else {
            List<Subject> allocated = assignmentRepository.findByFacultyProfileId(a.faculty().getId()).stream()
                    .filter(x -> !Boolean.FALSE.equals(x.getIsActive()) && x.getSubject() != null)
                    .map(FacultySubjectAssignment::getSubject)
                    .toList();
            subjects = !allocated.isEmpty() || a.faculty().getDepartment() == null
                    ? allocated
                    : subjectRepository.findByDepartment(a.faculty().getDepartment());
        }
        Map<Long, Subject> unique = new LinkedHashMap<>();
        for (Subject s : subjects) {
            if (Boolean.FALSE.equals(s.getIsActive()) || "ARCHIVED".equalsIgnoreCase(s.getStatus())) continue;
            unique.putIfAbsent(s.getId(), s);
        }
        return unique.values().stream()
                .sorted(Comparator.comparing((Subject s) -> s.getCode() == null ? "" : s.getCode()))
                .toList();
    }

    public boolean canManageSubject(Actor a, Subject subject) {
        if (subject == null) return false;
        if (a.admin()) return true;
        if (a.deptAdmin() && departmentScopeService.isUserAuthorizedForDepartmentName(a.username(), subject.getDepartment())) {
            return true;
        }
        return manageableSubjects(a).stream().anyMatch(s -> s.getId().equals(subject.getId()));
    }

    public Subject requireSubject(Actor a, Long subjectId, String deniedMessage) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + subjectId));
        if (!canManageSubject(a, subject)) throw new AccessDeniedException(deniedMessage);
        return subject;
    }

    /** Departments the actor administers (all for ADMIN); empty for faculty. */
    public List<String> manageableDepartments(Actor a) {
        if (!a.staffAdmin()) return List.of();
        return departmentScopeService.getUserAuthorizedDepartmentNames(a.username()).stream()
                .filter(Objects::nonNull).distinct().sorted().toList();
    }

    public boolean canManageDepartment(Actor a, String department) {
        if (a.admin()) return true;
        if (department == null || department.isBlank()) return false;
        return a.deptAdmin() && manageableDepartments(a).stream().anyMatch(d -> d.equalsIgnoreCase(department.trim()));
    }
}
