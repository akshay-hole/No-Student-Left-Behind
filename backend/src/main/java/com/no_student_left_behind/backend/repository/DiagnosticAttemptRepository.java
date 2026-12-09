package com.no_student_left_behind.backend.repository;

import java.util.List;
import java.util.Collection;
import com.no_student_left_behind.backend.entity.DiagnosticAttempt;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DiagnosticAttemptRepository extends JpaRepository<DiagnosticAttempt, Long> {

    /** Row-locked load so two concurrent submits of the same attempt cannot both be scored. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM DiagnosticAttempt a WHERE a.id = :id AND a.studentProfile.id = :studentProfileId")
    Optional<DiagnosticAttempt> findForSubmission(@Param("id") Long id, @Param("studentProfileId") Long studentProfileId);

    Page<DiagnosticAttempt> findByStudentProfileIdOrderByIssuedAtDesc(Long studentProfileId, Pageable pageable);

    /** Best score already achieved on a weak topic; improvement points are only paid above this. */
    @Query("SELECT MAX(a.scorePercentage) FROM DiagnosticAttempt a WHERE a.studentProfile.id = :sid " +
           "AND a.status = 'SUBMITTED' AND a.attemptType = 'REASSESSMENT' AND a.weakTopic.id = :weakTopicId")
    Double findBestReassessmentScoreForWeakTopic(@Param("sid") Long studentProfileId, @Param("weakTopicId") Long weakTopicId);

    /** Best score already achieved on a subject-level re-assessment. */
    @Query("SELECT MAX(a.scorePercentage) FROM DiagnosticAttempt a WHERE a.studentProfile.id = :sid " +
           "AND a.status = 'SUBMITTED' AND a.attemptType = 'REASSESSMENT' AND a.weakTopic IS NULL AND a.subject.id = :subjectId")
    Double findBestReassessmentScoreForSubject(@Param("sid") Long studentProfileId, @Param("subjectId") Long subjectId);

    /** Most recent diagnostic quiz on a subject, used as the subject-level baseline. */
    Optional<DiagnosticAttempt> findFirstByStudentProfileIdAndSubjectIdAndAttemptTypeAndStatusOrderBySubmittedAtDesc(
            Long studentProfileId, Long subjectId, String attemptType, String status);

    /** Rows of [studentProfileId, submitted attempts]. */
    @Query("SELECT a.studentProfile.id, COUNT(a) FROM DiagnosticAttempt a WHERE a.studentProfile.id IN :ids " +
           "AND a.status = 'SUBMITTED' GROUP BY a.studentProfile.id")
    List<Object[]> countSubmittedByStudents(@Param("ids") Collection<Long> ids);
}
