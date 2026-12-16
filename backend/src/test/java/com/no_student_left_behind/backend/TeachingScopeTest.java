package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.AssignSubjectRequest;
import com.no_student_left_behind.backend.dto.FacultyCohortStudentDto;
import com.no_student_left_behind.backend.dto.FacultySubjectAssignmentDto;
import com.no_student_left_behind.backend.dto.RecordMarksRequest;
import com.no_student_left_behind.backend.dto.StudentMarkEntryDto;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.AdvisoryPointsLedgerRepository;
import com.no_student_left_behind.backend.repository.AssignedMicroTaskRepository;
import com.no_student_left_behind.backend.repository.ExamAssessmentScoreRepository;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import com.no_student_left_behind.backend.service.StaffScopeService;
import com.no_student_left_behind.backend.service.StudentAcademicService;
import com.no_student_left_behind.backend.service.TeachingScopeService;
import com.no_student_left_behind.backend.service.impl.FacultyAssignmentServiceImpl;
import com.no_student_left_behind.backend.service.impl.FacultyServiceImpl;
import com.no_student_left_behind.backend.service.impl.TeachingAllocationServiceImpl;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Who may open a subject's class records: roster, marks, grade sheet, remedial verification.
 * Runs the real services against a throwaway in-memory H2 database; never touches the live database.
 *
 * <p>Fixtures: CS501 (Computer Engineering) is allocated to "prof" for Div A only. CS502 is in the same
 * department but not allocated to prof. ME501 is Mechanical Engineering. Students: a1, a2 (CS, Div A),
 * b1 (CS, Div B), m1 (Mechanical, Div A).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({TeachingScopeService.class, StaffScopeService.class, TeachingAllocationServiceImpl.class,
        FacultyAssignmentServiceImpl.class, FacultyServiceImpl.class, InstitutionalPolicyProperties.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:nslb_teaching_scope;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=sa",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TeachingScopeTest {

    @Autowired private TeachingAllocationServiceImpl allocation;
    @Autowired private FacultyAssignmentServiceImpl assignments;
    @Autowired private FacultyServiceImpl facultyService;
    @Autowired private ExamAssessmentScoreRepository scores;
    @Autowired private AssignedMicroTaskRepository tasks;
    @Autowired private AdvisoryPointsLedgerRepository ledger;
    @Autowired private StudentProfileRepository students;
    @Autowired private InstitutionalPolicyProperties policy;
    @Autowired private TestEntityManager em;

    @MockBean private DepartmentScopeService departmentScopeService;
    @MockBean private AuditLogService auditLogService;
    @MockBean private StudentAcademicService studentAcademicService;
    @MockBean private PasswordEncoder passwordEncoder;

    private Subject os;
    private Subject dbms;
    private Subject thermo;
    private SyllabusTopic osUnit1;
    private SyllabusTopic dbmsUnit1;
    private StudentProfile a1;
    private StudentProfile a2;
    private StudentProfile b1;
    private StudentProfile m1;

    private final UserDetails prof = user("prof", "FACULTY");
    private final UserDetails mechProf = user("mech", "FACULTY");
    private final UserDetails hod = user("cs-hod", "DEPT_ADMIN");
    private final UserDetails admin = user("admin", "ADMIN");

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
        dbmsUnit1 = em.persist(SyllabusTopic.builder().subject(dbms).unitNumber(1).title("Normalization").build());

        a1 = student("a1", "Computer Engineering", "A");
        a2 = student("a2", "Computer Engineering", "A");
        b1 = student("b1", "Computer Engineering", "B");
        m1 = student("m1", "Mechanical Engineering", "A");

        FacultyProfile cs = faculty("prof", "Computer Engineering");
        faculty("mech", "Mechanical Engineering");
        FacultyProfile visiting = faculty("visiting", " ");
        em.persist(FacultySubjectAssignment.builder().facultyProfile(cs).subject(os).division("Div A").build());
        // A deactivated allocation grants nothing.
        em.persist(FacultySubjectAssignment.builder().facultyProfile(cs).subject(dbms).division("Div A").isActive(false).build());
        // A visiting faculty member with no department teaches CS502, where only b1 is enrolled.
        em.persist(FacultySubjectAssignment.builder().facultyProfile(visiting).subject(dbms).division("ALL").build());
        em.persist(SubjectEnrollment.builder().studentProfile(b1).subject(dbms).build());
        em.flush();

        when(departmentScopeService.getUserAuthorizedDepartmentNames("cs-hod")).thenReturn(List.of("Computer Engineering"));
        when(departmentScopeService.isUserAuthorizedForDepartmentName(eq("cs-hod"), anyString()))
                .thenAnswer(inv -> "Computer Engineering".equals(inv.getArgument(1)));
    }

    private StudentProfile student(String username, String branch, String division) {
        User u = em.persist(User.builder().username(username).email(username + "@test.local").passwordHash("x")
                .firstName(username).lastName("Student").build());
        return em.persist(StudentProfile.builder().user(u).rollNumber("R-" + username).branch(branch)
                .currentYearCode("TE").currentSemester(5).division(division)
                .admissionYear(2023).graduationYearExpected(2027).build());
    }

    private FacultyProfile faculty(String username, String dept) {
        User u = em.persist(User.builder().username(username).email(username + "@test.local").passwordHash("x")
                .firstName(username).lastName("Faculty").build());
        return em.persist(FacultyProfile.builder().user(u).employeeCode("EMP-" + username).department(dept)
                .designation("Professor").build());
    }

    private static List<String> rolls(List<FacultyCohortStudentDto> list) {
        return list.stream().map(FacultyCohortStudentDto::getRollNumber).sorted().toList();
    }

    private RecordMarksRequest marks(Subject subject, SyllabusTopic topic, StudentProfile... who) {
        List<StudentMarkEntryDto> entries = java.util.Arrays.stream(who)
                .map(s -> StudentMarkEntryDto.builder().studentProfileId(s.getId()).obtainedMarks(18.0).build())
                .toList();
        return RecordMarksRequest.builder().subjectId(subject.getId()).topicId(topic.getId()).examType("UNIT_TEST_1")
                .maxMarks(20.0).academicYear("AY 2025-2026").entries(entries).build();
    }

    // ------------------------------------------------------------------ roster and subjects

    @Test
    void facultyRosterIsLimitedToAllocatedDivision() {
        assertEquals(List.of("R-a1", "R-a2"), rolls(allocation.getStudentsBySubject(os.getId(), prof)));
    }

    @Test
    void facultyCannotOpenSubjectsTheyAreNotAllocatedTo() {
        // Same department, but the allocation is inactive
        assertThrows(AccessDeniedException.class, () -> allocation.getStudentsBySubject(dbms.getId(), prof));
        // Different department, no allocation
        assertThrows(AccessDeniedException.class, () -> allocation.getStudentsBySubject(os.getId(), mechProf));
        assertThrows(AccessDeniedException.class, () -> allocation.getCourseGradeSheet(dbms.getId(), prof));
        assertThrows(AccessDeniedException.class, () -> allocation.getExistingMarks(dbms.getId(), "UNIT_TEST_1", null, prof));
        assertThrows(AccessDeniedException.class, () -> assignments.getAssignments(dbms.getId(), null, prof));
        assertThrows(AccessDeniedException.class, () -> assignments.getExamTracker(dbms.getId(), "UNIT_TEST_1", null, prof));
    }

    @Test
    void mySubjectsListsOnlyActiveAllocationsWithNoDepartmentFallback() {
        assertEquals(List.of("CS501"), allocation.getMyAssignedSubjects("prof").stream()
                .map(FacultySubjectAssignmentDto::getSubjectCode).toList());
        assertTrue(allocation.getMyAssignedSubjects("mech").isEmpty());
    }

    @Test
    void deptAdminSeesEveryDivisionOfOwnDepartmentOnly() {
        assertEquals(List.of("R-a1", "R-a2", "R-b1"), rolls(allocation.getStudentsBySubject(os.getId(), hod)));
        assertThrows(AccessDeniedException.class, () -> allocation.getStudentsBySubject(thermo.getId(), hod));
    }

    @Test
    void studentsCannotOpenClassRecords() {
        assertThrows(AccessDeniedException.class, () -> allocation.getStudentsBySubject(os.getId(), user("a1", "STUDENT")));
    }

    // ------------------------------------------------------------------ marks

    @Test
    void allocatedFacultyRecordsMarksForOwnClass() {
        Map<String, Object> result = allocation.recordExamMarks(marks(os, osUnit1, a1, a2), prof);
        assertNotNull(result);
        List<ExamAssessmentScore> saved = scores.findAll();
        assertEquals(2, saved.size());
        assertTrue(saved.stream().allMatch(s -> s.getEvaluator() != null && "prof".equals(s.getEvaluator().getUser().getUsername())));
    }

    @Test
    void markSheetWithAnyStudentOutsideTheClassIsRejectedWhole() {
        // b1 is Div B; prof teaches Div A only. Nothing may be saved, not even a1's mark.
        AccessDeniedException ex = assertThrows(AccessDeniedException.class,
                () -> allocation.recordExamMarks(marks(os, osUnit1, a1, b1), prof));
        assertTrue(ex.getMessage().contains("No marks were saved"));
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(os, osUnit1, m1), prof));
        assertEquals(0, scores.count());
    }

    @Test
    void markSheetTopicMustBelongToTheSubject() {
        assertThrows(IllegalArgumentException.class, () -> allocation.recordExamMarks(marks(os, dbmsUnit1, a1), prof));
        assertEquals(0, scores.count());
    }

    @Test
    void onlyAllocatedFacultyEnterMarksButAdminsCanReadGradeSheets() {
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(os, osUnit1, a1), admin));
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(os, osUnit1, a1), hod));
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(dbms, dbmsUnit1, b1), prof));
        assertEquals(0, scores.count());

        assertNotNull(allocation.getCourseGradeSheet(os.getId(), admin));
        assertNotNull(allocation.getCourseGradeSheet(os.getId(), hod));
        assertThrows(AccessDeniedException.class, () -> allocation.getCourseGradeSheet(thermo.getId(), hod));
    }

    @Test
    void existingMarksAreLimitedToTheCallersRoster() {
        allocation.recordExamMarks(marks(os, osUnit1, a1, a2), prof);
        em.persist(ExamAssessmentScore.builder().studentProfile(b1).subject(os).topic(osUnit1).examType("UNIT_TEST_1")
                .maxMarks(20.0).obtainedMarks(10.0).percentage(50.0).build());
        em.flush();

        assertEquals(2, allocation.getExistingMarks(os.getId(), "UNIT_TEST_1", null, prof).size());
        assertEquals(3, allocation.getExistingMarks(os.getId(), "UNIT_TEST_1", null, hod).size());
    }

    // ------------------------------------------------------------------ allocation

    @Test
    void facultyCannotAllocateSubjectsToThemselves() {
        AssignSubjectRequest req = AssignSubjectRequest.builder().facultyUsername("prof").subjectId(dbms.getId())
                .division("Div A").academicYear("AY 2025-2026").build();
        assertThrows(AccessDeniedException.class, () -> allocation.assignSubject(req, prof));
        assertThrows(AccessDeniedException.class, () -> allocation.getStudentsBySubject(dbms.getId(), prof));
    }

    @Test
    void deptAdminAllocatesOnlyWithinOwnDepartmentAndItIsAudited() {
        AssignSubjectRequest other = AssignSubjectRequest.builder().facultyUsername("mech").subjectId(thermo.getId())
                .division("Div A").academicYear("AY 2025-2026").build();
        assertThrows(AccessDeniedException.class, () -> allocation.assignSubject(other, hod));

        AssignSubjectRequest own = AssignSubjectRequest.builder().facultyUsername("prof").subjectId(dbms.getId())
                .division("Div B").academicYear("AY 2025-2026").build();
        assertNotNull(allocation.assignSubject(own, hod));
        verify(auditLogService).record(eq("SUBJECT_ALLOCATED"), anyString(), eq("Computer Engineering"), anyString(),
                anyString(), eq("cs-hod"));

        // The new allocation opens CS502 for its division only.
        assertEquals(List.of("R-b1"), rolls(allocation.getStudentsBySubject(dbms.getId(), prof)));
    }

    // ------------------------------------------------------------------ physical verification

    @Test
    void verificationIsRefusedForStudentsTheCallerDoesNotTeach() {
        assertThrows(AccessDeniedException.class,
                () -> assignments.verifyPhysicalAssignment(null, b1.getId(), os.getId(), "UNIT_TEST_1", null, prof));
        assertThrows(AccessDeniedException.class,
                () -> assignments.verifyPhysicalAssignment(null, m1.getId(), thermo.getId(), "UNIT_TEST_1", null, prof));
        // Nothing was created or awarded on the way.
        assertEquals(0, tasks.count());
        assertEquals(0, ledger.count());
    }

    @Test
    void verificationAwardsPointsOnlyOnce() {
        Map<String, Object> first = assignments.verifyPhysicalAssignment(null, a1.getId(), os.getId(), "UNIT_TEST_1", "Checked", prof);
        assertNotNull(first);
        em.flush();
        em.clear();
        int afterFirst = students.findById(a1.getId()).orElseThrow().getTotalAdvisoryPoints();
        assertEquals(policy.getRemedialPhysicalVerificationPoints(), afterFirst);

        Long taskId = tasks.findAll().get(0).getId();
        assertThrows(IllegalStateException.class, () -> assignments.verifyPhysicalAssignment(taskId, "Again", prof));
        assertThrows(IllegalStateException.class,
                () -> assignments.verifyPhysicalAssignment(null, a1.getId(), os.getId(), "UNIT_TEST_1", "Again", prof));

        assertEquals(afterFirst, students.findById(a1.getId()).orElseThrow().getTotalAdvisoryPoints());
        assertEquals(1, ledger.count());
    }

    // ------------------------------------------------------------------ faculty cohort (risk lists, insights)

    @Test
    void cohortIsOwnDepartmentPlusTaughtStudents() {
        assertEquals(List.of("R-a1", "R-a2", "R-b1"), rolls(facultyService.getCohortStudents("prof")));
        assertEquals(List.of("R-m1"), rolls(facultyService.getCohortStudents("mech")));
    }

    @Test
    void cohortFailsClosedWithoutADepartmentOrProfile() {
        // No department: only the students of the subjects they teach, never the whole institution.
        assertEquals(List.of("R-b1"), rolls(facultyService.getCohortStudents("visiting")));
        assertTrue(facultyService.getCohortStudents("a1").isEmpty());
        assertTrue(facultyService.getCohortStudents("nobody").isEmpty());
        assertTrue(facultyService.getCohortStudents(null).isEmpty());
        assertEquals(4, facultyService.getAllCohortStudents().size());
    }
}
