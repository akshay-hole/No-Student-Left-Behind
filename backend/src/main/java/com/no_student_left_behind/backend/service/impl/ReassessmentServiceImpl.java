package com.no_student_left_behind.backend.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.config.InstitutionalPolicyProperties;
import com.no_student_left_behind.backend.dto.AiQuizQuestionDto;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.AiService;
import com.no_student_left_behind.backend.service.ReassessmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReassessmentServiceImpl implements ReassessmentService {

    /** How long an issued attempt stays answerable. */
    static final Duration ATTEMPT_VALIDITY = Duration.ofHours(2);

    private final DiagnosticAttemptRepository attemptRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentWeakTopicRepository weakTopicRepository;
    private final DiagnosticQuestionRepository questionRepository;
    private final SubjectRepository subjectRepository;
    private final ReassessmentRecordRepository reassessmentRecordRepository;
    private final AdvisoryPointsLedgerRepository pointsLedgerRepository;
    private final AssignedMicroTaskRepository taskRepository;
    private final AiService aiService;
    private final InstitutionalPolicyProperties policy;
    private final ObjectMapper objectMapper;

    // ------------------------------------------------------------------ start

    @Override
    @Transactional
    public Map<String, Object> startReassessment(Long studentProfileId, Long weakTopicId, Long subjectId, String subjectName) {
        StudentProfile profile = studentProfileRepository.findById(studentProfileId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with ID: " + studentProfileId));

        StudentWeakTopic weakTopic = null;
        SyllabusTopic topic = null;
        Subject subject;
        double preScore;
        List<DiagnosticQuestion> questionPool;
        String label;

        if (weakTopicId != null) {
            weakTopic = weakTopicRepository.findById(weakTopicId)
                    .orElseThrow(() -> new IllegalArgumentException("Weak topic not found with ID: " + weakTopicId));
            if (weakTopic.getStudentProfile() == null || !weakTopic.getStudentProfile().getId().equals(profile.getId())) {
                throw new AccessDeniedException("This weak topic does not belong to the requesting student.");
            }
            topic = weakTopic.getTopic();
            subject = weakTopic.getSubject() != null ? weakTopic.getSubject()
                    : (topic != null ? topic.getSubject() : null);

            double best = nullToZero(attemptRepository.findBestReassessmentScoreForWeakTopic(profile.getId(), weakTopic.getId()));
            preScore = Math.max(nullToZero(weakTopic.getMasteryScore()), best);

            questionPool = topic != null ? questionRepository.findByTopicId(topic.getId()) : List.of();
            if (questionPool.isEmpty() && subject != null) {
                questionPool = questionRepository.findByQuizSubjectId(subject.getId());
            }
            String subjectLabel = subject != null ? subject.getSubjectName() : "Core Subject";
            label = topic != null ? subjectLabel + " - " + topic.getTopicName() : subjectLabel;
        } else {
            subject = resolveSubject(subjectId, subjectName);
            double best = nullToZero(attemptRepository.findBestReassessmentScoreForSubject(profile.getId(), subject.getId()));
            double lastDiagnostic = attemptRepository
                    .findFirstByStudentProfileIdAndSubjectIdAndAttemptTypeAndStatusOrderBySubmittedAtDesc(
                            profile.getId(), subject.getId(), DiagnosticAttempt.TYPE_DIAGNOSTIC_QUIZ, DiagnosticAttempt.STATUS_SUBMITTED)
                    .map(a -> nullToZero(a.getScorePercentage()))
                    .orElse(0.0);
            preScore = Math.max(best, lastDiagnostic);
            questionPool = questionRepository.findByQuizSubjectId(subject.getId());
            label = subject.getSubjectName();
        }

        int count = policy.getRemedialQuestionsCount() != null ? policy.getRemedialQuestionsCount() : 10;
        List<AiQuizQuestionDto> questions = aiService.generateRemedialAssignment(label, questionPool, count);
        if (questions == null || questions.isEmpty()) {
            throw new IllegalStateException("No questions are available for " + label
                    + " yet. Ask your faculty to add questions for it in the Question Bank.");
        }
        // Stable 1..N ids so answers map unambiguously to the stored questions.
        for (int i = 0; i < questions.size(); i++) {
            questions.get(i).setId(i + 1);
        }

        DiagnosticAttempt attempt = attemptRepository.save(DiagnosticAttempt.builder()
                .studentProfile(profile)
                .attemptType(DiagnosticAttempt.TYPE_REASSESSMENT)
                .status(DiagnosticAttempt.STATUS_ISSUED)
                .subject(subject)
                .topic(topic)
                .weakTopic(weakTopic)
                .questionsJson(toJson(questions))
                .totalQuestions(questions.size())
                .preScore(round1(preScore))
                .build());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("attemptId", attempt.getId());
        res.put("subjectName", subject != null ? subject.getSubjectName() : null);
        res.put("topicName", topic != null ? topic.getTopicName() : null);
        res.put("preScore", attempt.getPreScore());
        res.put("thresholdPercentage", threshold());
        res.put("expiresAt", LocalDateTime.now().plus(ATTEMPT_VALIDITY));
        res.put("questions", questions.stream().map(this::publicView).toList());
        return res;
    }

    // ----------------------------------------------------------------- submit

    @Override
    @Transactional
    public Map<String, Object> submitReassessment(Long attemptId, Long studentProfileId, Map<Long, Integer> answers) {
        DiagnosticAttempt attempt = attemptRepository.findForSubmission(attemptId, studentProfileId)
                .orElseThrow(() -> new IllegalArgumentException("Re-assessment attempt not found: " + attemptId));

        if (!DiagnosticAttempt.TYPE_REASSESSMENT.equals(attempt.getAttemptType())) {
            throw new IllegalArgumentException("Attempt " + attemptId + " is not a re-assessment.");
        }
        if (!DiagnosticAttempt.STATUS_ISSUED.equals(attempt.getStatus())) {
            throw new IllegalStateException("This re-assessment has already been submitted.");
        }
        if (attempt.getIssuedAt() != null && attempt.getIssuedAt().plus(ATTEMPT_VALIDITY).isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("This re-assessment expired. Please start a new one.");
        }

        Map<Long, Integer> safeAnswers = answers != null ? answers : Map.of();
        List<AiQuizQuestionDto> questions = fromJson(attempt.getQuestionsJson());

        int correct = 0;
        List<Map<String, Object>> feedback = new ArrayList<>();
        for (AiQuizQuestionDto q : questions) {
            Integer selected = safeAnswers.get(q.getId().longValue());
            boolean isCorrect = selected != null && selected.equals(q.getCorrectIndex());
            if (isCorrect) correct++;
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("questionId", q.getId());
            f.put("selectedIndex", selected);
            f.put("correctIndex", q.getCorrectIndex());
            f.put("correct", isCorrect);
            f.put("explanation", q.getExplanation());
            feedback.add(f);
        }

        int total = questions.size();
        double score = total > 0 ? round1(100.0 * correct / total) : 0.0;
        double baseline = nullToZero(attempt.getPreScore());
        double improvement = round1(score - baseline);
        boolean mastered = score >= threshold();
        int points = calculatePoints(score, improvement);

        StudentProfile profile = attempt.getStudentProfile();
        attempt.setStatus(DiagnosticAttempt.STATUS_SUBMITTED);
        attempt.setAnswersJson(toJson(safeAnswers));
        attempt.setCorrectCount(correct);
        attempt.setScorePercentage(score);
        attempt.setPointsAwarded(points);
        attempt.setSubmittedAt(LocalDateTime.now());
        attemptRepository.save(attempt);

        int newBalance = nullToZero(profile.getTotalAdvisoryPoints());
        if (points > 0) {
            newBalance += points;
            profile.setTotalAdvisoryPoints(newBalance);
            studentProfileRepository.save(profile);
            pointsLedgerRepository.save(AdvisoryPointsLedger.builder()
                    .studentProfile(profile)
                    .pointsDelta(points)
                    .runningBalance(newBalance)
                    .activityType("REASSESSMENT_IMPROVEMENT")
                    .referenceId("ATTEMPT-" + attempt.getId())
                    .description(String.format("Re-assessment %s: %.1f%% (+%.1f%% over previous best %.1f%%)",
                            describe(attempt), score, improvement, baseline))
                    .recordedAt(LocalDateTime.now())
                    .build());
        }

        if (attempt.getTopic() != null) {
            reassessmentRecordRepository.save(ReassessmentRecord.builder()
                    .studentProfile(profile)
                    .topic(attempt.getTopic())
                    .subject(attempt.getSubject())
                    .preScore(baseline)
                    .postScore(score)
                    .deltaImprovement(improvement)
                    .pointsEarned(points)
                    .outcome(mastered ? "MASTERY_ACHIEVED" : (improvement > 0 ? "PARTIAL_IMPROVEMENT" : "RETEST_REQUIRED"))
                    .build());
        }

        StudentWeakTopic weakTopic = attempt.getWeakTopic();
        if (weakTopic != null) {
            // Mastery only ratchets upward so a deliberately bad attempt cannot reset the baseline.
            weakTopic.setMasteryScore(Math.max(nullToZero(weakTopic.getMasteryScore()), score));
            if (mastered) {
                weakTopic.setIsResolved(true);
                completeTopicTasks(profile.getId(), weakTopic.getTopic());
            }
            weakTopicRepository.save(weakTopic);
        }

        log.info("Re-assessment attempt {} scored for student profile {}: {}% (baseline {}%, +{} pts, mastered={})",
                attempt.getId(), profile.getId(), score, baseline, points, mastered);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("attemptId", attempt.getId());
        res.put("correctAnswers", correct);
        res.put("totalQuestions", total);
        res.put("scorePercentage", score);
        res.put("preScore", baseline);
        res.put("deltaImprovement", improvement);
        res.put("thresholdPercentage", threshold());
        res.put("mastered", mastered);
        res.put("pointsEarned", points);
        res.put("newTotalPoints", newBalance);
        res.put("feedback", feedback);
        return res;
    }

    // --------------------------------------------------------------- overview

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getOverview(Long studentProfileId) {
        StudentProfile profile = studentProfileRepository.findById(studentProfileId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with ID: " + studentProfileId));

        List<Map<String, Object>> weakTopics = weakTopicRepository.findByStudentProfileIdAndIsResolvedFalse(profile.getId())
                .stream()
                .map(wt -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("weakTopicId", wt.getId());
                    m.put("topicName", wt.getTopic() != null ? wt.getTopic().getTopicName() : null);
                    m.put("subjectId", wt.getSubject() != null ? wt.getSubject().getId() : null);
                    m.put("subjectName", wt.getSubject() != null ? wt.getSubject().getSubjectName() : null);
                    m.put("masteryScore", wt.getMasteryScore());
                    m.put("severity", wt.getSeverity());
                    m.put("rootCause", wt.getRootCauseSummary());
                    return m;
                })
                .toList();

        List<Map<String, Object>> recent = attemptRepository
                .findByStudentProfileIdOrderByIssuedAtDesc(profile.getId(), PageRequest.of(0, 10))
                .stream()
                .filter(a -> DiagnosticAttempt.STATUS_SUBMITTED.equals(a.getStatus()))
                .map(a -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("attemptId", a.getId());
                    m.put("attemptType", a.getAttemptType());
                    m.put("label", describe(a));
                    m.put("preScore", a.getPreScore());
                    m.put("scorePercentage", a.getScorePercentage());
                    m.put("pointsAwarded", a.getPointsAwarded());
                    m.put("submittedAt", a.getSubmittedAt());
                    return m;
                })
                .toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalAdvisoryPoints", nullToZero(profile.getTotalAdvisoryPoints()));
        res.put("thresholdPercentage", threshold());
        res.put("reassessmentPassPoints", policy.getReassessmentPassPoints());
        res.put("weakTopics", weakTopics);
        res.put("recentAttempts", recent);
        return res;
    }

    // ---------------------------------------------------------------- helpers

    /**
     * Points are advisory and paid only for improvement above the student's previous best:
     * reaching the mastery threshold earns the policy pass reward, partial improvement earns
     * half a point per percentage point gained (capped below the pass reward).
     */
    int calculatePoints(double score, double improvement) {
        if (improvement <= 0) {
            return 0;
        }
        int passPoints = policy.getReassessmentPassPoints() != null ? policy.getReassessmentPassPoints() : 50;
        if (score >= threshold()) {
            return passPoints;
        }
        return Math.max(1, Math.min(passPoints - 1, (int) Math.round(improvement * 0.5)));
    }

    private void completeTopicTasks(Long studentProfileId, SyllabusTopic topic) {
        if (topic == null) return;
        taskRepository.findByStudentProfileIdOrderByDueDateAsc(studentProfileId).stream()
                .filter(t -> t.getTopic() != null && t.getTopic().getId().equals(topic.getId()))
                .filter(t -> "PENDING".equals(t.getStatus()))
                .forEach(t -> {
                    t.setStatus("COMPLETED");
                    taskRepository.save(t);
                });
    }

    private Subject resolveSubject(Long subjectId, String subjectName) {
        if (subjectId != null) {
            return subjectRepository.findById(subjectId)
                    .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + subjectId));
        }
        if (subjectName != null && !subjectName.isBlank()) {
            String wanted = subjectName.trim().toLowerCase();
            return subjectRepository.findAll().stream()
                    .filter(s -> s.getSubjectName() != null && s.getSubjectName().trim().equalsIgnoreCase(wanted))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + subjectName));
        }
        throw new IllegalArgumentException("Either weakTopicId or subjectId is required to start a re-assessment.");
    }

    private Map<String, Object> publicView(AiQuizQuestionDto q) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", q.getId());
        m.put("question", q.getQuestion());
        m.put("options", q.getOptions());
        m.put("source", q.getSource());
        m.put("aiModelUsed", q.getAiModelUsed());
        m.put("difficulty", q.getDifficulty() != null ? q.getDifficulty() : "MEDIUM");
        return m;
    }

    private String describe(DiagnosticAttempt a) {
        if (a.getTopic() != null) return a.getTopic().getTopicName();
        if (a.getSubject() != null) return a.getSubject().getSubjectName();
        if (a.getQuiz() != null) return a.getQuiz().getTitle();
        return "Assessment";
    }

    private double threshold() {
        return policy.getGapRemediationThresholdPercentage() != null ? policy.getGapRemediationThresholdPercentage() : 70.0;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialise attempt data", e);
        }
    }

    private List<AiQuizQuestionDto> fromJson(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<AiQuizQuestionDto>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored attempt questions are corrupt", e);
        }
    }

    private static double nullToZero(Double d) {
        return d != null ? d : 0.0;
    }

    private static int nullToZero(Integer i) {
        return i != null ? i : 0;
    }

    private static double round1(double d) {
        return Math.round(d * 10.0) / 10.0;
    }
}
