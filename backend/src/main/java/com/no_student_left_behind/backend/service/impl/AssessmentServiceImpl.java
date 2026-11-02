package com.no_student_left_behind.backend.service.impl;

import com.no_student_left_behind.backend.dto.AiDiagnosticResponse;
import com.no_student_left_behind.backend.dto.AiQuizQuestionDto;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import com.no_student_left_behind.backend.service.AiService;
import com.no_student_left_behind.backend.service.AssessmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
    private final SubjectRepository subjectRepository;
    private final AiService aiService;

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
    public List<Map<String, Object>> getAvailableQuizzesDto(String yearCode) {
        List<DiagnosticQuiz> quizzes = (yearCode != null && !yearCode.isBlank())
                ? quizRepository.findByTargetYearCode(yearCode)
                : quizRepository.findByIsActiveTrue();

        return quizzes.stream().map(q -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", q.getId());
            map.put("title", q.getTitle());
            map.put("description", q.getDescription());
            map.put("durationMinutes", q.getDurationMinutes());
            map.put("totalQuestions", q.getTotalQuestions());
            map.put("targetYearCode", q.getTargetYearCode());
            if (q.getSubject() != null) {
                Map<String, Object> subj = new HashMap<>();
                subj.put("id", q.getSubject().getId());
                subj.put("subjectName", q.getSubject().getSubjectName());
                subj.put("code", q.getSubject().getCode());
                map.put("subject", subj);
            }
            return map;
        }).collect(java.util.stream.Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DiagnosticQuestion> getQuizQuestions(Long quizId) {
        return questionRepository.findByQuizId(quizId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getQuizQuestionsDto(Long quizId) {
        List<DiagnosticQuestion> questions = questionRepository.findByQuizId(quizId);
        return questions.stream().map(q -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", q.getId());
            map.put("questionText", q.getQuestionText());
            map.put("optionA", q.getOptionA());
            map.put("optionB", q.getOptionB());
            map.put("optionC", q.getOptionC());
            map.put("optionD", q.getOptionD());
            map.put("difficultyLevel", q.getDifficultyLevel());
            map.put("explanation", q.getExplanation());
            return map;
        }).collect(java.util.stream.Collectors.toList());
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
            boolean isCorrect = submittedAns != null && submittedAns.equalsIgnoreCase(q.getCorrectOption());
            if (isCorrect) {
                correctCount++;
            }
        }

        double scorePercentage = totalQuestions > 0 ? Math.round(((double) correctCount / totalQuestions) * 1000.0) / 10.0 : 0.0;
        boolean passed = scorePercentage >= 70.0; // Strictly 70.0% threshold as required

        Subject subject = quiz.getSubject();
        String subjectName = subject != null ? subject.getSubjectName() : "Core Subject";

        boolean assignmentGenerated = false;
        String assignmentTitle = null;
        List<com.no_student_left_behind.backend.dto.AiQuizQuestionDto> remedialQuestions = new ArrayList<>();

        // If student scores less than 70%, detect subject skill gap and auto-generate 10-Question Remedial Assignment
        if (!passed && subject != null) {
            log.info("Student {} scored {}% in subject {} (< 70% threshold). Generating 10-Question Remedial Assignment from faculty questions.",
                    profile.getUser().getUsername(), scorePercentage, subjectName);

            // Fetch questions uploaded by faculty for this subject
            List<DiagnosticQuestion> facultyQuestions = questionRepository.findByQuizSubjectId(subject.getId());

            // AI curates / complements to form a complete 10-Question Assignment
            remedialQuestions = aiService.generateRemedialAssignment(subjectName, facultyQuestions, 10);

            assignmentTitle = "10-Question Remedial Assignment: " + subjectName;

            // Check if there is already an active pending remedial assignment for this subject
            boolean alreadyHasPending = taskRepository.findByStudentProfileIdAndStatus(profile.getId(), "PENDING")
                    .stream()
                    .anyMatch(t -> t.getSubject() != null && t.getSubject().getId().equals(subject.getId())
                            && t.getTitle() != null && t.getTitle().startsWith("10-Question Remedial Assignment"));

            if (!alreadyHasPending) {
                AssignedMicroTask remedialTask = AssignedMicroTask.builder()
                        .studentProfile(profile)
                        .subject(subject)
                        .title(assignmentTitle)
                        .description(String.format("Auto-generated 10-Question Assignment based on faculty question bank because your test score was %.1f%% (< 70%% threshold). Complete this assignment to reinforce your %s mastery and clear this subject skill gap.",
                                scorePercentage, subjectName))
                        .category("ASSIGNMENT")
                        .priority("HIGH")
                        .pointsReward(100)
                        .status("PENDING")
                        .dueDate(LocalDate.now().plusDays(3))
                        .dueTimeStr("3 Days")
                        .build();

                taskRepository.save(remedialTask);
                assignmentGenerated = true;
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("quizId", quiz.getId());
        result.put("quizTitle", quiz.getTitle());
        result.put("subjectName", subjectName);
        result.put("correctAnswers", correctCount);
        result.put("totalQuestions", totalQuestions);
        result.put("scorePercentage", scorePercentage);
        result.put("thresholdPercentage", 70.0);
        result.put("passed", passed);
        result.put("subjectSkillGap", !passed);
        result.put("remedialAssignmentGenerated", assignmentGenerated);
        result.put("assignmentTitle", assignmentTitle);
        result.put("remedialQuestions", remedialQuestions);
        result.put("message", passed
                ? "Excellent! You achieved subject mastery with " + scorePercentage + "% (>= 70%)."
                : "Your score was " + scorePercentage + "% (< 70% threshold). An automated 10-Question Remedial Assignment from the faculty question bank has been assigned to your dashboard to bridge this subject gap.");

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
        // 1. If explicit database diagnostic questions exist, use them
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

        // 2. Resolve topic and subject details for AI generation
        String subject = "Computer Engineering";
        String topic = topicTitle != null ? topicTitle : "Core Concepts";
        if (topicId != null) {
            var optTopic = syllabusTopicRepository.findById(topicId);
            if (optTopic.isPresent()) {
                topic = optTopic.get().getTopicName();
                if (optTopic.get().getSubject() != null) {
                    subject = optTopic.get().getSubject().getSubjectName();
                }
            }
        }

        // 3. Generate dynamic assessment questions via Gemini AI
        try {
            List<AiQuizQuestionDto> aiQuestions = aiService.generateQuizQuestions(subject, topic, 3);
            if (aiQuestions != null && !aiQuestions.isEmpty()) {
                log.info("Successfully generated {} AI questions for {} / {}", aiQuestions.size(), subject, topic);
                return aiQuestions.stream().map(aq -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", aq.getId() != null ? aq.getId() : (int) (Math.random() * 10000));
                    m.put("question", aq.getQuestion());
                    m.put("options", aq.getOptions());
                    m.put("correctIndex", aq.getCorrectIndex() != null ? aq.getCorrectIndex() : 0);
                    m.put("explanation", aq.getExplanation());
                    m.put("difficulty", aq.getDifficulty() != null ? aq.getDifficulty() : "MEDIUM");
                    m.put("aiGenerated", true);
                    return m;
                }).collect(java.util.stream.Collectors.toList());
            }
        } catch (Exception e) {
            log.warn("AI Question generation failed, falling back to heuristics: {}", e.getMessage());
        }

        // 4. Deterministic fallback questions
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

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRemedialQuestionsForSubject(Long subjectId, String subjectName) {
        String resolvedName = subjectName != null && !subjectName.isBlank() ? subjectName : "Core Subject";
        if (subjectId != null) {
            var optSubj = subjectRepository.findById(subjectId);
            if (optSubj.isPresent()) {
                resolvedName = optSubj.get().getSubjectName();
            }
        } else if (subjectName != null && !subjectName.isBlank()) {
            List<Subject> all = subjectRepository.findAll();
            for (Subject s : all) {
                if (s.getSubjectName().equalsIgnoreCase(subjectName.trim()) ||
                    s.getSubjectName().toLowerCase().contains(subjectName.toLowerCase().trim()) ||
                    subjectName.toLowerCase().contains(s.getSubjectName().toLowerCase().trim())) {
                    subjectId = s.getId();
                    resolvedName = s.getSubjectName();
                    break;
                }
            }
        }

        List<DiagnosticQuestion> facultyQuestions = subjectId != null
                ? questionRepository.findByQuizSubjectId(subjectId)
                : List.of();

        List<com.no_student_left_behind.backend.dto.AiQuizQuestionDto> questions = aiService.generateRemedialAssignment(
                resolvedName,
                facultyQuestions,
                10
        );

        return questions.stream().map(q -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", q.getId() != null ? q.getId() : (int) (Math.random() * 10000));
            m.put("question", q.getQuestion());
            m.put("options", q.getOptions());
            m.put("correctIndex", q.getCorrectIndex() != null ? q.getCorrectIndex() : 0);
            m.put("explanation", q.getExplanation());
            m.put("difficulty", q.getDifficulty() != null ? q.getDifficulty() : "MEDIUM");
            m.put("isFacultySourced", !facultyQuestions.isEmpty());
            return m;
        }).collect(java.util.stream.Collectors.toList());
    }
}
