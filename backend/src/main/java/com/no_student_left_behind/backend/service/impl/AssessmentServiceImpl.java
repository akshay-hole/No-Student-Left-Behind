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
    private final SyllabusTopicRepository syllabusTopicRepository;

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

                    List<StudentWeakTopic> existingWeak = weakTopicRepository
                            .findByStudentProfileIdAndTopicId(profile.getId(), topic.getId());
                    StudentWeakTopic weakTopic = existingWeak.isEmpty()
                            ? StudentWeakTopic.builder()
                                    .studentProfile(profile)
                                    .topic(topic)
                                    .subject(quiz.getSubject())
                                    .masteryScore(42.0)
                                    .severity("HIGH")
                                    .rootCauseSummary(rootCause)
                                    .isResolved(false)
                                    .identifiedDate(LocalDate.now())
                                    .build()
                            : existingWeak.get(0);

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

        SyllabusTopic topic = null;
        if (topicId != null) {
            topic = syllabusTopicRepository.findById(topicId).orElse(null);
        }
        if (topic == null) {
            topic = syllabusTopicRepository.findAll().stream().findFirst().orElse(null);
        }

        ReassessmentRecord record = ReassessmentRecord.builder()
                .studentProfile(profile)
                .topic(topic)
                .subject(topic != null ? topic.getSubject() : null)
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

        // Resolve weak topic and mark assigned task completed if postScore >= 65%
        boolean isMastered = postScore >= 65.0;
        if (topicId != null) {
            weakTopicRepository.findByStudentProfileId(profile.getId()).stream()
                    .filter(wt -> wt.getTopic() != null && wt.getTopic().getId().equals(topicId))
                    .findFirst()
                    .ifPresent(wt -> {
                        wt.setMasteryScore(postScore);
                        if (isMastered) {
                            wt.setIsResolved(true);
                        }
                        weakTopicRepository.save(wt);
                        log.info("Updated StudentWeakTopic ID {} for student {} to mastery {}% (resolved: {})",
                                wt.getId(), profile.getRollNumber(), postScore, isMastered);
                    });

            if (isMastered) {
                taskRepository.findByStudentProfileIdOrderByDueDateAsc(profile.getId()).stream()
                        .filter(t -> t.getTopic() != null && t.getTopic().getId().equals(topicId))
                        .forEach(t -> {
                            t.setStatus("COMPLETED");
                            taskRepository.save(t);
                            log.info("Marked micro task '{}' as COMPLETED for student {}", t.getTitle(), profile.getRollNumber());
                        });
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("preScore", preScore);
        res.put("postScore", postScore);
        res.put("deltaImprovement", delta);
        res.put("pointsEarned", pointsEarned);
        res.put("newTotalPoints", newBalance);
        res.put("outcome", record.getOutcome());
        res.put("isMastered", isMastered);
        return res;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRemedialQuestionsForTopic(Long topicId, String topicTitle) {
        List<DiagnosticQuestion> questions = topicId != null ? questionRepository.findByTopicId(topicId) : List.of();
        if (!questions.isEmpty()) {
            return questions.stream().map(q -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id", q.getId());
                m.put("question", q.getQuestionText());
                m.put("options", List.of(q.getOptionA(), q.getOptionB(), q.getOptionC(), q.getOptionD()));
                int correctIdx = 0;
                if ("B".equalsIgnoreCase(q.getCorrectOption())) correctIdx = 1;
                else if ("C".equalsIgnoreCase(q.getCorrectOption())) correctIdx = 2;
                else if ("D".equalsIgnoreCase(q.getCorrectOption())) correctIdx = 3;
                m.put("correctIndex", correctIdx);
                m.put("explanation", q.getExplanation());
                m.put("difficulty", q.getDifficultyLevel());
                return m;
            }).collect(java.util.stream.Collectors.toList());
        }

        // Dynamic domain diagnostic questions for real engineering units
        String title = topicTitle != null ? topicTitle.toLowerCase() : "";
        if (title.contains("virtual memory") || title.contains("paging")) {
            return List.of(
                Map.of(
                    "id", 101,
                    "question", "What causes thrashing in virtual memory systems?",
                    "options", List.of("Frequent context switches", "A process spending more time paging than executing instructions", "Excessive deadlocks", "Unused swap space"),
                    "correctIndex", 1,
                    "explanation", "Thrashing happens when the working set of pages cannot fit into physical memory, causing a flood of page faults."
                ),
                Map.of(
                    "id", 102,
                    "question", "Which page replacement algorithm is immune to Belady's Anomaly?",
                    "options", List.of("FIFO", "Second Chance Clock", "LRU (Least Recently Used)", "Random Replacement"),
                    "correctIndex", 2,
                    "explanation", "Stack algorithms like LRU and Optimal never increase page faults when physical page frames are added."
                ),
                Map.of(
                    "id", 103,
                    "question", "If a logical address uses a 12-bit offset, what is the page size?",
                    "options", List.of("1 KB", "2 KB", "4 KB (2^12 bytes)", "8 KB"),
                    "correctIndex", 2,
                    "explanation", "An offset of 12 bits addresses 2^12 = 4096 bytes (4 KB) per page."
                )
            );
        } else if (title.contains("normalization") || title.contains("bcnf") || title.contains("dependency")) {
            return List.of(
                Map.of(
                    "id", 201,
                    "question", "Which normal form strictly eliminates transitive functional dependencies?",
                    "options", List.of("1NF", "2NF", "3NF", "BCNF"),
                    "correctIndex", 2,
                    "explanation", "3NF requires a relation to be in 2NF and no non-prime attribute to be transitively dependent on any candidate key."
                ),
                Map.of(
                    "id", 202,
                    "question", "In BCNF, for any non-trivial functional dependency X -> Y, what must X strictly be?",
                    "options", List.of("A prime attribute", "A superkey", "A candidate key attribute", "Foreign key"),
                    "correctIndex", 1,
                    "explanation", "BCNF is stronger than 3NF: the determinant X must strictly be a superkey of the relation."
                ),
                Map.of(
                    "id", 203,
                    "question", "What is the primary trade-off when decomposing a table into BCNF instead of 3NF?",
                    "options", List.of("Loss of atomicity", "Loss of dependency preservation", "Loss of lossless join property", "Increased disk space"),
                    "correctIndex", 1,
                    "explanation", "BCNF guarantees no redundancy from FDs, but does not guarantee preservation of all functional dependencies."
                )
            );
        } else {
            // General Algorithm / Topic default questions
            return List.of(
                Map.of(
                    "id", 301,
                    "question", "What is the primary condition for applying Dynamic Programming?",
                    "options", List.of("Greedy choice and linear time", "Optimal substructure and overlapping subproblems", "Divide and conquer with independent subproblems", "Constant auxiliary memory"),
                    "correctIndex", 1,
                    "explanation", "Dynamic programming solves problems by caching solutions to overlapping subproblems exhibiting optimal substructure."
                ),
                Map.of(
                    "id", 302,
                    "question", "What is the worst-case lookup time in an unbalanced Binary Search Tree?",
                    "options", List.of("O(1)", "O(log n)", "O(n)", "O(n log n)"),
                    "correctIndex", 2,
                    "explanation", "When a BST degenerates into a linked list, worst-case search complexity degrades to O(n)."
                ),
                Map.of(
                    "id", 303,
                    "question", "Which tree rotation balances an AVL node with Left-Right imbalance?",
                    "options", List.of("Single Left Rotation", "Single Right Rotation", "Left Rotation on child followed by Right Rotation on node", "Double Left Rotation"),
                    "correctIndex", 2,
                    "explanation", "LR imbalance requires a left rotation on the left child, followed by a right rotation on the parent."
                )
            );
        }
    }
}
