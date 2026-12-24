package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.entity.Department;
import com.no_student_left_behind.backend.entity.FacultySubjectAssignment;
import com.no_student_left_behind.backend.repository.DepartmentRepository;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Which departments' curriculum (subjects, syllabus units, assessment schemes) a caller may read.
 * Departments are kept apart:
 * <ul>
 *   <li>ADMIN: every department.</li>
 *   <li>DEPT_ADMIN: only the departments they hold an ACTIVE assignment for. A Computer Engineering
 *       admin never sees Information Technology subjects, and an admin with no active assignment
 *       sees none.</li>
 *   <li>FACULTY: their own department, plus the subjects they are allocated to teach.</li>
 *   <li>STUDENT: their own branch.</li>
 * </ul>
 * Department values are compared exactly (trimmed, case-insensitive) against a department's name
 * or code, never by substring.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogScopeService {

    private final DepartmentScopeService departmentScopeService;
    private final DepartmentRepository departmentRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final SubjectRepository subjectRepository;

    /**
     * What one caller can see.
     *
     * @param all           every department (ADMIN)
     * @param departments   normalised names and codes of the departments the caller can browse
     * @param departmentIds the departments a department admin administers
     * @param allocated     subjects the caller is allocated to teach
     * @param deptAdmin     the caller is a department admin; their lists stay limited to their own
     *                      departments even when they also teach a subject elsewhere
     */
    public record View(boolean all, Set<String> departments, Set<Long> departmentIds,
                       Set<Long> allocated, boolean deptAdmin) {

        /** Whether a subject of this department appears in the caller's lists. */
        public boolean lists(Long subjectId, String department) {
            if (all) return true;
            if (department != null && departments.contains(normalize(department))) return true;
            return !deptAdmin && subjectId != null && allocated.contains(subjectId);
        }

        /** Whether the caller may open this subject (its syllabus or assessment scheme). */
        public boolean canOpen(Long subjectId, String department) {
            return lists(subjectId, department) || (subjectId != null && allocated.contains(subjectId));
        }
    }

    public View viewFor(UserDetails caller) {
        if (caller == null) throw new AccessDeniedException("Authentication required.");
        Set<String> roles = caller.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        if (roles.contains("ROLE_ADMIN")) {
            return new View(true, Set.of(), Set.of(), Set.of(), false);
        }

        String username = caller.getUsername();
        boolean deptAdmin = roles.contains("ROLE_DEPT_ADMIN");
        Set<String> departments = new HashSet<>();
        Set<Long> departmentIds = new HashSet<>();
        Set<Long> allocated = new HashSet<>();
        List<Department> allDepartments = departmentRepository.findAll();

        if (deptAdmin) {
            Set<Long> ids = new HashSet<>(departmentScopeService.getUserAuthorizedDepartmentIds(username));
            departmentIds.addAll(ids);
            for (Department d : allDepartments) {
                if (ids.contains(d.getId())) addKeys(departments, d);
            }
        }
        if (roles.contains("ROLE_FACULTY")) {
            facultyProfileRepository.findByUserUsername(username).ifPresent(faculty -> {
                if (!deptAdmin) addDepartment(departments, faculty.getDepartment(), allDepartments);
                for (FacultySubjectAssignment a : assignmentRepository.findByFacultyProfileId(faculty.getId())) {
                    if (!Boolean.FALSE.equals(a.getIsActive()) && a.getSubject() != null) {
                        allocated.add(a.getSubject().getId());
                    }
                }
            });
        }
        if (roles.contains("ROLE_STUDENT") && !deptAdmin) {
            studentProfileRepository.findByUserUsername(username)
                    .ifPresent(student -> addDepartment(departments, student.getBranch(), allDepartments));
        }
        return new View(false, Set.copyOf(departments), Set.copyOf(departmentIds), Set.copyOf(allocated), deptAdmin);
    }

    /** Keeps only the items the caller's lists may show. */
    public <T> List<T> filterListed(View view, List<T> items, Function<T, Long> subjectId, Function<T, String> department) {
        if (view.all()) return items;
        return items.stream()
                .filter(item -> view.lists(subjectId.apply(item), department.apply(item)))
                .toList();
    }

    /** Throws unless the caller may open a subject of this department. */
    public void requireOpen(View view, Long subjectId, String department) {
        if (!view.canOpen(subjectId, department)) {
            throw new AccessDeniedException("This subject belongs to another department.");
        }
    }

    /**
     * Throws unless the caller may open the subject. An unknown id passes, so the caller's own
     * "not found" handling still applies.
     */
    public void requireSubject(View view, Long subjectId) {
        if (view.all() || subjectId == null) return;
        subjectRepository.findById(subjectId)
                .ifPresent(subject -> requireOpen(view, subject.getId(), subject.getDepartment()));
    }

    /**
     * The department directory as the caller sees it: a department admin sees only their own
     * departments; everyone else sees the full directory (it is needed for forms and profiles).
     */
    public <T> List<T> filterDepartments(View view, List<T> departments, Function<T, Long> departmentId) {
        if (view.all() || !view.deptAdmin()) return departments;
        return departments.stream()
                .filter(d -> view.departmentIds().contains(departmentId.apply(d)))
                .toList();
    }

    public static String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** Adds the value and, when it names a known department by name or code, that department's name and code. */
    private static void addDepartment(Set<String> keys, String value, List<Department> allDepartments) {
        if (value == null || value.isBlank()) return;
        String wanted = normalize(value);
        keys.add(wanted);
        for (Department d : allDepartments) {
            if (wanted.equals(normalize(d.getName())) || wanted.equals(normalize(d.getCode()))) {
                addKeys(keys, d);
            }
        }
    }

    private static void addKeys(Set<String> keys, Department d) {
        if (d.getName() != null && !d.getName().isBlank()) keys.add(normalize(d.getName()));
        if (d.getCode() != null && !d.getCode().isBlank()) keys.add(normalize(d.getCode()));
    }
}
