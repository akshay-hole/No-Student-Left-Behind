package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.entity.FacultySubjectAssignment;
import com.no_student_left_behind.backend.entity.StudentProfile;
import com.no_student_left_behind.backend.entity.Subject;
import com.no_student_left_behind.backend.entity.SubjectEnrollment;
import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.SubjectEnrollmentRepository;
import com.no_student_left_behind.backend.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Who may open a subject's official class records - marks, grade sheet, roster, remedial
 * assignments and their verification (FR-FAC-01, FR-FAC-08).
 *
 * <p>Stricter than {@link StaffScopeService#canManageSubject}, which is meant for shared content
 * such as the question bank:
 * <ul>
 *   <li>ADMIN: every subject, every division.</li>
 *   <li>DEPT_ADMIN: subjects of the departments they administer, every division.</li>
 *   <li>FACULTY: only subjects they are actively allocated to, and only the allocated divisions.
 *       There is no department fallback: no allocation means no access.</li>
 * </ul>
 * Marks require an allocation or an active department administrator assignment.
 */
@Service
@RequiredArgsConstructor
public class TeachingScopeService {

    private static final String ALL = AttendanceService.ALL_DIVISIONS;

    private final StaffScopeService staffScopeService;
    private final SubjectRepository subjectRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final SubjectEnrollmentRepository enrollmentRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final DepartmentScopeService departmentScopeService;

    /** A caller's access to one subject. {@code divisions == null} means every division. */
    public record Scope(StaffScopeService.Actor actor, Subject subject, Set<String> divisions) {
        public boolean coversDivision(String studentDivision) {
            return divisionAllowed(divisions, studentDivision);
        }
    }

    /** Access for viewing and managing the subject's class records; throws when there is none. */
    public Scope requireSubject(UserDetails caller, Long subjectId) {
        StaffScopeService.Actor actor = staffScopeService.actor(caller,
                "Only faculty and administrators can open class records.");
        Subject subject = findSubject(subjectId);
        return scopeFor(actor, subject).orElseThrow(() -> new AccessDeniedException(
                "You do not have access to " + label(subject) + ". Class records are open to the faculty allocated to "
                        + "the subject, its department admin and administrators."));
    }

    /** Department authority applies to marks only. Teaching operations keep requiring an allocation. */
    public Scope requireMarkEntry(UserDetails caller, Long subjectId) {
        var actor = staffScopeService.actor(caller, "Only teaching staff and department administrators can record marks.");
        var subject = findSubject(subjectId);
        if (actor.deptAdmin() && !actor.admin()
                && departmentScopeService.isUserAuthorizedForDepartmentName(actor.username(), subject.getDepartment())) {
            return new Scope(actor, subject, null);
        }
        if (caller.getAuthorities().stream().anyMatch(a -> "ROLE_FACULTY".equals(a.getAuthority()))) {
            var scope = allocationScope(actor, subject);
            if (scope.isPresent()) return scope.get();
        }
        throw new AccessDeniedException("Marks require an active teaching allocation or authority over this department.");
    }

    public Scope requireAllocated(UserDetails caller, Long subjectId) {
        StaffScopeService.Actor actor = staffScopeService.actor(caller,
                "A teaching allocation is required.");
        Subject subject = findSubject(subjectId);
        return allocationScope(actor, subject).orElseThrow(() -> new AccessDeniedException(
                "Only the faculty allocated to " + label(subject) + " can perform this action."));
    }

    public Optional<Scope> scopeFor(StaffScopeService.Actor actor, Subject subject) {
        if (subject == null) return Optional.empty();
        if (actor.admin()) return Optional.of(new Scope(actor, subject, null));
        if (actor.deptAdmin() && subject.getDepartment() != null
                && departmentScopeService.isUserAuthorizedForDepartmentName(actor.username(), subject.getDepartment())) {
            return Optional.of(new Scope(actor, subject, null));
        }
        return allocationScope(actor, subject);
    }

    /** The caller's own active allocations to the subject, as a scope limited to those divisions. */
    public Optional<Scope> allocationScope(StaffScopeService.Actor actor, Subject subject) {
        if (subject == null || actor.faculty() == null) return Optional.empty();
        Set<String> divisions = new LinkedHashSet<>();
        for (FacultySubjectAssignment a : assignmentRepository.findByFacultyProfileId(actor.faculty().getId())) {
            if (Boolean.FALSE.equals(a.getIsActive()) || a.getSubject() == null
                    || !a.getSubject().getId().equals(subject.getId())) {
                continue;
            }
            divisions.add(AttendanceService.normalizeDivision(a.getDivision()));
        }
        if (divisions.isEmpty()) return Optional.empty();
        return Optional.of(new Scope(actor, subject, divisions.contains(ALL) ? null : divisions));
    }

    /**
     * Students taking the subject within the scope: the subject's enrolment records or, where none
     * were recorded, the students of its department in its semester. Limited to the scope's divisions.
     */
    public List<StudentProfile> roster(Scope scope) {
        Subject s = scope.subject();
        List<StudentProfile> students = enrollmentRepository.findBySubjectId(s.getId()).stream()
                .map(SubjectEnrollment::getStudentProfile)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (students.isEmpty() && !String.valueOf(s.getCategory()).toUpperCase(java.util.Locale.ROOT).contains("ELECTIVE") && s.getDepartment() != null && s.getSemester() != null
                && s.getSemester().getSemesterNumber() != null) {
            students = studentProfileRepository.findByBranchAndCurrentSemester(
                    s.getDepartment(), s.getSemester().getSemesterNumber());
        }
        return students.stream()
                .filter(p -> s.getSemester() == null || Objects.equals(p.getCurrentSemester(), s.getSemester().getSemesterNumber()))
                .filter(p -> p.getUser() != null && !Boolean.FALSE.equals(p.getUser().getIsActive()))
                .filter(p -> scope.coversDivision(p.getDivision()))
                .sorted(Comparator.comparing((StudentProfile p) -> p.getRollNumber() == null ? "" : p.getRollNumber()))
                .toList();
    }

    public Set<Long> rosterIds(Scope scope) {
        return roster(scope).stream().map(StudentProfile::getId).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** The student must be on the scope's roster. */
    public StudentProfile requireStudent(Scope scope, Long studentProfileId) {
        if (studentProfileId == null) throw new IllegalArgumentException("studentProfileId is required.");
        return roster(scope).stream()
                .filter(p -> p.getId().equals(studentProfileId))
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException(
                        "This student is not in your class for " + label(scope.subject()) + "."));
    }

    /** Divisions the scope covers ({@code null} = all); a student without a division is only in an all-division scope. */
    static boolean divisionAllowed(Set<String> divisions, String studentDivision) {
        if (divisions == null) return true;
        if (studentDivision == null || studentDivision.isBlank()) return false;
        return divisions.contains(AttendanceService.normalizeDivision(studentDivision));
    }

    private Subject findSubject(Long subjectId) {
        if (subjectId == null) throw new IllegalArgumentException("subjectId is required.");
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + subjectId));
    }

    static String label(Subject s) {
        if (s == null) return "this subject";
        return s.getCode() != null ? s.getCode() : (s.getName() != null ? s.getName() : "this subject");
    }
}
