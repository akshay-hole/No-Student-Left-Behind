package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.FacultySubjectAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FacultySubjectAssignmentRepository extends JpaRepository<FacultySubjectAssignment, Long> {
    List<FacultySubjectAssignment> findByFacultyProfileId(Long facultyProfileId);
    List<FacultySubjectAssignment> findByFacultyProfileUserUsername(String username);
    List<FacultySubjectAssignment> findBySubjectId(Long subjectId);
    Optional<FacultySubjectAssignment> findByFacultyProfileIdAndSubjectIdAndAcademicYearAndDivision(
            Long facultyProfileId, Long subjectId, String academicYear, String division);
}
