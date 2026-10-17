package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.DiagnosticQuiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiagnosticQuizRepository extends JpaRepository<DiagnosticQuiz, Long> {
    List<DiagnosticQuiz> findBySubjectId(Long subjectId);
    List<DiagnosticQuiz> findByTargetYearCode(String targetYearCode);
    List<DiagnosticQuiz> findByIsActiveTrue();
}
