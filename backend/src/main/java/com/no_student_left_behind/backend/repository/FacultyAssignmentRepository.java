package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.FacultyAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FacultyAssignmentRepository extends JpaRepository<FacultyAssignment, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from FacultyAssignment a where a.id = ?1")
    Optional<FacultyAssignment> lockForPublication(Long id);

    @org.springframework.data.jpa.repository.Query("""
            select a from FacultyAssignment a
            where a.subject.id = ?1 and a.facultyProfile.id = ?2
              and a.assignmentType = 'GENERAL' and a.isActive = true
              and not exists (select t.id from AssignedMicroTask t where t.facultyAssignment = a)
            order by a.id desc
            """)
    List<FacultyAssignment> unpublishedGeneral(Long subjectId, Long facultyId);

    List<FacultyAssignment> findBySubjectId(Long subjectId);
    List<FacultyAssignment> findBySubjectIdAndIsActiveTrue(Long subjectId);
    List<FacultyAssignment> findByFacultyProfileId(Long facultyProfileId);
    Optional<FacultyAssignment> findFirstBySubjectIdAndExamTypeAndAssignmentType(Long subjectId, String examType, String assignmentType);
    Optional<FacultyAssignment> findFirstBySubjectIdAndAssignmentType(Long subjectId, String assignmentType);
    List<FacultyAssignment> findBySubjectIdAndAssignmentType(Long subjectId, String assignmentType);
    List<FacultyAssignment> findBySubjectIdIn(java.util.Collection<Long> ids);
}
