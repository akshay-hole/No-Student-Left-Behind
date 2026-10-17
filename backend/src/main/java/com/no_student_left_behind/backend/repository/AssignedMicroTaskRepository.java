package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AssignedMicroTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssignedMicroTaskRepository extends JpaRepository<AssignedMicroTask, Long> {
    List<AssignedMicroTask> findByStudentProfileId(Long studentProfileId);
    List<AssignedMicroTask> findByStudentProfileIdAndStatus(Long studentProfileId, String status);
    List<AssignedMicroTask> findByStudentProfileIdOrderByDueDateAsc(Long studentProfileId);
    long countByStudentProfileIdAndStatus(Long studentProfileId, String status);
}
