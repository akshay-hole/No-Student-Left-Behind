package com.no_student_left_behind.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * One server-issued attempt at a diagnostic quiz or a re-assessment.
 *
 * <p>The issued questions (including their correct answers) are stored here so that scoring
 * happens server-side only. Clients never receive answers before submitting, and an attempt
 * can be submitted exactly once.
 */
@Entity
@Table(name = "diagnostic_attempts", indexes = {
        @Index(name = "idx_diag_attempt_student", columnList = "student_profile_id, issued_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DiagnosticAttempt {

    public static final String TYPE_DIAGNOSTIC_QUIZ = "DIAGNOSTIC_QUIZ";
    public static final String TYPE_REASSESSMENT = "REASSESSMENT";

    public static final String STATUS_ISSUED = "ISSUED";
    public static final String STATUS_SUBMITTED = "SUBMITTED";
    public static final String STATUS_EXPIRED = "EXPIRED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "attempt_type", nullable = false, length = 30)
    private String attemptType;

    @Column(nullable = false, length = 20)
    private String status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "diagnostic_quiz_id")
    private DiagnosticQuiz quiz;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "syllabus_topic_id")
    private SyllabusTopic topic;

    /** The student's weak-topic record this re-assessment targets (null for subject-level attempts). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_weak_topic_id")
    private StudentWeakTopic weakTopic;

    /** Server-only JSON: issued questions with options, correctIndex and explanation. Never sent before submission. */
    @Column(name = "questions_json", columnDefinition = "TEXT", nullable = false)
    private String questionsJson;

    /** JSON map of questionId -> selected option index, as submitted by the student. */
    @Column(name = "answers_json", columnDefinition = "TEXT")
    private String answersJson;

    @Column(name = "total_questions", nullable = false)
    private Integer totalQuestions;

    @Column(name = "correct_count")
    private Integer correctCount;

    /** Mastery before this attempt, read from the database at issue time (never client-supplied). */
    @Column(name = "pre_score")
    private Double preScore;

    @Column(name = "score_percentage")
    private Double scorePercentage;

    @Column(name = "points_awarded")
    private Integer pointsAwarded;

    @CreationTimestamp
    @Column(name = "issued_at", updatable = false)
    private LocalDateTime issuedAt;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;
}
