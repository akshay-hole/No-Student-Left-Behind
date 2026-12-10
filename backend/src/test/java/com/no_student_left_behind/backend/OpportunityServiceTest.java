package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.*;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.AdvisoryPointsLedgerRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.security.StudentSecurityService;
import com.no_student_left_behind.backend.service.*;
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
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * Runs the real opportunity services and repositories against a throwaway in-memory H2 database
 * with its own fixtures. Never connects to the live (Neon) database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({OpportunityCatalogService.class, OpportunityStudentService.class, StaffScopeService.class,
        StudentSecurityService.class, InstitutionalPolicyProperties.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:nslb_opportunities;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=sa",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class OpportunityServiceTest {

    @Autowired private OpportunityCatalogService catalog;
    @Autowired private OpportunityStudentService students;
    @Autowired private StudentProfileRepository profiles;
    @Autowired private AdvisoryPointsLedgerRepository ledger;
    @Autowired private TestEntityManager em;

    @MockBean private DepartmentScopeService departmentScopeService;
    @MockBean private AuditLogService auditLogService;
    @MockBean private StudentAcademicService studentAcademicService;

    private Subject os;
    private Subject dbms;
    private Subject thermo;
    private SyllabusTopic osUnit1;
    private SyllabusTopic osVirtualMemory;
    private SyllabusTopic dbmsUnit1;
    private StudentProfile asha;   // Computer Engineering
    private StudentProfile ravi;   // Mechanical Engineering

    private final UserDetails prof = user("prof", "FACULTY");
    private final UserDetails mechProf = user("mech", "FACULTY");
    private final UserDetails hod = user("cs-hod", "DEPT_ADMIN");
    private final UserDetails admin = user("root", "ADMIN");
    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

    private static UserDetails user(String name, String... roles) {
        return org.springframework.security.core.userdetails.User.withUsername(name).password("x").roles(roles).build();
    }

    @BeforeEach
    void fixtures() {
        AcademicYear te = em.persist(AcademicYear.builder().code("TE").name("Third Year").build());
        Semester sem5 = em.persist(Semester.builder().academicYear(te).semesterNumber(5).termType("ODD").build());

        os = em.persist(Subject.builder().semester(sem5).code("CS501").name("Operating Systems").department("Computer Engineering").build());
        dbms = em.persist(Subject.builder().semester(sem5).code("CS502").name("Database Systems").department("Computer Engineering").build());
        thermo = em.persist(Subject.builder().semester(sem5).code("ME501").name("Thermodynamics").department("Mechanical Engineering").build());

        osUnit1 = em.persist(SyllabusTopic.builder().subject(os).unitNumber(1).title("Process Scheduling").build());
        osVirtualMemory = em.persist(SyllabusTopic.builder().subject(os).unitNumber(2).title("Virtual Memory").build());
        dbmsUnit1 = em.persist(SyllabusTopic.builder().subject(dbms).unitNumber(1).title("Normalization").build());

        FacultyProfile cs = faculty("prof", "Computer Engineering");
        faculty("mech", "Mechanical Engineering");
        em.persist(FacultySubjectAssignment.builder().facultyProfile(cs).subject(os).build());

        asha = student("asha", "CE-001", "Computer Engineering");
        ravi = student("ravi", "ME-001", "Mechanical Engineering");
        // Asha has an open weak topic in OS (Virtual Memory) and 55% in DBMS.
        em.persist(StudentWeakTopic.builder().studentProfile(asha).subject(os).topic(osVirtualMemory)
                .masteryScore(42.0).severity("HIGH").build());
        em.flush();

        when(departmentScopeService.getUserAuthorizedDepartmentNames("cs-hod")).thenReturn(List.of("Computer Engineering"));
        when(departmentScopeService.isUserAuthorizedForDepartmentName(eq("cs-hod"), anyString()))
                .thenAnswer(inv -> "Computer Engineering".equals(inv.getArgument(1)));
        when(departmentScopeService.getUserAuthorizedDepartmentNames("root"))
                .thenReturn(List.of("Computer Engineering", "Mechanical Engineering"));
        when(studentAcademicService.getTranscript(eq("asha"), anyLong(), anyInt())).thenReturn(StudentTranscriptDto.builder()
                .courses(List.of(
                        StudentCourseMarksDto.builder().subjectId(os.getId()).subjectName("Operating Systems").overallPercentage(81.0).build(),
                        StudentCourseMarksDto.builder().subjectId(dbms.getId()).subjectName("Database Systems").overallPercentage(55.0).build()))
                .build());
    }

    private FacultyProfile faculty(String username, String dept) {
        return em.persist(FacultyProfile.builder().user(account(username)).employeeCode("EMP-" + username).department(dept)
                .designation("Professor").build());
    }

    private StudentProfile student(String username, String roll, String branch) {
        return em.persist(StudentProfile.builder().user(account(username)).rollNumber(roll).branch(branch)
                .currentYearCode("TE").currentSemester(5).division("A").admissionYear(2024).graduationYearExpected(2028)
                .totalAdvisoryPoints(20).build());
    }

    private User account(String username) {
        return em.persist(User.builder().username(username).email(username + "@test.local").passwordHash("x")
                .firstName(username).lastName("Test").build());
    }

    private static OpportunityRequest.OpportunityRequestBuilder req(String title) {
        return OpportunityRequest.builder().title(title).provider("NPTEL").category("COURSE")
                .externalUrl("https://example.edu/" + title.replace(' ', '-')).advisoryPointsReward(150);
    }

    private OpportunityAdminDto osVirtualMemoryCourse() {
        return catalog.create(prof, req("Memory Management Deep Dive").subjectId(os.getId())
                .topicIds(List.of(osVirtualMemory.getId())).build());
    }

    // ------------------------------------------------------------------ catalogue scope

    @Test
    void facultyCreatesForOwnSubjectAndDepartmentComesFromSubject() {
        OpportunityAdminDto dto = osVirtualMemoryCourse();
        assertEquals("Computer Engineering", dto.getDepartment());
        assertEquals(List.of("Virtual Memory"), dto.getTopicTitles());
        assertEquals("prof", dto.getCreatedBy());
        assertEquals(List.of(dto.getId()), catalog.list(prof).stream().map(OpportunityAdminDto::getId).toList());
        assertEquals(List.of(), catalog.list(mechProf));
    }

    @Test
    void facultyCannotTargetOtherSubjectsOrForeignTopics() {
        assertThrows(AccessDeniedException.class, () -> catalog.create(prof, req("DB course").subjectId(dbms.getId()).build()));
        assertThrows(IllegalArgumentException.class,
                () -> catalog.create(prof, req("Mixed").subjectId(os.getId()).topicIds(List.of(dbmsUnit1.getId())).build()));
        assertThrows(AccessDeniedException.class, () -> catalog.create(prof, req("Hackathon").build()));
    }

    @Test
    void departmentAndCollegeWideItemsNeedAdmins() {
        assertThrows(AccessDeniedException.class, () -> catalog.create(hod, req("Anything").build()));
        assertThrows(AccessDeniedException.class,
                () -> catalog.create(hod, req("Mech fest").department("Mechanical Engineering").build()));
        assertEquals("Computer Engineering",
                catalog.create(hod, req("CS hackathon").department("Computer Engineering").build()).getDepartment());
        assertNull(catalog.create(admin, req("College webinar").build()).getDepartment());
    }

    @Test
    void invalidRequestsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> catalog.create(prof, req("Old").subjectId(os.getId()).deadlineDate(today.minusDays(1)).build()));
        assertThrows(IllegalArgumentException.class,
                () -> catalog.create(prof, req("Bad link").subjectId(os.getId()).externalUrl("javascript:alert(1)").build()));
        assertThrows(AccessDeniedException.class, () -> catalog.list(user("kid", "STUDENT")));
    }

    // ------------------------------------------------------------------ student view

    @Test
    void studentSeesRelevantItemsFirstWithRealReasons() {
        catalog.create(admin, req("Career talk").build());                                          // GENERAL
        catalog.create(admin, req("SQL bootcamp").subjectId(dbms.getId()).build());               // SUBJECT_GAP (55%)
        OpportunityAdminDto vm = osVirtualMemoryCourse();                                        // WEAK_TOPIC
        catalog.create(admin, req("Thermo workshop").subjectId(thermo.getId()).build());          // other department
        OpportunityAdminDto archived = catalog.create(admin, req("Old course").build());
        catalog.setActive(admin, archived.getId(), false);

        List<OpportunityDto> list = students.listForStudent(profiles.findById(asha.getId()).orElseThrow());
        assertEquals(List.of("Memory Management Deep Dive", "SQL bootcamp", "Career talk"),
                list.stream().map(OpportunityDto::getTitle).toList());
        assertEquals(vm.getId(), list.get(0).getId());
        assertEquals("WEAK_TOPIC", list.get(0).getRelevance());
        assertEquals(List.of("Targets your open weak topic: Virtual Memory"), list.get(0).getMatchReasons());
        assertEquals(List.of("Database Systems: 55% recorded, below the 70% benchmark"), list.get(1).getMatchReasons());

        List<String> mech = students.listForStudent(profiles.findById(ravi.getId()).orElseThrow())
                .stream().map(OpportunityDto::getTitle).toList();
        assertEquals(List.of("Career talk", "Thermo workshop"), mech.stream().sorted().toList());
    }

    @Test
    void studentCannotTrackSomethingHiddenFromThem() {
        OpportunityAdminDto thermoItem = catalog.create(admin, req("Thermo workshop").subjectId(thermo.getId()).build());
        assertThrows(IllegalArgumentException.class,
                () -> students.act(asha, thermoItem.getId(), "SAVE", null, null));
    }

    // ------------------------------------------------------------------ progress + verification

    @Test
    void verifiedCompletionAwardsPointsExactlyOnce() {
        Long id = osVirtualMemoryCourse().getId();
        assertEquals("SAVED", students.act(asha, id, "save", null, null).getProgressStatus());
        assertEquals("ENROLLED", students.act(asha, id, "ENROLL", null, null).getProgressStatus());
        assertThrows(IllegalArgumentException.class, () -> students.act(asha, id, "SUBMIT_COMPLETION", "my certificate", null));
        assertEquals("COMPLETION_SUBMITTED",
                students.act(asha, id, "SUBMIT_COMPLETION", "https://nptel.ac.in/cert/123", "Scored 78%").getProgressStatus());

        // Not visible to faculty of another department, visible to the subject's teacher.
        assertEquals(List.of(), catalog.pendingClaims(mechProf));
        List<OpportunityClaimDto> claims = catalog.pendingClaims(prof);
        assertEquals(1, claims.size());
        Long claimId = claims.get(0).getId();
        assertEquals("https://nptel.ac.in/cert/123", claims.get(0).getEvidenceUrl());
        assertThrows(AccessDeniedException.class, () -> catalog.verify(mechProf, claimId, null));

        OpportunityClaimDto verified = catalog.verify(prof, claimId, "Certificate checked");
        assertEquals("VERIFIED", verified.getStatus());
        assertEquals(150, verified.getPointsAwarded());
        em.flush();
        em.clear();

        assertEquals(170, profiles.findById(asha.getId()).orElseThrow().getTotalAdvisoryPoints());
        List<AdvisoryPointsLedger> entries = ledger.findByStudentProfileIdOrderByRecordedAtDesc(asha.getId());
        assertEquals(1, entries.size());
        assertEquals(OpportunityCatalogService.LEDGER_ACTIVITY, entries.get(0).getActivityType());
        assertEquals(150, entries.get(0).getPointsDelta());

        assertThrows(IllegalStateException.class, () -> catalog.verify(prof, claimId, null));
        assertThrows(IllegalStateException.class, () -> students.act(asha, id, "REMOVE", null, null));
        assertEquals(List.of(), catalog.pendingClaims(prof));
    }

    @Test
    void rejectedClaimNeedsReasonAndCanBeResubmitted() {
        Long id = osVirtualMemoryCourse().getId();
        students.act(asha, id, "SUBMIT_COMPLETION", "https://drive.example.com/cert", null);
        Long claimId = catalog.pendingClaims(prof).get(0).getId();

        assertThrows(IllegalArgumentException.class, () -> catalog.reject(prof, claimId, "  "));
        OpportunityClaimDto rejected = catalog.reject(prof, claimId, "The link does not open");
        assertEquals("REJECTED", rejected.getStatus());
        assertNull(rejected.getPointsAwarded());

        OpportunityDto mine = students.act(asha, id, "SUBMIT_COMPLETION", "https://nptel.ac.in/cert/9", null);
        assertEquals("COMPLETION_SUBMITTED", mine.getProgressStatus());
        assertNull(mine.getReviewerNote());
        assertEquals(20, profiles.findById(asha.getId()).orElseThrow().getTotalAdvisoryPoints());
    }

    @Test
    void trackedItemsStayInHistoryAfterArchiving() {
        Long id = osVirtualMemoryCourse().getId();
        students.act(asha, id, "ENROLL", null, null);
        catalog.setActive(prof, id, false);
        em.flush();
        em.clear();

        List<OpportunityDto> list = students.listForStudent(profiles.findById(asha.getId()).orElseThrow());
        assertEquals(1, list.size());
        assertEquals("ENROLLED", list.get(0).getProgressStatus());
        assertEquals(1L, catalog.list(prof).get(0).getProgressCounts().get("ENROLLED"));
    }
}
