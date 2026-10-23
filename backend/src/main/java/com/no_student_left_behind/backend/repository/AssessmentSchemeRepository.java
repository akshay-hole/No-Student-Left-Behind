package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.AssessmentScheme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssessmentSchemeRepository extends JpaRepository<AssessmentScheme, Long> {
    List<AssessmentScheme> findBySubjectId(Long subjectId);
    Optional<AssessmentScheme> findFirstBySubjectIdAndStatus(Long subjectId, String status);
}
