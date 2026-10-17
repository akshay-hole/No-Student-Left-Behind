package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.AssessmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AssessmentServiceImpl implements AssessmentService {

    private final DiagnosticQuizRepository quizRepository;
    private final DiagnosticQuestionRepository questionRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentWeakTopicRepository weakTopicRepository;
    private final AssignedMicroTaskRepository taskRepository;
    private final ReassessmentRecordRepository reassessmentRepository;
    private final AdvisoryPointsLedgerRepository pointsLedgerRepository;

    @Override
    @Transactional(readOnly = true)
    public List<DiagnosticQuiz> getAvailableQuizzes(String yearCode) {
        if (yearCode != null && !yearCode.isBlank()) {
            return quizRepository.findByTargetYearCode(yearCode);
        }
        return quizRepository.findByIsActiveTrue();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DiagnosticQuestion> getQuizQuestions(Long quizId) {
        return questionRepository.findByQuizId(quizId);
    }

    @Override
    @Transactional
    public Map<String, Object> submitDiagnosticQuiz(Long quizId, Long studentProfileId, Map<Long, String> answers) {
        DiagnosticQuiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found with ID: " + quizId));

        StudentProfile profile = studentProfileRepository.findById(studentProfileId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with ID: " + studentProfileId));

        List<DiagnosticQuestion> questions = questionRepository.findByQuizId(quizId);
        int correctCount = 0;
        int totalQuestions = questions.size();

        for (DiagnosticQuestion q : questions) {
            String submittedAns = answers.get(q.getId());
            if (submittedAns != null && submittedAns.equalsIgnoreCase(q.getCorrectOption())) {
                correctCount++;
            } else {
                // Diagnose weak topic
                SyllabusTopic topic = q.getTopic();
                if (topic != null) {
                    SyllabusTopic prereq = topic.getPrerequisiteTopic();
                    String rootCause = (prereq != null)
                            ? "Diagnosed root gap: " + prereq.getTopicName() + " (prerequisite)"
                            : "Identified conceptual gap in " + topic.getTopicName();

                    StudentWeakTopic weakTopic = weakTopicRepository
                            .findByStudentProfileIdAndTopicId(profile.getId(), topic.getId())
                            .orElse(StudentWeakTopic.builder()
                                    .studentProfile(profile)
                                    .topic(topic)
                                    .subject(quiz.getSubject())
                                    .masteryScore(42.0)
                                    .severity("HIGH")
                                    .rootCauseSummary(rootCause)
                                    .isResolved(false)
                                    .identifiedDate(LocalDate.now())
                                    .build());

                    weakTopicRepository.save(weakTopic);

                    // Automatically generate assigned micro-task to close the loop
                    AssignedMicroTask task = AssignedMicroTask.builder()
                            .studentProfile(profile)
                            .subject(quiz.getSubject())
                            .topic(topic)
                            .title("Review & Practice: " + topic.getTopicName())
                            .description(rootCause + ". Complete targeted interactive module.")
                            .category("REVISION")
                            .priority("HIGH")
                            .dueDate(LocalDate.now().plusDays(2))
                            .dueTimeStr("Tomorrow, 6:00 PM")
                            .pointsReward(50)
                            .status("PENDING")
                            .build();

                    taskRepository.save(task);
                }
            }
        }

        double scorePercentage = totalQuestions > 0 ? ((double) correctCount / totalQuestions) * 100.0 : 0.0;

        Map<String, Object> result = new HashMap<>();
        result.put("quizId", quiz.getId());
        result.put("quizTitle", quiz.getTitle());
        result.put("correctAnswers", correctCount);
        result.put("totalQuestions", totalQuestions);
        result.put("scorePercentage", scorePercentage);
        result.put("passed", scorePercentage >= 60.0);

        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> submitReassessment(Long studentProfileId, Long topicId, Double preScore, Double postScore) {
        StudentProfile profile = studentProfileRepository.findById(studentProfileId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        double delta = postScore - preScore;
        int pointsEarned = delta > 0 ? (int) Math.round(delta * 1.5) : 10;

        ReassessmentRecord record = ReassessmentRecord.builder()
                .studentProfile(profile)
                .preScore(preScore)
                .postScore(postScore)
                .deltaImprovement(delta)
                .pointsEarned(pointsEarned)
                .outcome(postScore >= 75.0 ? "MASTERY_ACHIEVED" : "PARTIAL_IMPROVEMENT")
                .assessedAt(LocalDateTime.now())
                .build();

        reassessmentRepository.save(record);

        // Update profile advisory points
        int curPoints = profile.getTotalAdvisoryPoints() != null ? profile.getTotalAdvisoryPoints() : 0;
        int newBalance = curPoints + pointsEarned;
        profile.setTotalAdvisoryPoints(newBalance);
        studentProfileRepository.save(profile);

        // Log in ledger
        AdvisoryPointsLedger ledger = AdvisoryPointsLedger.builder()
                .studentProfile(profile)
                .pointsDelta(pointsEarned)
                .runningBalance(newBalance)
                .activityType("REASSESSMENT_IMPROVEMENT")
                .referenceId("REASSESS-" + record.getId())
                .description("Reassessment improvement: +" + String.format("%.1f", delta) + "% (" + pointsEarned + " pts)")
                .recordedAt(LocalDateTime.now())
                .build();
        pointsLedgerRepository.save(ledger);

        Map<String, Object> res = new HashMap<>();
        res.put("preScore", preScore);
        res.put("postScore", postScore);
        res.put("deltaImprovement", delta);
        res.put("pointsEarned", pointsEarned);
        res.put("newTotalPoints", newBalance);
        res.put("outcome", record.getOutcome());
        return res;
    }
}
