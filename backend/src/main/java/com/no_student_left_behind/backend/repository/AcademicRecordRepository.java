package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AcademicRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AcademicRecordRepository extends JpaRepository<AcademicRecord, Long> {
    List<AcademicRecord> findByStudentProfileIdOrderBySemesterSemesterNumberAsc(Long studentProfileId);
    Optional<AcademicRecord> findByStudentProfileIdAndSemesterId(Long studentProfileId, Long semesterId);
}
