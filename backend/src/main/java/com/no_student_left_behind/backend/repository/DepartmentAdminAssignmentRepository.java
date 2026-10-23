package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.DepartmentAdminAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DepartmentAdminAssignmentRepository extends JpaRepository<DepartmentAdminAssignment, Long> {
    List<DepartmentAdminAssignment> findByUserIdAndStatus(Long userId, String status);
    List<DepartmentAdminAssignment> findByDepartmentIdAndStatus(Long departmentId, String status);
    Optional<DepartmentAdminAssignment> findByUserIdAndDepartmentIdAndStatus(Long userId, Long departmentId, String status);
    boolean existsByUserIdAndDepartmentIdAndStatus(Long userId, Long departmentId, String status);
}
