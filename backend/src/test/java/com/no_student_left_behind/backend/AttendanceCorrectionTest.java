package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.AttendanceSaveRequest;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.AttendanceRecordRepository;
import com.no_student_left_behind.backend.repository.AttendanceSessionRepository;
import com.no_student_left_behind.backend.service.AttendanceService;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import com.no_student_left_behind.backend.service.StudentAcademicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;

/**
 * Attendance follow-ups on a throwaway in-memory H2 database: student correction requests,
 * reasons for locked corrections, and per-subject early-warning alerts. Never touches Neon.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({AttendanceService.class, InstitutionalPolicyProperties.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:nslb_attendance_followups;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=sa",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AttendanceCorrectionTest {

    @Autowired private AttendanceService service;
    @Autowired private AttendanceRecordRepository records;
    @Autowired private AttendanceSessionRepository sessions;
    @Autowired private TestEntityManager em;

    @MockBean private DepartmentScopeService departmentScopeService;
    @MockBean private StudentAcademicService studentAcademicService;
    @MockBean private AuditLogService auditLogService;

    private Subject os;
    private StudentProfile asha;
    private StudentProfile ravi;
    private AttendanceService.Actor prof;
    private AttendanceService.Actor mechProf;
    private AttendanceService.Actor admin;
    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

    private static UserDetails user(String name, String... roles) {
        return org.springframework.security.core.userdetails.User.withUsername(name).password("x").roles(roles).build();
    }

    @BeforeEach
    void fixtures() {
        AcademicYear te = em.persist(AcademicYear.builder().code("TE").name("Third Year").build());
        Semester sem5 = em.persist(Semester.builder().academicYear(te).semesterNumber(5).termType("ODD").build());
        os = em.persist(Subject.builder().semester(sem5).code("CS501").name("Operating Systems").department("Computer Engineering").build());

        FacultyProfile cs = faculty("prof", "Computer Engineering");
        faculty("mech", "Mechanical Engineering");
        em.persist(FacultySubjectAssignment.builder().facultyProfile(cs).subject(os).division("A").build());
        asha = student("asha", "CE-001");
        ravi = student("ravi", "CE-002");
        em.flush();

        prof = service.actor(user("prof", "FACULTY"));
        mechProf = service.actor(user("mech", "FACULTY"));
        admin = service.actor(user("root", "ADMIN"));
    }

    private User account(String username) {
        return em.persist(User.builder().username(username).email(username + "@test.local").passwordHash("x")
                .firstName(username).lastName("Test").build());
    }

    private FacultyProfile faculty(String username, String dept) {
        return em.persist(FacultyProfile.builder().user(account(username)).employeeCode("EMP-" + username).department(dept)
                .designation("Professor").build());
    }

    private StudentProfile student(String username, String roll) {
        return em.persist(StudentProfile.builder().user(account(username)).rollNumber(roll).branch("Computer Engineering")
                .currentYearCode("TE").currentSemester(5).division("A").admissionYear(2024).graduationYearExpected(2028)
                .totalAdvisoryPoints(0).build());
    }

    private Map<String, Object> take(AttendanceService.Actor who, LocalDate date, int slot, List<Long> absent, String reason) {
        AttendanceSaveRequest r = new AttendanceSaveRequest();
        r.setSubjectId(os.getId());
        r.setDivision("A");
        r.setSessionDate(date);
        r.setLectureSlot(slot);
        r.setMarkingMode("MARK_ABSENT");
        r.setMarkedStudentIds(absent);
        r.setCorrectionReason(reason);
        return service.saveSession(who, r);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> latestRecord(StudentProfile s) {
        return ((List<Map<String, Object>>) service.getStudentAttendance(s).get("recent")).get(0);
    }

    private void backdateCreation(Long sessionId, int hoursAgo) {
        em.flush();
        em.getEntityManager().createNativeQuery("UPDATE attendance_sessions SET created_at = ?1 WHERE id = ?2")
                .setParameter(1, LocalDateTime.now().minusHours(hoursAgo)).setParameter(2, sessionId).executeUpdate();
        em.clear();
    }

    // ------------------------------------------------------------------ corrections

    @Test
    void studentRequestsAndTheirFacultyApproves() {
        take(prof, today, 1, List.of(asha.getId()), null);
        Map<String, Object> rec = latestRecord(asha);
        assertEquals("ABSENT", rec.get("status"));
        assertEquals(true, rec.get("canRequestCorrection"));
        Long recordId = (Long) rec.get("recordId");

        Map<String, Object> req = service.requestCorrection(asha, recordId, "I was present and signed the sheet");
        assertEquals("PENDING", req.get("status"));

        assertEquals(List.of(), service.getPendingCorrections(mechProf));
        List<Map<String, Object>> pending = service.getPendingCorrections(prof);
        assertEquals(1, pending.size());
        Long id = (Long) pending.get(0).get("id");
        assertThrows(AccessDeniedException.class, () -> service.approveCorrection(mechProf, id, null));

        assertEquals("APPROVED", service.approveCorrection(prof, id, "Checked the sheet").get("status"));
        em.flush();
        em.clear();
        assertEquals("PRESENT", records.findById(recordId).orElseThrow().getStatus());
        AttendanceSession s = sessions.findAll().get(0);
        assertEquals(2, s.getPresentCount());
        verify(studentAcademicService).updateSubjectAttendance(asha.getId(), os.getId(), 100.0);
        verify(auditLogService).record(eq("ATTENDANCE_CORRECTED"), anyString(), anyString(), contains("ABSENT -> PRESENT"), eq("Info"), eq("prof"));

        assertThrows(IllegalStateException.class, () -> service.approveCorrection(prof, id, null));
        Map<String, Object> after = latestRecord(asha);
        assertEquals("APPROVED", after.get("correctionStatus"));
        assertEquals(false, after.get("canRequestCorrection"));
    }

    @Test
    void requestRules() {
        take(prof, today, 1, List.of(asha.getId()), null);
        Long ashaRecord = (Long) latestRecord(asha).get("recordId");
        Long raviRecord = (Long) latestRecord(ravi).get("recordId");

        assertThrows(AccessDeniedException.class, () -> service.requestCorrection(ravi, ashaRecord, "This was me, honestly"));
        assertThrows(IllegalStateException.class, () -> service.requestCorrection(ravi, raviRecord, "Already present though"));
        assertThrows(IllegalArgumentException.class, () -> service.requestCorrection(asha, ashaRecord, "pls"));
        service.requestCorrection(asha, ashaRecord, "I was present and signed the sheet");
        assertThrows(IllegalStateException.class, () -> service.requestCorrection(asha, ashaRecord, "Asking again, please check"));

        // Older than the 7-day window (only an admin can record that far back).
        take(admin, today.minusDays(10), 1, List.of(asha.getId()), null);
        Long old = records.findAll().stream()
                .filter(r -> r.getStudentProfile().getId().equals(asha.getId()) && r.getSession().getSessionDate().equals(today.minusDays(10)))
                .findFirst().orElseThrow().getId();
        assertThrows(IllegalStateException.class, () -> service.requestCorrection(asha, old, "I was present that day too"));
    }

    @Test
    void rejectingNeedsAReasonAndKeepsTheRecord() {
        take(prof, today, 1, List.of(asha.getId()), null);
        Long recordId = (Long) latestRecord(asha).get("recordId");
        Long id = (Long) service.requestCorrection(asha, recordId, "I was present and signed the sheet").get("id");

        assertThrows(IllegalArgumentException.class, () -> service.rejectCorrection(prof, id, " "));
        assertEquals("REJECTED", service.rejectCorrection(prof, id, "The sheet shows you absent").get("status"));
        em.flush();
        em.clear();
        assertEquals("ABSENT", records.findById(recordId).orElseThrow().getStatus());
    }

    @Test
    void lockedAttendanceNeedsAnAdminWithAReason() {
        Map<String, Object> saved = take(prof, today.minusDays(1), 2, List.of(), null);
        @SuppressWarnings("unchecked")
        Long sessionId = (Long) ((Map<String, Object>) saved.get("session")).get("id");
        backdateCreation(sessionId, 72);

        assertThrows(IllegalStateException.class, () -> take(prof, today.minusDays(1), 2, List.of(asha.getId()), null));
        assertThrows(IllegalArgumentException.class, () -> take(admin, today.minusDays(1), 2, List.of(asha.getId()), null));
        take(admin, today.minusDays(1), 2, List.of(asha.getId()), "Medical certificate rejected by HOD");
        verify(auditLogService).record(eq("ATTENDANCE_UPDATED"), anyString(), anyString(),
                contains("reason: Medical certificate rejected by HOD"), eq("Warning"), eq("root"));

        assertEquals(true, service.getSessions(admin, os.getId(), "A").get(0).get("locked"));
        assertThrows(IllegalArgumentException.class, () -> service.deleteSession(admin, sessionId, null));
        service.deleteSession(admin, sessionId, "Duplicate entry for the wrong date");
        assertEquals(0, sessions.count());
    }

    @Test
    void deletingASessionAlsoRemovesItsCorrectionRequests() {
        Map<String, Object> saved = take(prof, today, 1, List.of(asha.getId()), null);
        @SuppressWarnings("unchecked")
        Long sessionId = (Long) ((Map<String, Object>) saved.get("session")).get("id");
        service.requestCorrection(asha, (Long) latestRecord(asha).get("recordId"), "I was present and signed the sheet");
        service.deleteSession(prof, sessionId, null); // still inside the faculty window
        em.flush();
        assertEquals(List.of(), service.getPendingCorrections(prof));
    }

    // ------------------------------------------------------------------ alerts

    @Test
    @SuppressWarnings("unchecked")
    void alertsFlagStudentsBelowTheRequirementPerSubject() {
        take(prof, today.minusDays(3), 1, List.of(), null);
        take(prof, today.minusDays(2), 1, List.of(asha.getId()), null);
        take(prof, today.minusDays(1), 1, List.of(asha.getId()), null);
        take(prof, today, 1, List.of(asha.getId()), null);

        Map<String, Object> res = service.getAlerts(prof);
        List<Map<String, Object>> alerts = (List<Map<String, Object>>) res.get("alerts");
        assertEquals(1, alerts.size());
        Map<String, Object> a = alerts.get(0);
        assertEquals("CE-001", a.get("rollNumber"));
        assertEquals("CRITICAL", a.get("level"));
        assertEquals(25.0, a.get("percentage"));
        assertEquals(3, a.get("absenceStreak"));
        assertEquals(List.of("BELOW_CRITICAL", "ABSENCE_STREAK"),
                ((List<Map<String, Object>>) a.get("alerts")).stream().map(m -> m.get("code")).toList());
        assertEquals(1L, ((Map<String, Long>) res.get("counts")).get("CRITICAL"));

        assertEquals(List.of(), service.getAlerts(mechProf).get("alerts"));
        assertEquals(1, ((List<?>) service.getAlerts(admin).get("alerts")).size());

        List<Map<String, Object>> mine = (List<Map<String, Object>>) service.getStudentAttendance(asha).get("alerts");
        assertEquals("BELOW_CRITICAL", mine.get(0).get("code"));
        assertEquals(List.of(), service.getStudentAttendance(ravi).get("alerts"));
    }
}
