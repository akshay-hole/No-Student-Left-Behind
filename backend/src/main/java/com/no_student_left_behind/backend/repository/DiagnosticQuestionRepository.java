package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.DiagnosticQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Student-facing finders only ever return ACTIVE questions; archived questions stay in the
 * table (past attempts reference them) but are never served or scored again.
 * Rows created before the archive flag existed have is_active = NULL and count as active.
 */
@Repository
public interface DiagnosticQuestionRepository extends JpaRepository<DiagnosticQuestion, Long> {

    String ACTIVE = "(q.isActive IS NULL OR q.isActive = true)";

    @Query("SELECT q FROM DiagnosticQuestion q WHERE q.quiz.id = :quizId AND " + ACTIVE + " ORDER BY q.id")
    List<DiagnosticQuestion> findByQuizId(@Param("quizId") Long quizId);

    @Query("SELECT q FROM DiagnosticQuestion q WHERE q.topic.id = :topicId AND " + ACTIVE + " ORDER BY q.id")
    List<DiagnosticQuestion> findByTopicId(@Param("topicId") Long topicId);

    @Query("SELECT q FROM DiagnosticQuestion q WHERE q.quiz.subject.id = :subjectId AND " + ACTIVE + " ORDER BY q.id")
    List<DiagnosticQuestion> findByQuizSubjectId(@Param("subjectId") Long subjectId);

    @Query("SELECT q FROM DiagnosticQuestion q WHERE q.quiz.subject.id = :subjectId AND " + ACTIVE + " ORDER BY q.id")
    List<DiagnosticQuestion> findQuestionsBySubjectId(@Param("subjectId") Long subjectId);

    // ----------------------------------------------------------- question bank (staff)

    /** Every question of a subject, archived included, for the question-bank screen. */
    @Query("SELECT q FROM DiagnosticQuestion q JOIN FETCH q.topic t JOIN FETCH q.quiz z "
            + "WHERE z.subject.id = :subjectId ORDER BY t.unitNumber, q.id")
    List<DiagnosticQuestion> findBankBySubjectId(@Param("subjectId") Long subjectId);

    @Query("SELECT q FROM DiagnosticQuestion q JOIN FETCH q.topic JOIN FETCH q.quiz z JOIN FETCH z.subject WHERE q.id = :id")
    Optional<DiagnosticQuestion> findByIdWithDetails(@Param("id") Long id);

    /** Rows of [subjectId, active question count]. */
    @Query("SELECT q.quiz.subject.id, COUNT(q) FROM DiagnosticQuestion q "
            + "WHERE q.quiz.subject.id IN :subjectIds AND " + ACTIVE + " GROUP BY q.quiz.subject.id")
    List<Object[]> countActiveBySubject(@Param("subjectIds") Collection<Long> subjectIds);

    @Query("SELECT COUNT(q) FROM DiagnosticQuestion q WHERE q.quiz.id = :quizId AND " + ACTIVE)
    long countActiveByQuizId(@Param("quizId") Long quizId);
}
