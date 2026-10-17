package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.Semester;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SemesterRepository extends JpaRepository<Semester, Long> {
    List<Semester> findByAcademicYearId(Long academicYearId);
    Optional<Semester> findByAcademicYearIdAndSemesterNumber(Long academicYearId, Integer semesterNumber);
    Optional<Semester> findBySemesterNumber(Integer semesterNumber);
}
