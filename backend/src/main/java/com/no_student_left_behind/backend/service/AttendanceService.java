package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.AttendanceSaveRequest;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Lecture-level attendance. Faculty take attendance per lecture for the classes they teach;
 * subject and semester attendance percentages are always DERIVED from these records
 * (attended / held) and are never typed in by hand.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceService {

    public static final String ALL_DIVISIONS = "ALL";
    private static final Set<String> SESSION_TYPES = Set.of("LECTURE", "PRACTICAL", "TUTORIAL");
    private static final Set<String> MODES = Set.of(AttendanceSession.MODE_MARK_ABSENT, AttendanceSession.MODE_MARK_PRESENT);

    private final AttendanceSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final SubjectRepository subjectRepository;
    private final SubjectEnrollmentRepository enrollmentRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final DepartmentScopeService departmentScopeService;
    private final StudentAcademicService studentAcademicService;
    private final AuditLogService auditLogService;
    private final InstitutionalPolicyProperties policy;

    // ------------------------------------------------------------------ pure helpers (unit tested)

    /** "Div A", "div. a", " A " -> "A"; blank -> "ALL". */
    public static String normalizeDivision(String division) {
        if (division == null || division.isBlank()) return ALL_DIVISIONS;
        String d = division.trim().toUpperCase(Locale.ROOT).replaceFirst("^DIV(ISION)?\\.?\\s*", "").trim();
        return d.isEmpty() ? ALL_DIVISIONS : d;
    }

    /**
     * Turns the faculty member's ticks into a full register.
     * MARK_ABSENT: ticked = absent, everyone else present. MARK_PRESENT: ticked = present, everyone else absent.
     */
    public static Map<Long, String> resolveStatuses(Collection<Long> rosterIds, String markingMode, Set<Long> markedIds) {
        boolean markAbsent = AttendanceSession.MODE_MARK_ABSENT.equals(markingMode);
        Map<Long, String> out = new LinkedHashMap<>();
        for (Long id : rosterIds) {
            boolean ticked = markedIds.contains(id);
            boolean present = markAbsent ? !ticked : ticked;
            out.put(id, present ? AttendanceRecord.PRESENT : AttendanceRecord.ABSENT);
        }
        return out;
    }

    /** Consecutive classes a student must attend to reach the threshold; -1 if unreachable. */
    public static int classesNeeded(long attended, long held, double thresholdPercentage) {
        double t = thresholdPercentage / 100.0;
        if (held == 0 || attended >= t * held - 1e-9) return 0;
        if (t >= 1.0) return -1;
        return (int) Math.ceil((t * held - attended) / (1.0 - t) - 1e-9);
    }

    /** Classes a student can still miss while staying at or above the threshold. */
    public static int classesCanMiss(long attended, long held, double thresholdPercentage) {
        double t = thresholdPercentage / 100.0;
        if (t <= 0) return Integer.MAX_VALUE;
        if (attended < t * held - 1e-9) return 0;
        return Math.max(0, (int) Math.floor(attended / t - held + 1e-9));
    }

    static Double percentage(long attended, long held) {
        return held == 0 ? null : Math.round(1000.0 * attended / held) / 10.0;
    }

    // ------------------------------------------------------------------ actor & access

    public record Actor(String username, boolean admin, boolean deptAdmin, FacultyProfile faculty) {
        boolean staffAdmin() { return admin || deptAdmin; }
    }

    public Actor actor(UserDetails userDetails) {
        if (userDetails == null) throw new AccessDeniedException("Authentication required.");
        Set<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        boolean admin = roles.contains("ROLE_ADMIN");
        boolean deptAdmin = roles.contains("ROLE_DEPT_ADMIN");
        FacultyProfile faculty = facultyProfileRepository.findByUserUsername(userDetails.getUsername()).orElse(null);
        if (!admin && !deptAdmin) {
            if (!roles.contains("ROLE_FACULTY") || faculty == null) {
                throw new AccessDeniedException("Only faculty and administrators can take attendance.");
            }
        }
        return new Actor(userDetails.getUsername(), admin, deptAdmin, faculty);
    }

    private record ClassKey(Subject subject, String division) {}

    private List<ClassKey> classesFor(Actor a) {
        List<ClassKey> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (!a.staffAdmin()) {
            List<FacultySubjectAssignment> assignments = assignmentRepository.findByFacultyProfileId(a.faculty().getId()).stream()
                    .filter(x -> !Boolean.FALSE.equals(x.getIsActive()) && x.getSubject() != null)
                    .toList();
            if (!assignments.isEmpty()) {
                for (FacultySubjectAssignment x : assignments) {
                    addClass(out, seen, x.getSubject(), normalizeDivision(x.getDivision()));
                }
            } else if (a.faculty().getDepartment() != null) {
                // Same fallback as "My Subjects": no explicit allocation yet -> department subjects.
                subjectRepository.findByDepartment(a.faculty().getDepartment())
                        .forEach(s -> addClass(out, seen, s, ALL_DIVISIONS));
            }
            return out;
        }

        List<Subject> subjects = a.admin()
                ? subjectRepository.findAll()
                : departmentScopeService.getUserAuthorizedDepartmentNames(a.username()).stream()
                    .flatMap(d -> subjectRepository.findByDepartment(d).stream()).toList();
        Map<Long, List<String>> divisionsBySubject = assignmentRepository.findAll().stream()
                .filter(x -> !Boolean.FALSE.equals(x.getIsActive()) && x.getSubject() != null)
                .collect(Collectors.groupingBy(x -> x.getSubject().getId(),
                        Collectors.mapping(x -> normalizeDivision(x.getDivision()), Collectors.toList())));
        for (Subject s : subjects) {
            List<String> divisions = divisionsBySubject.getOrDefault(s.getId(), List.of(ALL_DIVISIONS));
            divisions.stream().distinct().sorted().forEach(d -> addClass(out, seen, s, d));
        }
        return out;
    }

    private static void addClass(List<ClassKey> out, Set<String> seen, Subject s, String division) {
        if (Boolean.FALSE.equals(s.getIsActive()) || "ARCHIVED".equalsIgnoreCase(s.getStatus())) return;
        if (seen.add(s.getId() + "|" + division)) out.add(new ClassKey(s, division));
    }

    private void requireClassAccess(Actor a, Subject subject, String division) {
        if (a.admin()) return;
        if (a.deptAdmin()) {
            if (!departmentScopeService.isUserAuthorizedForDepartmentName(a.username(), subject.getDepartment())) {
                throw new AccessDeniedException("This subject is outside your department.");
            }
            return;
        }
        boolean allowed = classesFor(a).stream().anyMatch(c -> c.subject().getId().equals(subject.getId())
                && (c.division().equals(division) || ALL_DIVISIONS.equals(c.division())));
        if (!allowed) {
            throw new AccessDeniedException("You are not allocated to teach this class.");
        }
    }

    private boolean isEditable(Actor a, AttendanceSession s) {
        if (a.staffAdmin()) return true;
        LocalDateTime created = s.getCreatedAt() != null ? s.getCreatedAt() : LocalDateTime.now();
        return LocalDateTime.now().isBefore(created.plusHours(policy.getAttendanceEditWindowHours()));
    }

    private Subject loadSubject(Long subjectId) {
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + subjectId));
    }

    private LocalDate today() {
        return LocalDate.now(ZoneId.of(policy.getInstitutionTimezone()));
    }

    /** Active students on the register for a subject + division, ordered by roll number. */
    private List<StudentProfile> roster(Subject subject, String division) {
        List<StudentProfile> students = enrollmentRepository.findBySubjectId(subject.getId()).stream()
                .map(SubjectEnrollment::getStudentProfile)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
        if (students.isEmpty() && subject.getDepartment() != null && subject.getSemester() != null) {
            students = new ArrayList<>(studentProfileRepository.findByBranchAndCurrentSemester(
                    subject.getDepartment(), subject.getSemester().getSemesterNumber()));
        }
        return students.stream()
                .filter(s -> s.getUser() != null && !Boolean.FALSE.equals(s.getUser().getIsActive()))
                .filter(s -> ALL_DIVISIONS.equals(division) || division.equals(normalizeDivision(s.getDivision())))
                .sorted(Comparator.comparing((StudentProfile s) -> s.getRollNumber() == null ? "~" : s.getRollNumber(),
                        Comparator.comparingInt(String::length).thenComparing(Comparator.naturalOrder())))
                .toList();
    }

    /** studentId -> [held, attended] for one subject. */
    private Map<Long, long[]> stats(Long subjectId, Collection<Long> studentIds) {
        if (studentIds.isEmpty()) return Map.of();
        Map<Long, long[]> out = new HashMap<>();
        for (Object[] row : recordRepository.countBySubjectForStudents(subjectId, studentIds)) {
            long held = ((Number) row[1]).longValue();
            long attended = row[2] == null ? 0 : ((Number) row[2]).longValue();
            out.put((Long) row[0], new long[]{held, attended});
        }
        return out;
    }

    private static String studentName(StudentProfile s) {
        if (s.getUser() == null) return s.getRollNumber();
        String last = s.getUser().getLastName();
        return s.getUser().getFirstName() + (last != null && !last.isBlank() ? " " + last : "");
    }

    private static Map<String, Object> subjectInfo(Subject s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("code", s.getCode());
        m.put("name", s.getName());
        m.put("department", s.getDepartment());
        m.put("semesterNumber", s.getSemester() != null ? s.getSemester().getSemesterNumber() : null);
        return m;
    }

    private Map<String, Object> sessionSummary(Actor a, AttendanceSession s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("sessionDate", s.getSessionDate());
        m.put("lectureSlot", s.getLectureSlot());
        m.put("division", s.getDivision());
        m.put("sessionType", s.getSessionType());
        m.put("topicCovered", s.getTopicCovered());
        m.put("markingMode", s.getMarkingMode());
        m.put("totalStudents", s.getTotalStudents());
        m.put("presentCount", s.getPresentCount());
        m.put("absentCount", s.getTotalStudents() - s.getPresentCount());
        m.put("recordedBy", s.getRecordedBy());
        m.put("lastEditedBy", s.getLastEditedBy());
        m.put("createdAt", s.getCreatedAt() != null ? s.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant() : null);
        m.put("updatedAt", s.getUpdatedAt() != null ? s.getUpdatedAt().atZone(ZoneId.systemDefault()).toInstant() : null);
        m.put("editable", isEditable(a, s));
        m.put("editableUntil", a.staffAdmin() || s.getCreatedAt() == null ? null
                : s.getCreatedAt().plusHours(policy.getAttendanceEditWindowHours()).atZone(ZoneId.systemDefault()).toInstant());
        return m;
    }

    // ------------------------------------------------------------------ faculty / admin API

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getClasses(Actor a) {
        return classesFor(a).stream().map(c -> {
            Map<String, Object> m = subjectInfo(c.subject());
            m.put("subjectId", c.subject().getId());
            m.put("division", c.division());
            m.put("label", c.subject().getCode() + " · " + c.subject().getName()
                    + (ALL_DIVISIONS.equals(c.division()) ? " (All divisions)" : " (Div " + c.division() + ")"));
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getRegister(Actor a, Long subjectId, String divisionParam, LocalDate date, Integer slot) {
        Subject subject = loadSubject(subjectId);
        String division = normalizeDivision(divisionParam);
        requireClassAccess(a, subject, division);

        List<StudentProfile> students = roster(subject, division);
        Optional<AttendanceSession> existing = (date != null && slot != null)
                ? sessionRepository.findBySubjectIdAndDivisionAndSessionDateAndLectureSlot(subjectId, division, date, slot)
                : Optional.empty();
        Map<Long, String> statuses = existing
                .map(s -> recordRepository.findBySessionIdWithStudent(s.getId()).stream()
                        .collect(Collectors.toMap(r -> r.getStudentProfile().getId(), AttendanceRecord::getStatus, (x, y) -> x)))
                .orElse(Map.of());
        Map<Long, long[]> stats = stats(subjectId, students.stream().map(StudentProfile::getId).toList());

        List<Map<String, Object>> rows = students.stream().map(s -> {
            long[] st = stats.getOrDefault(s.getId(), new long[]{0, 0});
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("studentProfileId", s.getId());
            m.put("name", studentName(s));
            m.put("rollNumber", s.getRollNumber());
            m.put("division", s.getDivision());
            m.put("status", statuses.get(s.getId()));
            m.put("held", st[0]);
            m.put("attended", st[1]);
            m.put("percentage", percentage(st[1], st[0]));
            return m;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("subject", subjectInfo(subject));
        res.put("division", division);
        res.put("sessionDate", date);
        res.put("lectureSlot", slot);
        res.put("thresholdPercentage", policy.getAttendanceDeficitThresholdPercentage());
        res.put("maxLectureSlots", policy.getMaxLectureSlotsPerDay());
        res.put("backdateDays", a.staffAdmin() ? null : policy.getAttendanceBackdateDays());
        res.put("editWindowHours", policy.getAttendanceEditWindowHours());
        res.put("today", today());
        res.put("students", rows);
        res.put("session", existing.map(s -> sessionSummary(a, s)).orElse(null));
        return res;
    }

    @Transactional
    public Map<String, Object> saveSession(Actor a, AttendanceSaveRequest req) {
        Subject subject = loadSubject(req.getSubjectId());
        String division = normalizeDivision(req.getDivision());
        requireClassAccess(a, subject, division);

        LocalDate today = today();
        if (req.getSessionDate().isAfter(today)) {
            throw new IllegalArgumentException("Attendance cannot be recorded for a future date.");
        }
        if (!a.staffAdmin() && req.getSessionDate().isBefore(today.minusDays(policy.getAttendanceBackdateDays()))) {
            throw new IllegalArgumentException("Attendance older than " + policy.getAttendanceBackdateDays()
                    + " days can only be recorded by your department admin.");
        }
        int slot = req.getLectureSlot();
        if (slot < 1 || slot > policy.getMaxLectureSlotsPerDay()) {
            throw new IllegalArgumentException("Lecture number must be between 1 and " + policy.getMaxLectureSlotsPerDay() + ".");
        }
        String type = req.getSessionType() == null || req.getSessionType().isBlank()
                ? "LECTURE" : req.getSessionType().trim().toUpperCase(Locale.ROOT);
        if (!SESSION_TYPES.contains(type)) {
            throw new IllegalArgumentException("Session type must be LECTURE, PRACTICAL or TUTORIAL.");
        }
        String mode = req.getMarkingMode().trim().toUpperCase(Locale.ROOT);
        if (!MODES.contains(mode)) {
            throw new IllegalArgumentException("Marking mode must be MARK_ABSENT or MARK_PRESENT.");
        }
        String topic = req.getTopicCovered() == null || req.getTopicCovered().isBlank() ? null : req.getTopicCovered().trim();

        List<StudentProfile> students = roster(subject, division);
        if (students.isEmpty()) {
            throw new IllegalArgumentException("No active students are on the register for this class.");
        }
        List<Long> rosterIds = students.stream().map(StudentProfile::getId).toList();
        Set<Long> marked = new HashSet<>(req.getMarkedStudentIds() == null ? List.of() : req.getMarkedStudentIds());
        if (!new HashSet<>(rosterIds).containsAll(marked)) {
            throw new IllegalArgumentException("Some selected students are not on this class register. Reload the register and try again.");
        }
        Map<Long, String> statuses = resolveStatuses(rosterIds, mode, marked);
        int presentCount = (int) statuses.values().stream().filter(AttendanceRecord.PRESENT::equals).count();

        Optional<AttendanceSession> existing = sessionRepository
                .findBySubjectIdAndDivisionAndSessionDateAndLectureSlot(subject.getId(), division, req.getSessionDate(), slot);
        boolean isUpdate = existing.isPresent();
        AttendanceSession session;
        if (isUpdate) {
            session = existing.get();
            if (!isEditable(a, session)) {
                throw new IllegalStateException("This attendance was recorded more than " + policy.getAttendanceEditWindowHours()
                        + " hours ago and is locked. Ask your department admin to correct it.");
            }
            session.setLastEditedBy(a.username());
        } else {
            session = AttendanceSession.builder()
                    .subject(subject)
                    .facultyProfile(a.faculty())
                    .division(division)
                    .sessionDate(req.getSessionDate())
                    .lectureSlot(slot)
                    .recordedBy(a.username())
                    .build();
        }
        session.setSessionType(type);
        session.setTopicCovered(topic);
        session.setMarkingMode(mode);
        session.setTotalStudents(students.size());
        session.setPresentCount(presentCount);
        session = sessionRepository.save(session);

        Map<Long, AttendanceRecord> previous = isUpdate
                ? recordRepository.findBySessionIdWithStudent(session.getId()).stream()
                    .collect(Collectors.toMap(r -> r.getStudentProfile().getId(), r -> r, (x, y) -> x))
                : Map.of();
        List<AttendanceRecord> toSave = new ArrayList<>();
        int changed = 0;
        for (StudentProfile s : students) {
            String status = statuses.get(s.getId());
            AttendanceRecord r = previous.get(s.getId());
            if (r == null) {
                toSave.add(AttendanceRecord.builder().session(session).studentProfile(s).status(status).build());
            } else if (!status.equals(r.getStatus())) {
                r.setStatus(status);
                toSave.add(r);
                changed++;
            }
        }
        recordRepository.saveAll(toSave);
        recomputeSubjectAttendance(subject.getId(), rosterIds);

        String target = String.format("Attendance %s %s %s L%d", subject.getCode(),
                ALL_DIVISIONS.equals(division) ? "All" : "Div " + division, req.getSessionDate(), slot);
        String details = String.format("%s: %d present / %d absent of %d (mode %s)%s",
                isUpdate ? "Updated" : "Recorded", presentCount, students.size() - presentCount, students.size(), mode,
                isUpdate ? ", " + changed + " status change(s)" : "");
        auditLogService.record(isUpdate ? "ATTENDANCE_UPDATED" : "ATTENDANCE_RECORDED", target, subject.getDepartment(),
                details, isUpdate && a.staffAdmin() ? "Warning" : "Info", a.username());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("updated", isUpdate);
        res.put("session", sessionSummary(a, session));
        res.put("absentees", students.stream()
                .filter(s -> AttendanceRecord.ABSENT.equals(statuses.get(s.getId())))
                .map(s -> Map.of("studentProfileId", s.getId(), "name", studentName(s),
                        "rollNumber", s.getRollNumber() == null ? "" : s.getRollNumber()))
                .toList());
        return res;
    }

    @Transactional
    public void deleteSession(Actor a, Long sessionId) {
        AttendanceSession s = sessionRepository.findByIdWithSubject(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Attendance session not found: " + sessionId));
        requireClassAccess(a, s.getSubject(), s.getDivision());
        if (!isEditable(a, s)) {
            throw new IllegalStateException("This attendance is locked. Ask your department admin to remove it.");
        }
        List<Long> studentIds = recordRepository.findBySessionIdWithStudent(sessionId).stream()
                .map(r -> r.getStudentProfile().getId()).toList();
        recordRepository.deleteBySessionId(sessionId);
        sessionRepository.delete(s);
        sessionRepository.flush();
        recomputeSubjectAttendance(s.getSubject().getId(), studentIds);
        auditLogService.record("ATTENDANCE_DELETED",
                String.format("Attendance %s %s %s L%d", s.getSubject().getCode(), s.getDivision(), s.getSessionDate(), s.getLectureSlot()),
                s.getSubject().getDepartment(), "Deleted session with " + studentIds.size() + " records", "Warning", a.username());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getSessions(Actor a, Long subjectId, String divisionParam) {
        Subject subject = loadSubject(subjectId);
        String division = normalizeDivision(divisionParam);
        requireClassAccess(a, subject, division);
        return sessionRepository.findTop60BySubjectIdAndDivisionOrderBySessionDateDescLectureSlotDesc(subjectId, division)
                .stream().map(s -> sessionSummary(a, s)).toList();
    }

    /** Per-student attendance for a class, lowest first, with defaulters flagged. */
    @Transactional(readOnly = true)
    public Map<String, Object> getClassSummary(Actor a, Long subjectId, String divisionParam) {
        Subject subject = loadSubject(subjectId);
        String division = normalizeDivision(divisionParam);
        requireClassAccess(a, subject, division);
        double threshold = policy.getAttendanceDeficitThresholdPercentage();

        List<StudentProfile> students = roster(subject, division);
        Map<Long, long[]> stats = stats(subjectId, students.stream().map(StudentProfile::getId).toList());
        List<Map<String, Object>> rows = students.stream().map(s -> {
            long[] st = stats.getOrDefault(s.getId(), new long[]{0, 0});
            Double pct = percentage(st[1], st[0]);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("studentProfileId", s.getId());
            m.put("name", studentName(s));
            m.put("rollNumber", s.getRollNumber());
            m.put("held", st[0]);
            m.put("attended", st[1]);
            m.put("percentage", pct);
            m.put("belowThreshold", pct != null && pct < threshold);
            m.put("classesNeeded", classesNeeded(st[1], st[0], threshold));
            return m;
        }).sorted(Comparator.comparing((Map<String, Object> m) -> (Double) m.get("percentage"),
                Comparator.nullsLast(Comparator.naturalOrder()))).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("subject", subjectInfo(subject));
        res.put("division", division);
        res.put("thresholdPercentage", threshold);
        res.put("sessionsHeld", sessionRepository.countBySubjectIdAndDivision(subjectId, division));
        res.put("defaulterCount", rows.stream().filter(m -> Boolean.TRUE.equals(m.get("belowThreshold"))).count());
        res.put("students", rows);
        return res;
    }

    // ------------------------------------------------------------------ student API

    @Transactional(readOnly = true)
    public Map<String, Object> getStudentAttendance(StudentProfile profile) {
        double threshold = policy.getAttendanceDeficitThresholdPercentage();
        List<AttendanceRecord> records = recordRepository.findByStudentWithSession(profile.getId());

        Map<Long, List<AttendanceRecord>> bySubject = records.stream()
                .collect(Collectors.groupingBy(r -> r.getSession().getSubject().getId(), LinkedHashMap::new, Collectors.toList()));
        long totalHeld = 0, totalAttended = 0;
        List<Map<String, Object>> subjects = new ArrayList<>();
        for (List<AttendanceRecord> list : bySubject.values()) {
            Subject s = list.get(0).getSession().getSubject();
            long held = list.size();
            long attended = list.stream().filter(r -> AttendanceRecord.PRESENT.equals(r.getStatus())).count();
            totalHeld += held;
            totalAttended += attended;
            Double pct = percentage(attended, held);
            Map<String, Object> m = subjectInfo(s);
            m.put("held", held);
            m.put("attended", attended);
            m.put("percentage", pct);
            m.put("belowThreshold", pct != null && pct < threshold);
            m.put("classesNeeded", classesNeeded(attended, held, threshold));
            m.put("classesCanMiss", classesCanMiss(attended, held, threshold));
            subjects.add(m);
        }
        subjects.sort(Comparator.comparing((Map<String, Object> m) -> (Double) m.get("percentage"),
                Comparator.nullsLast(Comparator.naturalOrder())));

        List<Map<String, Object>> recent = records.stream().limit(40).map(r -> {
            AttendanceSession s = r.getSession();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("sessionDate", s.getSessionDate());
            m.put("lectureSlot", s.getLectureSlot());
            m.put("subjectCode", s.getSubject().getCode());
            m.put("subjectName", s.getSubject().getName());
            m.put("sessionType", s.getSessionType());
            m.put("topicCovered", s.getTopicCovered());
            m.put("status", r.getStatus());
            return m;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("thresholdPercentage", threshold);
        Map<String, Object> overall = new LinkedHashMap<>();
        overall.put("held", totalHeld);
        overall.put("attended", totalAttended);
        overall.put("percentage", percentage(totalAttended, totalHeld));
        res.put("overall", overall);
        res.put("subjects", subjects);
        res.put("recent", recent);
        return res;
    }

    // ------------------------------------------------------------------ derived percentages

    /** Re-derives each student's subject (and, via the academic service, semester) attendance percentage. */
    private void recomputeSubjectAttendance(Long subjectId, Collection<Long> studentIds) {
        Map<Long, long[]> stats = stats(subjectId, studentIds);
        for (Long id : studentIds) {
            long[] st = stats.get(id);
            if (st == null || st[0] == 0) {
                // No lecture-level records left (e.g. the only session was deleted): clear the derived value.
                enrollmentRepository.findByStudentProfileIdAndSubjectId(id, subjectId).ifPresent(e -> {
                    e.setAttendancePercentage(null);
                    enrollmentRepository.save(e);
                });
                continue;
            }
            studentAcademicService.updateSubjectAttendance(id, subjectId, percentage(st[1], st[0]));
        }
    }
}
