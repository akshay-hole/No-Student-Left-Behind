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

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Subject s where s.id = :id")
    Optional<Subject> lockForAllocation(@Param("id") Long id);

    @Query("select distinct s.id, p.division from Subject s, StudentProfile p where s.id in :ids " +
           "and p.currentSemester = s.semester.semesterNumber and p.user.isActive = true and p.division is not null " +
           "and (p.branch = s.department or exists (select e.id from SubjectEnrollment e where e.subject = s and e.studentProfile = p))")
    List<Object[]> allocationDivisions(@Param("ids") List<Long> ids);
}
