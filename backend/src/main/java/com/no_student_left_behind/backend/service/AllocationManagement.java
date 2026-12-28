package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AssignSubjectRequest;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Pattern;

import static com.no_student_left_behind.backend.service.AttendanceService.ALL_DIVISIONS;
import static com.no_student_left_behind.backend.service.AttendanceService.normalizeDivision;

@Service
@RequiredArgsConstructor
@Transactional
public class AllocationManagement {
    private final StaffScopeService staff;
    private final FacultyProfileRepository faculty;
    private final FacultySubjectAssignmentRepository assignments;
    private final SubjectRepository subjects;
    private final AssessmentSchemeRepository schemes;
    private final AuditLogService audit;

    public record Course(Long id, String department, String stage, Integer semester, String code,
                         String name, boolean available, Set<String> divisions) {}
    public record Teacher(String username, String name, String department, String employeeCode) {}
    public record Row(Long id, Long subjectId, String facultyUsername, String facultyName,
                      String academicYear, String division) {}
    public record Board(List<Course> courses, List<Teacher> teachers, Set<String> years, List<Row> rows) {}

    private StaffScopeService.Actor administrator(UserDetails caller) {
        var actor = staff.actor(caller, "Administrator access required.");
        if (!actor.staffAdmin()) throw new AccessDeniedException("Administrator access required.");
        return actor;
    }

    private static boolean available(Subject subject) {
        return Boolean.TRUE.equals(subject.getIsActive()) && "PUBLISHED".equals(subject.getStatus());
    }

    private static String name(FacultyProfile profile) {
        var u = profile.getUser();
        return (u.getFirstName() + " " + Objects.toString(u.getLastName(), "")).trim();
    }

    private static final Pattern SESSION = Pattern.compile("(?i)(?:AY\\s*)?(\\d{4})\\s*[-/]\\s*(\\d{2}|\\d{4})");

    private static String year(String value) {
        var match = SESSION.matcher(value.trim());
        if (!match.matches()) return value.trim();
        int start = Integer.parseInt(match.group(1));
        var end = match.group(2);
        if (end.length() == 2 && String.valueOf(start + 1).endsWith(end)) end = String.valueOf(start + 1);
        return "AY " + start + "-" + end;
    }

    private static boolean validYear(String session) {
        return session.matches("AY [0-9]{4}-[0-9]{4}") &&
                Integer.parseInt(session.substring(3, 7)) + 1 == Integer.parseInt(session.substring(8));
    }

    @Transactional(readOnly = true)
    public Board board(UserDetails caller) {
        var actor = administrator(caller);
        var departments = actor.admin() ? List.<String>of() : staff.manageableDepartments(actor);
        var courses = subjects.findAllWithSemesterAndYear().stream()
                .filter(s -> actor.admin() || departments.contains(s.getDepartment()))
                .sorted(Comparator.comparing(Subject::getCode))
                .map(s -> new Course(s.getId(), s.getDepartment(), s.getSemester().getAcademicYear().getCode(),
                        s.getSemester().getSemesterNumber(), s.getCode(), s.getName(), available(s), new TreeSet<>()))
                .toList();
        var teachers = faculty.findAllWithUser().stream()
                .filter(f -> Boolean.TRUE.equals(f.getUser().getIsActive()))
                .filter(f -> actor.admin() || departments.contains(f.getDepartment()))
                .map(f -> new Teacher(f.getUser().getUsername(), name(f), f.getDepartment(), f.getEmployeeCode()))
                .sorted(Comparator.comparing(Teacher::name, String.CASE_INSENSITIVE_ORDER)).toList();
        var years = new TreeSet<String>(Comparator.reverseOrder());
        var rows = new ArrayList<Row>();
        if (!courses.isEmpty()) {
            var ids = courses.stream().map(Course::id).toList();
            Map<Long, Set<String>> divisions = new HashMap<>();
            courses.forEach(c -> divisions.put(c.id(), c.divisions()));
            for (var pair : subjects.allocationDivisions(ids))
                divisions.get((Long) pair[0]).add(normalizeDivision((String) pair[1]));
            for (var label : schemes.allocationYears(ids))
                if (validYear(year(label))) years.add(year(label));
            for (var a : assignments.forAllocationBoard(ids)) {
                var f = a.getFacultyProfile();
                var division = normalizeDivision(a.getDivision());
                var session = year(a.getAcademicYear());
                divisions.get(a.getSubject().getId()).add(division);
                if (validYear(session)) years.add(session);
                if (Boolean.TRUE.equals(a.getIsActive())) {
                    rows.add(new Row(a.getId(), a.getSubject().getId(), f.getUser().getUsername(), name(f), session, division));
                }
            }
            rows.sort(Comparator.comparing(Row::id).reversed());
        }
        return new Board(courses, teachers, years, rows);
    }

