package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.FacultyAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FacultyAssignmentRepository extends JpaRepository<FacultyAssignment, Long> {
    List<FacultyAssignment> findBySubjectId(Long subjectId);
    List<FacultyAssignment> findBySubjectIdAndIsActiveTrue(Long subjectId);
    List<FacultyAssignment> findByFacultyProfileId(Long facultyProfileId);
    Optional<FacultyAssignment> findFirstBySubjectIdAndExamTypeAndAssignmentType(Long subjectId, String examType, String assignmentType);
    Optional<FacultyAssignment> findFirstBySubjectIdAndAssignmentType(Long subjectId, String assignmentType);
    List<FacultyAssignment> findBySubjectIdAndAssignmentType(Long subjectId, String assignmentType);
    List<FacultyAssignment> findBySubjectIdIn(java.util.Collection<Long> ids);
}
