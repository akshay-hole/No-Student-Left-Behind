package com.no_student_left_behind.backend;

import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.SubjectEnrollmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Boots every Spring Data repository against a throwaway in-memory H2 database, so each
 * JPQL {@code @Query} is parsed and validated by Hibernate. A typo in a query would otherwise
 * only surface when the real backend starts. Never connects to the live (Neon) database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:nslb_query_check;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=sa",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class RepositoryQueryValidationTest {

    @Autowired private FacultySubjectAssignmentRepository facultySubjectAssignmentRepository;
    @Autowired private SubjectEnrollmentRepository subjectEnrollmentRepository;

    @Test
    void allRepositoryQueriesParse() {
        // Reaching this point means the context started, i.e. every @Query validated.
        assertNotNull(facultySubjectAssignmentRepository);
    }

    @Test
    void teachingScopeQueryRunsOnEmptyDatabase() {
        assertFalse(facultySubjectAssignmentRepository.teachesStudent("nobody", 1L));
    }

    @Test
    void insightAggregatesRunOnEmptyDatabase() {
        assertTrue(subjectEnrollmentRepository.averageCurrentSemesterAttendance(List.of(1L)).isEmpty());
        assertTrue(subjectEnrollmentRepository.countEnrolledBySubject(List.of(1L), List.of(1L)).isEmpty());
    }
}
