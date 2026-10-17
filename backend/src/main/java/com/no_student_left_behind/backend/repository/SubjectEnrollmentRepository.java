package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.SubjectEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectEnrollmentRepository extends JpaRepository<SubjectEnrollment, Long> {
    List<SubjectEnrollment> findByStudentProfileId(Long studentProfileId);
    List<SubjectEnrollment> findBySubjectId(Long subjectId);
    Optional<SubjectEnrollment> findByStudentProfileIdAndSubjectId(Long studentProfileId, Long subjectId);
}
