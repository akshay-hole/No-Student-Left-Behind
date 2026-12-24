package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.config.AcademicCalendar;
import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.StudentImportResult;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.DepartmentRepository;
import com.no_student_left_behind.backend.repository.RoleRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.service.StudentImportRules.Column;
import com.no_student_left_behind.backend.service.StudentImportRules.StudentRow;
import com.no_student_left_behind.backend.util.CsvParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Bulk student import from CSV (FR-ADM-03). Always validate first (dry run); a real import is
 * all-or-nothing. Every imported account gets a random temporary password that is returned once
 * and must be changed at first sign-in. Admins import into any department, department admins
 * only into theirs.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StudentImportService {
    private final com.no_student_left_behind.backend.repository.SubjectEnrollmentRepository enrollments;

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final DepartmentScopeService departmentScopeService;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final InstitutionalPolicyProperties policy;

    @Transactional
    public StudentImportResult importCsv(UserDetails userDetails, String csv, boolean dryRun) {
        if (userDetails == null) throw new AccessDeniedException("Authentication required.");
        Set<String> roles = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        boolean admin = roles.contains("ROLE_ADMIN");
        if (!admin && !roles.contains("ROLE_DEPT_ADMIN")) {
            throw new AccessDeniedException("Only administrators can import students.");
        }
        String actor = userDetails.getUsername();

        if (csv == null || csv.isBlank()) return fileError(dryRun, "The file is empty.");
        if (csv.length() > StudentImportRules.MAX_CHARS) {
            return fileError(dryRun, "The file is too large. Split it into files of at most " + StudentImportRules.MAX_ROWS + " students.");
        }
        List<CsvParser.Row> parsed = CsvParser.parse(csv);
        if (parsed.isEmpty()) return fileError(dryRun, "The file has no rows.");
        Map<Column, Integer> header = StudentImportRules.mapHeader(parsed.get(0));
        List<String> missing = StudentImportRules.missingColumns(header);
        if (!missing.isEmpty()) {
            return fileError(dryRun, "The first row must be a header. Missing column(s): " + String.join(", ", missing)
                    + ". Download the template to see the expected columns.");
        }
        List<CsvParser.Row> data = parsed.subList(1, parsed.size());
        if (data.isEmpty()) return fileError(dryRun, "The file has a header but no students.");
        if (data.size() > StudentImportRules.MAX_ROWS) {
            return fileError(dryRun, "The file has " + data.size() + " students; import at most " + StudentImportRules.MAX_ROWS + " at a time.");
        }

        // Departments: match by name or code; dept admins limited to their own.
        Map<String, String> departmentByKey = new HashMap<>();
        for (Department d : departmentRepository.findAllByIsActiveTrueOrderByNameAsc()) {
            if (d.getName() != null) departmentByKey.put(d.getName().trim().toLowerCase(Locale.ROOT), d.getName());
            if (d.getCode() != null && d.getName() != null) departmentByKey.putIfAbsent(d.getCode().trim().toLowerCase(Locale.ROOT), d.getName());
        }
        Set<String> allowed = admin ? null : departmentScopeService.getUserAuthorizedDepartmentNames(actor).stream()
                .filter(Objects::nonNull).map(n -> n.trim().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());

        int academicYearStart = AcademicCalendar.academicYearStart(LocalDate.now(ZoneId.of(policy.getInstitutionTimezone())));
        List<StudentRow> rows = new ArrayList<>();
        for (CsvParser.Row r : data) {
            rows.add(StudentImportRules.validateRow(r, header, academicYearStart,
                    cell -> departmentByKey.get(cell.trim().toLowerCase(Locale.ROOT)),
                    dept -> allowed == null || allowed.contains(dept.trim().toLowerCase(Locale.ROOT))));
        }
        flagDuplicates(rows);

        int valid = (int) rows.stream().filter(StudentRow::valid).count();
        StudentImportResult.StudentImportResultBuilder result = StudentImportResult.builder()
                .dryRun(dryRun)
                .totalRows(rows.size())
                .validRows(valid)
                .errorRows(rows.size() - valid)
                .imported(0)
                .fileErrors(List.of())
                .rows(rows.stream().map(StudentImportService::toRowDto).toList())
                .credentials(List.of());
        if (dryRun || valid != rows.size()) return result.build();

        // ---- import (all rows valid)
        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_STUDENT).build()));
        List<String> passwords = rows.stream().map(r -> StudentImportRules.temporaryPassword()).toList();
        // BCrypt is deliberately slow; hash in parallel so a few hundred rows stay quick.
        List<String> hashes = IntStream.range(0, rows.size()).parallel()
                .mapToObj(i -> passwordEncoder.encode(passwords.get(i))).toList();

        List<User> users = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            StudentRow r = rows.get(i);
            users.add(User.builder()
                    .username(r.username())
                    .email(r.email())
                    .passwordHash(hashes.get(i))
                    .firstName(r.firstName())
                    .lastName(r.lastName())
                    .isActive(true)
                    .passwordChangeRequired(true)
                    .roles(new HashSet<>(Set.of(studentRole)))
                    .build());
        }
        users = userRepository.saveAll(users);

        List<StudentProfile> profiles = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            StudentRow r = rows.get(i);
            profiles.add(StudentProfile.builder()
                    .user(users.get(i))
                    .rollNumber(r.rollNumber())
                    .branch(r.department())
                    .currentYearCode(r.yearCode())
                    .currentSemester(r.semester())
                    .division(r.division())
                    .admissionYear(r.admissionYear())
                    .graduationYearExpected(r.graduationYear())
                    .totalAdvisoryPoints(0)
                    .currentCgpa(null)
                    .build());
        }
        studentProfileRepository.saveAll(profiles);
        record Cohort(String branch, Integer semester) {}
        profiles.stream().map(p -> new Cohort(p.getBranch(), p.getCurrentSemester())).distinct()
                .forEach(c -> enrollments.enrollRequired(c.branch(), c.semester()));

        Map<String, Long> byDept = rows.stream().collect(Collectors.groupingBy(StudentRow::department, TreeMap::new, Collectors.counting()));
        auditLogService.record("STUDENTS_IMPORTED", "Bulk import: " + rows.size() + " students",
                byDept.size() == 1 ? byDept.keySet().iterator().next() : null,
                "Imported " + rows.size() + " student accounts from CSV ("
                        + byDept.entrySet().stream().map(e -> e.getKey() + ": " + e.getValue()).collect(Collectors.joining(", "))
                        + "). Temporary passwords must be changed at first sign-in.",
                "Info", actor);
        log.info("{} imported {} students", actor, rows.size());

        List<StudentImportResult.Credential> credentials = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            StudentRow r = rows.get(i);
            credentials.add(StudentImportResult.Credential.builder()
                    .rollNumber(r.rollNumber())
                    .name(fullName(r))
                    .email(r.email())
                    .username(r.username())
                    .temporaryPassword(passwords.get(i))
                    .build());
        }
        return result.imported(rows.size()).credentials(credentials).build();
    }

    /** Adds errors for values repeated inside the file or already used by an existing account. */
    private void flagDuplicates(List<StudentRow> rows) {
        Set<String> emails = rows.stream().map(StudentRow::email).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<String> usernames = rows.stream().map(StudentRow::username).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<String> rolls = rows.stream().map(StudentRow::rollNumber).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<String> takenEmails = emails.isEmpty() ? Set.of() : new HashSet<>(userRepository.findTakenEmails(emails));
        Set<String> takenUsernames = usernames.isEmpty() ? Set.of() : new HashSet<>(userRepository.findTakenUsernames(usernames));
        Set<String> takenRolls = rolls.isEmpty() ? Set.of() : new HashSet<>(studentProfileRepository.findTakenRollNumbers(rolls));

        Map<String, Integer> firstEmail = new HashMap<>();
        Map<String, Integer> firstUsername = new HashMap<>();
        Map<String, Integer> firstRoll = new HashMap<>();
        for (StudentRow r : rows) {
            List<String> e = r.errors();
            if (r.email() != null) {
                if (takenEmails.contains(r.email())) e.add("Email " + r.email() + " already belongs to an account.");
                Integer prev = firstEmail.putIfAbsent(r.email(), r.line());
                if (prev != null) e.add("Email repeats line " + prev + ".");
            }
            if (r.rollNumber() != null) {
                if (takenRolls.contains(r.rollNumber())) e.add("Roll number " + r.rollNumber() + " is already registered.");
                Integer prev = firstRoll.putIfAbsent(r.rollNumber(), r.line());
                if (prev != null) e.add("Roll number repeats line " + prev + ".");
            }
            if (r.username() != null) {
                if (takenUsernames.contains(r.username())) e.add("Username " + r.username() + " is already taken.");
                Integer prev = firstUsername.putIfAbsent(r.username(), r.line());
                if (prev != null && !Objects.equals(firstRoll.get(r.rollNumber()), prev)) e.add("Username repeats line " + prev + ".");
            }
        }
    }

    private static StudentImportResult fileError(boolean dryRun, String message) {
        return StudentImportResult.builder().dryRun(dryRun).totalRows(0).validRows(0).errorRows(0).imported(0)
                .fileErrors(List.of(message)).rows(List.of()).credentials(List.of()).build();
    }

    private static String fullName(StudentRow r) {
        String first = r.firstName() == null ? "" : r.firstName();
        String last = r.lastName() == null ? "" : r.lastName();
        return (first + " " + last).trim();
    }

    private static StudentImportResult.Row toRowDto(StudentRow r) {
        return StudentImportResult.Row.builder()
                .line(r.line())
                .name(fullName(r))
                .email(r.email())
                .rollNumber(r.rollNumber())
                .department(r.department())
                .yearCode(r.yearCode())
                .semester(r.semester())
                .division(r.division())
                .username(r.username())
                .errors(List.copyOf(r.errors()))
                .build();
    }
}
