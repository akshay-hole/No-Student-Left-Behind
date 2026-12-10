package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.dto.QuestionBankRequest;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.DiagnosticQuestionRepository;
import com.no_student_left_behind.backend.repository.DiagnosticQuizRepository;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import com.no_student_left_behind.backend.service.QuestionBankService;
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

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Runs the real QuestionBankService and repositories against a throwaway in-memory H2 database
 * with its own fixtures. Never connects to the live (Neon) database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({QuestionBankService.class, com.no_student_left_behind.backend.service.StaffScopeService.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:nslb_question_bank;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=sa",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class QuestionBankServiceTest {

    @Autowired private QuestionBankService service;
    @Autowired private DiagnosticQuestionRepository questions;
    @Autowired private DiagnosticQuizRepository quizzes;
    @Autowired private TestEntityManager em;

    @MockBean private DepartmentScopeService departmentScopeService;
    @MockBean private AuditLogService auditLogService;

    private Subject os;
    private Subject dbms;
    private Subject thermo;
    private SyllabusTopic osUnit1;
    private SyllabusTopic osUnit2;
    private SyllabusTopic dbmsUnit1;

    private final UserDetails prof = user("prof", "FACULTY");
    private final UserDetails mechProf = user("mech", "FACULTY");
    private final UserDetails hod = user("cs-hod", "DEPT_ADMIN");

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
        osUnit2 = em.persist(SyllabusTopic.builder().subject(os).unitNumber(2).title("Virtual Memory").build());
        dbmsUnit1 = em.persist(SyllabusTopic.builder().subject(dbms).unitNumber(1).title("Normalization").build());
        em.persist(SyllabusTopic.builder().subject(thermo).unitNumber(1).title("Laws of Thermodynamics").build());

        FacultyProfile cs = faculty("prof", "Computer Engineering");
        faculty("mech", "Mechanical Engineering");
        // prof teaches OS only, although DBMS is in the same department
        em.persist(FacultySubjectAssignment.builder().facultyProfile(cs).subject(os).build());
        em.flush();

        when(departmentScopeService.getUserAuthorizedDepartmentNames("cs-hod")).thenReturn(List.of("Computer Engineering"));
        when(departmentScopeService.isUserAuthorizedForDepartmentName(eq("cs-hod"), anyString()))
                .thenAnswer(inv -> "Computer Engineering".equals(inv.getArgument(1)));
    }

    private FacultyProfile faculty(String username, String dept) {
        User u = em.persist(User.builder().username(username).email(username + "@test.local").passwordHash("x")
                .firstName(username).lastName("Test").build());
        return em.persist(FacultyProfile.builder().user(u).employeeCode("EMP-" + username).department(dept)
                .designation("Professor").build());
    }

    private static QuestionBankRequest q(Long topicId, String text) {
        return QuestionBankRequest.builder().topicId(topicId).questionText(text)
                .optionA("one").optionB("two").optionC("three").optionD("four").correctOption("c").build();
    }

    private Long create(Long subjectId, Long topicId, String text) {
        return ((Number) service.create(prof, subjectId, q(topicId, text)).get("id")).longValue();
    }

    // ------------------------------------------------------------------ scope

    @Test
    void facultySeesOnlyAllocatedSubjects() {
        List<Map<String, Object>> subjects = service.listSubjects(prof);
        assertEquals(List.of("CS501"), subjects.stream().map(s -> s.get("code")).toList());
    }

    @Test
    void facultyWithoutAllocationFallsBackToOwnDepartment() {
        assertEquals(List.of("ME501"), service.listSubjects(mechProf).stream().map(s -> s.get("code")).toList());
    }

    @Test
    void facultyCannotManageSubjectTheyDoNotTeach() {
        assertThrows(AccessDeniedException.class, () -> service.getBank(prof, dbms.getId()));
        assertThrows(AccessDeniedException.class, () -> service.create(prof, dbms.getId(), q(dbmsUnit1.getId(), "Q?")));
    }

    @Test
    void deptAdminScopedToOwnDepartments() {
        assertEquals(List.of("CS501", "CS502"), service.listSubjects(hod).stream().map(s -> s.get("code")).toList());
        assertNotNull(service.getBank(hod, dbms.getId()));
        assertThrows(AccessDeniedException.class, () -> service.getBank(hod, thermo.getId()));
    }

    @Test
    void studentsCannotUseTheService() {
        assertThrows(AccessDeniedException.class, () -> service.listSubjects(user("kid", "STUDENT")));
    }

    // ------------------------------------------------------------------ create / update

    @Test
    void createBuildsDiagnosticQuizAndServesQuestionToStudents() {
        Long id = create(os.getId(), osUnit1.getId(), "Which scheduler minimises waiting time?");

        DiagnosticQuiz quiz = quizzes.findBySubjectId(os.getId()).get(0);
        assertTrue(quiz.getIsActive());
        assertEquals(1, quiz.getTotalQuestions());
        assertEquals("TE", quiz.getTargetYearCode());
        assertEquals(List.of(id), questions.findByQuizId(quiz.getId()).stream().map(DiagnosticQuestion::getId).toList());
        assertEquals("C", questions.findById(id).orElseThrow().getCorrectOption());
        assertEquals("prof", questions.findById(id).orElseThrow().getCreatedBy());
    }

    @Test
    void rejectsTopicFromAnotherSubjectAndInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.create(hod, os.getId(), q(dbmsUnit1.getId(), "Q?")));
        QuestionBankRequest bad = q(osUnit1.getId(), "Q?");
        bad.setOptionB("ONE");
        assertThrows(IllegalArgumentException.class, () -> service.create(prof, os.getId(), bad));
    }

    @Test
    void rejectsDuplicateQuestionIgnoringCaseAndSpacing() {
        create(os.getId(), osUnit1.getId(), "What is a page fault?");
        assertThrows(IllegalArgumentException.class,
                () -> service.create(prof, os.getId(), q(osUnit2.getId(), "  what is a   PAGE fault? ")));
    }

    @Test
    void updateChangesTopicAndAnswer() {
        Long id = create(os.getId(), osUnit1.getId(), "What is thrashing?");
        QuestionBankRequest edit = q(osUnit2.getId(), "What is thrashing in paging?");
        edit.setCorrectOption("D");
        edit.setDifficulty("hard");
        Map<String, Object> dto = service.update(hod, id, edit);

        assertEquals(osUnit2.getId(), dto.get("topicId"));
        assertEquals("D", dto.get("correctOption"));
        assertEquals("HARD", dto.get("difficulty"));
        assertEquals("cs-hod", dto.get("updatedBy"));
    }

    // ------------------------------------------------------------------ archive

    @Test
    void archivedQuestionsAreNeverServedAndEmptyQuizIsHidden() {
        Long id = create(os.getId(), osUnit1.getId(), "Define a context switch.");
        DiagnosticQuiz quiz = quizzes.findBySubjectId(os.getId()).get(0);

        service.setActive(prof, id, false);
        assertTrue(questions.findByQuizId(quiz.getId()).isEmpty());
        assertTrue(questions.findByTopicId(osUnit1.getId()).isEmpty());
        assertTrue(questions.findByQuizSubjectId(os.getId()).isEmpty());
        assertFalse(quizzes.findById(quiz.getId()).orElseThrow().getIsActive());

        Map<String, Object> bank = service.getBank(prof, os.getId());
        assertEquals(0L, bank.get("activeQuestions"));
        assertEquals(1L, bank.get("archivedQuestions"));

        service.setActive(prof, id, true);
        assertEquals(1, questions.findByQuizId(quiz.getId()).size());
        assertTrue(quizzes.findById(quiz.getId()).orElseThrow().getIsActive());
    }

    // ------------------------------------------------------------------ CSV import

    @Test
    void csvImportIsAllOrNothingAndResolvesTopics() {
        String bad = "topic,question,option_a,option_b,option_c,option_d,correct,explanation,difficulty\n"
                + "1,Good row,a,b,c,d,A,,\n"
                + "Unknown Topic,Bad row,a,b,c,d,Z,,\n";
        Map<String, Object> dry = service.importCsv(prof, os.getId(), bad, false);
        assertEquals(0, dry.get("imported"));
        assertEquals(1, dry.get("errorRows"));
        assertTrue(questions.findByQuizSubjectId(os.getId()).isEmpty(), "nothing saved when any row is invalid");

        String good = "Unit 2,\"Which, of these, causes thrashing?\",a,b,c,d,b,Too little RAM,EASY\n"
                + "process scheduling,Round robin uses a?,queue,stack,heap,tree,A,,\n";
        Map<String, Object> preview = service.importCsv(prof, os.getId(), good, true);
        assertEquals(0, preview.get("imported"));
        assertEquals(2, preview.get("validRows"));
        assertTrue(questions.findByQuizSubjectId(os.getId()).isEmpty(), "dry run saves nothing");

        Map<String, Object> done = service.importCsv(prof, os.getId(), good, false);
        assertEquals(2, done.get("imported"));
        assertEquals(1, questions.findByTopicId(osUnit2.getId()).size());
        assertEquals(1, questions.findByTopicId(osUnit1.getId()).size());

        Map<String, Object> again = service.importCsv(prof, os.getId(), good, false);
        assertEquals(2, again.get("errorRows"), "re-importing the same file is rejected as duplicates");
    }
}
