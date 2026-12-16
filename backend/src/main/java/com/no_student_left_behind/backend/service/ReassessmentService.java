package com.no_student_left_behind.backend.service;

import java.util.Map;

/**
 * Server-authoritative re-assessment loop (Step 4 "Re-assess" and Step 5 "Points").
 *
 * <p>Flow: {@link #startReassessment} issues questions and stores their answers server-side, then
 * {@link #submitReassessment} scores the student's answers exactly once. Clients never supply
 * scores, and pre-scores are always read from the database.
 */
public interface ReassessmentService {

    /**
     * Issues a new re-assessment attempt for either one of the student's weak topics
     * ({@code weakTopicId}) or a whole subject ({@code subjectId} / {@code subjectName}).
     *
     * @return attemptId, preScore, thresholdPercentage, expiresAt and the questions without answers
     */
    Map<String, Object> startReassessment(Long studentProfileId, Long weakTopicId, Long subjectId, String subjectName);

    /**
     * Scores a previously issued attempt. Answers map question id to the selected option index (0-3).
     *
     * @return score, improvement, points awarded, mastery outcome and per-question feedback
     */
    Map<String, Object> submitReassessment(Long attemptId, Long studentProfileId, Map<Long, Integer> answers);

    /** Unresolved weak topics, current advisory points and recent attempts for the re-assessment hub. */
    Map<String, Object> getOverview(Long studentProfileId);
}
