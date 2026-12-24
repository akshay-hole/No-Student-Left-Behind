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
    private final AttendanceCorrectionRequestRepository correctionRepository;

    static final int MIN_REASON_LENGTH = 5;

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
        return a.staffAdmin() || withinFacultyWindow(s);
    }

    /** Faculty may change a lecture only for a limited time after first saving it. */
    private boolean withinFacultyWindow(AttendanceSession s) {
        LocalDateTime created = s.getCreatedAt() != null ? s.getCreatedAt() : LocalDateTime.now();
        return LocalDateTime.now().isBefore(created.plusHours(policy.getAttendanceEditWindowHours()));
    }

    /** Administrators may change locked attendance, but must say why (kept in the audit log). */
    private static String requireCorrectionReason(String reason, String what) {
        String r = reason == null ? "" : reason.trim();
        if (r.length() < MIN_REASON_LENGTH) {
            throw new IllegalArgumentException("This attendance is locked for faculty. Give a reason for " + what
                    + " (at least " + MIN_REASON_LENGTH + " characters); it is kept in the audit log.");
        }
        return r.length() > 500 ? r.substring(0, 500) : r;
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
        if (students.isEmpty() && !String.valueOf(subject.getCategory()).toUpperCase(java.util.Locale.ROOT).contains("ELECTIVE") && subject.getDepartment() != null && subject.getSemester() != null) {
            students = new ArrayList<>(studentProfileRepository.findByBranchAndCurrentSemester(
                    subject.getDepartment(), subject.getSemester().getSemesterNumber()));
        }
        return students.stream()
                .filter(s -> subject.getSemester() == null || Objects.equals(s.getCurrentSemester(), subject.getSemester().getSemesterNumber()))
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
        // Past the faculty edit window: only admins can change it, and they must give a reason.
        m.put("locked", !withinFacultyWindow(s));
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

        // Persist the whole implicit cohort before one division starts recording.
        if (subject.getSemester() != null && enrollmentRepository.findBySubjectId(subject.getId()).isEmpty()) {
            enrollmentRepository.enrollRequired(subject.getDepartment(), subject.getSemester().getSemesterNumber());
        }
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
        String correctionReason = null;
        AttendanceSession session;
        if (isUpdate) {
            session = existing.get();
            if (!isEditable(a, session)) {
                throw new IllegalStateException("This attendance was recorded more than " + policy.getAttendanceEditWindowHours()
                        + " hours ago and is locked. Ask your department admin to correct it.");
            }
            if (!withinFacultyWindow(session)) {
                correctionReason = requireCorrectionReason(req.getCorrectionReason(), "changing it");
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
                isUpdate ? ", " + changed + " status change(s)" : "")
                + (correctionReason != null ? ". Locked-record correction, reason: " + correctionReason : "");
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
    public void deleteSession(Actor a, Long sessionId, String reason) {
        AttendanceSession s = sessionRepository.findByIdWithSubject(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Attendance session not found: " + sessionId));
        requireClassAccess(a, s.getSubject(), s.getDivision());
        if (!isEditable(a, s)) {
            throw new IllegalStateException("This attendance is locked. Ask your department admin to remove it.");
        }
        String why = withinFacultyWindow(s) ? null : requireCorrectionReason(reason, "deleting it");
        List<Long> studentIds = recordRepository.findBySessionIdWithStudent(sessionId).stream()
                .map(r -> r.getStudentProfile().getId()).toList();
        correctionRepository.deleteBySessionId(sessionId);
        recordRepository.deleteBySessionId(sessionId);
        sessionRepository.delete(s);
        sessionRepository.flush();
        recomputeSubjectAttendance(s.getSubject().getId(), studentIds);
        auditLogService.record("ATTENDANCE_DELETED",
                String.format("Attendance %s %s %s L%d", s.getSubject().getCode(), s.getDivision(), s.getSessionDate(), s.getLectureSlot()),
                s.getSubject().getDepartment(), "Deleted session with " + studentIds.size() + " records"
                        + (why != null ? ". Reason: " + why : ""), "Warning", a.username());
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
        AttendanceAlertRules.Policy alertPolicy = alertPolicy();
        List<AttendanceRecord> records = recordRepository.findByStudentWithSession(profile.getId()); // newest first

        Map<Long, List<AttendanceRecord>> bySubject = records.stream()
                .collect(Collectors.groupingBy(r -> r.getSession().getSubject().getId(), LinkedHashMap::new, Collectors.toList()));
        long totalHeld = 0, totalAttended = 0;
        List<Map<String, Object>> subjects = new ArrayList<>();
        List<Map<String, Object>> alerts = new ArrayList<>();
        for (List<AttendanceRecord> list : bySubject.values()) {
            Subject s = list.get(0).getSession().getSubject();
            long held = list.size();
            long attended = list.stream().filter(r -> AttendanceRecord.PRESENT.equals(r.getStatus())).count();
            int streak = AttendanceAlertRules.absenceStreak(list.stream().map(AttendanceRecord::getStatus).toList());
            totalHeld += held;
            totalAttended += attended;
            Double pct = percentage(attended, held);
            List<AttendanceAlertRules.Alert> subjectAlerts = AttendanceAlertRules.evaluate(held, attended, streak, alertPolicy);
            Map<String, Object> m = subjectInfo(s);
            m.put("held", held);
            m.put("attended", attended);
            m.put("percentage", pct);
            m.put("belowThreshold", pct != null && pct < threshold);
            m.put("classesNeeded", classesNeeded(attended, held, threshold));
            m.put("classesCanMiss", classesCanMiss(attended, held, threshold));
            m.put("absenceStreak", streak);
            m.put("alerts", subjectAlerts.stream().map(AttendanceService::alertMap).toList());
            subjects.add(m);
            for (AttendanceAlertRules.Alert al : subjectAlerts) {
                Map<String, Object> am = alertMap(al);
                am.put("subjectId", s.getId());
                am.put("subjectCode", s.getCode());
                am.put("subjectName", s.getName());
                alerts.add(am);
            }
        }
        subjects.sort(Comparator.comparing((Map<String, Object> m) -> (Double) m.get("percentage"),
                Comparator.nullsLast(Comparator.naturalOrder())));
        alerts.sort(Comparator.comparing(m -> AttendanceAlertRules.Level.valueOf((String) m.get("level")).ordinal()));

        Map<Long, AttendanceCorrectionRequest> requestByRecord = new HashMap<>();
        List<AttendanceCorrectionRequest> requests = correctionRepository.findByStudentWithSession(profile.getId());
        requests.forEach(c -> requestByRecord.put(c.getRecord().getId(), c));
        LocalDate oldestCorrectable = today().minusDays(policy.getAttendanceCorrectionRequestDays());

        List<Map<String, Object>> recent = records.stream().limit(40).map(r -> {
            AttendanceSession s = r.getSession();
            AttendanceCorrectionRequest c = requestByRecord.get(r.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("recordId", r.getId());
            m.put("sessionDate", s.getSessionDate());
            m.put("lectureSlot", s.getLectureSlot());
            m.put("subjectCode", s.getSubject().getCode());
            m.put("subjectName", s.getSubject().getName());
            m.put("sessionType", s.getSessionType());
            m.put("topicCovered", s.getTopicCovered());
            m.put("status", r.getStatus());
            m.put("correctionStatus", c != null ? c.getStatus() : null);
            m.put("canRequestCorrection", c == null && AttendanceRecord.ABSENT.equals(r.getStatus())
                    && !s.getSessionDate().isBefore(oldestCorrectable));
            return m;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("thresholdPercentage", threshold);
        res.put("correctionWindowDays", policy.getAttendanceCorrectionRequestDays());
        res.put("alerts", alerts);
        res.put("corrections", requests.stream().map(c -> correctionMap(c, false)).toList());
        Map<String, Object> overall = new LinkedHashMap<>();
        overall.put("held", totalHeld);
        overall.put("attended", totalAttended);
        overall.put("percentage", percentage(totalAttended, totalHeld));
        res.put("overall", overall);
        res.put("subjects", subjects);
        res.put("recent", recent);
        return res;
    }

    // ------------------------------------------------------------------ early-warning alerts (FR-FAC-04)

    AttendanceAlertRules.Policy alertPolicy() {
        return new AttendanceAlertRules.Policy(policy.getAttendanceDeficitThresholdPercentage(),
                policy.getRiskCriticalAttendancePercentage(), policy.getAttendanceAlertMinSessions(),
                policy.getAttendanceAbsenceStreakAlert());
    }

    private static Map<String, Object> alertMap(AttendanceAlertRules.Alert a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("level", a.level().name());
        m.put("code", a.code());
        m.put("text", a.text());
        return m;
    }

    /**
     * Per-subject attendance alerts for every class the caller teaches or administers: below the
     * requirement, below the critical level, at the limit, or a run of consecutive absences. Only
     * active students currently in that subject's semester are considered.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getAlerts(Actor a) {
        AttendanceAlertRules.Policy p = alertPolicy();
        Map<Long, Subject> subjects = new LinkedHashMap<>();
        Map<Long, Set<String>> divisions = new HashMap<>();
        for (ClassKey c : classesFor(a)) {
            subjects.putIfAbsent(c.subject().getId(), c.subject());
            divisions.computeIfAbsent(c.subject().getId(), k -> new HashSet<>()).add(c.division());
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        if (!subjects.isEmpty()) {
            Map<String, long[]> stats = new HashMap<>(); // "student|subject" -> [held, attended]
            for (Object[] r : recordRepository.countBySubjects(subjects.keySet())) {
                long attended = r[3] == null ? 0 : ((Number) r[3]).longValue();
                stats.put(r[0] + "|" + r[1], new long[]{((Number) r[2]).longValue(), attended});
            }
            Map<String, List<String>> recent = new HashMap<>();
            for (Object[] r : recordRepository.recentStatusesBySubjects(subjects.keySet(), today().minusDays(45))) {
                recent.computeIfAbsent(r[0] + "|" + r[1], k -> new ArrayList<>()).add((String) r[2]);
            }

            Map<String, List<AttendanceAlertRules.Alert>> flagged = new LinkedHashMap<>();
            for (Map.Entry<String, long[]> e : stats.entrySet()) {
                int streak = AttendanceAlertRules.absenceStreak(recent.getOrDefault(e.getKey(), List.of()));
                List<AttendanceAlertRules.Alert> alerts = AttendanceAlertRules.evaluate(e.getValue()[0], e.getValue()[1], streak, p);
                if (!alerts.isEmpty()) flagged.put(e.getKey(), alerts);
            }
            Set<Long> studentIds = flagged.keySet().stream().map(k -> Long.valueOf(k.substring(0, k.indexOf('|'))))
                    .collect(Collectors.toSet());
            Map<Long, StudentProfile> students = studentIds.isEmpty() ? Map.of()
                    : studentProfileRepository.findByIdInWithUser(studentIds).stream()
                        .collect(Collectors.toMap(StudentProfile::getId, s -> s));

            for (Map.Entry<String, List<AttendanceAlertRules.Alert>> e : flagged.entrySet()) {
                String[] key = e.getKey().split("\\|");
                StudentProfile s = students.get(Long.valueOf(key[0]));
                Subject subject = subjects.get(Long.valueOf(key[1]));
                if (s == null || subject == null || s.getUser() == null || Boolean.FALSE.equals(s.getUser().getIsActive())) continue;
                Integer subjectSem = subject.getSemester() != null ? subject.getSemester().getSemesterNumber() : null;
                if (subjectSem != null && s.getCurrentSemester() != null && !subjectSem.equals(s.getCurrentSemester())) continue;
                Set<String> divs = divisions.getOrDefault(subject.getId(), Set.of());
                if (!divs.contains(ALL_DIVISIONS) && !divs.contains(normalizeDivision(s.getDivision()))) continue;

                long[] st = stats.get(e.getKey());
                int streak = AttendanceAlertRules.absenceStreak(recent.getOrDefault(e.getKey(), List.of()));
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("studentProfileId", s.getId());
                m.put("name", studentName(s));
                m.put("rollNumber", s.getRollNumber());
                m.put("department", s.getBranch());
                m.put("division", s.getDivision());
                m.put("subjectId", subject.getId());
                m.put("subjectCode", subject.getCode());
                m.put("subjectName", subject.getName());
                m.put("held", st[0]);
                m.put("attended", st[1]);
                m.put("percentage", percentage(st[1], st[0]));
                m.put("classesNeeded", classesNeeded(st[1], st[0], p.threshold()));
                m.put("absenceStreak", streak);
                m.put("level", AttendanceAlertRules.worst(e.getValue()).name());
                m.put("alerts", e.getValue().stream().map(AttendanceService::alertMap).toList());
                rows.add(m);
            }
            rows.sort(Comparator
                    .comparing((Map<String, Object> m) -> AttendanceAlertRules.Level.valueOf((String) m.get("level")).ordinal())
                    .thenComparing(m -> (Double) m.get("percentage"), Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(m -> String.valueOf(m.get("rollNumber"))));
        }

        Map<String, Long> counts = new LinkedHashMap<>();
        for (AttendanceAlertRules.Level l : AttendanceAlertRules.Level.values()) {
            counts.put(l.name(), rows.stream().filter(m -> l.name().equals(m.get("level"))).count());
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("thresholdPercentage", p.threshold());
        res.put("criticalPercentage", p.critical());
        res.put("minSessions", p.minSessions());
        res.put("streakLimit", p.streakLimit());
        res.put("counts", counts);
        res.put("studentsFlagged", rows.stream().map(m -> m.get("studentProfileId")).distinct().count());
        res.put("alerts", rows);
        return res;
    }

    // ------------------------------------------------------------------ correction requests

    /** A student asks to correct one of their own ABSENT records (e.g. present but marked absent). */
    @Transactional
    public Map<String, Object> requestCorrection(StudentProfile profile, Long recordId, String reason) {
        if (profile == null) throw new IllegalArgumentException("Student profile required.");
        AttendanceRecord record = recordRepository.findByIdWithSession(recordId)
                .orElseThrow(() -> new IllegalArgumentException("Attendance record not found: " + recordId));
        if (!record.getStudentProfile().getId().equals(profile.getId())) {
            throw new AccessDeniedException("You can only ask to correct your own attendance.");
        }
        if (!AttendanceRecord.ABSENT.equals(record.getStatus())) {
            throw new IllegalStateException("You are already marked present for this lecture.");
        }
        int days = policy.getAttendanceCorrectionRequestDays();
        if (record.getSession().getSessionDate().isBefore(today().minusDays(days))) {
            throw new IllegalStateException("Corrections can only be requested within " + days
                    + " days of the lecture. Speak to your faculty directly.");
        }
        if (correctionRepository.existsByRecordId(recordId)) {
            throw new IllegalStateException("You have already asked for a correction for this lecture.");
        }
        String why = reason == null ? "" : reason.trim();
        if (why.length() < 10) throw new IllegalArgumentException("Explain what happened (at least 10 characters).");
        if (why.length() > 500) throw new IllegalArgumentException("Keep the explanation under 500 characters.");

        AttendanceCorrectionRequest c = correctionRepository.save(AttendanceCorrectionRequest.builder()
                .record(record)
                .session(record.getSession())
                .studentProfile(record.getStudentProfile())
                .status(AttendanceCorrectionRequest.PENDING)
                .reason(why)
                .build());
        return correctionMap(c, false);
    }

    /** Pending requests for classes the caller teaches or administers, oldest first. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getPendingCorrections(Actor a) {
        Set<String> classes = a.admin() ? null : classesFor(a).stream()
                .map(c -> c.subject().getId() + "|" + c.division()).collect(Collectors.toSet());
        return correctionRepository.findByStatusWithDetails(AttendanceCorrectionRequest.PENDING).stream()
                .filter(c -> classes == null
                        || classes.contains(c.getSession().getSubject().getId() + "|" + c.getSession().getDivision())
                        || classes.contains(c.getSession().getSubject().getId() + "|" + ALL_DIVISIONS))
                .map(c -> correctionMap(c, true))
                .toList();
    }

    @Transactional
    public Map<String, Object> approveCorrection(Actor a, Long requestId, String note) {
        AttendanceCorrectionRequest c = requirePendingCorrection(a, requestId);
        AttendanceSession session = c.getSession();
        AttendanceRecord record = c.getRecord();
        boolean changed = AttendanceRecord.ABSENT.equals(record.getStatus());
        if (changed) {
            record.setStatus(AttendanceRecord.PRESENT);
            recordRepository.save(record);
            session.setPresentCount(Math.min(session.getTotalStudents(), session.getPresentCount() + 1));
            session.setLastEditedBy(a.username());
            sessionRepository.save(session);
        }
        c.setStatus(AttendanceCorrectionRequest.APPROVED);
        String cleanNote = note == null || note.isBlank() ? null : note.trim();
        c.setReviewerNote(cleanNote != null && cleanNote.length() > 500 ? cleanNote.substring(0, 500) : cleanNote);
        c.setReviewedBy(a.username());
        c.setReviewedAt(LocalDateTime.now());
        correctionRepository.saveAndFlush(c);
        if (changed) recomputeSubjectAttendance(session.getSubject().getId(), List.of(c.getStudentProfile().getId()));

        auditLogService.record("ATTENDANCE_CORRECTED", correctionTarget(c), session.getSubject().getDepartment(),
                "Approved correction request: " + c.getStudentProfile().getRollNumber() + " ABSENT -> PRESENT"
                        + (changed ? "" : " (already present)") + ". Student's reason: " + c.getReason(),
                withinFacultyWindow(session) ? "Info" : "Warning", a.username());
        return correctionMap(c, true);
    }

    @Transactional
    public Map<String, Object> rejectCorrection(Actor a, Long requestId, String reason) {
        String why = reason == null ? "" : reason.trim();
        if (why.length() < MIN_REASON_LENGTH) throw new IllegalArgumentException("Tell the student why (at least " + MIN_REASON_LENGTH + " characters).");
        AttendanceCorrectionRequest c = requirePendingCorrection(a, requestId);
        c.setStatus(AttendanceCorrectionRequest.REJECTED);
        c.setReviewerNote(why.length() > 500 ? why.substring(0, 500) : why);
        c.setReviewedBy(a.username());
        c.setReviewedAt(LocalDateTime.now());
        correctionRepository.saveAndFlush(c);
        auditLogService.record("ATTENDANCE_CORRECTION_REJECTED", correctionTarget(c), c.getSession().getSubject().getDepartment(),
                "Rejected correction request from " + c.getStudentProfile().getRollNumber() + ": " + why, "Info", a.username());
        return correctionMap(c, true);
    }

    private AttendanceCorrectionRequest requirePendingCorrection(Actor a, Long requestId) {
        AttendanceCorrectionRequest c = correctionRepository.findByIdWithDetails(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Correction request not found: " + requestId));
        requireClassAccess(a, c.getSession().getSubject(), c.getSession().getDivision());
        if (!AttendanceCorrectionRequest.PENDING.equals(c.getStatus())) {
            throw new IllegalStateException("This request was already " + c.getStatus().toLowerCase(Locale.ROOT) + ".");
        }
        return c;
    }

    private static String correctionTarget(AttendanceCorrectionRequest c) {
        AttendanceSession s = c.getSession();
        return String.format("Attendance %s %s %s L%d", s.getSubject().getCode(),
                ALL_DIVISIONS.equals(s.getDivision()) ? "All" : "Div " + s.getDivision(), s.getSessionDate(), s.getLectureSlot());
    }

    private static Map<String, Object> correctionMap(AttendanceCorrectionRequest c, boolean withStudent) {
        AttendanceSession s = c.getSession();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("status", c.getStatus());
        m.put("reason", c.getReason());
        m.put("reviewerNote", c.getReviewerNote());
        m.put("reviewedBy", c.getReviewedBy());
        m.put("reviewedAt", c.getReviewedAt() != null ? c.getReviewedAt().atZone(ZoneId.systemDefault()).toInstant() : null);
        m.put("createdAt", c.getCreatedAt() != null ? c.getCreatedAt().atZone(ZoneId.systemDefault()).toInstant() : null);
        m.put("sessionId", s.getId());
        m.put("sessionDate", s.getSessionDate());
        m.put("lectureSlot", s.getLectureSlot());
        m.put("division", s.getDivision());
        m.put("subjectId", s.getSubject().getId());
        m.put("subjectCode", s.getSubject().getCode());
        m.put("subjectName", s.getSubject().getName());
        m.put("topicCovered", s.getTopicCovered());
        if (withStudent) {
            StudentProfile p = c.getStudentProfile();
            m.put("studentProfileId", p.getId());
            m.put("studentName", studentName(p));
            m.put("rollNumber", p.getRollNumber());
            m.put("recordedBy", s.getRecordedBy());
        }
        return m;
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
