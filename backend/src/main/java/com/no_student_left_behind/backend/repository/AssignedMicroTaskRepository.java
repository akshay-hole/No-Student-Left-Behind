package com.no_student_left_behind.backend.repository;

import java.util.Collection;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import com.no_student_left_behind.backend.entity.AssignedMicroTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssignedMicroTaskRepository extends JpaRepository<AssignedMicroTask, Long> {
    List<AssignedMicroTask> findByStudentProfileId(Long studentProfileId);
    List<AssignedMicroTask> findByStudentProfileIdAndStatus(Long studentProfileId, String status);
    List<AssignedMicroTask> findByStudentProfileIdOrderByDueDateAsc(Long studentProfileId);
    long countByStudentProfileIdAndStatus(Long studentProfileId, String status);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {
            "studentProfile.user", "facultyAssignment", "assignedBy.user", "subject", "topic"})
    List<AssignedMicroTask> findBySubjectId(Long subjectId);
    boolean existsByFacultyAssignmentId(Long facultyAssignmentId);
    List<AssignedMicroTask> findBySubjectIdAndExamType(Long subjectId, String examType);
    List<AssignedMicroTask> findByStudentProfileIdAndSubjectIdAndExamType(Long studentProfileId, Long subjectId, String examType);
    Optional<AssignedMicroTask> findFirstByStudentProfileIdAndSubjectIdAndExamType(Long studentProfileId, Long subjectId, String examType);
    List<AssignedMicroTask> findByFacultyAssignmentId(Long facultyAssignmentId);

    /** Rows of [studentProfileId, pending, overdue (pending and past due), awaiting faculty verification]. */
    @Query("SELECT t.studentProfile.id, " +
           "SUM(CASE WHEN t.status in ('PENDING', 'IN_PROGRESS', 'NEEDS_REVISION') THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN t.status in ('PENDING', 'IN_PROGRESS', 'NEEDS_REVISION') AND t.dueDate < :today THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN t.status = 'SUBMITTED_FOR_REVIEW' THEN 1 ELSE 0 END) " +
           "FROM AssignedMicroTask t WHERE t.studentProfile.id IN :ids " +
           "AND t.status IN ('PENDING', 'IN_PROGRESS', 'NEEDS_REVISION', 'SUBMITTED_FOR_REVIEW') GROUP BY t.studentProfile.id")
    List<Object[]> countOpenTasksByStudents(@Param("ids") Collection<Long> ids, @Param("today") java.time.LocalDate today);
    Optional<AssignedMicroTask> findByStudentProfileIdAndDrillKey(Long studentProfileId, String drillKey);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from AssignedMicroTask t where t.id = :id")
    Optional<AssignedMicroTask> lockForReview(@Param("id") Long id);

}