    private void checkDepartment(StaffScopeService.Actor actor, String department) {
        if (!staff.canManageDepartment(actor, department))
            throw new AccessDeniedException("This department is outside your administrative scope.");
    }

    private FacultySubjectAssignment current(Long id, StaffScopeService.Actor actor) {
        var a = assignments.lockAllocation(id).orElseThrow(() -> new IllegalArgumentException("Allocation not found."));
        checkDepartment(actor, a.getSubject().getDepartment());
        if (!Boolean.TRUE.equals(a.getIsActive())) throw new IllegalStateException("This allocation has already changed. Refresh the list.");
        return a;
    }

    public FacultySubjectAssignment save(Long id, AssignSubjectRequest request, UserDetails caller) {
        var actor = administrator(caller);
        var old = id == null ? null : current(id, actor);
        // Serialize competing creates, including equivalent division spellings and ALL.
        var subject = subjects.lockForAllocation(request.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Subject not found."));
        checkDepartment(actor, subject.getDepartment());
        if (!available(subject)) throw new IllegalArgumentException("Select an active, published subject.");
        var teacher = faculty.findByUserUsername(request.getFacultyUsername())
                .orElseThrow(() -> new IllegalArgumentException("Faculty member not found."));
        checkDepartment(actor, teacher.getDepartment());
        if (!Boolean.TRUE.equals(teacher.getUser().getIsActive()))
            throw new IllegalArgumentException("Select an active faculty member.");

        String division = normalizeDivision(request.getDivision());
        if (!division.matches("[A-Z0-9][A-Z0-9 ._-]{0,19}") ||
                (ALL_DIVISIONS.equals(division) && !"ALL".equalsIgnoreCase(request.getDivision().trim())))
            throw new IllegalArgumentException("Enter a division or choose all divisions.");
        String session = year(request.getAcademicYear());
        if (!validYear(session)) {
            if (old == null || !session.equals(year(old.getAcademicYear())))
                throw new IllegalArgumentException("Use consecutive academic years, for example 2026-2027.");
        }

        FacultySubjectAssignment target = null;
        for (var a : assignments.findBySubjectId(subject.getId())) {
            if (!teacher.getId().equals(a.getFacultyProfile().getId()) || !session.equalsIgnoreCase(year(a.getAcademicYear()))) continue;
            String existing = normalizeDivision(a.getDivision());
            if (a.getId().equals(id)) {
                if (existing.equals(division)) return a;
                continue;
            }
            if (Boolean.TRUE.equals(a.getIsActive())) {
                if (division.equals(existing) || ALL_DIVISIONS.equals(existing) || ALL_DIVISIONS.equals(division))
                    throw new IllegalStateException("This faculty member already has an overlapping allocation for that subject and year.");
            } else if (division.equals(existing)) {
                target = a;
            }
        }

        if (old != null) old.setIsActive(false);
        if (target == null) {
            target = FacultySubjectAssignment.builder().facultyProfile(teacher).subject(subject)
                    .division(division).academicYear(session).build();
        }
        target.setIsActive(true);
        target = assignments.save(target);
        String action = old == null ? "SUBJECT_ALLOCATED" :
                old.getFacultyProfile().getId().equals(teacher.getId()) ? "ALLOCATION_EDITED" : "SUBJECT_REASSIGNED";
        audit.record(action, subject.getCode(), subject.getDepartment(),
                (old == null ? "" : describe(old) + " -> ") + describe(target), "Info", actor.username());
        return target;
    }

    public void remove(Long id, UserDetails caller) {
        var actor = administrator(caller);
        var a = current(id, actor);
        a.setIsActive(false);
        audit.record("ALLOCATION_REMOVED", a.getSubject().getCode(), a.getSubject().getDepartment(),
                describe(a), "Info", actor.username());
    }

    private static String describe(FacultySubjectAssignment a) {
        return a.getSubject().getCode() + " / " + a.getAcademicYear() + " / " + a.getDivision()
                + " / " + a.getFacultyProfile().getUser().getUsername();
    }
}
