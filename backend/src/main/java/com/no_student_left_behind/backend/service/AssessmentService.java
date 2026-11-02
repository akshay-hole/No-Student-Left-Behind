package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.entity.DiagnosticQuestion;
import com.no_student_left_behind.backend.entity.DiagnosticQuiz;

import java.util.List;
import java.util.Map;

public interface AssessmentService {
    List<DiagnosticQuiz> getAvailableQuizzes(String yearCode);
    List<DiagnosticQuestion> getQuizQuestions(Long quizId);
    List<Map<String, Object>> getAvailableQuizzesDto(String yearCode);
    List<Map<String, Object>> getQuizQuestionsDto(Long quizId);
    Map<String, Object> submitDiagnosticQuiz(Long quizId, Long studentProfileId, Map<Long, String> answers);
    Map<String, Object> submitReassessment(Long studentProfileId, Long topicId, Double preScore, Double postScore);
    List<Map<String, Object>> getRemedialQuestionsForTopic(Long topicId, String topicTitle);
    List<Map<String, Object>> getRemedialQuestionsForSubject(Long subjectId, String subjectName);
}
