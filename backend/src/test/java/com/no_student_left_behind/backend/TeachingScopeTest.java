package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.AssignSubjectRequest;
import com.no_student_left_behind.backend.dto.TaskWork.Create;
import com.no_student_left_behind.backend.dto.TaskWork.Decision;
import org.springframework.mock.web.MockMultipartFile;
import com.no_student_left_behind.backend.dto.CreateAssessmentSchemeRequest;
import com.no_student_left_behind.backend.dto.CreateAssessmentComponentRequest;
import com.no_student_left_behind.backend.service.impl.AssessmentSchemeServiceImpl;
import com.no_student_left_behind.backend.dto.SemesterAcademicRecordDto;
import com.no_student_left_behind.backend.dto.StudentLongitudinalHistoryDto;
import com.no_student_left_behind.backend.dto.StudentCourseMarksDto;
import com.no_student_left_behind.backend.service.AttendanceService;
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
@Import({com.no_student_left_behind.backend.service.AllocationManagement.class, com.no_student_left_behind.backend.service.ClassInsights.class, com.no_student_left_behind.backend.service.TaskWorkflow.class, AssessmentSchemeServiceImpl.class, AttendanceService.class, TeachingScopeService.class, StaffScopeService.class, TeachingAllocationServiceImpl.class,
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

    @Autowired private com.no_student_left_behind.backend.service.ClassInsights insights;
    @Autowired private com.no_student_left_behind.backend.service.AllocationManagement manager;
    @Autowired private AttendanceService attendance;
    @Autowired private com.no_student_left_behind.backend.service.TaskWorkflow workflow;
    @Autowired private AssessmentSchemeServiceImpl schemes;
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

        var scheme = em.persist(AssessmentScheme.builder().subject(os).schemeName("Midterm").build());
        var component = em.persist(AssessmentComponent.builder().scheme(scheme).displayName("Test")
                .componentCode("UNIT_TEST_1").maxRawMarks(java.math.BigDecimal.valueOf(20))
                .weightagePercent(java.math.BigDecimal.valueOf(100))
                .passingMarks(java.math.BigDecimal.valueOf(8)).build());
        scheme.getComponents().add(component);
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
    void systemAdminAndUnassignedFacultyCannotEnterMarks() {
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(os, osUnit1, a1), admin));
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(thermo, dbmsUnit1, m1), hod));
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
        var request = marks(os, osUnit1, a1);
        request.getEntries().getFirst().setObtainedMarks(4d);
        allocation.recordExamMarks(request, prof);
        var id = tasks.findAll().getFirst().getId();
        assertThrows(IllegalStateException.class, () -> assignments.verifyPhysicalAssignment(id, "Checked", prof));
        assignments.markAssignmentSubmittedByStudent(id, "Notebook handed to professor", "a1");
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

    @Test
    void repeatedLowMarkOnlyCreatesOneDrill() {
        var request = marks(os, osUnit1, a1);
        request.getEntries().getFirst().setObtainedMarks(5d);
        allocation.recordExamMarks(request, prof);
        allocation.recordExamMarks(request, prof);
        assertEquals(1, tasks.count());
    }


    @Autowired private com.no_student_left_behind.backend.repository.SubjectEnrollmentRepository enrollments;

    @Test
    void requiredEnrollmentRepairsPartialRostersOnceAndPreservesHistory() {
        var elective = em.persist(Subject.builder().semester(os.getSemester()).category("ELECTIVE")
                .code("CS503").name("Robotics").department("Computer Engineering").build());
        enrollments.enrollRequired("Computer Engineering", 5);
        enrollments.enrollRequired("Computer Engineering", 5);
        assertEquals(3, enrollments.findBySubjectId(os.getId()).size());
        assertEquals(3, enrollments.findBySubjectId(dbms.getId()).size());
        assertTrue(enrollments.findBySubjectId(elective.getId()).isEmpty());
        var actor = new AttendanceService.Actor("admin", true, false, null);
        assertEquals(2, ((List<?>) attendance.getRegister(actor, os.getId(), "A", null, null).get("students")).size());
        a1.setCurrentSemester(6);
        assertEquals(1, ((List<?>) attendance.getRegister(actor, os.getId(), "A", null, null).get("students")).size());
        assertEquals(List.of("R-a2"), rolls(allocation.getStudentsBySubject(os.getId(), prof)));
        assertTrue(enrollments.findByStudentProfileIdAndSubjectId(a1.getId(), os.getId()).isPresent());
    }

    @Test
    void classAverageExcludesPendingStudents() {

        em.persist(ExamAssessmentScore.builder().studentProfile(a1).subject(os).topic(osUnit1).examType("UNIT_TEST_1")
                .status("SUBMITTED").maxMarks(20d).obtainedMarks(9d).percentage(45d).build());
        em.flush();
        var sheet = allocation.getCourseGradeSheet(os.getId(), prof);
        assertEquals(2, sheet.getTotalStudents());
        assertEquals(1, sheet.getEvaluatedStudents());
        assertEquals(45d, sheet.getClassAverage());
        assertEquals("C", sheet.getRows().getFirst().getGrade());
        assertEquals("Cleared CIE", sheet.getRows().getFirst().getStanding());
    }


    @Test
    void careerEvidenceKeepsRecordedZeroAndPriorTermsOnlyThroughCurrentSemester() {
        var previous = StudentCourseMarksDto.builder().assessmentStatus("RECORDED").overallPercentage(87d).build();
        var current = StudentCourseMarksDto.builder().assessmentStatus("RECORDED").overallPercentage(0d).build();
        var pending = StudentCourseMarksDto.builder().assessmentStatus("PENDING").build();
        var history = StudentLongitudinalHistoryDto.builder().currentSemester(5).semesters(List.of(
                SemesterAcademicRecordDto.builder().semesterNumber(4).courses(List.of(previous)).build(),
                SemesterAcademicRecordDto.builder().semesterNumber(5).courses(List.of(current, pending)).build(),
                SemesterAcademicRecordDto.builder().semesterNumber(6).courses(List.of(previous)).build())).build();
        when(studentAcademicService.getLongitudinalHistory("a1", null)).thenReturn(history);
        assertEquals(List.of(previous, current), allocation.getCareerTranscript("a1", null).getCourses());
    }


    @Test
    void publishedComponentControlsMarkEntryAndTracker() {
        var scheme = em.persist(AssessmentScheme.builder().subject(os).schemeName("Studio").build());
        var component = em.persist(AssessmentComponent.builder().scheme(scheme).displayName("Design review")
                .componentCode("STUDIO_REVIEW").maxRawMarks(java.math.BigDecimal.valueOf(37))
                .weightagePercent(java.math.BigDecimal.valueOf(100)).passingMarks(java.math.BigDecimal.TEN).build());
        scheme.getComponents().add(component);
        em.flush();
        var request = marks(os, osUnit1, a1);
        assertThrows(IllegalArgumentException.class, () -> allocation.recordExamMarks(request, prof));
        request.setExamType("STUDIO_REVIEW");
        assertThrows(IllegalArgumentException.class, () -> allocation.recordExamMarks(request, prof));
        request.setMaxMarks(null);
        allocation.recordExamMarks(request, prof);
        var row = allocation.getCourseGradeSheet(os.getId(), prof).getRows().getFirst();
        assertEquals(37d, row.getMaxTotal());
        assertEquals("Design review", row.getComponents().getFirst().getDisplayName());
        enrollments.enrollRequired("Computer Engineering", 5);
        var tracker = assignments.getExamTracker(os.getId(), "STUDIO_REVIEW", null, prof);
        assertEquals("Design review", tracker.getFirst().getAssessmentComponentName());
        assertEquals(37d, tracker.getFirst().getMaxMarks());
    }


    @Test
    void newSchemeStartsEmptyAndTracksActiveMarksInTheDatabase() {
        var scheme = schemes.createScheme(CreateAssessmentSchemeRequest.builder()
                .subjectId(dbms.getId()).schemeName("Studio").academicYear("2026-27")
                .overallPassingPercentage(java.math.BigDecimal.valueOf(45))
                .remediationThresholdPercentage(java.math.BigDecimal.valueOf(67)).build(), "admin");
        assertTrue(scheme.getComponents().isEmpty());
        assertEquals(0, scheme.getTotalMaxMarks().signum());
        var request = CreateAssessmentComponentRequest.builder().componentCode("portfolio")
                .displayName("Portfolio").category("SUMMATIVE").maxRawMarks(java.math.BigDecimal.valueOf(43))
                .weightagePercent(java.math.BigDecimal.valueOf(100)).passingMarks(java.math.BigDecimal.valueOf(18)).build();
        var component = schemes.addComponent(scheme.getId(), request, "admin");
        em.flush();
        em.clear();
        assertEquals(43d, em.find(AssessmentScheme.class, scheme.getId()).getTotalMaxMarks().doubleValue());
        assertEquals("PORTFOLIO", schemes.getPublishedSchemeForSubject(dbms.getId()).getComponents().getFirst().getComponentCode());
        schemes.deleteComponent(component.getId(), "admin");
        em.flush();
        em.clear();
        assertEquals(0, em.find(AssessmentScheme.class, scheme.getId()).getTotalMaxMarks().signum());
    }


    private Create work(StudentProfile student, String mode) {
        return new Create(student.getId(), os.getId(), osUnit1.getId(), "Explain scheduling", "Show the steps",
                "Practice", "HIGH", java.time.LocalDate.now().plusDays(2), 12, mode, "FIFO");
    }

    @Test
    void evidenceIsPrivateAndOnlyTheLatestSubmissionCanBeApproved() {
        assertThrows(AccessDeniedException.class, () -> workflow.assign(work(b1, "FILE"), prof));
        Long id = workflow.assign(work(a1, "FILE"), prof);
        assertThrows(AccessDeniedException.class, () -> workflow.start(id, "a2"));
        assertThrows(AccessDeniedException.class, () -> workflow.board(os.getId(), mechProf));
        workflow.start(id, "a1");
        var bytes = "%PDF-1.7 test".getBytes();
        var proof = new MockMultipartFile("file", "my.pdf", "application/pdf", bytes);
        assertThrows(IllegalArgumentException.class, () -> workflow.submit(id, "a1", "no proof", null, null));
        assertThrows(IllegalArgumentException.class, () -> workflow.submit(id, "a1", "", null,
                new MockMultipartFile("file", "fake.pdf", "application/pdf", "fake".getBytes())));
        workflow.submit(id, "a1", "first", null, proof);
        em.flush();
        em.clear();
        Long first = workflow.board(os.getId(), prof).getFirst().history().getFirst().id();
        assertArrayEquals(bytes, workflow.download(first, prof).getContent());
        assertArrayEquals(bytes, workflow.download(first, user("a1", "STUDENT")).getContent());
        assertThrows(AccessDeniedException.class, () -> workflow.download(first, mechProf));
        assertThrows(AccessDeniedException.class, () -> workflow.download(first, user("a2", "STUDENT")));
        assertThrows(IllegalArgumentException.class, () -> assignments.verifyPhysicalAssignment(id, "Checked", prof));
        workflow.decide(id, new Decision("RETURN", "Include waiting time", first), prof);
        assertEquals("NEEDS_REVISION", workflow.mine("a1").getFirst().status());
        assertEquals(0, ledger.count());
        workflow.submit(id, "a1", "second", null, proof);
        Long second = workflow.mine("a1").getFirst().history().getFirst().id();
        assertNotEquals(first, second);
        assertThrows(IllegalStateException.class, () -> workflow.decide(id, new Decision("APPROVE", "Old", first), prof));
        var approval = new Decision("APPROVE", "Corrected", second);
        workflow.decide(id, approval, prof);
        assertThrows(IllegalStateException.class, () -> workflow.decide(id, approval, prof));
        assertThrows(IllegalStateException.class, () -> workflow.submit(id, "a1", "third", null, proof));
        assertEquals(1, ledger.count());
        assertEquals(12, students.currentPoints(a1.getId()));
        assertEquals("COMPLETED", workflow.mine("a1").getFirst().status());
    }

    @Test
    void quizChecksAnswersAndRecordsRetriesWithoutDoubleCredit() {
        Long id = workflow.assign(work(a1, "QUIZ"), prof);
        workflow.submit(id, "a1", "LIFO", null, null);
        assertEquals("NEEDS_REVISION", workflow.mine("a1").getFirst().status());
        assertEquals(0, ledger.count());
        workflow.submit(id, "a1", "fifo", null, null);
        assertEquals("COMPLETED", workflow.mine("a1").getFirst().status());
        assertEquals(1, ledger.count());
    }

    @Test
    void overdueWorkSupportsFollowUpAndRequiresHttpsForLinks() {
        Long id = workflow.assign(work(a1, "LINK"), prof);
        var escalation = new Decision("ESCALATE", "Please attend office hours", null);
        assertThrows(IllegalStateException.class, () -> workflow.decide(id, escalation, prof));
        tasks.findById(id).orElseThrow().setDueDate(java.time.LocalDate.now().minusDays(1));
        workflow.decide(id, new Decision("REMIND", "Still due", null), prof);
        workflow.decide(id, escalation, prof);
        var item = workflow.mine("a1").getFirst();
        assertTrue(item.overdue());
        assertEquals("ESCALATE", item.history().getFirst().action());
        assertEquals(1, workflow.escalations(hod).size());
        assertTrue(workflow.escalations(user("other-hod", "DEPT_ADMIN")).isEmpty());
        assertThrows(AccessDeniedException.class, () -> workflow.escalations(prof));
        assertThrows(IllegalArgumentException.class, () -> workflow.submit(id, "a1", "", "file:///report", null));
        workflow.submit(id, "a1", "", "https://example.org/report", null);
        assertFalse(workflow.mine("a1").getFirst().overdue());
        assertTrue(workflow.escalations(hod).isEmpty());
    }


    @Test
    void historicalLowScoreGetsAPersistentTaskOnlyAtHandIn() {
        enrollments.enrollRequired("Computer Engineering", 5);
        em.persist(ExamAssessmentScore.builder().studentProfile(a1).subject(os).topic(osUnit1)
                .examType("UNIT_TEST_1").maxMarks(20d).obtainedMarks(6d).percentage(30d).status("SUBMITTED").build());
        em.flush();
        assertEquals(0, tasks.count());
        workflow.handInExam(os.getId(), "UNIT_TEST_1", "Lab notebook handed in today", "a1");
        var item = workflow.mine("a1").getFirst();
        assertEquals("SUBMITTED_FOR_REVIEW", item.status());
        assertNotNull(item.id());
        assertEquals(1, tasks.count());
        assertThrows(IllegalStateException.class,
                () -> workflow.handInExam(os.getId(), "UNIT_TEST_1", "Duplicate", "a1"));
    }


    private ExamAssessmentScore observation(StudentProfile student, int daysAgo, double pct) {
        return em.persist(ExamAssessmentScore.builder().subject(os).studentProfile(student).topic(osUnit1)
                .examType("UNIT_TEST_1").examDate(java.time.LocalDate.now().minusDays(daysAgo))
                .obtainedMarks(pct / 5).maxMarks(20d).percentage(pct).build());
    }

    @Test
    void insightsCountLearnersOnceAndBacktestOnlyPriorExamDays() {
        observation(a1, 4, 60);
        observation(a1, 3, 30);
        observation(a1, 2, 20);
        observation(a2, 2, 90);
        observation(b1, 2, 5);
        observation(a1, 1, 90).setStatus("PENDING");
        observation(a1, 1, 95).setIsExempt(true);
        observation(a1, 1, 100).setExamType("RETIRED");
        var report = insights.report(os.getId(), null, prof);
        assertEquals(2, report.students().size());
        var first = report.students().get(0);
        assertEquals(a1.getId(), first.id());
        assertEquals("High", first.risk());
        assertEquals(30d, first.forecast(), 0.001);
        assertEquals(3, first.gaps().get(0).consecutiveLows());
        assertEquals(1, report.predictionsChecked());
        assertEquals(20d, report.meanAbsoluteError(), 0.001);
        assertEquals(2, report.topics().get(0).assessed());
        assertEquals(1, report.topics().get(0).repeated());
        assertEquals(55d, report.topics().get(0).average());
        assertNull(report.students().get(1).forecast());
        assertThrows(AccessDeniedException.class, () -> insights.report(os.getId(), b1.getId(), prof));
        assertThrows(AccessDeniedException.class, () -> insights.report(dbms.getId(), null, prof));
    }

    @Test
    void successfulReassessmentClearsGapAndAbsenceDoesNotCountAsZero() {
        observation(a1, 2, 20);
        observation(a2, 1, 0).setStatus("ABSENT");
        em.persist(ReassessmentRecord.builder().studentProfile(a1).subject(os).topic(osUnit1)
                .preScore(20d).postScore(80d).deltaImprovement(60d).build());
        var report = insights.report(os.getId(), null, prof);
        assertEquals(1, report.topics().get(0).assessed());
        assertEquals(0, report.topics().get(0).below());
        assertEquals(80d, report.topics().get(0).average());
        assertEquals("Review", report.students().get(0).risk());
        assertEquals(0, report.students().get(0).examDays());
        assertTrue(report.students().stream().allMatch(s -> s.gaps().isEmpty()));
    }


    @Test
    void lowAttendanceOnlyFlagsAfterMinimumSessions() {
        for (int i = 1; i <= policy.getAttendanceAlertMinSessions(); i++) {
            var session = em.persist(AttendanceSession.builder().subject(os).division("A")
                    .sessionDate(java.time.LocalDate.now().minusDays(i)).lectureSlot(1).markingMode("MANUAL")
                    .totalStudents(1).presentCount(0).recordedBy("prof").build());
            em.persist(AttendanceRecord.builder().session(session).studentProfile(a1).status("ABSENT").build());
            var student = insights.report(os.getId(), a1.getId(), prof).students().get(0);
            assertEquals(i < policy.getAttendanceAlertMinSessions() ? "Insufficient data" : "High", student.risk());
            assertNull(student.forecast());
        }
    }


    private AssignSubjectRequest allocate(String teacher, Subject subject, String division) {
        return AssignSubjectRequest.builder().facultyUsername(teacher).subjectId(subject.getId())
                .division(division).academicYear("2025-26").build();
    }

    @Test
    void boardScopesBothEndsOfAnEditAndFiltersInactiveAssignments() {
        var board = manager.board(hod);
        assertEquals(2, board.courses().size());
        assertTrue(board.courses().stream().allMatch(c -> c.department().equals("Computer Engineering")));
        assertEquals(List.of("prof"), board.teachers().stream().map(f -> f.username()).toList());
        assertEquals(2, board.rows().size());
        assertTrue(board.years().contains("AY 2025-2026"));
        assertTrue(board.courses().stream().anyMatch(c -> c.divisions().containsAll(List.of("A", "B"))));
        assertThrows(AccessDeniedException.class, () -> manager.board(prof));
        var external = manager.save(null, allocate("mech", thermo, "A"), admin);
        assertThrows(AccessDeniedException.class, () -> manager.remove(external.getId(), hod));
        assertThrows(AccessDeniedException.class, () -> manager.save(external.getId(), allocate("prof", os, "B"), hod));
        assertThrows(AccessDeniedException.class, () -> manager.save(null, allocate("mech", os, "B"), hod));
    }

    @Test
    void editReassignRemoveAndReactivateChangeOfficialClassAccess() {
        var original = allocation.getMyAssignedSubjects("prof").get(0);
        Long id = original.getAssignmentId();
        var edited = manager.save(id, allocate("prof", os, "B"), hod);
        assertEquals(List.of("R-b1"), rolls(allocation.getStudentsBySubject(os.getId(), prof)));
        var moved = manager.save(edited.getId(), allocate("mech", os, "B"), admin);
        assertTrue(allocation.getMyAssignedSubjects("prof").isEmpty());
        assertThrows(AccessDeniedException.class, () -> allocation.getStudentsBySubject(os.getId(), prof));
        assertThrows(AccessDeniedException.class, () -> attendance.getRegister(attendance.actor(prof), os.getId(), "B", null, null));
        assertEquals(List.of("R-b1"), rolls(allocation.getStudentsBySubject(os.getId(), mechProf)));
        manager.remove(moved.getId(), admin);
        assertTrue(allocation.getMyAssignedSubjects("mech").isEmpty());
        assertThrows(IllegalStateException.class, () -> manager.remove(moved.getId(), admin));
        assertEquals(id, manager.save(null, allocate("prof", os, "A"), hod).getId());
        assertEquals(2, allocation.getStudentsBySubject(os.getId(), prof).size());
        verify(auditLogService).record(eq("SUBJECT_REASSIGNED"), anyString(), anyString(), anyString(), anyString(), eq("admin"));
        verify(auditLogService).record(eq("ALLOCATION_REMOVED"), anyString(), anyString(), anyString(), anyString(), eq("admin"));
    }

    @Test
    void rejectEquivalentAndOverlappingAllocationsWithoutRemovingExistingAccess() {
        assertThrows(IllegalStateException.class, () -> manager.save(null, allocate("prof", os, "a"), admin));
        assertThrows(IllegalStateException.class, () -> allocation.assignSubject(allocate("prof", os, "ALL"), hod));
        var second = manager.save(null, allocate("prof", os, "B"), admin);
        assertThrows(IllegalStateException.class, () -> manager.save(second.getId(), allocate("prof", os, "Div A"), admin));
        assertTrue(second.getIsActive());
        assertEquals(2, allocation.getMyAssignedSubjects("prof").size());
        var next = allocate("prof", os, "A");
        next.setAcademicYear("AY 2026-2027");
        assertNotNull(manager.save(null, next, admin));
    }


    @Test
    void crossDepartmentAllocationsOnlyExtendTheCohortForTheirDivision() {
        em.persist(SubjectEnrollment.builder().subject(os).studentProfile(a1).build());
        em.persist(SubjectEnrollment.builder().subject(os).studentProfile(b1).build());
        var access = manager.save(null, allocate("mech", os, "Div A"), admin);
        assertEquals(List.of("R-a1", "R-m1"), rolls(facultyService.getCohortStudents("mech")));
        manager.remove(access.getId(), admin);
        assertEquals(List.of("R-m1"), rolls(facultyService.getCohortStudents("mech")));
    }


    @Test
    void departmentAdminEntersMarksForOwnDivisionsWithoutFacultyProfile() {
        assertEquals(2, allocation.departmentMarkSubjects(hod).size());
        assertThrows(AccessDeniedException.class, () -> allocation.departmentMarkSubjects(prof));
        var request = marks(os, osUnit1, a1, b1);
        request.getEntries().getFirst().setObtainedMarks(4d);
        allocation.recordExamMarks(request, hod);
        assertEquals(2, scores.count());
        assertEquals(1, tasks.count());
        assertTrue(scores.findAll().stream().allMatch(s -> s.getEvaluator() == null));
        verify(auditLogService).record(eq("MARKS_RECORDED"), anyString(), eq("Computer Engineering"),
                anyString(), anyString(), eq("cs-hod"));
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(os, osUnit1, a2, m1), hod));
        assertEquals(2, scores.count());
    }

    @Test
    void dualRoleDoesNotGrantAccessOutsideDepartmentOrAssignedDivision() {
        var dual = user("prof", "DEPT_ADMIN", "FACULTY");
        allocation.recordExamMarks(marks(os, osUnit1, a1), dual);
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(os, osUnit1, b1), dual));
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(dbms, dbmsUnit1, b1), dual));
        assertThrows(AccessDeniedException.class, () -> allocation.recordExamMarks(marks(os, osUnit1, a1), user("prof", "DEPT_ADMIN")));
        assertEquals(1, scores.count());
    }


    @Test
    void generalUploadDistributesOnlyToAllocatedRosterAndKeepsReviewHistory() {
        var request = com.no_student_left_behind.backend.dto.FacultyAssignmentUploadRequest.builder()
                .subjectId(os.getId()).assignmentType("GENERAL").title("Scheduling lab")
                .description("Submit a timeline").questions(List.of("Compute waiting time", "Explain fairness"))
                .pointsReward(12).dueDate(java.time.LocalDate.now().plusDays(3)).build();
        assertThrows(AccessDeniedException.class, () -> assignments.uploadAssignment(request, mechProf));
        var posted = assignments.uploadAssignment(request, prof);
        assertEquals(2, posted.getAssignedStudentsCount());
        assertTrue(workflow.mine("b1").isEmpty());
        assertTrue(workflow.mine("m1").isEmpty());
        assertTrue(workflow.unpublished(os.getId(), prof).isEmpty());
        var first = workflow.mine("a1").getFirst();
        var second = workflow.mine("a2").getFirst();
        assertEquals(posted.getId(), first.assignmentId());
        assertEquals(first.assignmentId(), second.assignmentId());
        assertNotEquals(first.id(), second.id());
        assertEquals("GENERAL_ASSIGNMENT", first.category());
        assertEquals("FILE", first.mode());
        assertEquals(request.getDueDate(), first.dueDate());
        assertEquals(request.getQuestions(), first.questions());
        assertEquals("ASSIGNED", first.history().getFirst().action());
        var file = new MockMultipartFile("file", "lab.pdf", "application/pdf", "%PDF-1.4 test".getBytes());
        workflow.submit(first.id(), "a1", "Draft", null, file);
        var submission = workflow.mine("a1").getFirst().history().getFirst().id();
        var begin = new Decision("BEGIN_REVIEW", null, submission);
        workflow.decide(first.id(), begin, prof);
        workflow.decide(first.id(), begin, prof);
        var reviewing = workflow.mine("a1").getFirst();
        assertEquals("UNDER_REVIEW", reviewing.status());
        assertEquals(1, reviewing.history().stream().filter(e -> e.action().equals("REVIEW_STARTED")).count());
        assertThrows(IllegalStateException.class, () -> workflow.submit(first.id(), "a1", "Duplicate", null, file));
        workflow.decide(first.id(), new Decision("RETURN", "Explain fairness", submission), prof);
        assertEquals("NEEDS_REVISION", workflow.mine("a1").getFirst().status());
        workflow.submit(first.id(), "a1", "Revision", null, file);
        var revision = workflow.mine("a1").getFirst();
        assertEquals("SUBMITTED_FOR_REVIEW", revision.status());
        assertThrows(IllegalStateException.class, () -> workflow.decide(first.id(), begin, prof));
        workflow.decide(first.id(), new Decision("APPROVE", "Good work", revision.history().getFirst().id()), prof);
        assertEquals("COMPLETED", workflow.mine("a1").getFirst().status());
        assertEquals("PENDING", workflow.mine("a2").getFirst().status());
        assertEquals(1, assignments.getAssignments(os.getId(), "GENERAL", prof).getFirst().getCompletedCount());
    }

    @Test
    void previousUploadsNeedDeliberatePublicationByTheirTeacher() {
        var teacher = em.getEntityManager().createQuery(
                "select f from FacultyProfile f where f.user.username = 'prof'", FacultyProfile.class).getSingleResult();
        var legacy = em.persist(FacultyAssignment.builder().subject(os).facultyProfile(teacher)
                .assignmentType("GENERAL").title("Earlier lab").questionsJson("Question one\nQuestion two").build());
        var other = faculty("staffTwo", "Computer Engineering");
        em.persist(FacultySubjectAssignment.builder().facultyProfile(other).subject(os).division("A").build());
        var coTeacher = user("staffTwo", "FACULTY");
        var input = new com.no_student_left_behind.backend.dto.TaskWork.Publish(java.time.LocalDate.now().plusDays(1), "LINK");
        assertTrue(workflow.mine("a1").isEmpty());
        assertTrue(workflow.unpublished(os.getId(), coTeacher).isEmpty());
        assertEquals(2, workflow.unpublished(os.getId(), prof).getFirst().questions().size());
        assertThrows(AccessDeniedException.class, () -> workflow.publishGeneral(legacy.getId(), input, coTeacher));
        assertEquals(2, workflow.publishGeneral(legacy.getId(), input, prof));
        assertThrows(IllegalStateException.class, () -> workflow.publishGeneral(legacy.getId(), input, prof));
        assertEquals(1, workflow.mine("a1").size());
        assertEquals("LINK", workflow.mine("a1").getFirst().mode());
        assertTrue(workflow.unpublished(os.getId(), prof).isEmpty());
    }
}
