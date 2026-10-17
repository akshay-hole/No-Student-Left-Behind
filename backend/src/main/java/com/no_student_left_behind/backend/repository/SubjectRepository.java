package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findByCode(String code);
    List<Subject> findByDepartment(String department);
    List<Subject> findBySemesterId(Long semesterId);
    List<Subject> findByDepartmentAndSemesterSemesterNumber(String department, Integer semesterNumber);
}
