package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.HodAppointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HodAppointmentRepository extends JpaRepository<HodAppointment, Long> {
    List<HodAppointment> findByDepartmentIdOrderByStartDateDesc(Long departmentId);
    Optional<HodAppointment> findByDepartmentIdAndStatus(Long departmentId, String status);
    List<HodAppointment> findByFacultyId(Long facultyId);
}
