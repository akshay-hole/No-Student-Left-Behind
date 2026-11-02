package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.DiagnosticQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiagnosticQuestionRepository extends JpaRepository<DiagnosticQuestion, Long> {
    List<DiagnosticQuestion> findByQuizId(Long quizId);
    List<DiagnosticQuestion> findByTopicId(Long topicId);
    List<DiagnosticQuestion> findByQuizSubjectId(Long subjectId);

    @Query("SELECT q FROM DiagnosticQuestion q WHERE q.quiz.subject.id = :subjectId")
    List<DiagnosticQuestion> findQuestionsBySubjectId(@Param("subjectId") Long subjectId);
}
