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

    // An instructor teaching outside their department only gains the allocated divisions.
    @Query("select distinct p.id, p.division, a.division from SubjectEnrollment e join e.studentProfile p " +
           "join FacultySubjectAssignment a on a.subject = e.subject where a.facultyProfile.user.username = :username " +
           "and a.isActive = true and (:studentId is null or p.id = :studentId)")
    List<Object[]> taughtDivisions(@Param("username") String username, @Param("studentId") Long studentId);

    private static boolean covers(Object[] row) {
        return FacultySubjectAssignment.coversDivision((String) row[2], (String) row[1]);
    }

    default boolean teachesStudent(String username, Long studentProfileId) {
        return studentProfileId != null && taughtDivisions(username, studentProfileId).stream()
                .anyMatch(FacultySubjectAssignmentRepository::covers);
    }

    default List<Long> findTaughtStudentIds(String username) {
        return taughtDivisions(username, null).stream().filter(FacultySubjectAssignmentRepository::covers)
                .map(row -> (Long) row[0]).distinct().toList();
    }

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"facultyProfile", "facultyProfile.user"})
    List<FacultySubjectAssignment> findBySubjectIdInAndIsActiveTrue(java.util.Collection<Long> ids);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from FacultySubjectAssignment a where a.id = :id")
    Optional<FacultySubjectAssignment> lockAllocation(@Param("id") Long id);

    @Query("select a from FacultySubjectAssignment a join fetch a.facultyProfile f join fetch f.user where a.subject.id in :ids")
    List<FacultySubjectAssignment> forAllocationBoard(@Param("ids") List<Long> ids);
}
