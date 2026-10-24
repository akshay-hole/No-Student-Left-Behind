package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findByCode(String code);
    List<Subject> findByDepartment(String department);
    List<Subject> findBySemesterId(Long semesterId);
    List<Subject> findByDepartmentAndSemesterSemesterNumber(String department, Integer semesterNumber);

    @Query("SELECT DISTINCT s FROM Subject s LEFT JOIN FETCH s.semester sem LEFT JOIN FETCH sem.academicYear")
    List<Subject> findAllWithSemesterAndYear();

    @Query("SELECT DISTINCT s FROM Subject s LEFT JOIN FETCH s.semester sem LEFT JOIN FETCH sem.academicYear WHERE s.department = :department")
    List<Subject> findByDepartmentWithSemesterAndYear(@Param("department") String department);

    @Query("SELECT DISTINCT s FROM Subject s LEFT JOIN FETCH s.semester sem LEFT JOIN FETCH sem.academicYear WHERE sem.semesterNumber = :semesterNumber")
    List<Subject> findBySemesterNumberWithSemesterAndYear(@Param("semesterNumber") Integer semesterNumber);
}
