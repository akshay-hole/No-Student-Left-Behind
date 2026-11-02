package com.no_student_left_behind.backend.repository;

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

    List<AssignedMicroTask> findBySubjectId(Long subjectId);
    List<AssignedMicroTask> findBySubjectIdAndExamType(Long subjectId, String examType);
    List<AssignedMicroTask> findByStudentProfileIdAndSubjectIdAndExamType(Long studentProfileId, Long subjectId, String examType);
    Optional<AssignedMicroTask> findFirstByStudentProfileIdAndSubjectIdAndExamType(Long studentProfileId, Long subjectId, String examType);
    List<AssignedMicroTask> findByFacultyAssignmentId(Long facultyAssignmentId);
}
