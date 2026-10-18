package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.DiagnosticQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiagnosticQuestionRepository extends JpaRepository<DiagnosticQuestion, Long> {
    List<DiagnosticQuestion> findByQuizId(Long quizId);
    List<DiagnosticQuestion> findByTopicId(Long topicId);
}
