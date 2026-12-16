package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.StudentImportResult;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.StudentProfileRepository;
import com.no_student_left_behind.backend.repository.UserRepository;
import com.no_student_left_behind.backend.service.AccountService;
import com.no_student_left_behind.backend.service.AuditLogService;
import com.no_student_left_behind.backend.service.DepartmentScopeService;
import com.no_student_left_behind.backend.service.StudentImportRules;
import com.no_student_left_behind.backend.service.StudentImportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Runs the real StudentImportService and AccountService against a throwaway in-memory H2
 * database with its own fixtures. Never connects to the live (Neon) database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({StudentImportService.class, AccountService.class, InstitutionalPolicyProperties.class, StudentImportServiceTest.FastCrypto.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:nslb_student_import;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=sa",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class StudentImportServiceTest {

    @TestConfiguration
    static class FastCrypto {
        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder(4); // minimum cost keeps the test fast
        }
    }

    @Autowired private StudentImportService importService;
    @Autowired private AccountService accountService;
    @Autowired private UserRepository users;
    @Autowired private StudentProfileRepository profiles;
    @Autowired private PasswordEncoder encoder;
    @Autowired private TestEntityManager em;

    @MockBean private DepartmentScopeService departmentScopeService;
    @MockBean private AuditLogService auditLogService;

    private final UserDetails admin = user("root", "ADMIN");
    private final UserDetails hod = user("cs-hod", "DEPT_ADMIN");

    private static final String HEADER = StudentImportRules.TEMPLATE_HEADER + "\n";

    private static UserDetails user(String name, String... roles) {
        return org.springframework.security.core.userdetails.User.withUsername(name).password("x").roles(roles).build();
    }

    @BeforeEach
    void fixtures() {
        em.persist(Department.builder().name("Computer Engineering").code("COMP").build());
        em.persist(Department.builder().name("Mechanical Engineering").code("MECH").build());
        Role student = em.persist(Role.builder().name(RoleName.ROLE_STUDENT).build());
        User taken = em.persist(User.builder().username("taken").email("taken@college.edu").passwordHash("x")
                .firstName("Old").lastName("Student").roles(new java.util.HashSet<>(java.util.Set.of(student))).build());
        em.persist(StudentProfile.builder().user(taken).rollNumber("24CS0001").branch("Computer Engineering")
                .currentYearCode("TE").currentSemester(5).division("A").admissionYear(2024).graduationYearExpected(2028)
                .totalAdvisoryPoints(0).build());
        em.flush();
        when(departmentScopeService.getUserAuthorizedDepartmentNames("cs-hod")).thenReturn(List.of("Computer Engineering"));
    }

    private static final String TWO_STUDENTS = HEADER
            + "Asha,Patil,asha@college.edu,24CS1001,COMP,TE,5,A,\n"
            + "\"Ravi\",D'Souza,ravi@college.edu,24ME2001,Mechanical Engineering,SE,3,B,\n";

    @Test
    void dryRunValidatesWithoutSaving() {
        long before = users.count();
        StudentImportResult r = importService.importCsv(admin, TWO_STUDENTS, true);
        assertEquals(List.of(), r.getFileErrors());
        assertEquals(2, r.getValidRows());
        assertEquals(0, r.getErrorRows());
        assertEquals(0, r.getImported());
        assertEquals(List.of(), r.getCredentials());
        assertEquals(before, users.count());
    }

    @Test
    void importCreatesStudentsWhoMustChangeTheirPassword() {
        StudentImportResult r = importService.importCsv(admin, TWO_STUDENTS, false);
        assertEquals(2, r.getImported());
        assertEquals(2, r.getCredentials().size());
        em.flush();
        em.clear();

        StudentImportResult.Credential asha = r.getCredentials().get(0);
        User u = users.findByUsernameWithRoles("24cs1001").orElseThrow();
        assertEquals("asha@college.edu", u.getEmail());
        assertTrue(Boolean.TRUE.equals(u.getPasswordChangeRequired()));
        assertTrue(encoder.matches(asha.getTemporaryPassword(), u.getPasswordHash()));
        assertNotEquals(asha.getTemporaryPassword(), u.getPasswordHash());
        assertEquals(List.of(RoleName.ROLE_STUDENT), u.getRoles().stream().map(Role::getName).toList());

        StudentProfile p = profiles.findByRollNumber("24CS1001").orElseThrow();
        assertEquals("Computer Engineering", p.getBranch());
        assertEquals("TE", p.getCurrentYearCode());
        assertEquals(5, p.getCurrentSemester());
        assertEquals(0, p.getTotalAdvisoryPoints());
        assertEquals("D'Souza", users.findByUsername("24me2001").orElseThrow().getLastName());

        // The student replaces the temporary password; the flag is cleared.
        accountService.changePassword("24cs1001", asha.getTemporaryPassword(), "Library42");
        em.flush();
        em.clear();
        User after = users.findByUsername("24cs1001").orElseThrow();
        assertFalse(Boolean.TRUE.equals(after.getPasswordChangeRequired()));
        assertTrue(encoder.matches("Library42", after.getPasswordHash()));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.changePassword("24cs1001", "wrong-password", "Another42"));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.changePassword("24cs1001", "Library42", "weak"));
    }

    @Test
    void duplicatesBlockTheWholeImport() {
        String csv = HEADER
                + "Asha,Patil,asha@college.edu,24CS1001,COMP,TE,5,A,\n"
                + "Old,Email,TAKEN@college.edu,24CS1002,COMP,TE,5,A,\n"
                + "Old,Roll,new@college.edu,24cs0001,COMP,TE,5,A,\n"
                + "Copy,Asha,asha@college.edu,24CS1003,COMP,TE,5,A,\n";
        long before = users.count();
        StudentImportResult r = importService.importCsv(admin, csv, false);
        assertEquals(0, r.getImported());
        assertEquals(1, r.getValidRows());
        assertEquals(3, r.getErrorRows());
        assertTrue(r.getRows().get(1).getErrors().get(0).contains("already belongs to an account"));
        assertTrue(r.getRows().get(2).getErrors().get(0).contains("already registered"));
        assertEquals(List.of("Email repeats line 2."), r.getRows().get(3).getErrors());
        assertEquals(before, users.count());
    }

    @Test
    void deptAdminImportsOnlyIntoTheirDepartment() {
        StudentImportResult r = importService.importCsv(hod, TWO_STUDENTS, true);
        assertEquals(List.of(), r.getRows().get(0).getErrors());
        assertEquals(List.of("You cannot add students to Mechanical Engineering."), r.getRows().get(1).getErrors());
    }

    @Test
    void fileProblemsAreReportedClearly() {
        assertTrue(importService.importCsv(admin, "", true).getFileErrors().get(0).contains("empty"));
        assertTrue(importService.importCsv(admin, "name,email\nAsha,a@x.in", true).getFileErrors().get(0)
                .contains("Missing column(s): first_name, roll_number, department, year, semester"));
        assertTrue(importService.importCsv(admin, HEADER, true).getFileErrors().get(0).contains("no students"));
        StringBuilder big = new StringBuilder(HEADER);
        for (int i = 0; i < StudentImportRules.MAX_ROWS + 1; i++) big.append("A,B,s").append(i).append("@x.in,R").append(1000 + i).append(",COMP,FE,1,A,\n");
        assertTrue(importService.importCsv(admin, big.toString(), true).getFileErrors().get(0).contains("at most 500"));
    }

    @Test
    void onlyAdministratorsCanImport() {
        assertThrows(AccessDeniedException.class, () -> importService.importCsv(user("prof", "FACULTY"), TWO_STUDENTS, true));
        assertThrows(AccessDeniedException.class, () -> importService.importCsv(user("kid", "STUDENT"), TWO_STUDENTS, true));
    }
}
