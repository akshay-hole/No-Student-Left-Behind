package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.FacultySubjectAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FacultySubjectAssignmentRepository extends JpaRepository<FacultySubjectAssignment, Long> {
    List<FacultySubjectAssignment> findByFacultyProfileId(Long facultyProfileId);
    List<FacultySubjectAssignment> findByFacultyProfileUserUsername(String username);
    List<FacultySubjectAssignment> findBySubjectId(Long subjectId);
    Optional<FacultySubjectAssignment> findByFacultyProfileIdAndSubjectIdAndAcademicYearAndDivision(
            Long facultyProfileId, Long subjectId, String academicYear, String division);

    /** True when the faculty user actively teaches a subject the student is enrolled in. */
    @Query("SELECT COUNT(e) > 0 FROM SubjectEnrollment e WHERE e.studentProfile.id = :studentProfileId AND e.subject.id IN "
            + "(SELECT a.subject.id FROM FacultySubjectAssignment a "
            + "WHERE a.facultyProfile.user.username = :username AND a.isActive = true)")
    boolean teachesStudent(@Param("username") String username, @Param("studentProfileId") Long studentProfileId);

    /** Students enrolled in any subject the faculty user is actively allocated to. */
    @Query("SELECT DISTINCT e.studentProfile.id FROM SubjectEnrollment e WHERE e.subject.id IN "
            + "(SELECT a.subject.id FROM FacultySubjectAssignment a "
            + "WHERE a.facultyProfile.user.username = :username AND a.isActive = true)")
    java.util.List<Long> findTaughtStudentIds(@Param("username") String username);
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"facultyProfile", "facultyProfile.user"})
    List<FacultySubjectAssignment> findBySubjectIdInAndIsActiveTrue(java.util.Collection<Long> ids);
}
